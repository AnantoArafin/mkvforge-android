// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.model

import androidx.compose.runtime.Immutable
import org.mkvforge.mobile.engine.AttachmentInfo
import org.mkvforge.mobile.engine.ChapterInfo
import org.mkvforge.mobile.engine.Identification
import org.mkvforge.mobile.engine.TrackInfo

enum class ThemeMode(val label: String) {
    System("System"),
    Light("Light"),
    Dark("Dark"),
}

enum class ThemePalette(val label: String) {
    Lime("Lime"),
    Ocean("Ocean"),
    Violet("Violet"),
    Rose("Rose"),
    Amber("Amber"),
    Slate("Slate"),
}

enum class ContainerFormat(val label: String, val extension: String, val mime: String, val blurb: String) {
    MKV("Matroska", "mkv", "video/x-matroska", "The full-featured default container."),
    WEBM("WebM", "webm", "video/webm", "VP8, VP9, AV1, Opus and Vorbis only."),
    MKA("Matroska Audio", "mka", "audio/x-matroska", "Audio-only Matroska container."),
    MKS("Matroska Subtitles", "mks", "application/x-matroska", "Subtitle-only Matroska container."),
    MK3D("Matroska 3D", "mk3d", "video/x-matroska-3d", "Stereoscopic Matroska container."),
}

/**
 * Output container for a Lab job. Matroska family containers are written by mkvmerge.
 * The other formats are written by FFmpeg after mkvmerge makes a Matroska file.
 */
enum class ExportFormat(val label: String, val extension: String, val needsFfmpeg: Boolean) {
    Auto("Auto", "", false),
    MKV("Matroska", "mkv", false),
    WEBM("WebM", "webm", false),
    MKA("MKA", "mka", false),
    MKS("MKS", "mks", false),
    MK3D("MK3D", "mk3d", false),
    MP4("MP4", "mp4", true),
    MOV("MOV", "mov", true),
    TS("MPEG-TS", "ts", true),
    M4A("M4A", "m4a", true),
    AVI("AVI", "avi", true),
    FLV("FLV", "flv", true),
    OGG("Ogg", "ogg", true),

    ;

    /** The Matroska container mkvmerge writes before a possible FFmpeg step, or null. */
    val matroskaContainer: ContainerFormat?
        get() = when (this) {
            MKV -> ContainerFormat.MKV
            WEBM -> ContainerFormat.WEBM
            MKA -> ContainerFormat.MKA
            MKS -> ContainerFormat.MKS
            MK3D -> ContainerFormat.MK3D
            else -> null
        }

    companion object {
        fun fromExtension(ext: String): ExportFormat? {
            val clean = ext.trim().lowercase().removePrefix(".")
            if (clean.isEmpty()) return null
            return entries.firstOrNull { it != Auto && it.extension == clean }
        }

        fun fromContainer(container: ContainerFormat): ExportFormat = when (container) {
            ContainerFormat.MKV -> MKV
            ContainerFormat.WEBM -> WEBM
            ContainerFormat.MKA -> MKA
            ContainerFormat.MKS -> MKS
            ContainerFormat.MK3D -> MK3D
        }
    }
}

enum class SplitMode(val label: String) {
    None("No split"),
    Size("By size"),
    Duration("By duration"),
}

enum class TrackKind(val label: String) {
    Video("Video"),
    Audio("Audio"),
    Subtitle("Subtitle"),
    Other("Other"),
}

fun trackKind(type: String): TrackKind = when (type.lowercase()) {
    "video" -> TrackKind.Video
    "audio" -> TrackKind.Audio
    "subtitles", "subtitle" -> TrackKind.Subtitle
    else -> TrackKind.Other
}

/** Per-track mux settings. [original*] values come from the source file so we only emit real changes. */
@Immutable
data class TrackDraft(
    val trackId: Int,
    val type: String,
    val codec: String,
    val codecName: String,
    val included: Boolean = true,
    val name: String = "",
    val language: String = "",
    val defaultFlag: Boolean = false,
    val forcedFlag: Boolean = false,
    val originalName: String = "",
    val originalLanguage: String = "",
    val originalDefault: Boolean = false,
    val originalForced: Boolean = false,
) {
    val kind: TrackKind get() = trackKind(type)
    val label: String get() = "$codecName · ${TrackInfo.typeLabel(type)}"
}

