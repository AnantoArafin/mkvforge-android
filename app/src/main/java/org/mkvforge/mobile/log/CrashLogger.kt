// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.log

import android.content.Context
import android.os.Build
import org.mkvforge.mobile.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Saves the stack trace of an uncaught crash to a private file. The next time the app starts,
 * the app reads that file and shows it in a popup so the user can copy or save it.
 */
object CrashLogger {

    private const val FILE_NAME = "last-crash.txt"
    private const val MAX_CHARS = 256 * 1024

    @Volatile
    private var installed = false

    /** Replaces the default crash handler. Call once from Application.onCreate. */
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
        val file = File(context.filesDir, FILE_NAME)
        val temp = File(context.filesDir, "$FILE_NAME.tmp")
        temp.writeText(text.take(MAX_CHARS))
        if (!temp.renameTo(file)) {
            file.writeText(text.take(MAX_CHARS))
            temp.delete()
        }
    }

    /** Returns the last saved crash log, or null when there is no crash to show. */
    fun pendingCrash(context: Context): String? {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.isFile) return null
        return runCatching { file.readText().takeIf { it.isNotBlank() } }.getOrNull()
    }

    /** Deletes the saved crash log after the user closes the popup. */
    fun clear(context: Context) {
        runCatching { File(context.filesDir, FILE_NAME).delete() }
    }
}
