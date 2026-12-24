// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.engine

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject

/** Version and availability of the bundled native MKVToolNix command line tools. */
@Immutable
data class EngineStatus(
    val checked: Boolean = false,
    val ready: Boolean = false,
    val tools: Map<String, String> = emptyMap(),
    val message: String? = null,
    val abi: String = "",
    val ffmpegReady: Boolean = false,
    val ffmpegVersion: String? = null,
    /** Why FFmpeg did not start, when it could not be used. */
    val ffmpegError: String? = null,
    /** Version of the bundled MediaInfo library, when it could be loaded. */
    val mediaInfoVersion: String? = null,
    /** Why MediaInfo could not be loaded, when it is not available. */
    val mediaInfoError: String? = null,
) {
    val toolCount: Int get() = tools.size
}

@Immutable
data class AttachmentInfo(
    val id: Int,
    val extractId: Int,
    val fileName: String,
    val sizeBytes: Long,
    val contentType: String,
    val description: String,
    val uid: Long?,
)

@Immutable
data class ChapterInfo(
    val id: Int,
    val startMs: Long,
    val endMs: Long?,
    val title: String,
)

@Immutable
data class TrackInfo(
    val id: Int,
    val type: String,
    val codec: String,
    val codecName: String,
    val name: String?,
    val language: String?,
    val languageIetf: String?,
    val defaultTrack: Boolean,
    val forcedTrack: Boolean,
    val properties: Map<String, String>,
    val rawProperties: Map<String, Any?>,
) {
    val typeLabel: String get() = typeLabel(type)
    val isVideo: Boolean get() = type == "video"
    val isAudio: Boolean get() = type == "audio"
    val isSubtitle: Boolean get() = type == "subtitles" || type == "subtitle"
    val isButton: Boolean get() = type == "buttons" || type == "button"
    val displayLanguage: String get() = languageIetf?.takeIf { it.isNotBlank() } ?: language?.takeIf { it.isNotBlank() } ?: "und"

    fun propertyLabel(key: String): String? {
        val raw = properties[key] ?: return null
        if (raw.isBlank() || raw.length > 120) return null
        return when (key) {
            "pixel_dimensions" -> "$raw pixels"
            "display_dimensions" -> "$raw display"
            "channels" -> "$raw channels"
            "sampling_frequency" -> "${raw.toLongOrNull()?.div(1000) ?: raw} Hz"
            "sampling_frequency_output" -> "${raw.toLongOrNull()?.div(1000) ?: raw} Hz"
            "bits_per_sample" -> "$raw bit"
            "default_duration" -> "${raw.toLongOrNull()?.div(1_000_000) ?: raw} ms/frame"
            "video_fps" -> "$raw fps"
            "audio_channels" -> "$raw channels"
            "audio_sampling_rate" -> "${raw.toLongOrNull()?.div(1000) ?: raw} Hz"
            "sub_charenc" -> "charset $raw"
            "max_block_addition_id" -> "max block ID $raw"
            "codec_private_length" -> "codec private $raw bytes"
            "language_ietf" -> "IETF $raw"
            "track_name" -> "name $raw"
            "enabled_track" -> if (raw == "true" || raw == "1") "enabled" else "disabled"
            "default_track" -> if (raw == "true" || raw == "1") "default" else "not default"
            "forced_track" -> if (raw == "true" || raw == "1") "forced" else "not forced"
            else -> "$key $raw".replace('_', ' ')
        }
    }

    companion object {
        fun typeLabel(type: String): String = when (type) {
            "video" -> "Video"
            "audio" -> "Audio"
            "subtitles", "subtitle" -> "Subtitle"
            "buttons", "button" -> "Buttons"
            else -> type.replaceFirstChar { it.uppercase() }.ifBlank { "Track" }
        }
    }
}

@Immutable
data class Identification(
    val fileName: String,
    val containerType: String,
    val isMatroska: Boolean,
    val isWebm: Boolean,
    val durationMs: Long?,
    val sizeBytes: Long?,
    val title: String?,
    val muxingApp: String?,
    val writingApp: String?,
    val dateUtc: String?,
    val tracks: List<TrackInfo>,
    val attachments: List<AttachmentInfo>,
    val chapters: List<ChapterInfo>,
    val errors: List<String>,
    val warnings: List<String>,
    val rawJson: String,
) {
    val videoTracks: List<TrackInfo> get() = tracks.filter { it.isVideo }
    val audioTracks: List<TrackInfo> get() = tracks.filter { it.isAudio }
    val subtitleTracks: List<TrackInfo> get() = tracks.filter { it.isSubtitle }
    val otherTracks: List<TrackInfo> get() = tracks.filter { !it.isVideo && !it.isAudio && !it.isSubtitle }
}