@Immutable
data class SourceDraft(
    val id: String,
    val path: String,
    val name: String,
    val sizeBytes: Long,
    val info: Identification? = null,
    val tracks: List<TrackDraft> = emptyList(),
    val preparing: Boolean = false,
    val copyProgress: Float? = null,
    val error: String? = null,
) {
    val isReady: Boolean get() = !preparing && error == null
    val includedCount: Int get() = tracks.count { it.included }
    val durationMs: Long? get() = info?.durationMs
}

@Immutable
data class AttachmentDraft(
    val id: String,
    val path: String,
    val name: String,
    val sizeBytes: Long,
)

@Immutable
data class ExtraFileDraft(
    val path: String,
    val name: String,
)

/** One track in the output order. Track IDs are per source file. */
@Immutable
data class TrackRef(val sourceId: String, val trackId: Int)

@Immutable
data class MuxDraft(
    val sources: List<SourceDraft> = emptyList(),
    val format: ContainerFormat = ContainerFormat.MKV,
    /** When true, mkvmerge picks the container from the kept tracks: MKV, MKA or MKS. */
    val autoFormat: Boolean = true,
    val exportFormat: ExportFormat = ExportFormat.Auto,
    val trackOrder: List<TrackRef> = emptyList(),
    /** True when the chapter list in the Lab editor was changed and must be written. */
    val chaptersDirty: Boolean = false,
    val outputName: String = "",
    val title: String = "",
    val chapterFile: ExtraFileDraft? = null,
    val tagsFile: ExtraFileDraft? = null,
    val attachments: List<AttachmentDraft> = emptyList(),
    val keepSourceChapters: Boolean = true,
    val keepSourceTags: Boolean = true,
    val keepSourceAttachments: Boolean = true,
    val splitMode: SplitMode = SplitMode.None,
    val splitValue: String = "",
    val extraArgs: String = "",
) {
    val allTracks: List<Pair<SourceDraft, TrackDraft>>
        get() = readySources.flatMap { source -> source.tracks.map { source to it } }

    /** All tracks in the output order set in the Lab, with new tracks added at the end. */
    val orderedTracks: List<Pair<SourceDraft, TrackDraft>>
        get() {
            val all = allTracks
            if (trackOrder.isEmpty()) return all
            val byKey = all.associateBy { TrackRef(it.first.id, it.second.trackId) }
            val picked = trackOrder.mapNotNull { byKey[it] }
            val pickedKeys = picked.map { TrackRef(it.first.id, it.second.trackId) }.toSet()
            return picked + all.filter { TrackRef(it.first.id, it.second.trackId) !in pickedKeys }
        }

    /** Resolves the mux container from the kept tracks, following the MKVToolNix rules. */
    fun autoContainer(): ContainerFormat? {
        val included = readySources.flatMap { it.tracks }.filter { it.included }
        if (included.isEmpty()) return null
        val hasVideo = included.any { it.kind == TrackKind.Video }
        val hasAudio = included.any { it.kind == TrackKind.Audio }
        val hasSubtitle = included.any { it.kind == TrackKind.Subtitle }
        val hasOther = included.any { it.kind == TrackKind.Other }
        return when {
            hasVideo || hasOther -> ContainerFormat.MKV
            hasAudio -> ContainerFormat.MKA
            hasSubtitle -> ContainerFormat.MKS
            else -> ContainerFormat.MKV
        }
    }

    /**
     * The final output format. Auto picks the container from the kept tracks only:
     * video or other tracks → MKV, audio → MKA, subtitles only → MKS. A typed extension in the
     * output name does not lock the format, so removing the video track still gives MKA in Auto.
     */
    val finalExportFormat: ExportFormat
        get() {
            if (exportFormat != ExportFormat.Auto) return exportFormat
            val container = if (autoFormat) (autoContainer() ?: ContainerFormat.MKV) else format
            return ExportFormat.fromContainer(container)
        }

    /** The container mkvmerge writes. Always a Matroska family container. */
    val resolvedContainer: ContainerFormat
        get() = finalExportFormat.matroskaContainer
            ?: if (autoFormat) (autoContainer() ?: ContainerFormat.MKV) else format

    /** True when FFmpeg must convert the Matroska file into the final format. */
    val needsFfmpeg: Boolean get() = finalExportFormat.needsFfmpeg

    val outputFileName: String
        get() {
            val trimmed = outputName.trim().ifBlank { "output" }
            val extension = finalExportFormat.extension
            val base = trimmed.substringBeforeLast('.', trimmed).ifBlank { "output" }
            return "${sanitizeFileName(base)}.$extension"
        }

    val readySources: List<SourceDraft> get() = sources.filter { it.isReady && it.info != null }

    fun validationError(): String? {
        if (sources.isEmpty()) return "Add at least one source file."
        if (sources.any { it.preparing }) return "Wait until all source files are prepared."
        if (sources.any { it.error != null }) return "Remove the source files that could not be read."
        if (readySources.isEmpty()) return "No source file has been analysed yet."
        if (readySources.sumOf { it.includedCount } == 0) return "Enable at least one track to mux."
        if (outputFileName.isBlank()) return "Enter an output file name."
        if (splitMode != SplitMode.None) {
            val value = splitValue.trim().toDoubleOrNull()
            if (value == null || value <= 0.0) {
                return if (splitMode == SplitMode.Size) "Enter a split size greater than zero." else "Enter a split duration greater than zero."
            }
            if (needsFfmpeg) return "Splitting works with Matroska output only."
        }
        if (resolvedContainer == ContainerFormat.WEBM) {
            val bad = readySources.flatMap { it.tracks }.filter { it.included }.any {
                it.codec.startsWith("V_") && !(it.codec.startsWith("V_VP8") || it.codec.startsWith("V_VP9") || it.codec.startsWith("V_AV1")) ||
                    it.codec.startsWith("A_") && !(it.codec.startsWith("A_OPUS") || it.codec.startsWith("A_VORBIS"))
            }
            if (bad) return "WebM only accepts VP8, VP9, AV1, Opus and Vorbis tracks."
        }
        if (needsFfmpeg) {
            val hasVideo = readySources.flatMap { it.tracks }.any { it.included && it.kind == TrackKind.Video }
            val hasAudio = readySources.flatMap { it.tracks }.any { it.included && it.kind == TrackKind.Audio }
            if (finalExportFormat == ExportFormat.M4A && !hasAudio) return "M4A needs at least one audio track."
            if (finalExportFormat == ExportFormat.OGG && !hasAudio) return "Ogg needs at least one audio track."
            if (finalExportFormat in setOf(ExportFormat.MP4, ExportFormat.MOV, ExportFormat.TS, ExportFormat.AVI, ExportFormat.FLV) && !hasVideo && !hasAudio) {
                return "This format needs a video or audio track."
            }
        }
        return null
    }
}

