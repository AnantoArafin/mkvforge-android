// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mkvforge.mobile.updates.AppUpdateChecker

class AppUpdateCheckerTest {

    @Test
    fun comparesVersionsByNumber() {
        assertTrue(AppUpdateChecker.isNewer("2.0.1", "2.0.0"))
        assertTrue(AppUpdateChecker.isNewer("v2.1.0", "2.0.9"))
        assertTrue(AppUpdateChecker.isNewer("3.0", "2.9.9"))
        assertFalse(AppUpdateChecker.isNewer("2.0.0", "2.0.0"))
        assertFalse(AppUpdateChecker.isNewer("1.9.9", "2.0.0"))
        assertFalse(AppUpdateChecker.isNewer("not-a-version", "2.0.0"))
        assertTrue(AppUpdateChecker.isNewer("2.0.1-rc1", "2.0.0"))
    }

    @Test
    fun parsesPublishedGitHubRelease() {
        val json = """
        {"tag_name": "v2.0.1", "html_url": "https://github.com/AnantoArafin/mkvforge-android/releases/tag/v2.0.1", "draft": false, "prerelease": false, "body": "Changes"}
        """.trimIndent()
        val release = AppUpdateChecker.parseLatestRelease(json)
        assertEquals("2.0.1", release?.version)
        assertEquals("https://github.com/AnantoArafin/mkvforge-android/releases/tag/v2.0.1", release?.releaseUrl)
    }

    @Test
    fun readsTagFromReleaseRedirect() {
        assertEquals(
            "v2.0.0",
            AppUpdateChecker.parseRedirectTag("https://github.com/AnantoArafin/mkvforge-android/releases/tag/v2.0.0"),
        )
        assertNull(AppUpdateChecker.parseRedirectTag(null))
        assertNull(AppUpdateChecker.parseRedirectTag("https://github.com/AnantoArafin/mkvforge-android/releases"))
    }

    @Test
    fun ignoresDraftAndPrerelease() {
        assertNull(AppUpdateChecker.parseLatestRelease("""{"tag_name":"v2.0.1","draft":true}"""))
        assertNull(AppUpdateChecker.parseLatestRelease("""{"tag_name":"v2.0.1","prerelease":true}"""))
    }
}