/** Result of inspecting a file: structured identification, plus the verbose mkvinfo tree for Matroska. */
@Immutable
data class Inspection(
    val info: Identification,
    val tree: String?,
    val treeError: String?,
)

object IdentificationParser {

    fun parse(jsonText: String, fallbackFileName: String = "", fallbackSize: Long? = null): Identification {
        val root = JSONObject(jsonText)
        val container = root.optJSONObject("container") ?: JSONObject()
        val props = container.optJSONObject("properties") ?: JSONObject()
        // Newer mkvmerge JSON (schema v20) sends container_type as a number (17 = Matroska)
        // and puts the readable name in container.type. Older output used a text container_type.
        val rawContainerType = props.opt("container_type")
        val containerTypeNumber = when (rawContainerType) {
            is Number -> rawContainerType.toInt()
            is String -> rawContainerType.toIntOrNull()
            else -> null
        }
        val containerTypeText = when (rawContainerType) {
            null, JSONObject.NULL, is Number -> ""
            else -> rawContainerType.toString().trim()
        }
        val typeName = container.optString("type").trim()
        val containerType = typeName.ifBlank { containerTypeText }
            .ifBlank { containerTypeName(containerTypeNumber).orEmpty() }
            .ifBlank { "Unknown container" }
        val recognized = container.optJSONArray("recognize").stringList() + container.optJSONArray("recognized").stringList()
        val supported = container.optJSONArray("supported").stringList()
        val lower = "$typeName $containerTypeText".lowercase()
        val isWebm = lower.contains("webm")
        val isMatroska = isWebm || lower.contains("matroska") ||
            containerTypeNumber == 17 ||
            recognized.any { it.equals("matroska", true) || it.equals("webm", true) } ||
            supported.any { it.equals("matroska", true) || it.equals("webm", true) }

        val durationNs = props.optLongOrNull("duration")
        val size = props.optLongOrNull("size") ?: fallbackSize

        val tracks = root.optJSONArray("tracks").mapObjects { obj ->
            val trackProps = obj.optJSONObject("properties") ?: JSONObject()
            val rawMap = LinkedHashMap<String, Any?>()
            val displayMap = LinkedHashMap<String, String>()
            val keys = trackProps.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = trackProps.opt(key)
                rawMap[key] = when (value) {
                    is JSONObject, is JSONArray -> value.toString()
                    JSONObject.NULL -> null
                    else -> value
                }
                val text = value?.toString()?.takeIf { it.isNotBlank() && it != "null" } ?: continue
                displayMap[key] = text
            }
            val codec = obj.optString("codec")
            TrackInfo(
                id = obj.optInt("id"),
                type = normalizeType(obj.optString("type")),
                codec = codec,
                codecName = friendlyCodecName(obj.optString("type"), codec),
                name = trackProps.optString("track_name").takeIf { it.isNotBlank() },
                language = trackProps.optString("language").takeIf { it.isNotBlank() },
                languageIetf = trackProps.optString("language_ietf").takeIf { it.isNotBlank() },
                defaultTrack = trackProps.optBooleanLoose("default_track"),
                forcedTrack = trackProps.optBooleanLoose("forced_track"),
                properties = displayMap,
                rawProperties = rawMap,
            )
        }

        val attachments = root.optJSONArray("attachments").mapObjects { obj ->
            val aProps = obj.optJSONObject("properties") ?: JSONObject()
            val id = obj.optInt("id")
            AttachmentInfo(
                id = id,
                // mkvmerge -J uses the same 0-based ID for attachments as --identify does, but
                // older files may disagree. ToolEngine overrides this with the plain-identify value.
                extractId = id,
                fileName = obj.optString("file_name").ifBlank { "attachment-$id" },
                sizeBytes = obj.optLong("size"),
                contentType = obj.optString("content_type").ifBlank { "application/octet-stream" },
                description = obj.optString("description"),
                uid = aProps.optLongOrNull("uid"),
            )
        }