@Immutable
data class RecentFile(
    val name: String,
    val path: String,
    val sizeBytes: Long,
    val durationMs: Long?,
    val trackCount: Int,
    val containerType: String,
    val lastUsedMillis: Long,
    val lastAction: String,
)

data class LanguageOption(val code: String, val name: String)

val COMMON_LANGUAGES: List<LanguageOption> = listOf(
    LanguageOption("und", "Undetermined"),
    LanguageOption("eng", "English"),
    LanguageOption("jpn", "Japanese"),
    LanguageOption("chi", "Chinese (Simplified)"),
    LanguageOption("zho", "Chinese"),
    LanguageOption("cht", "Chinese (Traditional)"),
    LanguageOption("kor", "Korean"),
    LanguageOption("spa", "Spanish"),
    LanguageOption("fre", "French"),
    LanguageOption("ger", "German"),
    LanguageOption("ita", "Italian"),
    LanguageOption("por", "Portuguese"),
    LanguageOption("rus", "Russian"),
    LanguageOption("ara", "Arabic"),
    LanguageOption("hin", "Hindi"),
    LanguageOption("ben", "Bengali"),
    LanguageOption("urd", "Urdu"),
    LanguageOption("tur", "Turkish"),
    LanguageOption("dut", "Dutch"),
    LanguageOption("pol", "Polish"),
    LanguageOption("swe", "Swedish"),
    LanguageOption("nor", "Norwegian"),
    LanguageOption("dan", "Danish"),
    LanguageOption("fin", "Finnish"),
    LanguageOption("cze", "Czech"),
    LanguageOption("slo", "Slovak"),
    LanguageOption("hun", "Hungarian"),
    LanguageOption("rum", "Romanian"),
    LanguageOption("gre", "Greek"),
    LanguageOption("heb", "Hebrew"),
    LanguageOption("tha", "Thai"),
    LanguageOption("vie", "Vietnamese"),
    LanguageOption("ind", "Indonesian"),
    LanguageOption("may", "Malay"),
    LanguageOption("ukr", "Ukrainian"),
    LanguageOption("bul", "Bulgarian"),
    LanguageOption("hrv", "Croatian"),
    LanguageOption("srp", "Serbian"),
    LanguageOption("slv", "Slovenian"),
    LanguageOption("lit", "Lithuanian"),
    LanguageOption("lav", "Latvian"),
    LanguageOption("est", "Estonian"),
    LanguageOption("fas", "Persian"),
    LanguageOption("tam", "Tamil"),
    LanguageOption("tel", "Telugu"),
    LanguageOption("mar", "Marathi"),
    LanguageOption("guj", "Gujarati"),
    LanguageOption("kan", "Kannada"),
    LanguageOption("mal", "Malayalam"),
    LanguageOption("pan", "Punjabi"),
    LanguageOption("fil", "Filipino"),
    LanguageOption("swa", "Swahili"),
)

