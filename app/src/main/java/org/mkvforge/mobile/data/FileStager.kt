// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.data

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import org.mkvforge.mobile.model.sanitizeFileName
import java.io.File
import java.util.UUID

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
 * Native MKVToolNix tools need real file paths. Files chosen through the Storage Access Framework
 * are therefore copied into app-private staging storage before a tool touches them.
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

    fun queryDisplayName(uri: Uri): String = queryMeta(uri).name

    fun querySize(uri: Uri): Long? = queryMeta(uri).sizeBytes

    /**
     * Copies [uri] into staging storage. [onProgress] is called with 0f..1f, or null when the total
     * size is unknown. Pass [meta] when it was already read to skip the extra query.
     */
    fun stage(uri: Uri, meta: FileMeta? = null, onProgress: ((Float?) -> Unit)? = null): StagedFile {
        val fileMeta = meta ?: queryMeta(uri)
        val displayName = sanitizeFileName(fileMeta.name)
        val total = fileMeta.sizeBytes?.takeIf { it > 0 }
        val id = UUID.randomUUID().toString().take(8)
        val target = File(stagingDir, "${id}_$displayName")
        val part = File(stagingDir, "${id}_$displayName.part")
        val input = if (uri.scheme == "file") {
            val file = File(uri.path ?: "")
            if (!file.isFile) throw IllegalStateException("Cannot open the selected file.")
            file.inputStream()
        } else {
            resolver.openInputStream(uri) ?: throw IllegalStateException("Cannot open the selected file.")
        }
        var copied = 0L
        var lastPercent = -1
        try {
            input.use { source ->
                part.outputStream().buffered(256 * 1024).use { sink ->
                    val buffer = ByteArray(256 * 1024)
                    while (true) {
                        val read = source.read(buffer)
                        if (read < 0) break
                        sink.write(buffer, 0, read)
                        copied += read
                        if (total != null) {
                            val fraction = (copied.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                            val percent = (fraction * 100).toInt()
                            // Report at most 100 times per file, not once per buffer chunk. A large
                            // file would otherwise send thousands of UI updates and cause lags.
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress?.invoke(fraction)
                            }
                        }
                    }
                }
            }
            if (!part.renameTo(target)) {
                part.copyTo(target, overwrite = true)
                part.delete()
            }
        } catch (e: Exception) {
            part.delete()
            target.delete()
            throw e
        }
        onProgress?.invoke(1f)
        return StagedFile(target.absolutePath, displayName, target.length())
    }

    /**
     * Copies a staged file to a destination document Uri. Used for "save as" flows that write one
     * file, while JobManager writes directly into a chosen destination tree.
     */
    fun copyToUri(source: File, destination: Uri) {
        val output = resolver.openOutputStream(destination, "w") ?: throw IllegalStateException("Cannot write to the selected destination.")
        source.inputStream().buffered().use { input ->
            output.use { sink -> input.copyTo(sink, 256 * 1024) }
        }
    }

    fun deleteQuietly(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching { File(path).delete() }
    }

    /** Removes files in staging that are not referenced by [keep] (for example recent files). */
    fun cleanup(keep: Set<String>): Int {
        val dir = stagingDir
        var removed = 0
        dir.listFiles()?.forEach { file ->
            if (file.isFile && file.absolutePath !in keep) {
                if (file.delete()) removed++
            }
        }
        return removed
    }

    fun stagingSizeBytes(): Long = stagingDir.listFiles()?.sumOf { it.length() } ?: 0L
}
