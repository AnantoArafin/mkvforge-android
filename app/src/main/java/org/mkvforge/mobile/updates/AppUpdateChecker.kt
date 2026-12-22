// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.updates

import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL

data class AppRelease(val version: String, val releaseUrl: String, val notes: String)

/** Checks the GitHub releases of MKV Forge for a newer app version. */
object AppUpdateChecker {

    const val LATEST_API = "https://api.github.com/repos/AnantoArafin/mkvforge-android/releases/latest"
    const val RELEASES_PAGE = "https://github.com/AnantoArafin/mkvforge-android/releases/latest"
    const val RELEASE_TAG_PAGE = "https://github.com/AnantoArafin/mkvforge-android/releases/tag/"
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
        return AppRelease(version, url, root.optString("body").take(600))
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
        val apiError = try {
            return fetchFromApi()
        } catch (e: Exception) {
            e
        }
        return fetchFromRedirect() ?: throw apiError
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
            instanceFollowRedirects = false
            setRequestProperty("User-Agent", "MKVForge-Android")
            setRequestProperty("Accept", "text/html")
        }
        try {
            val code = connection.responseCode
            if (code !in 300..399) return null
            val tag = parseRedirectTag(connection.getHeaderField("Location")) ?: return null
            val version = parseVersion(tag)?.joinToString(".") ?: return null
            return AppRelease(version, RELEASE_TAG_PAGE + tag, "")
        } finally {
            connection.disconnect()
        }
    }
}
