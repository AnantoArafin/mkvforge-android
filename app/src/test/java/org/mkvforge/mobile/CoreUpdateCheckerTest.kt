// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mkvforge.mobile.updates.CoreUpdateChecker

class CoreUpdateCheckerTest {

    @Test
    fun parsesHighestReleaseTag() {
        val tags = JSONArray()
            .put(JSONObject().put("name", "release-103.0"))
            .put(JSONObject().put("name", "release-104.0"))
            .put(JSONObject().put("name", "release-99.0"))
            .put(JSONObject().put("name", "other-tag"))
        val release = CoreUpdateChecker.parseLatestRelease(tags.toString())
        assertEquals("104.0", release?.version)
        assertEquals(
            "https://codeberg.org/mbunkus/mkvtoolnix/releases/tag/release-104.0",
            release?.releaseUrl,
        )
    }

    @Test
    fun comparesVersions() {
        assertTrue(CoreUpdateChecker.isNewer("105.0", "104.0"))
        assertTrue(CoreUpdateChecker.isNewer("104.1", "104.0"))
        assertFalse(CoreUpdateChecker.isNewer("104.0", "104.0"))
        assertFalse(CoreUpdateChecker.isNewer("99.0", "104.0"))
        assertFalse(CoreUpdateChecker.isNewer("not-a-version", "104.0"))
    }

    @Test
    fun parsesHighestMediaInfoRelease() {
        val tags = JSONArray()
            .put(JSONObject().put("name", "v22.03"))
            .put(JSONObject().put("name", "v26.10"))
            .put(JSONObject().put("name", "v22.09"))
            .put(JSONObject().put("name", "not-a-version"))
        val release = CoreUpdateChecker.parseLatestMediaInfoRelease(tags.toString())
        assertEquals("26.10", release?.version)
        assertTrue(CoreUpdateChecker.isNewer(release!!.version, CoreUpdateChecker.BUNDLED_MEDIAINFO_VERSION))
        assertNull(CoreUpdateChecker.parseLatestMediaInfoRelease("[]"))
    }

    @Test
    fun returnsNullWhenNoReleaseTags() {
        val tags = JSONArray().put(JSONObject().put("name", "main"))
        assertNull(CoreUpdateChecker.parseLatestRelease(tags.toString()))
    }

    @Test
    fun parsesHighestFfmpegRelease() {
        val page = """
            <a href="ffmpeg-6.1.2.tar.xz">ffmpeg-6.1.2.tar.xz</a>
            <a href="ffmpeg-7.1.tar.xz">ffmpeg-7.1.tar.xz</a>
            <a href="ffmpeg-7.1.1.tar.xz">ffmpeg-7.1.1.tar.xz</a>
            <a href="ffmpeg-snapshot.tar.bz2">snapshot</a>
        """.trimIndent()
        assertEquals("7.1.1", CoreUpdateChecker.parseLatestFfmpegRelease(page))
    }

    @Test
    fun returnsNullWhenNoFfmpegRelease() {
        assertNull(CoreUpdateChecker.parseLatestFfmpegRelease("<html><body>No files</body></html>"))
    }
}
