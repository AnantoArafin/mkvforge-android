// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.log

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import org.mkvforge.mobile.BuildConfig
import java.io.File
import java.io.FileOutputStream
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CrashLogger {

    private const val FILE_NAME = "last-crash.txt"
    private const val SHOWN_MARKER = "last-crash-shown.txt"
    private const val MAX_CHARS = 64 * 1024

    @Volatile
    private var installed = false

    fun install(context: Context) {
        val app = context.applicationContext
        if (installed) return
        installed = true
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { saveCrash(app, thread.name, error) }
            previous?.uncaughtException(thread, error)
        }
    }

    internal fun saveCrash(context: Context, threadName: String, error: Throwable) {
        val text = buildString {
            appendLine("=== MKV Forge crash report ===")
            appendLine("Time: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())}")
            appendLine("App: v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("ABI: ${Build.SUPPORTED_ABIS.joinToString()}")
            appendLine("Thread: $threadName")
            appendLine("==============================")
            val writer = StringWriter()
            PrintWriter(writer).use { error.printStackTrace(it) }
            append(writer.toString())
        }
        writeFile(context, FILE_NAME, text.take(MAX_CHARS))
    }

    fun pendingCrash(context: Context): String? {
        val file = File(context.filesDir, FILE_NAME)
        if (file.isFile) {
            val text = runCatching { file.readText().takeIf { it.isNotBlank() } }.getOrNull()
            if (text != null) return text
        }
        val grabbed = grabSystemCrash(context)
        if (grabbed != null) {
            writeFile(context, FILE_NAME, grabbed.take(MAX_CHARS))
            return grabbed.take(MAX_CHARS)
        }
        return null
    }

    fun clear(context: Context) {
        runCatching { File(context.filesDir, FILE_NAME).delete() }
        runCatching {
            val ts = lastSystemCrashTimestamp(context)
            if (ts != null) File(context.filesDir, SHOWN_MARKER).writeText(ts.toString())
        }
    }

    private fun writeFile(context: Context, name: String, text: String) {
        val file = File(context.filesDir, name)
        val temp = File(context.filesDir, "$name.tmp")
        runCatching {
            FileOutputStream(temp).use { out ->
                out.write(text.toByteArray(Charsets.UTF_8))
                out.flush()
                out.fd.sync()
            }
            if (!temp.renameTo(file)) {
                FileOutputStream(file).use { out ->
                    out.write(text.toByteArray(Charsets.UTF_8))
                    out.flush()
                    out.fd.sync()
                }
                temp.delete()
            }
        }.onFailure {
            runCatching { file.writeText(text) }
        }
    }

    private fun grabSystemCrash(context: Context): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return null
            val reasons = am.getHistoricalProcessExitReasons(null, 0, 0)
            val lastShown = runCatching { File(context.filesDir, SHOWN_MARKER).readText().toLongOrNull() }.getOrNull()
            val candidate = reasons.firstOrNull { info ->
                info.reason == android.app.ApplicationExitInfo.REASON_CRASH ||
                    info.reason == android.app.ApplicationExitInfo.REASON_CRASH_NATIVE ||
                    info.reason == android.app.ApplicationExitInfo.REASON_ANR ||
                    info.reason == android.app.ApplicationExitInfo.REASON_SIGNALED
            }
            if (candidate == null) return null
            if (lastShown != null && candidate.timestamp <= lastShown) return null
            val trace = candidate.traceInputStream?.use { stream ->
                val reader = stream.bufferedReader(Charsets.UTF_8)
                val buffer = StringBuilder()
                val chunk = CharArray(8192)
                while (buffer.length < MAX_CHARS) {
                    val wanted = minOf(chunk.size, MAX_CHARS - buffer.length)
                    val read = reader.read(chunk, 0, wanted)
                    if (read < 0) break
                    for (i in 0 until read) {
                        val c = chunk[i]
                        buffer.append(if (c == '\u0000') ' ' else if (c == '\n' || c == '\r' || c == '\t' || !c.isISOControl()) c else ' ')
                    }
                }
                buffer.toString()
            }
            if (trace.isNullOrBlank()) return null
            val reasonName = when (candidate.reason) {
                android.app.ApplicationExitInfo.REASON_CRASH -> "Java crash"
                android.app.ApplicationExitInfo.REASON_CRASH_NATIVE -> "Native crash"
                android.app.ApplicationExitInfo.REASON_ANR -> "ANR"
                android.app.ApplicationExitInfo.REASON_SIGNALED -> "Native crash (signal ${candidate.status})"
                else -> "Exit reason ${candidate.reason}"
            }
            buildString {
                appendLine("=== MKV Forge crash report (system) ===")
                appendLine("Time: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(candidate.timestamp))}")
                appendLine("App: v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})")
                appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
                appendLine("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
                appendLine("ABI: ${Build.SUPPORTED_ABIS.joinToString()}")
                appendLine("Reason: $reasonName")
                candidate.description?.takeIf { it.isNotBlank() }?.let { appendLine("Description: $it") }
                appendLine("PID: ${candidate.pid}")
                appendLine("==============================")
                append(trace)
            }
        }.getOrNull()
    }

    private fun lastSystemCrashTimestamp(context: Context): Long? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return null
            val reasons = am.getHistoricalProcessExitReasons(null, 0, 0)
            reasons.firstOrNull { info ->
                info.reason == android.app.ApplicationExitInfo.REASON_CRASH ||
                    info.reason == android.app.ApplicationExitInfo.REASON_CRASH_NATIVE ||
                    info.reason == android.app.ApplicationExitInfo.REASON_ANR ||
                    info.reason == android.app.ApplicationExitInfo.REASON_SIGNALED
            }?.timestamp
        }.getOrNull()
    }
}
