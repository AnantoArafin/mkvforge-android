// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.engine

import android.content.Context
import android.os.Build
import org.mkvforge.mobile.log.AppLog
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class EngineException(message: String, val output: String = "") : Exception(message)

/**
 * Runs the bundled MKVToolNix 104.0 native executables. The executables are shipped as
 * libmkvmerge.so, libmkvinfo.so, libmkvextract.so and libmkvpropedit.so in jniLibs so Android
 * extracts them into the read-only native library directory, where they can be executed.
 */
object ToolEngine {

    private lateinit var appContext: Context

    @Volatile
    private var useLinker: Boolean? = null

    fun initialize(context: Context) {
        appContext = context.applicationContext
    }

    val nativeDir: File
        get() = File(appContext.applicationInfo.nativeLibraryDir)

    fun binary(tool: String): File = File(nativeDir, "lib$tool.so")

    private fun linkerAvailable(): Boolean = File(LINKER).let { it.isFile && it.canExecute() }

    private fun shouldUseLinker(): Boolean = useLinker ?: linkerAvailable()

    /**
     * Android extracts native files without the execute bit on many devices. A dynamic tool can
     * still run through linker64, but a static FFmpeg cannot, so its bit must be set first.
     */
    private fun makeExecutable(file: File): Boolean {
        if (file.canExecute()) return true
        runCatching { file.setExecutable(true, false) }
        return file.canExecute()
    }

    fun hasTool(tool: String): Boolean = binary(tool).let {
        it.isFile && (it.canExecute() || (linkerAvailable() && it.canRead()))
    }

    val hasAnyTool: Boolean
        get() = listOf(CommandBuilder.MKVMERGE, CommandBuilder.MKVINFO, CommandBuilder.MKVEXTRACT, CommandBuilder.MKVPROPEDIT).any { hasTool(it) }

    private fun startProcess(args: List<String>, viaLinker: Boolean = shouldUseLinker()): Process {
        val tool = args.firstOrNull() ?: throw EngineException("No tool specified")
        val exe = binary(tool)
        if (!exe.isFile || !exe.canRead()) {
            throw EngineException("The native $tool engine is not available on this device (${Build.SUPPORTED_ABIS.joinToString()}).")
        }
        // On newer Android versions exec() of app-owned files can be blocked. Running the ELF
        // through the system dynamic linker avoids that restriction. The bundled libraries use
        // the run path ${ORIGIN} so the linker finds them in the same folder as each tool.
        val command = if (viaLinker && linkerAvailable()) {
            listOf(LINKER, exe.absolutePath) + args.drop(1)
        } else {
            if (!makeExecutable(exe)) {
                throw EngineException("The native $tool engine file is not executable (${exe.absolutePath}).")
            }
            listOf(exe.absolutePath) + args.drop(1)
        }
        val builder = ProcessBuilder(command)
        builder.directory(appContext.filesDir)
        builder.redirectErrorStream(true)
        val env = builder.environment()
        env["HOME"] = appContext.filesDir.absolutePath
        env["TMPDIR"] = appContext.cacheDir.absolutePath
        env["LD_LIBRARY_PATH"] = nativeDir.absolutePath
        env["QT_QPA_PLATFORM"] = "offscreen"
        env["LC_ALL"] = "C"
        env["LANG"] = "C"
        AppLog.log("ToolEngine", "exec: ${command.joinToString(" ")}")
        return builder.start()
    }

    /** Reads stdout+stderr, splitting on CR and LF so carriage-return progress updates arrive live. */
    private fun readLines(process: Process, onLine: (String) -> Unit) {
        val reader = BufferedReader(InputStreamReader(process.inputStream, Charsets.UTF_8), 8192)
        val buffer = StringBuilder(256)
        val chunk = CharArray(4096)
        try {
            while (true) {
                val count = reader.read(chunk)
                if (count == -1) break
                for (index in 0 until count) {
                    val ch = chunk[index]
                    if (ch == '\n' || ch == '\r') {
                        if (buffer.isNotEmpty()) {
                            onLine(buffer.toString())
                            buffer.setLength(0)
                        }
                    } else {
                        buffer.append(ch)
                    }
                }
            }
            if (buffer.isNotEmpty()) onLine(buffer.toString())
        } catch (_: Exception) {
            // The stream closes when the process is destroyed; the exit code reports the failure.
        } finally {
            runCatching { reader.close() }
        }
    }

    private val WHITESPACE = Regex("\\s+")
    private val ATTACHMENT_ID = Regex("^Attachment ID (\\d+):.*$", RegexOption.MULTILINE)

