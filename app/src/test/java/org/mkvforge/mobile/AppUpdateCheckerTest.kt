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
    fun findsTheApkAssetAndChecksum() {
        val sha = "a".repeat(64)
        val json = """
        {
          "tag_name": "v2.2.0",
          "html_url": "https://github.com/AnantoArafin/mkvforge-android/releases/tag/v2.2.0",
          "draft": false,
          "prerelease": false,
          "body": "Changes",
          "assets": [
            {"name": "MKVForge-source-v2.2.0.tar.gz", "browser_download_url": "https://github.com/AnantoArafin/mkvforge-android/releases/download/v2.2.0/MKVForge-source-v2.2.0.tar.gz", "size": 10, "digest": "sha256:bbbb"},
            {"name": "MKVForge-arm64-v8a-v2.2.0.apk", "browser_download_url": "https://github.com/AnantoArafin/mkvforge-android/releases/download/v2.2.0/MKVForge-arm64-v8a-v2.2.0.apk", "size": 32136641, "digest": "sha256:$sha"}
          ]
        }
        """.trimIndent()
        val release = AppUpdateChecker.parseLatestRelease(json)
        assertEquals("2.2.0", release?.version)
        assertEquals(
            "https://github.com/AnantoArafin/mkvforge-android/releases/download/v2.2.0/MKVForge-arm64-v8a-v2.2.0.apk",
            release?.apkUrl,
        )
        assertEquals(32136641L, release?.apkSize)
        assertEquals(sha, release?.apkSha256)
    }

    @Test
    fun redirectFallbackBuildsTheApkUrl() {
        val json = """{"tag_name":"v2.0.1","html_url":"https://github.com/AnantoArafin/mkvforge-android/releases/tag/v2.0.1","draft":false,"prerelease":false,"body":"Changes"}"""
        val release = AppUpdateChecker.parseLatestRelease(json)
        assertNull(release?.apkUrl)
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
