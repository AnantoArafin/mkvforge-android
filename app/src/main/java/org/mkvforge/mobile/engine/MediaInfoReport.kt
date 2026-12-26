// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.engine

import android.os.ParcelFileDescriptor
import androidx.compose.runtime.Immutable
import net.mediaarea.mediainfo.lib.MediaInfo
import java.io.File
import org.mkvforge.mobile.log.AppLog
import org.mkvforge.mobile.model.formatBytes
import org.mkvforge.mobile.model.formatDuration
import org.mkvforge.mobile.model.languageLabel
import org.mkvforge.mobile.updates.CoreUpdateChecker

/** One row in the MediaInfo style report: the MediaInfo field name and its formatted value. */
@Immutable
data class MediaInfoField(
    val label: String,
    val value: String,
)

/** One MediaInfo section, for example "General", "Video #1", "Audio #2", "Text #1" or "Menu". */
@Immutable
data class MediaInfoSection(
    val kind: String,
    val title: String,
    val fields: List<MediaInfoField>,
)

/**
 * The file details in the same terms and value formats as the MediaInfo app.
 * [fromMediaInfo] is false when the native library could not be used and the rows were
 * built from the mkvmerge data instead.
 */
@Immutable
data class MediaInfoReport(
    val sections: List<MediaInfoSection>,
    val fromMediaInfo: Boolean = true,
) {
    /** Section kinds in the order MediaInfo lists them: General, Video, Audio, Text, Other, Image, Menu. */
    val kinds: List<String> get() = sections.map { it.kind }.distinct()

    fun sectionsOf(kind: String): List<MediaInfoSection> = sections.filter { it.kind == kind }
}

/** Reads the full MediaInfo report for a local file with the bundled MediaInfo library. */
object MediaInfoProbe {

    private val KINDS = listOf("General", "Video", "Audio", "Text", "Other", "Image", "Menu")
    private val ROW = Regex("""^(.*?)\s+:\s?(.*)$""")

    /**
     * Runs MediaInfo on [path] and returns its text output as sections. Returns null if the
     * library cannot be loaded or the file cannot be read. Safe to call from a background thread.
     */
    fun read(path: String, displayName: String): MediaInfoReport? {
        return try {
            val mi = MediaInfo()
            try {
                val openedByPath = mi.Open(path) != 0
                var opened = openedByPath
                if (!openedByPath) {
                    AppLog.log("MediaInfo", "MediaInfo could not open $displayName by path; trying a file descriptor: $path")
                    opened = runCatching {
                        ParcelFileDescriptor.open(File(path), ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                            // Detach the descriptor so the native library owns and closes the
                            // file descriptor. Otherwise fdsan aborts when both sides close it.
                            val fd = pfd.detachFd()
                            mi.Open(fd, displayName) != 0
                        }
                    }.getOrElse { t ->
                        AppLog.log("MediaInfo", "MediaInfo file descriptor open failed for $displayName: ${t.javaClass.simpleName}: ${t.message}")
                        false
                    }
                }
                if (!opened) {
                    AppLog.log("MediaInfo", "MediaInfo could not open $displayName; skipping Inform")
                    return null
                }
                // First use the default text view (no Inform option). MediaInfoLib 22.05
                // returns the same text report as the MediaInfo app with this call.
                var via = "default"
                var text = mi.Inform().orEmpty()
                var report = if (text.isNotBlank()) parse(text, displayName) else MediaInfoReport(emptyList())
                if (report.sections.isEmpty()) {
                    // Some MediaInfoLib builds return JSON or nothing by default. Ask for the text view.
                    for (option in listOf("Text", "General;Text", "Summary")) {
                        via = "Inform=$option"
                        mi.Option("Inform", option)
                        text = mi.Inform().orEmpty()
                        report = if (text.isBlank()) MediaInfoReport(emptyList()) else parse(text, displayName)
                        if (report.sections.isNotEmpty()) break
                    }
                }
                if (report.sections.isEmpty()) {
                    AppLog.log(
                        "MediaInfo",
                        "MediaInfo text had no sections for $displayName ($via, ${text.length} chars): ${text.take(160)}",
                    )
                    null
                } else {
                    AppLog.log("MediaInfo", "Read $displayName with MediaInfo ($via): ${report.sections.size} sections, ${text.length} chars")
                    report
                }
            } finally {
                runCatching { mi.close() }
            }
        } catch (t: Throwable) {
            // UnsatisfiedLinkError and similar errors must not stop the Inspect screen.
            AppLog.log("MediaInfo", "MediaInfo could not read $displayName: ${t.javaClass.simpleName}: ${t.message}")
            null
        }
    }

    /** Version of the bundled MediaInfo library, for example "22.05". Safe to call from a background thread. */
    fun libraryVersion(): String {
        return try {
            val mi = MediaInfo()
            try {
                // MediaInfoLib returns an empty string for "Info_Version" when the value is
                // empty, because it treats that as a compatibility check. Pass the bundled
                // version so the library actually reports its version. Fall back to the
                // bundled version when the library does not return one.
                val raw = runCatching {
                    mi.Option("Info_Version", "${CoreUpdateChecker.BUNDLED_MEDIAINFO_VERSION};MKVForge;2.3.10")
                }.getOrNull().orEmpty()
                val parsed = raw.replace("MediaInfoLib - v", "").trim()
                if (parsed.isNotBlank() && parsed != "unknown") parsed else CoreUpdateChecker.BUNDLED_MEDIAINFO_VERSION
            } finally {
                runCatching { mi.close() }
            }
        } catch (t: Throwable) {
            // UnsatisfiedLinkError and similar errors mean the library is not available.
            AppLog.log("MediaInfo", "MediaInfo library could not load: ${t.javaClass.simpleName}: ${t.message}")
            "unknown"
        }
    }

