// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.job

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import androidx.core.content.ContextCompat
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.mkvforge.mobile.engine.CommandBuilder
import org.mkvforge.mobile.engine.ToolEngine
import org.mkvforge.mobile.log.AppLog
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

enum class JobKind(val label: String) {
    Mux("Mux"),
    Extract("Extract"),
    Edit("Edit"),
    Convert("Convert"),

    ;
}

data class CopyItem(
    val sourcePath: String,
    val name: String,
    val mimeType: String,
)

data class JobRequest(
    val kind: JobKind,
    val tool: String,
    val args: List<String>,
    val displayCommand: String,
    val outputTreeUri: String,
    /** Empty means "copy every file the tool produced in the temporary job folder". */
    val copyPlan: List<CopyItem> = emptyList(),
    /** When set, written to a temporary XML file and substituted for the __CHAPTERS_XML__ token. */
    val chaptersXml: String? = null,
    /** Output file name used to resolve the __OUTPUT__ token inside the job's temporary folder. */
    val outputFileName: String? = null,
    val title: String = "",
    /** Optional second step (FFmpeg). __MUXED__ is the file written by the first tool. */
    val convertTool: String? = null,
    val convertArgs: List<String>? = null,
)

sealed interface JobStatus {
    data object Idle : JobStatus
    data class Running(
        val id: String,
        val kind: JobKind,
        val title: String,
        val progress: Float?,
        val detail: String,
        val startedAtMillis: Long,
    ) : JobStatus

    data class Succeeded(
        val id: String,
        val kind: JobKind,
        val title: String,
        val message: String,
        val outputs: List<String>,
        val elapsedMillis: Long,
        val log: String = "",
    ) : JobStatus

    data class Failed(
        val id: String,
        val kind: JobKind,
        val title: String,
        val message: String,
        val logTail: String,
        val elapsedMillis: Long = 0,
        val log: String = "",
    ) : JobStatus

    data class Cancelled(val id: String, val kind: JobKind, val title: String, val elapsedMillis: Long = 0) : JobStatus
}

/**
 * Owns the single active native tool process. A foreground service keeps the process alive while
 * the user is in another app, and a wake lock keeps the CPU awake when the screen is off.
 * The UI observes [status] for progress and results.
 */
object JobManager {

    private lateinit var appContext: Context
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _status = MutableStateFlow<JobStatus>(JobStatus.Idle)
    val status: StateFlow<JobStatus> = _status.asStateFlow()

    /** Output lines of the running job, refreshed a few times per second for the live log window. */
    private val _liveLog = MutableStateFlow("")
    val liveLog: StateFlow<String> = _liveLog.asStateFlow()
    private const val LIVE_LOG_REFRESH_MS = 150L

    /** Only the newest lines are copied to the live log window, so long jobs stay fast. */
    private const val LIVE_LOG_LINES = 300
    private const val MAX_LOG_LINES = 4000

    private var job: Job? = null
    @Volatile private var activeProcess: Process? = null
    @Volatile private var cancelRequested = false

    fun initialize(context: Context) {
        appContext = context.applicationContext
    }

    val isRunning: Boolean get() = _status.value is JobStatus.Running
    val progress: Float? get() = (_status.value as? JobStatus.Running)?.progress

    fun start(request: JobRequest): Boolean {
        if (isRunning) return false
        AppLog.log("Job", "Start ${request.kind.label}: ${request.title.ifBlank { "-" }} (tool=${request.tool})")
        val id = UUID.randomUUID().toString()
        cancelRequested = false
        _liveLog.value = ""
        _status.value = JobStatus.Running(
            id = id,
            kind = request.kind,
            title = request.title.ifBlank { request.kind.label },
            progress = null,
            detail = "Starting…",
            startedAtMillis = System.currentTimeMillis(),
        )
        ContextCompat.startForegroundService(appContext, Intent(appContext, JobService::class.java))
        job = scope.launch { execute(id, request) }
        return true
    }

    fun cancel() {
        cancelRequested = true
        activeProcess?.let { runCatching { it.destroy() } }
    }

    fun clearFinished() {
        if (!isRunning) _status.value = JobStatus.Idle
    }

    private fun updateRunning(id: String, progress: Float? = null, detail: String? = null) {
        val current = _status.value
        if (current is JobStatus.Running && current.id == id) {
            _status.value = current.copy(
                progress = progress ?: current.progress,
                detail = detail ?: current.detail,
            )
        }
    }