        val chapters = root.optJSONArray("chapters").mapObjects { obj ->
            val tags = obj.optJSONObject("tags")
            val title = tags?.optString("title")?.takeIf { it.isNotBlank() }
                ?: obj.optString("title").takeIf { it.isNotBlank() }
                ?: "Chapter"
            ChapterInfo(
                id = obj.optInt("id"),
                startMs = maxOf(0L, (obj.optLongOrNull("start") ?: 0L) / 1_000_000L),
                endMs = obj.optLongOrNull("end")?.let { maxOf(0L, it / 1_000_000L) },
                title = title,
            )
        }

        return Identification(
            fileName = root.optString("file_name").takeIf { it.isNotBlank() } ?: fallbackFileName,
            containerType = containerType,
            isMatroska = isMatroska,
            isWebm = isWebm,
            durationMs = durationNs?.let { maxOf(0L, it / 1_000_000L) },
            sizeBytes = size,
            title = props.optString("title").takeIf { it.isNotBlank() }
                ?: props.optString("segment_title").takeIf { it.isNotBlank() },
            muxingApp = props.optString("muxing_application").takeIf { it.isNotBlank() },
            writingApp = props.optString("writing_application").takeIf { it.isNotBlank() },
            dateUtc = props.optString("date_utc").takeIf { it.isNotBlank() },
            tracks = tracks,
            attachments = attachments,
            chapters = chapters,
            errors = root.optJSONArray("errors").stringList(),
            warnings = root.optJSONArray("warnings").stringList(),
            rawJson = jsonText,
        )
    }

    /** mkvinfo or mkvmerge sometimes writes a UTF-8 BOM or leading log lines before the JSON object. */
    fun extractJsonObject(output: String): String? {
        val start = output.indexOf('{')
        val end = output.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return output.substring(start, end + 1)
    }

    private fun containerTypeName(number: Int?): String? = when (number) {
        17 -> "Matroska"
        else -> null
    }

    private fun normalizeType(raw: String): String = when (raw.lowercase()) {
        "subtitle", "subtitles" -> "subtitles"
        "button", "buttons" -> "buttons"
        else -> raw.lowercase()
    }

    fun friendlyCodecName(type: String, codec: String): String {
        val upper = codec.uppercase()
        return when {
            upper.startsWith("V_MPEG4/ISO/AVC") -> "H.264 / AVC"
            upper.startsWith("V_MPEGH/ISO/HEVC") -> "H.265 / HEVC"
            upper.startsWith("V_AV1") -> "AV1"
            upper.startsWith("V_VP9") -> "VP9"
            upper.startsWith("V_VP8") -> "VP8"
            upper.startsWith("V_MPEG4/ISO/") -> "MPEG-4 Visual"
            upper.startsWith("V_MPEG2") -> "MPEG-2 Video"
            upper.startsWith("V_MPEG1") -> "MPEG-1 Video"
            upper.startsWith("V_MS/VFW/FOURCC") -> "VfW video"
            upper.startsWith("V_REAL") -> "RealVideo"
            upper.startsWith("V_QUICKTIME") -> "QuickTime video"
            upper.startsWith("V_THEORA") -> "Theora"
            upper.startsWith("V_PRORES") -> "ProRes"
            upper.startsWith("V_UNCOMPRESSED") -> "Uncompressed video"
            upper == "A_AAC" || upper.startsWith("A_AAC/") -> "AAC"
            upper.startsWith("A_AC3") -> "AC-3"
            upper.startsWith("A_EAC3") -> "E-AC-3"
            upper.startsWith("A_DTS") -> "DTS"
            upper.startsWith("A_TRUEHD") -> "TrueHD"
            upper.startsWith("A_MLP") -> "MLP"
            upper.startsWith("A_FLAC") -> "FLAC"
            upper.startsWith("A_OPUS") -> "Opus"
            upper.startsWith("A_VORBIS") -> "Vorbis"
            upper.startsWith("A_MPEG/L3") -> "MP3"
            upper.startsWith("A_MPEG/L2") -> "MP2"
            upper.startsWith("A_MPEG/L1") -> "MP1"
            upper.startsWith("A_PCM") -> "PCM"
            upper.startsWith("A_ALAC") -> "ALAC"
            upper.startsWith("A_WAVPACK") -> "WavPack"
            upper.startsWith("A_TTA") -> "TTA"
            upper.startsWith("S_TEXT/UTF8") -> "SubRip (SRT)"
            upper.startsWith("S_TEXT/ASS") || upper.startsWith("S_TEXT/SSA") -> "ASS / SSA"
            upper.startsWith("S_TEXT/WEBVTT") -> "WebVTT"
            upper.startsWith("S_TEXT/") -> "Text subtitle"
            upper.startsWith("S_HDMV/PGS") -> "PGS (image)"
            upper.startsWith("S_VOBSUB") -> "VobSub (image)"
            upper.startsWith("S_DVBSUB") -> "DVB (image)"
            upper.startsWith("S_HDMV/TEXTST") -> "TextST"
            upper.startsWith("S_KATE") -> "Kate"
            upper.startsWith("S_IMAGE/") -> "Image subtitle"
            upper.startsWith("B_") -> "DVD button"
            type.equals("subtitles", true) -> codec.ifBlank { "Subtitle" }
            type.equals("audio", true) -> codec.ifBlank { "Audio" }
            type.equals("video", true) -> codec.ifBlank { "Video" }
            else -> codec.ifBlank { "Unknown" }
        }
    }

    fun defaultExtension(type: String, codec: String): String {
        val upper = codec.uppercase()
        return when {
            type == "video" -> when {
                upper.startsWith("V_MPEG4/ISO/AVC") -> "h264"
                upper.startsWith("V_MPEGH/ISO/HEVC") -> "h265"
                upper.startsWith("V_MPEG4/ISO/") -> "m4v"
                upper.startsWith("V_MPEG2") -> "m2v"
                upper.startsWith("V_MPEG1") -> "m1v"
                upper.startsWith("V_VP8") || upper.startsWith("V_VP9") || upper.startsWith("V_AV1") -> "ivf"
                upper.startsWith("V_THEORA") -> "ogv"
                upper.startsWith("V_PRORES") -> "mov"
                else -> "bin"
            }
            type == "audio" -> when {
                upper.startsWith("A_AAC") -> "aac"
                upper.startsWith("A_AC3") -> "ac3"
                upper.startsWith("A_EAC3") -> "eac3"
                upper.startsWith("A_DTS") -> "dts"
                upper.startsWith("A_TRUEHD") || upper.startsWith("A_MLP") -> "thd"
                upper.startsWith("A_FLAC") -> "flac"
                upper.startsWith("A_OPUS") -> "opus"
                upper.startsWith("A_VORBIS") -> "ogg"
                upper.startsWith("A_MPEG/L3") -> "mp3"
                upper.startsWith("A_MPEG/L2") -> "mp2"
                upper.startsWith("A_PCM") -> "pcm"
                upper.startsWith("A_ALAC") -> "caf"
                upper.startsWith("A_WAVPACK") -> "wv"
                else -> "bin"
            }
            type == "subtitles" -> when {
                upper.startsWith("S_TEXT/UTF8") -> "srt"
                upper.startsWith("S_TEXT/ASS") || upper.startsWith("S_TEXT/SSA") -> "ass"
                upper.startsWith("S_TEXT/WEBVTT") -> "vtt"
                upper.startsWith("S_HDMV/PGS") -> "sup"
                upper.startsWith("S_VOBSUB") -> "sub"
                upper.startsWith("S_DVBSUB") -> "sub"
                upper.startsWith("S_TEXT/") -> "txt"
                else -> "bin"
            }
            else -> "bin"
        }
    }

    private fun JSONArray?.stringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { index ->
            optString(index).takeIf { it.isNotBlank() }
        }
    }

    private fun <T> JSONArray?.mapObjects(transform: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        val result = ArrayList<T>(length())
        for (index in 0 until length()) {
            optJSONObject(index)?.let { result.add(transform(it)) }
        }
        return result
    }

    private fun JSONObject.optLongOrNull(key: String): Long? {
        if (!has(key) || isNull(key)) return null
        return when (val value = opt(key)) {
            is Number -> value.toLong()
            is String -> value.toLongOrNull() ?: value.toDoubleOrNull()?.toLong()
            else -> null
        }
    }

    private fun JSONObject.optBooleanLoose(key: String): Boolean {
        if (!has(key) || isNull(key)) return false
        return when (val value = opt(key)) {
            is Boolean -> value
            is Number -> value.toInt() != 0
            is String -> value.equals("true", true) || value == "1"
            else -> false
        }
    }
}