fun languageName(code: String?): String {
    if (code.isNullOrBlank()) return "Undetermined"
    val normalized = code.lowercase().substringBefore('-')
    return COMMON_LANGUAGES.firstOrNull { it.code == code.lowercase() || it.code == normalized }?.name
        ?: when (normalized) {
            "zh" -> "Chinese"
            "en" -> "English"
            "ja" -> "Japanese"
            "ko" -> "Korean"
            "fr" -> "French"
            "de" -> "German"
            "es" -> "Spanish"
            "pt" -> "Portuguese"
            "ru" -> "Russian"
            else -> code
        }
}

fun languageLabel(code: String?): String {
    if (code.isNullOrBlank()) return "Undetermined"
    val name = languageName(code)
    return if (name.equals(code, ignoreCase = true)) code else "$name · $code"
}

fun buildTrackDrafts(tracks: List<TrackInfo>): List<TrackDraft> = tracks.map { track ->
    TrackDraft(
        trackId = track.id,
        type = track.type,
        codec = track.codec,
        codecName = track.codecName,
        included = true,
        name = track.name.orEmpty(),
        language = track.language.orEmpty(),
        defaultFlag = track.defaultTrack,
        forcedFlag = track.forcedTrack,
        originalName = track.name.orEmpty(),
        originalLanguage = track.language.orEmpty(),
        originalDefault = track.defaultTrack,
        originalForced = track.forcedTrack,
    )
}

// ---------------------------------------------------------------------------------------------
// Header editor / chapter editor drafts
// ---------------------------------------------------------------------------------------------

@Immutable
data class TrackEditDraft(
    val trackId: Int,
    val type: String,
    val codecName: String,
    val name: String,
    val language: String,
    val defaultFlag: Boolean,
    val forcedFlag: Boolean,
    val originalName: String,
    val originalLanguage: String,
    val originalDefault: Boolean,
    val originalForced: Boolean,
) {
    val kind: TrackKind get() = trackKind(type)
    val changed: Boolean
        get() = name != originalName || language != originalLanguage ||
            defaultFlag != originalDefault || forcedFlag != originalForced
}

@Immutable
data class ChapterDraft(
    val startMs: Long,
    val endMs: Long?,
    val title: String,
)

@Immutable
data class EditDraft(
    val sourcePath: String,
    val sourceName: String,
    val info: Identification,
    val title: String,
    val tracks: List<TrackEditDraft>,
    val chapters: List<ChapterDraft>,
    val chaptersDirty: Boolean = false,
) {
    val originalTitle: String get() = info.title.orEmpty()
    val titleChanged: Boolean get() = title.trim() != originalTitle
    val headerChanged: Boolean get() = titleChanged || tracks.any { it.changed }
    val hasChanges: Boolean get() = headerChanged || chaptersDirty

    companion object {
        fun from(sourcePath: String, sourceName: String, info: Identification): EditDraft = EditDraft(
            sourcePath = sourcePath,
            sourceName = sourceName,
            info = info,
            title = info.title.orEmpty(),
            tracks = info.tracks.map { t ->
                TrackEditDraft(
                    trackId = t.id,
                    type = t.type,
                    codecName = t.codecName,
                    name = t.name.orEmpty(),
                    language = t.language.orEmpty(),
                    defaultFlag = t.defaultTrack,
                    forcedFlag = t.forcedTrack,
                    originalName = t.name.orEmpty(),
                    originalLanguage = t.language.orEmpty(),
                    originalDefault = t.defaultTrack,
                    originalForced = t.forcedTrack,
                )
            },
            chapters = info.chapters.map { ChapterDraft(it.startMs, it.endMs, it.title) },
            chaptersDirty = false,
        )
    }
}