    private fun execute(id: String, request: JobRequest) {
        val started = System.currentTimeMillis()
        val tempDir = File(appContext.cacheDir, "jobs/$id").apply { mkdirs() }
        // Bounded queue: old lines drop off, so the tail stays current during long jobs.
        val log = ArrayDeque<String>()
        val title = request.title.ifBlank { request.kind.label }

        // Keep the CPU and the tool process running while the screen is off.
        val wakeLock = runCatching {
            val power = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
            power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MKVForge:job").apply {
                setReferenceCounted(false)
                acquire(12 * 60 * 60 * 1000L)
            }
        }.getOrNull()

        var logLineCount = 0

        fun appendLog(line: String) {
            synchronized(log) {
                if (log.size >= MAX_LOG_LINES) log.removeFirst()
                log.addLast(line)
                logLineCount++
            }
        }

        fun fullLog(): String = synchronized(log) { log.joinToString("\n") }

        fun liveLogTail(): String = synchronized(log) {
            val from = (log.size - LIVE_LOG_LINES).coerceAtLeast(0)
            log.subList(from, log.size).joinToString("\n")
        }

        // Copy the log tail to the live state only when it changed, a few times per second.
        val liveLogTicker = scope.launch {
            var lastLineCount = -1
            while (isActive) {
                val current = _status.value
                if (current !is JobStatus.Running || current.id != id) break
                val lineCount = synchronized(log) { logLineCount }
                if (lineCount != lastLineCount) {
                    lastLineCount = lineCount
                    _liveLog.value = liveLogTail()
                }
                delay(LIVE_LOG_REFRESH_MS)
            }
        }

        fun resolve(token: String): String = when {
            token == "__OUTPUT__" -> File(tempDir, request.outputFileName ?: "output.mkv").absolutePath
            token == "__MUXED__" -> File(tempDir, request.outputFileName ?: "muxed.mkv").absolutePath
            token == "__CHAPTERS_XML__" -> File(tempDir, "generated-chapters.xml").absolutePath
            token.startsWith("__JOB_DIR__") -> tempDir.absolutePath + token.removePrefix("__JOB_DIR__")
            else -> token
        }

        /** Runs one native tool, streams its output and returns the exit code. */
        fun runTool(command: List<String>, onPercent: (Int, String) -> Unit): Int {
            AppLog.log("Job", "Command: ${command.joinToString(" ")}")
            val process = ToolEngine.openProcess(command)
            activeProcess = process
            var percent = -1
            ToolEngine.consumeOutput(process) { rawLine ->
                AppLog.log("Job", "out: $rawLine")
                appendLog(rawLine)
                if (cancelRequested) return@consumeOutput
                val newPercent = parsePercent(rawLine)
                val clean = cleanLogLine(rawLine)
                if (newPercent != null && newPercent != percent) {
                    percent = newPercent
                    onPercent(newPercent, if (clean.isNotBlank()) clean.take(120) else "Working… $newPercent%")
                } else if (clean.isNotBlank() && !clean.contains("progress", ignoreCase = true) &&
                    (clean.contains("warning", ignoreCase = true) || clean.contains("error", ignoreCase = true))
                ) {
                    updateRunning(id, detail = clean.take(120))
                }
            }
            val exit = process.waitFor()
            activeProcess = null
            return exit
        }

        fun fail(message: String, extraLog: String = fullLog()) {
            cleanup(tempDir)
            AppLog.log("Job", "Failed: $message\n$extraLog")
            _status.value = JobStatus.Failed(
                id = id,
                kind = request.kind,
                title = title,
                message = message,
                logTail = synchronized(log) { log.takeLast(14).joinToString("\n") },
                elapsedMillis = System.currentTimeMillis() - started,
                log = extraLog,
            )
        }

