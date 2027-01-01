// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.data

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import org.mkvforge.mobile.model.sanitizeFileName
import java.io.File

data class StagedFile(
    val path: String,
    val name: String,
    val sizeBytes: Long,
)

data class FileMeta(
    val name: String,
    val sizeBytes: Long?,
)

/**
 * Native MKVToolNix tools need real file paths. The app opens a picked file from its own folder,
 * like MKVToolNix on a computer. It never copies an input file and never deletes it. A new file
 * is written only when the user exports, directly into the chosen folder.
 */
class FileStager(private val context: Context) {

    private val resolver: ContentResolver get() = context.contentResolver

    private val stagingDir: File by lazy { File(context.filesDir, "staging").apply { mkdirs() } }

    /** Reads the display name and size in one query instead of two. */
    fun queryMeta(uri: Uri): FileMeta {
        if (uri.scheme == "file") {
            val file = File(uri.path ?: "")
            return FileMeta(file.name.ifBlank { "file" }, if (file.isFile) file.length() else null)
        }
        var name: String? = null
        var size: Long? = null
        runCatching {
            resolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex >= 0 && !cursor.isNull(nameIndex)) name = cursor.getString(nameIndex)
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) size = cursor.getLong(sizeIndex)
                }
            }
        }
        val resolvedName = name?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "file"
        return FileMeta(resolvedName, size)
    }

    /**
     * Returns a real path for [uri] that the native tools can read, or null when Android gives
     * no such path (for example a cloud document) or the app has no permission to read it.
     */
    fun resolveLocalPath(uri: Uri): String? {
        val path = when (uri.scheme) {
            "file" -> uri.path
            "content" -> resolveContentPath(uri)
            else -> null
        } ?: return null
        if (path.isBlank()) return null
        val file = File(path)
        if (!file.isFile || !file.canRead()) return null
        if (isAppPrivate(file)) return file.absolutePath
        if (!FileBrowser.hasStorageAccess(context)) return null
        return file.absolutePath
    }

    private fun resolveContentPath(uri: Uri): String? {
        val authority = uri.authority ?: return null
        return when (authority) {
            "com.android.externalstorage.documents" -> {
                val docId = runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull() ?: return null
                externalStoragePath(docId)
            }
            "com.android.providers.downloads.documents" -> {
                val docId = runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull() ?: return null
                if (docId.startsWith("raw:")) {
                    docId.removePrefix("raw:").takeIf { it.isNotBlank() }
                } else {
                    downloadsPath(docId)
                }
            }
            "com.android.providers.media.documents" -> {
                val docId = runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull() ?: return null
                mediaDocPath(docId)
            }
            else -> queryDataColumn(uri)
        }
    }

    /** Maps an external storage document ID such as "primary:Movies/film.mkv" to a real path. */
    private fun externalStoragePath(docId: String): String? {
        if (docId.startsWith("raw:")) return docId.removePrefix("raw:").takeIf { it.isNotBlank() }
        val volume = docId.substringBefore(':', "")
        val relative = docId.substringAfter(':', "")
        if (volume.isEmpty()) return null
        val root = storageRoot(volume) ?: return null
        if (relative.isBlank()) return root
        return if (root.endsWith("/")) "$root$relative" else "$root/$relative"
    }

    private fun storageRoot(volume: String): String? {
        if (volume.equals("primary", ignoreCase = true)) {
            return runCatching { Environment.getExternalStorageDirectory()?.absolutePath }.getOrNull()
        }
        val storage = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager ?: return null
        val volumes = runCatching { storage.storageVolumes }.getOrNull().orEmpty()
        val target = volumes.firstOrNull {
            runCatching { it.uuid }.getOrNull()?.equals(volume, ignoreCase = true) == true
        } ?: return null
        if (Build.VERSION.SDK_INT >= 30) {
            return runCatching { target.directory?.absolutePath }.getOrNull()
        }
        // Before Android 11 a volume has no public folder path. Find it through the app folders.
        val dirs = runCatching { context.getExternalFilesDirs(null) }.getOrDefault(emptyArray())
        for (dir in dirs) {
            if (dir == null) continue
            val storageVolume = runCatching { storage.getStorageVolume(dir) }.getOrNull() ?: continue
            val same = storageVolume === target ||
                runCatching { storageVolume.uuid }.getOrNull()?.equals(volume, ignoreCase = true) == true
            if (same) return dir.absolutePath.substringBefore("/Android/data")
        }
        return null
    }

    /** Maps a media document ID such as "video:123" to the path in the MediaStore. */
    private fun mediaDocPath(docId: String): String? {
        val type = docId.substringBefore(':', "")
        val id = docId.substringAfter(':', "").toLongOrNull() ?: return null
        val collection = when (type) {
            "video" -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            "audio" -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            "image" -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            else -> return null
        }
        return queryDataColumn(ContentUris.withAppendedId(collection, id))
    }

    private fun downloadsPath(docId: String): String? {
        val id = docId.toLongOrNull() ?: return null
        return queryDataColumn(ContentUris.withAppendedId(Uri.parse("content://downloads/public_downloads"), id))
    }

    private fun queryDataColumn(uri: Uri): String? = runCatching {
        resolver.query(uri, arrayOf(MediaStore.MediaColumns.DATA), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()?.takeIf { it.isNotBlank() }

    /**
     * Returns the original file for [uri]. The app reads the file where it is, so no copy is made.
     * Fails when Android gives no readable real path or the app has no file access. Pass [meta]
     * when it was already read to skip the extra query.
     */
    fun stage(uri: Uri, meta: FileMeta? = null): StagedFile {
        val fileMeta = meta ?: queryMeta(uri)
        val displayName = sanitizeFileName(fileMeta.name)
        val direct = resolveLocalPath(uri)
            ?: throw IllegalStateException("This file is not stored on this device. Save it on the device, allow file access, then open it again.")
        val file = File(direct)
        return StagedFile(direct, displayName, file.length())
    }

    /** Files in the app's own folders need no storage permission to read. */
    private fun isAppPrivate(file: File): Boolean = runCatching {
        val path = file.canonicalPath
        listOf(stagingDir, context.filesDir, context.cacheDir, context.noBackupFilesDir)
            .any { path.startsWith(it.canonicalPath + File.separator) }
    }.getOrDefault(false)

    /** Removes old private copies that earlier app versions left in staging storage. */
    fun clearStaging(): Int {
        var removed = 0
        stagingDir.listFiles()?.forEach { file ->
            if (file.isFile && file.delete()) removed++
        }
        return removed
    }
}