/** Builds a Matroska chapter XML document from the chapter editor list. */
fun buildChaptersXml(chapters: List<ChapterDraft>): String {
    val builder = StringBuilder()
    builder.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
    builder.append("<!DOCTYPE Chapters SYSTEM \"matroskachapters.dtd\">\n")
    builder.append("<Chapters>\n  <EditionEntry>\n")
    for (chapter in chapters) {
        builder.append("    <ChapterAtom>\n")
        builder.append("      <ChapterTimeStart>").append(formatChapterTime(chapter.startMs)).append("</ChapterTimeStart>\n")
        chapter.endMs?.takeIf { it > chapter.startMs }?.let {
            builder.append("      <ChapterTimeEnd>").append(formatChapterTime(it)).append("</ChapterTimeEnd>\n")
        }
        builder.append("      <ChapterDisplay>\n")
        builder.append("        <ChapterString>").append(xmlEscape(chapter.title)).append("</ChapterString>\n")
        builder.append("        <ChapterLanguage>eng</ChapterLanguage>\n")
        builder.append("      </ChapterDisplay>\n")
        builder.append("    </ChapterAtom>\n")
    }
    builder.append("  </EditionEntry>\n</Chapters>\n")
    return builder.toString()
}

private fun xmlEscape(text: String): String = buildString(text.length) {
    for (ch in text) {
        when (ch) {
            '&' -> append("&amp;")
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            '"' -> append("&quot;")
            '\'' -> append("&apos;")
            else -> append(ch)
        }
    }
}

fun formatChapterTime(ms: Long): String {
    val safe = maxOf(0L, ms)
    val hours = safe / 3_600_000L
    val minutes = (safe % 3_600_000L) / 60_000L
    val seconds = (safe % 60_000L) / 1000L
    val millis = safe % 1000L
    return "%02d:%02d:%02d.%09d".format(hours, minutes, seconds, millis * 1_000_000L)
}

/** Parses "HH:MM:SS.mmm", "MM:SS.mmm" or a plain number of seconds. Returns null when invalid. */
fun parseTimeToMs(text: String): Long? {
    val value = text.trim()
    if (value.isEmpty()) return null
    value.toDoubleOrNull()?.let { seconds ->
        if (seconds < 0) return null
        return (seconds * 1000.0).toLong()
    }
    val parts = value.split(':')
    if (parts.size !in 2..3) return null
    val secondsPart = parts.last().replace(',', '.').toDoubleOrNull() ?: return null
    if (secondsPart < 0.0 || secondsPart >= 60.0) return null
    val minutes = parts[parts.size - 2].toLongOrNull() ?: return null
    val hours = if (parts.size == 3) parts[0].toLongOrNull() ?: return null else 0L
    if (minutes < 0 || hours < 0) return null
    return (hours * 3600 + minutes * 60) * 1000 + (secondsPart * 1000).toLong()
}

fun formatChapterTimestamp(ms: Long): String {
    val hours = ms / 3_600_000
    val minutes = (ms % 3_600_000) / 60_000
    val seconds = (ms % 60_000) / 1000
    val millis = ms % 1000
    return "%02d:%02d:%02d.%03d".format(hours, minutes, seconds, millis)
}

private val INVALID_FILE_NAME_CHARS = Regex("[\\\\/:*?\"<>|\\u0000-\\u001F]")

fun sanitizeFileName(name: String): String {
    val cleaned = name.replace(INVALID_FILE_NAME_CHARS, "_").trim().trimEnd('.')
    return cleaned.ifBlank { "file" }.take(120)
}

fun formatBytes(bytes: Long?): String {
    if (bytes == null || bytes < 0) return "—"
    if (bytes < 1024) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble() / 1024.0
    var index = 0
    while (value >= 1024.0 && index < units.lastIndex) {
        value /= 1024.0
        index++
    }
    return if (value >= 100) "%.0f %s".format(value, units[index]) else if (value >= 10) "%.1f %s".format(value, units[index]) else "%.2f %s".format(value, units[index])
}

fun formatDuration(ms: Long?): String {
    if (ms == null || ms <= 0) return "—"
    val totalSeconds = ms / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds) else "%d:%02d".format(minutes, seconds)
}

fun formatRelativeTime(millis: Long, now: Long = System.currentTimeMillis()): String {
    val diff = maxOf(0L, now - millis)
    val minutes = diff / 60_000
    val hours = diff / 3_600_000
    val days = diff / 86_400_000
    return when {
        minutes < 1 -> "Just now"
        minutes < 60 -> "$minutes min ago"
        hours < 24 -> "$hours h ago"
        days < 7 -> "$days d ago"
        else -> "%d %s".format(days / 7, if (days / 7 == 1L) "week ago" else "weeks ago")
    }
}

@Suppress("unused")
fun AttachmentInfo.displayName(): String = fileName.ifBlank { "Attachment ${id + 1}" }

@Suppress("unused")
fun ChapterInfo.displayName(): String = title.ifBlank { "Chapter ${id + 1}" }
