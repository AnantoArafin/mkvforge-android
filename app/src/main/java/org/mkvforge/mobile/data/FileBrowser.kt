// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.data

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.ContextCompat
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class StorageRoot(val label: String, val path: String)

data class BrowserItem(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModified: Long,
)

/**
 * Helpers for the built-in file picker. The picker reads folders directly from storage, so the
 * app needs "All files access" on Android 11 and newer, or the storage permission on Android 10
 * and older.
 */
object FileBrowser {

    /** Storage volumes the picker can browse. The first one is internal storage. */
    fun roots(context: Context): List<StorageRoot> {
        val result = mutableListOf<StorageRoot>()
        val primary = runCatching { Environment.getExternalStorageDirectory()?.absolutePath }.getOrNull()
        if (!primary.isNullOrBlank()) result += StorageRoot("Internal storage", primary)
        val seen = result.mapTo(mutableSetOf()) { it.path }
        val dirs = runCatching { context.getExternalFilesDirs(null) }.getOrDefault(emptyArray())
        for (dir in dirs) {
            if (dir == null) continue
            val path = dir.absolutePath.substringBefore("/Android/data")
            if (path.isBlank() || !seen.add(path)) continue
            val label = if (seen.size == 2) "SD card" else "Storage ${seen.size - 1}"
            result += StorageRoot(label, path)
        }
        return result
    }

    /** Lists one folder. Folders come first, then files, each sorted by name. Hidden files are skipped. */
    fun list(path: String, showHidden: Boolean = false): Result<List<BrowserItem>> = runCatching {
        val dir = File(path)
        if (!dir.isDirectory) error("This folder cannot be opened.")
        val children = dir.listFiles()
            ?: error("This folder cannot be opened. Allow file access in Settings, then try again.")
        children.asSequence()
            .filter { showHidden || !it.name.startsWith(".") }
            .map {
                BrowserItem(
                    name = it.name,
                    path = it.absolutePath,
                    isDirectory = it.isDirectory,
                    sizeBytes = if (it.isDirectory) 0L else it.length(),
                    lastModified = it.lastModified(),
                )
            }
            .sortedWith(compareBy<BrowserItem> { !it.isDirectory }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name })
            .toList()
    }

    /** True when the app can read and write files in shared storage. */
    fun hasStorageAccess(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= 30) {
            runCatching { Environment.isExternalStorageManager() }.getOrDefault(false)
        } else {
            val read = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
            val write = ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
            read && write
        }
    }

    /** Opens the Android screen where the user turns on "All files access" (Android 11 and newer). */
    fun openStorageAccessSettings(context: Context) {
        val app = context.applicationContext
        val opened = runCatching {
            app.startActivity(
                Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${app.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }.isSuccess
        if (!opened) {
            runCatching {
                app.startActivity(
                    Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
    }

    fun formatSize(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val units = arrayOf("KB", "MB", "GB", "TB")
        var value = bytes.toDouble() / 1024.0
        var index = 0
        while (value >= 1024.0 && index < units.lastIndex) {
            value /= 1024.0
            index++
        }
        return if (value >= 100.0) "${value.roundToInt()} ${units[index]}" else String.format(Locale.US, "%.1f %s", value, units[index])
    }

    fun formatDate(millis: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(millis))

    /** Name of a folder for labels. For a storage root, uses the root label. */
    fun folderLabel(path: String, roots: List<StorageRoot> = emptyList()): String {
        roots.firstOrNull { it.path == path }?.let { return it.label }
        return File(path).name.ifBlank { path }
    }
}
