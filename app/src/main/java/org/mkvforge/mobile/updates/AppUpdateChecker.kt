// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.updates

import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL

data class AppRelease(
    val version: String,
    val releaseUrl: String,
    val notes: String,
    val apkUrl: String? = null,
    val apkSize: Long? = null,
    val apkSha256: String? = null,
)

/** Checks the GitHub releases of MKV Forge for a newer app version. */
object AppUpdateChecker {

    const val LATEST_API = "https://api.github.com/repos/AnantoArafin/mkvforge-android/releases/latest"
    const val RELEASES_PAGE = "https://github.com/AnantoArafin/mkvforge-android/releases/latest"
    const val RELEASE_TAG_PAGE = "https://github.com/AnantoArafin/mkvforge-android/releases/tag/"
    const val DOWNLOAD_PAGE = "https://github.com/AnantoArafin/mkvforge-android/releases/download/"
    private const val APK_PREFIX = "MKVForge-arm64-v8a-"
    const val ISSUES_PAGE = "https://github.com/AnantoArafin/mkvforge-android/issues"
    const val SOURCE_PAGE = "https://github.com/AnantoArafin/mkvforge-android"

    private val VERSION = Regex("""\d+(?:\.\d+){1,3}""")

    fun parseVersion(version: String): List<Int>? {
        val cleaned = version.trim().removePrefix("v").removePrefix("V").substringBefore('-')
        if (!cleaned.matches(VERSION)) return null
        return cleaned.split('.').mapNotNull { it.toIntOrNull() }
    }

    fun isNewer(latest: String, current: String): Boolean {
        val a = parseVersion(latest) ?: return false
        val b = parseVersion(current) ?: return false
        val size = maxOf(a.size, b.size)
        for (index in 0 until size) {
            val left = a.getOrElse(index) { 0 }
            val right = b.getOrElse(index) { 0 }
            if (left != right) return left > right
        }
        return false
    }

    fun parseLatestRelease(json: String): AppRelease? {
        val root = JSONObject(json)
        if (root.optBoolean("draft", false) || root.optBoolean("prerelease", false)) return null
        val tag = root.optString("tag_name").trim()
        val version = parseVersion(tag)?.joinToString(".") ?: return null
        val url = root.optString("html_url").takeIf { it.startsWith("https://") } ?: RELEASES_PAGE
        val asset = parseApkAsset(root)
        val digest = asset?.optString("digest").orEmpty()
        val sha256 = digest.removePrefix("sha256:").lowercase()
            .takeIf { it.length == 64 && it.all { c -> c in '0'..'9' || c in 'a'..'f' } }
        return AppRelease(
            version = version,
            releaseUrl = url,
            notes = root.optString("body").take(600),
            apkUrl = asset?.optString("browser_download_url")?.takeIf { it.startsWith("https://") },
            apkSize = asset?.optLong("size")?.takeIf { it > 0 },
            apkSha256 = sha256,
        )
    }

    /** Finds the session APK in the release assets. */
    private fun parseApkAsset(root: JSONObject): JSONObject? {
        val assets = root.optJSONArray("assets") ?: return null
        var fallback: JSONObject? = null
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            val name = asset.optString("name")
            if (!name.endsWith(".apk", ignoreCase = true)) continue
            val url = asset.optString("browser_download_url")
            if (!url.startsWith("https://")) continue
            if (name.startsWith(APK_PREFIX, ignoreCase = true)) return asset
            if (fallback == null) fallback = asset
        }
        return fallback
    }

    /** Reads the release tag from the Location header of the /releases/latest redirect. */
    fun parseRedirectTag(location: String?): String? {
        val path = location?.trim().orEmpty()
        if (path.isBlank()) return null
        val tag = path.substringAfter("/releases/tag/", "").substringBefore('?').substringBefore('#')
        return tag.takeIf { it.isNotBlank() }
    }

    /**
     * Runs the network request. Call this from a background thread.
     *
     * The GitHub API allows only 60 requests per hour for one address. When it answers with
     * HTTP 403 (rate limit), the check reads the redirect of the release page instead, which
     * has no such limit.
     */
    fun fetchLatest(): AppRelease {
        // The redirect page has no rate limit, so prefer it. The API only adds
        // the APK size and checksum when it is available.
        val redirect = runCatching { fetchFromRedirect() }.getOrNull()
        if (redirect != null) {
            return runCatching { fetchFromApi() }.getOrNull() ?: redirect
        }
        return fetchFromApi()
    }

    private fun fetchFromApi(): AppRelease {
        val connection = (URL(LATEST_API).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("User-Agent", "MKVForge-Android")
            setRequestProperty("Accept", "application/vnd.github+json")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) error("The update server answered with HTTP $code.")
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use(BufferedReader::readText)
            return parseLatestRelease(body) ?: error("No published release was found.")
        } finally {
            connection.disconnect()
        }
    }

    private fun fetchFromRedirect(): AppRelease? {
        val connection = (URL(RELEASES_PAGE).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "MKVForge-Android")
            setRequestProperty("Accept", "text/html")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..399) return null
            // Followed redirects land on .../releases/tag/<tag>, which carries the version.
            val tag = parseRedirectTag(connection.url.toString())
                ?: parseRedirectTag(connection.getHeaderField("Location"))
                ?: return null
            val version = parseVersion(tag)?.joinToString(".") ?: return null
            return AppRelease(
                version = version,
                releaseUrl = RELEASE_TAG_PAGE + tag,
                notes = "",
                apkUrl = DOWNLOAD_PAGE + tag + "/" + APK_PREFIX + tag + ".apk",
            )
        } finally {
            connection.disconnect()
        }
    }
}
