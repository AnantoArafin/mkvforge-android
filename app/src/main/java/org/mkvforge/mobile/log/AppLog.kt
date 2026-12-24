// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.log

import android.content.Context
import android.os.Build
import android.os.SystemClock
import org.mkvforge.mobile.BuildConfig
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Small in-app recorder for bug reports. A normal app cannot read the system log, so this records
 * the app's own diagnostics (tool commands, native output, jobs, imports and messages) for a fixed
 * window after the user starts it.
 */
object AppLog {

    const val RECORD_SECONDS = 60
    private const val MAX_LINES = 4000
    private const val MAX_LINE_CHARS = 2000
    private const val MAX_OUTPUT_CHARS = 3000

    private val lock = Any()
    private val buffer = ArrayDeque<String>()
    private val formatter = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    @Volatile
    private var recording = false

    @Volatile
    private var endAtMillis = 0L

    fun startRecording(context: Context) {
        synchronized(lock) {
            buffer.clear()
            recording = true
            endAtMillis = SystemClock.elapsedRealtime() + RECORD_SECONDS * 1000L
            val now = System.currentTimeMillis()
            appendUnlocked("=== MKV Forge log ===")
            appendUnlocked("Time: ${formatter.format(Date(now))}")
            appendUnlocked("App: v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})")
            appendUnlocked("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendUnlocked("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendUnlocked("ABI: ${Build.SUPPORTED_ABIS.joinToString()}")
            appendUnlocked("Window: $RECORD_SECONDS seconds")
            appendUnlocked("==============================")
        }
        log("AppLog", "Recording started")
    }

    /** Keywords that indicate an error message and should always be recorded. */
    private val errorKeywords = listOf("error", "exception", "fail", "crash", "unavailable", "missing", "timeout", "not available")

    /** Adds a line to the log. Safe to call from any thread. */
    fun log(tag: String, message: String) {
        val isErrorMessage = errorKeywords.any { message.contains(it, ignoreCase = true) }
        if (!recording && !isErrorMessage) return
        if (SystemClock.elapsedRealtime() > endAtMillis) {
            recording = false
            return
        }
        val text = message.trim().ifEmpty { return }
        synchronized(lock) {
            if (!recording && !isErrorMessage) return
            val stamp = formatter.format(Date())
            text.lines().forEach { line ->
                appendUnlocked("$stamp [$tag] ${line.take(MAX_LINE_CHARS)}")
            }
        }
    }

    fun logOutput(tag: String, message: String) {
        log(tag, message.take(MAX_OUTPUT_CHARS))
    }

    fun isRecording(): Boolean = recording && SystemClock.elapsedRealtime() <= endAtMillis

    fun secondsLeft(): Int {
        if (!recording) return 0
        val left = endAtMillis - SystemClock.elapsedRealtime()
        return if (left <= 0L) 0 else ((left + 999L) / 1000L).toInt()
    }

    fun lineCount(): Int = synchronized(lock) { buffer.size }

    fun stopRecording() {
        synchronized(lock) {
            if (!recording) return
            appendUnlocked("${formatter.format(Date())} [AppLog] Recording stopped")
            recording = false
        }
    }

    fun exportText(): String = synchronized(lock) { buffer.joinToString("\n") }

    private fun appendUnlocked(line: String) {
        buffer.addLast(line)
        while (buffer.size > MAX_LINES) buffer.removeFirst()
    }
}