    data class BinaryInfo(val name: String, val path: String, val version: String)

    private fun firstLine(result: ProcessResult): String =
        result.output.lineSequence().firstOrNull { it.isNotBlank() }?.trim() ?: "version unknown"

    private fun brief(result: ProcessResult): String {
        if (result.exitCode == -2) return "timed out"
        val line = result.output.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        return if (line.isBlank()) "exit code ${result.exitCode}" else line.replace(WHITESPACE, " ").take(600)
    }

    private data class ProbeAttempt(
        val name: String,
        val missing: Boolean,
        val linker: ProcessResult?,
        val direct: ProcessResult?,
    )

    /** Checks that every tool starts and prints its version. Safe to call from a background thread. */
    fun probe(): EngineStatus {
        val abi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty()
        val tools = linkedMapOf<String, String>()
        val failures = mutableListOf<String>()
        val names = listOf(
            CommandBuilder.MKVMERGE,
            CommandBuilder.MKVINFO,
            CommandBuilder.MKVEXTRACT,
            CommandBuilder.MKVPROPEDIT,
        )
        AppLog.log("Engine", "Probe started. ABI: ${Build.SUPPORTED_ABIS.joinToString()}")
        // MediaInfo is a separate library (JNI, not an executable). It only powers Inspect.
        val mediaInfoResult = runCatching { MediaInfoProbe.libraryVersion() }
        val mediaInfoVersion = mediaInfoResult.getOrNull()?.takeIf { it.isNotBlank() && it != "unknown" }
        val mediaInfoError = mediaInfoResult.exceptionOrNull()?.let { e ->
            listOfNotNull(e.javaClass.simpleName, e.message).joinToString(": ").take(300)
        }
        if (mediaInfoResult.isSuccess && mediaInfoVersion == null) {
            AppLog.log("Engine", "MediaInfo returned an empty version")
        } else {
            AppLog.log("Engine", "MediaInfo version=$mediaInfoVersion" + (mediaInfoError?.let { " error=$it" } ?: ""))
        }
        if (!hasAnyTool) {
            val noToolsMessage = "The native engine is built for 64-bit ARM (arm64-v8a). This device reports $abi. Native library folder: ${nativeDir.absolutePath} (${nativeDir.list()?.size ?: 0} files)."
            AppLog.log("Engine", "Probe result: no tools. $noToolsMessage")
            return EngineStatus(
                checked = true,
                ready = false,
                abi = abi,
                message = noToolsMessage,
                mediaInfoVersion = mediaInfoVersion,
                mediaInfoError = mediaInfoError,
            )
        }
        val canUseLinker = linkerAvailable()
        fun toolAvailable(name: String): Boolean = binary(name).let {
            it.isFile && (it.canExecute() || (canUseLinker && it.canRead()))
        }
        // Start the four version checks at the same time so the startup probe finishes faster.
        val pool = Executors.newFixedThreadPool(names.size)
        val outcomes = try {
            names.map { name ->
                name to pool.submit(Callable {
                    if (!toolAvailable(name)) return@Callable ProbeAttempt(name, true, null, null)
                    val versionArgs = listOf(name, "--version")
                    val linkerResult = if (canUseLinker) {
                        runBlockingCommand(versionArgs, timeoutSeconds = 10, viaLinker = true)
                    } else {
                        null
                    }
                    if (linkerResult != null && linkerResult.exitCode == 0) {
                        return@Callable ProbeAttempt(name, false, linkerResult, null)
                    }
                    val directResult = runBlockingCommand(versionArgs, timeoutSeconds = 10, viaLinker = false)
                    if (directResult.exitCode == 0) {
                        return@Callable ProbeAttempt(name, false, linkerResult, directResult)
                    }
                    ProbeAttempt(name, false, linkerResult, directResult)
                })
            }.map { (name, future) ->
                try {
                    future.get()
                } catch (e: Exception) {
                    ProbeAttempt(name, false, null, ProcessResult(-1, e.message ?: "probe failed"))
                }
            }
        } finally {
            pool.shutdownNow()
        }
        var linkerWins = 0
        var directWins = 0
        for (outcome in outcomes) {
            val name = outcome.name
            if (outcome.missing) {
                failures += "$name: file missing"
                continue
            }
            val linkerResult = outcome.linker
            if (linkerResult != null && linkerResult.exitCode == 0) {
                tools[name] = firstLine(linkerResult)
                linkerWins++
                continue
            }
            val directResult = outcome.direct
            if (directResult != null && directResult.exitCode == 0) {
                tools[name] = firstLine(directResult)
                directWins++
                continue
            }
            val detail = buildString {
                if (linkerResult != null) append("linker: ").append(brief(linkerResult)).append("; ")
                if (directResult != null) append("direct: ").append(brief(directResult))
            }
            failures += "$name: $detail"
        }
        useLinker = when {
            linkerWins > 0 && directWins == 0 -> true
            directWins > 0 && linkerWins == 0 -> false
            linkerWins > 0 -> true
            else -> canUseLinker
        }
        val ready = tools.size == names.size
        // FFmpeg is a static executable, so the linker cannot start it. Run the file itself
        // first, and set its execute bit when Android extracted it without one.
        var ffmpegError: String? = null
        val ffmpegVersion = runCatching {
            val ffmpegFile = binary(CommandBuilder.FFMPEG)
            if (!ffmpegFile.isFile) {
                ffmpegError = "libffmpeg.so is missing from ${nativeDir.absolutePath}."
                return@runCatching null
            }
            makeExecutable(ffmpegFile)
            ffmpegAttemptOrder(canUseLinker).firstNotNullOfOrNull { viaLinker ->
                val result = runBlockingCommand(
                    listOf(CommandBuilder.FFMPEG, "-version"),
                    timeoutSeconds = 15,
                    viaLinker = viaLinker,
                )
                if (result.exitCode == 0) {
                    firstLine(result)
                } else {
                    ffmpegError = brief(result) + if (viaLinker) " (linker)" else " (direct)"
                    null
                }
            }
        }.getOrNull()
        val message = if (ready) null else buildString {
            append("Some native tools did not start correctly. Working: ")
            append(tools.keys.joinToString().ifBlank { "none" })
            append(".")
            failures.firstOrNull()?.let { append(" First error — ").append(it).append(".") }
        }
        AppLog.log("Engine", "Probe result: ready=$ready tools=${tools.size}/${names.size}" + (message?.let { " message=$it" } ?: ""))
        return EngineStatus(
            checked = true,
            ready = ready,
            tools = tools,
            abi = abi,
            message = message,
            ffmpegReady = ffmpegVersion != null,
            ffmpegVersion = ffmpegVersion,
            ffmpegError = ffmpegError,
            mediaInfoVersion = mediaInfoVersion,
            mediaInfoError = mediaInfoError,
        )
    }