    /**
     * Splits MediaInfo "Text" output into sections. Section headings are the lines without a
     * " : " separator; rows are "label : value". Padding and column width do not matter.
     */
    fun parse(text: String, displayName: String = ""): MediaInfoReport {
        val sections = ArrayList<MediaInfoSection>()
        var kind: String? = null
        var title = ""
        var fields = ArrayList<MediaInfoField>()

        fun flush() {
            val currentKind = kind ?: return
            if (fields.isNotEmpty()) sections += MediaInfoSection(currentKind, title, fields)
        }

        for (raw in text.lineSequence()) {
            val line = raw.trimEnd()
            if (line.isBlank()) continue
            val row = ROW.matchEntire(line)
            if (row != null) {
                val label = row.groupValues[1].trim()
                var value = row.groupValues[2].trim()
                if (label.isEmpty() || value.isEmpty() || kind == null) continue
                // The staging copy has an internal path. Show the file name the user picked.
                if (label == "Complete name" && displayName.isNotBlank()) value = displayName
                fields += MediaInfoField(label, value)
                continue
            }
            val header = line.trim()
            val headerKind = headerKind(header)
            if (headerKind != null) {
                flush()
                kind = headerKind
                title = header
                fields = ArrayList()
            } else if (kind != null && fields.isNotEmpty()) {
                // A wrapped value continues on the next line.
                val last = fields.removeAt(fields.lastIndex)
                fields += last.copy(value = last.value + "\n" + header)
            }
        }
        flush()
        return MediaInfoReport(sections)
    }

    private fun headerKind(header: String): String? {
        val base = header.substringBefore(" #").trim()
        return KINDS.firstOrNull { it.equals(base, ignoreCase = true) }
    }

    /** Builds a report from the mkvmerge identification when MediaInfo is not available. */
    fun fromIdentification(info: Identification): MediaInfoReport {
        val sections = ArrayList<MediaInfoSection>()
        val general = ArrayList<MediaInfoField>()
        general += MediaInfoField("Complete name", info.fileName)
        general += MediaInfoField("Format", info.containerType)
        info.title?.takeIf { it.isNotBlank() }?.let { general += MediaInfoField("Title", it) }
        info.durationMs?.let { general += MediaInfoField("Duration", formatDuration(it)) }
        info.sizeBytes?.let { general += MediaInfoField("File size", formatBytes(it)) }
        info.muxingApp?.takeIf { it.isNotBlank() }?.let { general += MediaInfoField("Writing application", it) }
        info.writingApp?.takeIf { it.isNotBlank() }?.let { general += MediaInfoField("Writing library", it) }
        sections += MediaInfoSection("General", "General", general)

        val grouped = LinkedHashMap<String, MutableList<TrackInfo>>()
        for (track in info.tracks) {
            val kind = when {
                track.isVideo -> "Video"
                track.isAudio -> "Audio"
                track.isSubtitle -> "Text"
                else -> "Other"
            }
            grouped.getOrPut(kind) { ArrayList() } += track
        }
        for ((kind, tracks) in grouped) {
            tracks.forEachIndexed { index, track ->
                val fields = ArrayList<MediaInfoField>()
                fields += MediaInfoField("ID", track.id.toString())
                fields += MediaInfoField("Format", track.codecName)
                if (track.codec.isNotBlank()) fields += MediaInfoField("Codec ID", track.codec)
                track.name?.takeIf { it.isNotBlank() }?.let { fields += MediaInfoField("Title", it) }
                fields += MediaInfoField("Language", languageLabel(track.displayLanguage))
                fields += MediaInfoField("Default", if (track.defaultTrack) "Yes" else "No")
                fields += MediaInfoField("Forced", if (track.forcedTrack) "Yes" else "No")
                val title = if (tracks.size > 1) "$kind #${index + 1}" else kind
                sections += MediaInfoSection(kind, title, fields)
            }
        }

        if (info.chapters.isNotEmpty()) {
            val fields = info.chapters.take(100).map { chapter ->
                MediaInfoField(mediaInfoTime(chapter.startMs), chapter.title)
            }
            sections += MediaInfoSection("Menu", "Menu", fields)
        }
        return MediaInfoReport(sections, fromMediaInfo = false)
    }

    /** MediaInfo chapter time format, for example 01:02:03.456. */
    fun mediaInfoTime(ms: Long): String {
        val safe = maxOf(0L, ms)
        val hours = safe / 3_600_000
        val minutes = (safe / 60_000) % 60
        val seconds = (safe / 1000) % 60
        val millis = safe % 1000
        return "%02d:%02d:%02d.%03d".format(hours, minutes, seconds, millis)
    }
}