        try {
            updateRunning(id, detail = "Preparing files…")

            if (request.chaptersXml != null) {
                val xmlFile = File(tempDir, "generated-chapters.xml")
                xmlFile.writeText(request.chaptersXml, Charsets.UTF_8)
            }
            val args = request.args.map(::resolve)

            val command = when (request.tool) {
                CommandBuilder.MKVMERGE -> listOf(CommandBuilder.MKVMERGE, "--gui-mode") + args
                CommandBuilder.MKVEXTRACT -> listOf(CommandBuilder.MKVEXTRACT, "--gui-mode") + args
                else -> listOf(request.tool) + args
            }

            updateRunning(id, detail = "Starting ${request.tool}…")
            val exit = runTool(command) { percent, detail -> updateRunning(id, progress = percent / 100f, detail = detail) }
            AppLog.log("Job", "Exit code: $exit (cancelled=$cancelRequested)")

            if (cancelRequested) {
                cleanup(tempDir)
                _status.value = JobStatus.Cancelled(id, request.kind, title, System.currentTimeMillis() - started)
                return
            }
            if (exit != 0) {
                val message = synchronized(log) {
                    log.map(::cleanLogLine).lastOrNull { it.contains("error", ignoreCase = true) }
                        ?: log.lastOrNull { it.isNotBlank() }
                } ?: "The native tool exited with code $exit."
                fail(cleanLogLine(message))
                return
            }

            // ---- Optional second step: FFmpeg container conversion ----
            val convertArgs = request.convertArgs
            if (convertArgs != null && request.convertTool != null) {
                updateRunning(id, detail = "Converting with FFmpeg…")
                val convertCommand = listOf(request.convertTool) + convertArgs.map(::resolve)
                val convertExit = runTool(convertCommand) { percent, detail -> updateRunning(id, progress = percent / 100f, detail = detail) }
                AppLog.log("Job", "Convert exit code: $convertExit (cancelled=$cancelRequested)")
                if (cancelRequested) {
                    cleanup(tempDir)
                    _status.value = JobStatus.Cancelled(id, request.kind, title, System.currentTimeMillis() - started)
                    return
                }
                if (convertExit != 0) {
                    val message = synchronized(log) {
                        log.map(::cleanLogLine).lastOrNull { it.contains("error", ignoreCase = true) || it.contains("invalid", ignoreCase = true) }
                            ?: log.lastOrNull { it.isNotBlank() }
                    } ?: "FFmpeg exited with code $convertExit."
                    fail("FFmpeg could not convert the file. $message")
                    return
                }
            }

            // ---- Save the produced files to the user's destination folder ----
            updateRunning(id, progress = 1f, detail = "Saving files…")
            // A destination is either a folder path chosen in the built-in picker or a folder
            // permission (content:// tree) chosen with the system folder picker.
            val destination = request.outputTreeUri
            val isTree = destination.startsWith("content://")
            val tree: DocumentFile? = if (isTree) DocumentFile.fromTreeUri(appContext, Uri.parse(destination)) else null
            val folder: File? = if (isTree) null else File(destination)
            val destinationError = "The destination folder is not available. Choose the folder again, then retry."
            if (isTree) {
                if (tree == null || !tree.exists() || !tree.isDirectory || !tree.canWrite()) {
                    fail(destinationError)
                    return
                }
            } else if (folder == null || !folder.isDirectory || !folder.canWrite()) {
                fail(destinationError)
                return
            }

            val items: List<CopyItem> = if (request.copyPlan.isNotEmpty()) {
                request.copyPlan
                    .map { it.copy(sourcePath = resolve(it.sourcePath)) }
                    .filter { File(it.sourcePath).isFile }
            } else {
                tempDir.listFiles()
                    ?.filter { it.isFile && it.name != "generated-chapters.xml" }
                    ?.sortedBy { it.name }
                    ?.map { CopyItem(it.absolutePath, it.name, extensionMime(it.name)) }
                    .orEmpty()
            }
            if (items.isEmpty()) {
                fail("The tool finished, but it did not produce any output files.")
                return
            }

            val saved = copyItems(id, items, tree, folder, destinationError)

            cleanup(tempDir)
            AppLog.log("Job", "Saved ${saved.size} file(s): ${saved.joinToString()}")
            val missing = if (request.copyPlan.isNotEmpty()) request.copyPlan.size - items.size else 0
            val elapsed = System.currentTimeMillis() - started
            val destinationName = tree?.name ?: folder?.name ?: "the destination folder"
            val message = buildString {
                append("Saved ${saved.size} ${if (saved.size == 1) "file" else "files"} to $destinationName.")
                if (missing > 0) append(" $missing requested item${if (missing == 1) " was" else "s were"} not present in the file.")
            }
            _status.value = JobStatus.Succeeded(id, request.kind, title, message, saved, elapsed, fullLog())
        } catch (e: CancellationException) {
            cleanup(tempDir)
            _status.value = JobStatus.Cancelled(id, request.kind, title, System.currentTimeMillis() - started)
            throw e
        } catch (e: Exception) {
            activeProcess = null
            fail(e.message ?: "The job failed.")
        } finally {
            activeProcess = null
            liveLogTicker.cancel()
            val lastStatus = _status.value
            if (lastStatus !is JobStatus.Running || lastStatus.id == id) {
                _liveLog.value = liveLogTail()
            }
            if (wakeLock != null) runCatching { if (wakeLock.isHeld) wakeLock.release() }
        }
    }

    /** Copies the produced files to the user's destination folder. Throws on failure. */
    private fun copyItems(
        id: String,
        items: List<CopyItem>,
        tree: DocumentFile?,
        folder: File?,
        destinationError: String,
    ): List<String> {
        val saved = mutableListOf<String>()
        items.forEachIndexed { index, item ->
            updateRunning(id, detail = "Saving ${item.name} (${index + 1}/${items.size})…")
            val source = File(item.sourcePath)
            if (tree != null) {
                val document = tree.createFile(item.mimeType, item.name)
                    ?: throw IllegalStateException("Could not create ${item.name} in the destination folder.")
                try {
                    val output = appContext.contentResolver.openOutputStream(document.uri, "w")
                        ?: throw IllegalStateException("Could not open ${item.name} for writing.")
                    source.inputStream().buffered(256 * 1024).use { input ->
                        output.use { sink -> input.copyTo(sink, 256 * 1024) }
                    }
                } catch (e: Exception) {
                    runCatching { document.delete() }
                    throw e
                }
                saved += item.name
            } else {
                val directory = folder ?: throw IllegalStateException(destinationError)
                val target = uniqueTarget(directory, item.name)
                try {
                    source.inputStream().buffered(256 * 1024).use { input ->
                        FileOutputStream(target).buffered(256 * 1024).use { sink -> input.copyTo(sink, 256 * 1024) }
                    }
                } catch (e: Exception) {
                    runCatching { target.delete() }
                    throw e
                }
                saved += target.name
            }
        }
        return saved
    }

    private fun cleanup(dir: File) {
        runCatching { dir.deleteRecursively() }
    }

    /** Returns a file in [dir] with [name], adding " (1)", " (2)" and so on when the name is taken. */
    private fun uniqueTarget(dir: File, name: String): File {
        var target = File(dir, name)
        if (!target.exists()) return target
        val base = name.substringBeforeLast('.', name)
        val ext = name.substringAfterLast('.', "")
        var counter = 1
        while (target.exists()) {
            val candidate = if (ext.isNotEmpty()) "$base ($counter).$ext" else "$base ($counter)"
            target = File(dir, candidate)
            counter++
        }
        return target
    }

    private val GUI_PROGRESS = Regex("#GUI#progress\\s+(\\d{1,3})%")
    private val PERCENT = Regex("(\\d{1,3})\\s?%")
    private val WHITESPACE = Regex("\\s+")

    private fun parsePercent(line: String): Int? {
        if (!line.contains('%')) return null
        if (line.startsWith("#GUI#")) {
            GUI_PROGRESS.find(line)?.let { return it.groupValues[1].toIntOrNull()?.coerceIn(0, 100) }
        }
        if (line.contains("progress", ignoreCase = true)) {
            PERCENT.find(line)?.let { return it.groupValues[1].toIntOrNull()?.coerceIn(0, 100) }
        }
        return null
    }

    private fun cleanLogLine(line: String): String {
        var text = line.trim()
        if (text.startsWith("#GUI#")) {
            text = text.removePrefix("#GUI#")
            text = text.replace("#", " ").replace(WHITESPACE, " ").trim()
        }
        return text
    }

    private fun extensionMime(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "mkv" -> "video/x-matroska"
        "webm" -> "video/webm"
        "mka" -> "audio/x-matroska"
        "mks" -> "application/x-matroska"
        "mk3d" -> "video/x-matroska-3d"
        "mp4", "m4v" -> "video/mp4"
        "m4a" -> "audio/mp4"
        "mov" -> "video/quicktime"
        "ts" -> "video/mp2t"
        "avi" -> "video/x-msvideo"
        "flv" -> "video/x-flv"
        "ogg", "ogv", "oga" -> "audio/ogg"
        "xml" -> "application/xml"
        else -> "application/octet-stream"
    }
}