    /**
     * Moves every stream of a non-Matroska file into a Matroska file with FFmpeg stream copy.
     * Returns null on success, or the error output on failure.
     */
    fun convertToMatroska(inputPath: String, outputPath: String): String? {
        if (!hasTool(CommandBuilder.FFMPEG)) return "The bundled FFmpeg tool is not available on this device."
        val args = listOf(
            CommandBuilder.FFMPEG, "-hide_banner", "-nostdin", "-y",
            "-i", inputPath, "-map", "0", "-c", "copy", outputPath,
        )
        val attempts = ffmpegAttemptOrder(linkerAvailable())
        var last: ProcessResult? = null
        for (viaLinker in attempts) {
            runCatching { File(outputPath).delete() }
            val result = runBlockingCommand(args, timeoutSeconds = 1800, viaLinker = viaLinker)
            if (result.exitCode == 0 && File(outputPath).let { it.isFile && it.length() > 0 }) return null
            last = result
        }
        return last?.output?.lineSequence()?.lastOrNull { it.isNotBlank() }?.trim()
            ?: "FFmpeg exited with code ${last?.exitCode ?: -1}."
    }

    data class ProcessResult(val exitCode: Int, val output: String)

    fun runBlockingCommand(
        args: List<String>,
        timeoutSeconds: Long = 120,
        viaLinker: Boolean = shouldUseLinker(),
    ): ProcessResult {
        val startedAt = System.currentTimeMillis()
        val process = try {
            startProcess(args, viaLinker)
        } catch (e: Exception) {
            AppLog.log("ToolEngine", "start failed (${args.firstOrNull()}): ${e.message}")
            return ProcessResult(-1, e.message ?: "Could not start process")
        }
        val output = StringBuilder()
        val readerThread = Thread {
            readLines(process) { line ->
                synchronized(output) { output.append(line).append('\n') }
            }
        }.apply { isDaemon = true; start() }
        val finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS)
        if (!finished) {
            process.destroy()
            readerThread.join(1000)
            AppLog.log("ToolEngine", "${args.firstOrNull()}: timed out after ${timeoutSeconds}s")
            return ProcessResult(-2, "The command timed out after $timeoutSeconds seconds.")
        }
        readerThread.join(3000)
        val text = synchronized(output) { output.toString() }.trim()
        val exit = process.exitValue()
        AppLog.log(
            "ToolEngine",
            "${args.firstOrNull()} exit=$exit in ${System.currentTimeMillis() - startedAt} ms (args: ${args.drop(1).joinToString(" ")})",
        )
        if (text.isNotEmpty()) AppLog.logOutput("ToolEngine", "output:\n$text")
        return ProcessResult(exit, text)
    }

    /**
     * Runs a tool while streaming lines. The caller owns cancellation: it can destroy the process
     * returned by [openProcess]. Prefer [runStreaming] if blocking in the current coroutine is fine.
     */
    fun runStreaming(args: List<String>, onLine: (String) -> Unit): ProcessResult {
        val process = startProcess(args)
        readLines(process, onLine)
        val exit = process.waitFor()
        return ProcessResult(exit, "")
    }

    fun openProcess(args: List<String>): Process = startProcess(args)

    /** FFmpeg is static, so a direct run comes first and the linker is only a fallback. */
    fun ffmpegAttemptOrder(canUseLinker: Boolean): List<Boolean> =
        if (canUseLinker) listOf(false, true) else listOf(false)

    private const val LINKER = "/system/bin/linker64"

    /** Streams merged stdout/stderr of an already opened process until it closes. */
    fun consumeOutput(process: Process, onLine: (String) -> Unit) {
        readLines(process, onLine)
    }

    // -----------------------------------------------------------------------------------------
    // Identification
    // -----------------------------------------------------------------------------------------

    /** Runs mkvmerge -J and, for Matroska files, also reads the mkvinfo tree and attachment IDs. */
    fun inspect(path: String, fallbackName: String, fallbackSize: Long? = null): Inspection {
        if (!hasTool(CommandBuilder.MKVMERGE)) {
            throw EngineException("The native mkvmerge engine is not available on this device.")
        }
        val identify = runBlockingCommand(listOf(CommandBuilder.MKVMERGE, "-J", path), timeoutSeconds = 60)
        val json = IdentificationParser.extractJsonObject(identify.output)
            ?: throw EngineException(
                when (identify.output.lineSequence().firstOrNull { it.isNotBlank() }?.trim()) {
                    null -> "mkvmerge returned no identification data."
                    else -> identify.output.lineSequence().first { it.isNotBlank() }.trim()
                },
                identify.output,
            )
        val parsed = try {
            IdentificationParser.parse(json, fallbackName, fallbackSize)
        } catch (e: Exception) {
            throw EngineException("Could not read the identification result: ${e.message}", identify.output)
        }

        var info = parsed
        var tree: String? = null
        var treeError: String? = null

        if (parsed.isMatroska) {
            // mkvmerge -i lists attachment IDs in the same numbering that mkvextract expects.
            // Skip the extra process when the file has no attachments.
            if (parsed.attachments.isNotEmpty()) {
                val plain = runBlockingCommand(listOf(CommandBuilder.MKVMERGE, "-i", path), timeoutSeconds = 60)
                val attachmentIds = ATTACHMENT_ID.findAll(plain.output)
                    .mapNotNull { it.groupValues[1].toIntOrNull() }
                    .toList()
                if (attachmentIds.isNotEmpty() && attachmentIds.size == parsed.attachments.size) {
                    info = parsed.copy(
                        attachments = parsed.attachments.mapIndexed { index, attachment ->
                            attachment.copy(extractId = attachmentIds[index])
                        },
                    )
                }
            }

            if (hasTool(CommandBuilder.MKVINFO)) {
                val infoResult = runBlockingCommand(listOf(CommandBuilder.MKVINFO, path), timeoutSeconds = 90)
                val text = infoResult.output.trim()
                if (text.isNotEmpty()) tree = text
                if (infoResult.exitCode != 0) {
                    treeError = text.lineSequence().lastOrNull { it.isNotBlank() }?.trim()
                        ?: "mkvinfo exited with code ${infoResult.exitCode}."
                }
            } else {
                treeError = "mkvinfo is not bundled on this device."
            }
        } else {
            treeError = "The element tree is only available for Matroska and WebM files."
        }
        return Inspection(info, tree, treeError)
    }

    /** Runs only mkvmerge -J. Used for quick analysis of source files. */
    fun identify(path: String, fallbackName: String, fallbackSize: Long? = null): Identification =
        inspect(path, fallbackName, fallbackSize).info
}
