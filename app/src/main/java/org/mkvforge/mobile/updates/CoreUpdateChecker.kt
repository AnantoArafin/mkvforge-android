// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.updates

import org.json.JSONArray
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL

data class CoreRelease(val version: String, val releaseUrl: String)

/**
 * Checks the official MKVToolNix source repository on Codeberg for a newer core release than the
 * one bundled with this app. The project moved from GitHub to Codeberg in version 91.0.
 */
object CoreUpdateChecker {

    /** MKVToolNix version of the bundled command line tools and support libraries. */
    const val BUNDLED_CORE_VERSION = "104.0"

    /** FFmpeg version of the bundled ffmpeg binary. */
    const val BUNDLED_FFMPEG_VERSION = "9.1"

    /** MediaInfoLib version of the MediaInfo JNI library used by Inspect. */
    const val BUNDLED_MEDIAINFO_VERSION = "22.05"

    const val TAGS_API = "https://codeberg.org/api/v1/repos/mbunkus/mkvtoolnix/tags?limit=20"
    const val RELEASES_PAGE = "https://codeberg.org/mbunkus/mkvtoolnix/releases"
    const val RELEASE_TAG_URL = "https://codeberg.org/mbunkus/mkvtoolnix/releases/tag/release-"

    const val FFMPEG_RELEASES_PAGE = "https://ffmpeg.org/releases/"
    const val FFMPEG_TAGS_API = "https://api.github.com/repos/FFmpeg/FFmpeg/tags?per_page=20"

    const val MEDIAINFO_TAGS_API = "https://api.github.com/repos/MediaArea/MediaInfoLib/tags?per_page=20"
    const val MEDIAINFO_RELEASES_PAGE = "https://github.com/MediaArea/MediaInfoLib/tags"

    /** Tools and support libraries that ship inside the native engine. */
    val BUNDLED_CORE_COMPONENTS = listOf(
        "mkvmerge", "mkvinfo", "mkvextract", "mkvpropedit",
        "Qt 6", "libmatroska", "libebml", "Boost", "libFLAC", "libogg", "libvorbis",
        "libdvdread", "ICU", "zlib", "zstd", "MediaInfo", "ZenLib",
    )

    private val RELEASE_TAG = Regex("""release-(\d+(?:\.\d+){1,2})""")
    private val FFMPEG_TARBALL = Regex("""ffmpeg-(\d+(?:\.\d+){1,2})\.tar\.(?:xz|bz2|gz)""")
    private val VERSION = Regex("""\d+(?:\.\d+){1,2}""")

    fun parseVersion(version: String): List<Int>? {
        val cleaned = version.trim().removePrefix("v").substringBefore('-')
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

    /** Reads the Codeberg tags JSON and returns the highest release tag. */
    fun parseLatestRelease(tagsJson: String): CoreRelease? {
        val array = JSONArray(tagsJson)
        var best: String? = null
        for (index in 0 until array.length()) {
            val name = array.optJSONObject(index)?.optString("name").orEmpty()
            val version = RELEASE_TAG.matchEntire(name)?.groupValues?.getOrNull(1) ?: continue
            if (best == null || isNewer(version, best)) best = version
        }
        val version = best ?: return null
        return CoreRelease(version, RELEASE_TAG_URL + version)
    }

    /** Reads the FFmpeg GitHub tags JSON and returns the highest release version. */
    fun parseLatestFfmpegRelease(tagsJson: String): String? {
        val array = JSONArray(tagsJson)
        var best: String? = null
        for (index in 0 until array.length()) {
            val name = array.optJSONObject(index)?.optString("name").orEmpty().trim()
            val version = name.removePrefix("n").removePrefix("N")
            if (!version.matches(VERSION)) continue
            if (best == null || isNewer(version, best)) best = version
        }
        return best
    }

    /** Reads the MediaInfoLib tags JSON and returns the highest release tag. */
    fun parseLatestMediaInfoRelease(tagsJson: String): CoreRelease? {
        val array = JSONArray(tagsJson)
        var best: String? = null
        for (index in 0 until array.length()) {
            val name = array.optJSONObject(index)?.optString("name").orEmpty().trim()
            val version = name.removePrefix("v").removePrefix("V")
            if (!version.matches(VERSION)) continue
            if (best == null || isNewer(version, best)) best = version
        }
        val version = best ?: return null
        return CoreRelease(version, MEDIAINFO_RELEASES_PAGE)
    }

    /** Runs the MediaInfoLib release check. Call this from a background thread. */
    fun fetchLatestMediaInfo(): String {
        // GitHub's releases/latest redirect is not rate limited the way the tags API is,
        // so prefer it. Fall back to the tags API if the redirect cannot be read.
        runCatching {
            val connection = (URL("https://github.com/MediaArea/MediaInfoLib/releases/latest").openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 2_000
                readTimeout = 2_000
                setRequestProperty("User-Agent", "MKVForge-Android")
            }
            try {
                val code = connection.responseCode
                if (code in 300..399) {
                    val location = connection.getHeaderField("Location").orEmpty()
                    val version = Regex("""v?(\d+(?:\.\d+){1,2})""").find(location.substringAfterLast('/'))?.groupValues?.getOrNull(1)
                    if (version != null) return version
                }
            } finally {
                connection.disconnect()
            }
        }
        val connection = (URL(MEDIAINFO_TAGS_API).openConnection() as HttpURLConnection).apply {
            connectTimeout = 2_000
            readTimeout = 2_000
            setRequestProperty("User-Agent", "MKVForge-Android")
            setRequestProperty("Accept", "application/vnd.github+json")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) error("The MediaInfo update server answered with HTTP $code.")
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use(BufferedReader::readText)
            return parseLatestMediaInfoRelease(body)?.version ?: error("No MediaInfo release found in the update response.")
        } finally {
            connection.disconnect()
        }
    }

    /** Runs the FFmpeg release check. Call this from a background thread. */
    fun fetchLatestFfmpeg(): String {
        val connection = (URL(FFMPEG_TAGS_API).openConnection() as HttpURLConnection).apply {
            connectTimeout = 2_000
            readTimeout = 2_000
            setRequestProperty("User-Agent", "MKVForge-Android")
            setRequestProperty("Accept", "application/vnd.github+json")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) error("The FFmpeg update server answered with HTTP $code.")
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use(BufferedReader::readText)
            return parseLatestFfmpegRelease(body) ?: error("No FFmpeg release found in the update response.")
        } finally {
            connection.disconnect()
        }
    }

    /** Runs the network request. Call this from a background thread. */
    fun fetchLatest(): CoreRelease {
        val connection = (URL(TAGS_API).openConnection() as HttpURLConnection).apply {
            connectTimeout = 2_000
            readTimeout = 2_000
            setRequestProperty("User-Agent", "MKVForge-Android")
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) error("The update server answered with HTTP $code.")
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use(BufferedReader::readText)
            return parseLatestRelease(body) ?: error("No release tag found in the update response.")
        } finally {
            connection.disconnect()
        }
    }
}
