// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.mkvforge.mobile.data.FileBrowser
import org.mkvforge.mobile.data.FileStager
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = TestApp::class)
class FileBrowserTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun listsFoldersFirstAndHidesHiddenFiles() {
        val dir = File(context.cacheDir, "browser-test-${System.nanoTime()}").apply { mkdirs() }
        try {
            File(dir, "movie.mkv").writeBytes(ByteArray(2048))
            File(dir, ".hidden").writeBytes(ByteArray(10))
            File(dir, "Music").mkdirs()
            val items = FileBrowser.list(dir.absolutePath).getOrThrow()
            assertEquals(listOf("Music", "movie.mkv"), items.map { it.name })
            assertTrue(items.first().isDirectory)
            assertFalse(items.last().isDirectory)
            assertEquals(2048L, items.last().sizeBytes)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun missingFolderReturnsFailure() {
        assertTrue(FileBrowser.list("/no/such/folder").isFailure)
    }

    @Test
    fun formatsSizes() {
        assertEquals("512 B", FileBrowser.formatSize(512))
        assertEquals("1.0 KB", FileBrowser.formatSize(1024))
        assertEquals("1.5 MB", FileBrowser.formatSize(1536L * 1024))
        assertEquals("5.0 GB", FileBrowser.formatSize(5L * 1024 * 1024 * 1024))
    }

    @Test
    fun stagerReadsNameAndSizeFromFilePathUri() {
        val file = File(context.cacheDir, "sample-${System.nanoTime()}.mkv").apply { writeBytes(ByteArray(4096)) }
        try {
            val meta = FileStager(context).queryMeta(Uri.fromFile(file))
            assertEquals(file.name, meta.name)
            assertEquals(4096L, meta.sizeBytes)
        } finally {
            file.delete()
        }
    }

    @Test
    fun stagerUsesOriginalFilePathWithoutCopying() {
        val dir = File(context.cacheDir, "orig-${System.nanoTime()}").apply { mkdirs() }
        val file = File(dir, "movie.mkv").apply { writeBytes(ByteArray(1024)) }
        try {
            val staged = FileStager(context).stage(Uri.fromFile(file))
            assertEquals(file.absolutePath, staged.path)
            assertTrue(file.isFile)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun stagerRejectsFileWithNoRealPath() {
        val uri = Uri.parse("content://test.provider/video.mkv")
        Shadows.shadowOf(context.contentResolver)
            .registerInputStream(uri, ByteArrayInputStream(ByteArray(2048)))
        val stager = FileStager(context)
        val result = runCatching { stager.stage(uri, org.mkvforge.mobile.data.FileMeta("video.mkv", 2048)) }
        assertTrue(result.isFailure)
        assertFalse(File(context.filesDir, "staging").listFiles().orEmpty().any { it.name.contains("video.mkv") })
    }
}
