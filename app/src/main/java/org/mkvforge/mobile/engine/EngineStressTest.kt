// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.engine

import androidx.compose.runtime.Immutable
import java.io.File
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit

/** Result of the in-app stress test of the native tools. */
@Immutable
data class StressReport(
    val ok: Boolean,
    val checks: List<Check>,
    val launches: Int,
    val durationMs: Long,
) {
    data class Check(val name: String, val passed: Boolean, val detail: String)

    fun asText(): String = buildString {
        appendLine(if (ok) "Stress test PASSED" else "Stress test FAILED")
        appendLine("$launches tool launches in ${"%.1f".format(durationMs / 1000.0)} s")
        checks.forEach { check ->
            appendLine((if (check.passed) "PASS  " else "FAIL  ") + check.name + " — " + check.detail)
        }
    }.trimEnd()
}

/**
 * Exercises the bundled native tools on the device: repeated starts, parallel starts, a full
 * engine probe after load, the missing-input error path, streamed help output and process stop.
 */
object EngineStressTest {
    private const val ROUNDS = 3
    private const val PARALLEL = 4

    private val tools = listOf(
        CommandBuilder.MKVMERGE,
        CommandBuilder.MKVINFO,
        CommandBuilder.MKVEXTRACT,
        CommandBuilder.MKVPROPEDIT,
        CommandBuilder.FFMPEG,
    )

    private const val TOTAL_LAUNCHES = ROUNDS * 5 * 2 + 5 + 5 + 1

    private fun seconds(startMs: Long): String = "%.1f".format((System.currentTimeMillis() - startMs) / 1000.0)

    private fun firstLine(text: String): String =
        text.lineSequence().firstOrNull { it.isNotBlank() }?.trim()?.take(200) ?: "no output"

    private fun versionError(tool: String): String? {
        val args = if (tool == CommandBuilder.FFMPEG) listOf(tool, "-version") else listOf(tool, "--version")
        val result = ToolEngine.runBlockingCommand(args, timeoutSeconds = 20)
        return when {
            result.exitCode != 0 -> "$tool: exit ${result.exitCode}: ${firstLine(result.output)}"
            !result.output.contains(tool, ignoreCase = true) && tool != CommandBuilder.FFMPEG -> "$tool: unexpected output: ${firstLine(result.output)}"
            else -> null
        }
    }

    fun execute(onProgress: (Int, Int) -> Unit = { _, _ -> }): StressReport {
        val start = System.currentTimeMillis()
        val checks = mutableListOf<StressReport.Check>()
        var launches = 0
        var done = 0
        fun tick() {
            done++
            onProgress(done, TOTAL_LAUNCHES)
        }

        // 1. Repeated starts in one thread.
        run {
            val t0 = System.currentTimeMillis()
            val errors = mutableListOf<String>()
            var ok = 0
            for (round in 1..ROUNDS) {
                for (tool in tools) {
                    val error = versionError(tool)
                    launches++
                    tick()
                    if (error == null) ok++ else errors += "$error (round $round)"
                }
            }
            checks += StressReport.Check(
                name = "Repeated starts ($ROUNDS rounds × ${tools.size} tools)",
                passed = errors.isEmpty(),
                detail = if (errors.isEmpty()) "$ok of $ok launches ok in ${seconds(t0)} s" else errors.take(3).joinToString("; "),
            )
        }

        // 2. Parallel starts: all 4 tools launched at the same time.
        run {
            val t0 = System.currentTimeMillis()
            val errors = mutableListOf<String>()
            var ok = 0
            val pool = Executors.newFixedThreadPool(PARALLEL)
            try {
                for (round in 1..ROUNDS) {
                    val futures: List<Pair<String, Future<String?>>> = tools.map { tool ->
                        tool to pool.submit(Callable { versionError(tool) })
                    }
                    for ((tool, future) in futures) {
                        val error = try {
                            future.get(60, TimeUnit.SECONDS)
                        } catch (e: Exception) {
                            "$tool: launch did not finish: ${e.message ?: e.javaClass.simpleName}"
                        }
                        launches++
                        tick()
                        if (error == null) ok++ else errors += "$error (round $round)"
                    }
                }
            } finally {
                pool.shutdownNow()
            }
            checks += StressReport.Check(
                name = "Parallel starts ($PARALLEL at once × $ROUNDS rounds)",
                passed = errors.isEmpty(),
                detail = if (errors.isEmpty()) "$ok of $ok launches ok in ${seconds(t0)} s" else errors.take(3).joinToString("; "),
            )
        }

        // 3. Full engine probe after the load.
        run {
            val result = ToolEngine.probe()
            launches += 5
            repeat(5) { tick() }
            checks += StressReport.Check(
                name = "Engine probe after load",
                passed = result.ready,
                detail = if (result.ready) "all ${result.toolCount} tools report versions" else (result.message ?: "not ready"),
            )
        }

        // 3b. MediaInfo JNI library must load and report a version.
        run {
            val version = runCatching { MediaInfoProbe.libraryVersion() }.getOrNull()
            val ok = !version.isNullOrBlank() && version != "unknown"
            checks += StressReport.Check(
                name = "MediaInfo library version",
                passed = ok,
                detail = if (ok) "MediaInfoLib v$version" else "MediaInfo library did not load",
            )
            launches++
            tick()
        }

        // 4. Error path: mkvmerge must report a clean error and exit, not hang.
        run {
            val missing = File(ToolEngine.nativeDir, "stress-missing-file.mkv")
            val result = ToolEngine.runBlockingCommand(listOf(CommandBuilder.MKVMERGE, "-J", missing.absolutePath), timeoutSeconds = 20)
            launches++
            tick()
            checks += StressReport.Check(
                name = "Missing input error path",
                passed = result.exitCode > 0 && result.output.isNotBlank(),
                detail = "exit ${result.exitCode}, ${firstLine(result.output)}",
            )
        }

        // 5. Streamed output: every line of mkvmerge --help must arrive.
        run {
            var lines = 0
            val result = runCatching {
                ToolEngine.runStreaming(listOf(CommandBuilder.MKVMERGE, "--help")) { lines++ }
            }.getOrNull()
            launches++
            tick()
            checks += StressReport.Check(
                name = "Streamed output (mkvmerge --help)",
                passed = result != null && result.exitCode == 0 && lines > 20,
                detail = if (result == null) "could not start" else "exit ${result.exitCode}, $lines lines",
            )
        }

        // 6. Stop test: a running tool can be cancelled.
        run {
            val process = runCatching { ToolEngine.openProcess(listOf(CommandBuilder.MKVMERGE, "--help")) }.getOrNull()
            launches++
            tick()
            if (process == null) {
                checks += StressReport.Check("Stop a running tool", false, "could not start")
            } else {
                process.destroy()
                val stopped = process.waitFor(5, TimeUnit.SECONDS)
                if (!stopped) process.destroyForcibly()
                checks += StressReport.Check(
                    name = "Stop a running tool",
                    passed = stopped,
                    detail = if (stopped) "process stopped after cancel" else "process did not stop in 5 s",
                )
            }
        }

        return StressReport(
            ok = checks.isNotEmpty() && checks.all { it.passed },
            checks = checks,
            launches = launches,
            durationMs = System.currentTimeMillis() - start,
        )
    }
}
