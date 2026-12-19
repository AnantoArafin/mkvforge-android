// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.job

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.mkvforge.mobile.engine.CommandBuilder
import org.mkvforge.mobile.engine.ToolEngine
import org.mkvforge.mobile.log.AppLog
import java.io.File
import java.util.UUID

enum class JobKind(val label: String) {
    Mux("Mux"),
    Extract("Extract"),
    Edit("Edit"),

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
    ) : JobStatus

    data class Failed(
        val id: String,
        val kind: JobKind,
        val title: String,
        val message: String,
        val logTail: String,
    ) : JobStatus

    data class Cancelled(val id: String, val kind: JobKind, val title: String) : JobStatus
}

/**
 * Owns the single active native tool process. A foreground service keeps the process alive while
 * the user is in another app; the UI observes [status] for progress and results.
 */
object JobManager {

    private lateinit var appContext: Context
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _status = MutableStateFlow<JobStatus>(JobStatus.Idle)
    val status: StateFlow<JobStatus> = _status.asStateFlow()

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
        val log = mutableListOf<String>()
        val title = request.title.ifBlank { request.kind.label }

        try {
            updateRunning(id, detail = "Preparing files…")

            fun resolve(token: String): String = when {
                token == "__OUTPUT__" -> File(tempDir, request.outputFileName ?: "output.mkv").absolutePath
                token == "__CHAPTERS_XML__" -> File(tempDir, "generated-chapters.xml").absolutePath
                token.startsWith("__JOB_DIR__") -> tempDir.absolutePath + token.removePrefix("__JOB_DIR__")
                else -> token
            }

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

            AppLog.log("Job", "Command: ${command.joinToString(" ")}")
            updateRunning(id, detail = "Starting ${request.tool}…")
            val process = ToolEngine.openProcess(command)
            activeProcess = process

            var percent = -1
            ToolEngine.consumeOutput(process) { rawLine ->
                AppLog.log("Job", "out: $rawLine")
                synchronized(log) {
                    if (log.size < 500) log += rawLine
                }
                val newPercent = parsePercent(rawLine)
                val clean = cleanLogLine(rawLine)
                if (newPercent != null && newPercent != percent) {
                    percent = newPercent
                    updateRunning(id, progress = newPercent / 100f, detail = if (clean.isNotBlank()) clean.take(120) else "Working… $newPercent%")
                } else if (clean.isNotBlank() && !clean.contains("progress", ignoreCase = true) &&
                    (clean.contains("warning", ignoreCase = true) || clean.contains("error", ignoreCase = true))
                ) {
                    updateRunning(id, detail = clean.take(120))
                }
            }
            val exit = process.waitFor()
            activeProcess = null
            AppLog.log("Job", "Exit code: $exit (cancelled=$cancelRequested)")

            if (cancelRequested) {
                cleanup(tempDir)
                _status.value = JobStatus.Cancelled(id, request.kind, title)
                return
            }
            if (exit != 0) {
                val tail = synchronized(log) { log.takeLast(14).joinToString("\n") }
                val message = synchronized(log) {
                    log.lastOrNull { it.contains("error", ignoreCase = true) }
                        ?: log.lastOrNull { it.isNotBlank() }
                } ?: "The native tool exited with code $exit."
                cleanup(tempDir)
                val cleanMessage = cleanLogLine(message)
                AppLog.log("Job", "Failed: $cleanMessage\n$tail")
                _status.value = JobStatus.Failed(id, request.kind, title, cleanMessage, tail)
                return
            }

            // ---- Save the produced files to the user's destination folder ----
            updateRunning(id, progress = 1f, detail = "Saving files…")
            val dir = Uri.parse(request.outputTreeUri)
            val tree = DocumentFile.fromTreeUri(appContext, dir)
            if (tree == null || !tree.exists() || !tree.isDirectory || !tree.canWrite()) {
                cleanup(tempDir)
                _status.value = JobStatus.Failed(
                    id, request.kind, title,
                    "The destination folder is not available. Choose the folder again, then retry.",
                    synchronized(log) { log.takeLast(10).joinToString("\n") },
                )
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
                cleanup(tempDir)
                _status.value = JobStatus.Failed(
                    id, request.kind, title,
                    "The tool finished, but it did not produce any output files.",
                    synchronized(log) { log.takeLast(10).joinToString("\n") },
                )
                return
            }

            val saved = mutableListOf<String>()
            items.forEachIndexed { index, item ->
                updateRunning(id, detail = "Saving ${item.name} (${index + 1}/${items.size})…")
                val source = File(item.sourcePath)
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
            }

            cleanup(tempDir)
            AppLog.log("Job", "Saved ${saved.size} file(s): ${saved.joinToString()}")
            val missing = if (request.copyPlan.isNotEmpty()) request.copyPlan.size - items.size else 0
            val elapsed = System.currentTimeMillis() - started
            val message = buildString {
                append("Saved ${saved.size} ${if (saved.size == 1) "file" else "files"} to ${tree.name ?: "the destination folder"}.")
                if (missing > 0) append(" $missing requested item${if (missing == 1) " was" else "s were"} not present in the file.")
            }
            _status.value = JobStatus.Succeeded(id, request.kind, title, message, saved, elapsed)
        } catch (e: CancellationException) {
            cleanup(tempDir)
            _status.value = JobStatus.Cancelled(id, request.kind, title)
            throw e
        } catch (e: Exception) {
            activeProcess = null
            cleanup(tempDir)
            val tail = synchronized(log) { log.takeLast(14).joinToString("\n") }
            AppLog.log("Job", "Exception: ${e.message}\n$tail")
            _status.value = JobStatus.Failed(
                id, request.kind, title,
                e.message ?: "The job failed.",
                tail,
            )
        }
    }

    private fun cleanup(dir: File) {
        runCatching { dir.deleteRecursively() }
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
        "xml" -> "application/xml"
        else -> "application/octet-stream"
    }
}
