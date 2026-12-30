// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.engine

import org.mkvforge.mobile.model.AttachmentDraft
import org.mkvforge.mobile.model.ContainerFormat
import org.mkvforge.mobile.model.EditDraft
import org.mkvforge.mobile.model.ExportFormat
import org.mkvforge.mobile.model.ExtraFileDraft
import org.mkvforge.mobile.model.MuxDraft
import org.mkvforge.mobile.model.SourceDraft
import org.mkvforge.mobile.model.SplitMode
import org.mkvforge.mobile.model.TrackDraft
import org.mkvforge.mobile.model.TrackRef
import org.mkvforge.mobile.model.sanitizeFileName
import kotlin.math.roundToLong

/**
 * Pure builders for the mkvmerge, mkvextract and mkvpropedit command lines.
 * Paths are passed in separately so the same builder drives both the readable command preview
 * and the real native process invocation.
 */
object CommandBuilder {

    const val MKVMERGE = "mkvmerge"
    const val MKVEXTRACT = "mkvextract"
    const val MKVPROPEDIT = "mkvpropedit"
    const val MKVINFO = "mkvinfo"
    const val FFMPEG = "ffmpeg"

    // -----------------------------------------------------------------------------------------
    // mkvmerge
    // -----------------------------------------------------------------------------------------

    fun buildMuxCommand(
        draft: MuxDraft,
        outputPath: String,
        chaptersXmlToken: String? = null,
        dropChapters: Boolean = false,
    ): List<String> {
        val args = mutableListOf<String>()

        // ---- Global output options ----
        args += "--output"
        args += outputPath
        draft.title.trim().takeIf { it.isNotEmpty() }?.let {
            args += "--title"
            args += it
        }
        if (dropChapters) {
            args += "--no-chapters"
        } else {
            when {
                chaptersXmlToken != null -> {
                    args += "--chapters"
                    args += chaptersXmlToken
                }
                draft.chapterFile != null -> {
                    args += "--chapters"
                    args += draft.chapterFile.path
                }
            }
        }
        draft.tagsFile?.let {
            args += "--global-tags"
            args += it.path
        }
        for (attachment in draft.attachments) {
            args += "--attach-file"
            args += attachment.path
        }
        if (draft.resolvedContainer == ContainerFormat.WEBM) args += "--webm"

        if (draft.hasAppend) {
            draft.appendMode.cli?.let {
                args += "--append-mode"
                args += it
            }
        }

        when (draft.splitMode) {
            SplitMode.None -> Unit
            SplitMode.Size -> {
                val megabytes = draft.splitValue.trim().toDoubleOrNull() ?: 0.0
                if (megabytes > 0) args += "--split"
                if (megabytes > 0) args += "size:${formatNumber(megabytes)}m"
            }
            SplitMode.Duration -> {
                val seconds = draft.splitValue.trim().toDoubleOrNull() ?: 0.0
                if (seconds > 0) args += "--split"
                if (seconds > 0) args += "duration:${formatNumber(seconds)}s"
            }
        }

        // Extra raw arguments are placed among the global options, so power users can add any
        // valid global mkvmerge switch. Per-file options can be added with an extra input.
        args += tokenizeArgs(draft.extraArgs)

        // ---- Output track order ----
        val ready = draft.sources.filter { it.isReady && it.info != null }
        val sourceIndex = ready.withIndex().associate { (index, source) -> source.id to index }
        val included = ready.flatMap { source -> source.tracks.filter { it.included }.map { TrackRef(source.id, it.trackId) } }
        if (included.isNotEmpty()) {
            val ordered = draft.trackOrder.filter { it in included } + included.filterNot { it in draft.trackOrder }
            val spec = ordered.mapNotNull { ref ->
                val index = sourceIndex[ref.sourceId] ?: return@mapNotNull null
                "$index:${ref.trackId}"
            }
            if (spec.isNotEmpty()) {
                args += "--track-order"
                args += spec.joinToString(",")
            }
        }

        // ---- Per append group: options for the first file, then the files joined with '+' ----
        for (group in draft.appendGroups) {
            val lead = group.first()
            appendTrackSelection(args, lead)
            if (!draft.keepSourceAttachments) args += "--no-attachments"
            if (!draft.keepSourceChapters) args += "--no-chapters"
            if (!draft.keepSourceTags) args += "--no-global-tags"
            for (track in lead.tracks) {
                if (!track.included) continue
                if (track.name != track.originalName) {
                    args += "--track-name"
                    args += "${track.trackId}:${track.name.trim()}"
                }
                if (track.language != track.originalLanguage && track.language.isNotBlank()) {
                    args += "--language"
                    args += "${track.trackId}:${track.language.trim()}"
                }
                if (track.defaultFlag != track.originalDefault) {
                    args += "--default-track-flag"
                    args += "${track.trackId}:${if (track.defaultFlag) 1 else 0}"
                }
                if (track.forcedFlag != track.originalForced) {
                    args += "--forced-display-flag"
                    args += "${track.trackId}:${if (track.forcedFlag) 1 else 0}"
                }
                track.syncSpec?.let {
                    args += "--sync"
                    args += "${track.trackId}:$it"
                }
                track.timestampsFile?.let {
                    args += "--timestamps"
                    args += "${track.trackId}:${it.path}"
                }
                track.defaultDurationSpec?.let {
                    args += "--default-duration"
                    args += "${track.trackId}:$it"
                }
                if (track.fixBitstreamTiming) {
                    args += "--fix-bitstream-timing-information"
                    args += "${track.trackId}:1"
                }
            }
            group.forEachIndexed { index, source ->
                if (index > 0) args += "+"
                args += source.path
            }
        }
        return args
    }

    private fun appendTrackSelection(args: MutableList<String>, source: SourceDraft) {
        val groups = listOf(
            Triple("video", "--video-tracks", "--no-video"),
            Triple("audio", "--audio-tracks", "--no-audio"),
            Triple("subtitles", "--subtitle-tracks", "--no-subtitles"),
            Triple("buttons", "--button-tracks", "--no-buttons"),
        )
        for ((type, pickOption, offOption) in groups) {
            val tracks = source.tracks.filter { it.belongsTo(type) }
            if (tracks.isEmpty()) continue
            val selected = tracks.filter { it.included }
            when {
                selected.isEmpty() -> args += offOption
                selected.size < tracks.size -> {
                    args += pickOption
                    args += selected.joinToString(",") { it.trackId.toString() }
                }
                // All tracks of this type are kept: mkvmerge's default, so no switch is needed.
            }
        }
    }

    private fun TrackDraft.belongsTo(type: String): Boolean = when (type) {
        "video" -> this.type == "video"
        "audio" -> this.type == "audio"
        "subtitles" -> this.type == "subtitles" || this.type == "subtitle"
        "buttons" -> this.type == "buttons" || this.type == "button"
        else -> false
    }

    fun previewMuxCommand(draft: MuxDraft, destinationLabel: String): String {
        val outputName = draft.outputFileName
        val previewOutput = "$destinationLabel/$outputName"
        val maps = LinkedHashMap<String, String>()
        maps[outputName] = previewOutput
        maps[previewOutput] = previewOutput
        for (source in draft.sources) maps[source.path] = source.name
        draft.chapterFile?.let { maps[it.path] = it.name }
        draft.tagsFile?.let { maps[it.path] = it.name }
        for (attachment in draft.attachments) maps[attachment.path] = attachment.name
        draft.allTracks.forEach { (_, track) -> track.timestampsFile?.let { maps[it.path] = it.name } }
        // Build against a synthetic output path, then map it to the destination folder label.
        maps["__preview_output__"] = previewOutput
        maps["__preview_chapters__"] = "chapters.xml"
        val args = buildMuxCommand(
            draft = draft,
            outputPath = "__preview_output__",
            chaptersXmlToken = if (draft.chaptersDirty) "__preview_chapters__" else null,
            dropChapters = draft.chaptersDirty && draft.chapterFile == null,
        )
        return formatCommand(MKVMERGE, args, maps)
    }

    // -----------------------------------------------------------------------------------------
    // FFmpeg container conversion (stream copy only)
    // -----------------------------------------------------------------------------------------

    fun hasIncludedSubtitles(draft: MuxDraft): Boolean =
        draft.allTracks.any { it.second.included && it.second.kind == org.mkvforge.mobile.model.TrackKind.Subtitle }

    /**
     * Builds FFmpeg arguments that move the streams of a Matroska file into another container.
     * Streams are copied, so video and audio are never re-encoded. Only text subtitles may be
     * converted (for example to mov_text for MP4).
     */
    fun buildFfmpegArgs(
        inputPath: String,
        outputPath: String,
        format: ExportFormat,
        hasSubtitles: Boolean,
    ): List<String> {
        val args = mutableListOf("-hide_banner", "-nostdin", "-y", "-i", inputPath)
        when (format) {
            ExportFormat.MP4, ExportFormat.MOV -> {
                args += listOf("-map", "0", "-c", "copy")
                if (hasSubtitles) args += listOf("-c:s", "mov_text")
                args += listOf("-movflags", "+faststart")
            }
            ExportFormat.M4A -> args += listOf("-vn", "-sn", "-map", "0:a:0", "-c:a", "copy", "-movflags", "+faststart")
            ExportFormat.OGG -> args += listOf("-vn", "-sn", "-map", "0:a:0", "-c:a", "copy")
            ExportFormat.AVI, ExportFormat.FLV -> args += listOf("-map", "0", "-c", "copy", "-sn")
            ExportFormat.TS -> args += listOf("-map", "0", "-c", "copy")
            else -> args += listOf("-map", "0", "-c", "copy")
        }
        args += outputPath
        return args
    }

    fun previewFfmpegCommand(draft: MuxDraft, destinationLabel: String, muxedName: String = "muxed.mkv"): String {
        val outputName = draft.outputFileName
        val maps = LinkedHashMap<String, String>()
        maps[muxedName] = muxedName
        maps[outputName] = "$destinationLabel/$outputName"
        val args = buildFfmpegArgs(muxedName, outputName, draft.finalExportFormat, hasIncludedSubtitles(draft))
        return formatCommand(FFMPEG, args, maps)
    }

    // -----------------------------------------------------------------------------------------
    // mkvextract
    // -----------------------------------------------------------------------------------------

    enum class ExtractMode(val cli: String) {
        Tracks("tracks"),
        Timestamps("timestamps_v2"),
        Attachments("attachments"),
        Chapters("chapters"),
        Tags("tags"),
    }

    data class ExtractOutput(
        val mode: ExtractMode,
        val sourceId: Int?,
        val displayName: String,
        val mimeType: String,
        val label: String,
    )

    fun planExtraction(
        info: Identification,
        baseName: String,
        selectedTrackIds: Set<Int>,
        selectedTimestampIds: Set<Int>,
        selectedAttachmentIds: Set<Int>, // AttachmentInfo.id values
        wantChapters: Boolean,
        wantTags: Boolean,
    ): List<ExtractOutput> {
        val base = sanitizeFileName(baseName.substringBeforeLast('.', baseName)).ifBlank { "extract" }
        val plans = mutableListOf<ExtractOutput>()
        val usedNames = mutableSetOf<String>()

        fun unique(name: String): String {
            val safe = sanitizeFileName(name)
            if (usedNames.add(safe.lowercase())) return safe
            val dot = safe.lastIndexOf('.')
            val stem = if (dot > 0) safe.substring(0, dot) else safe
            val ext = if (dot > 0) safe.substring(dot) else ""
            var counter = 2
            while (true) {
                val candidate = "$stem ($counter)$ext"
                if (usedNames.add(candidate.lowercase())) return candidate
                counter++
            }
        }

        info.tracks.forEachIndexed { index, track ->
            if (track.id !in selectedTrackIds) return@forEachIndexed
            val ext = IdentificationParser.defaultExtension(track.type, track.codec)
            val ordinal = index + 1
            plans += ExtractOutput(
                mode = ExtractMode.Tracks,
                sourceId = track.id,
                displayName = unique("$base - Track $ordinal (${track.codecName}).$ext"),
                mimeType = "application/octet-stream",
                label = "Track $ordinal · ${track.codecName} (.$ext)",
            )
        }
        info.tracks.forEachIndexed { index, track ->
            if (track.id !in selectedTimestampIds) return@forEachIndexed
            val ordinal = index + 1
            plans += ExtractOutput(
                mode = ExtractMode.Timestamps,
                sourceId = track.id,
                displayName = unique("$base - Track $ordinal timestamps.txt"),
                mimeType = "text/plain",
                label = "Timestamps · Track $ordinal",
            )
        }
        val attachmentsById = info.attachments.associateBy { it.id }
        info.attachments.forEachIndexed { index, attachment ->
            if (attachment.id !in selectedAttachmentIds) return@forEachIndexed
            val name = attachment.fileName.ifBlank { "attachment-${index + 1}" }
            plans += ExtractOutput(
                mode = ExtractMode.Attachments,
                sourceId = attachmentsById[attachment.id]?.extractId ?: attachment.extractId,
                displayName = unique(name),
                mimeType = attachment.contentType,
                label = "Attachment · ${attachment.fileName}",
            )
        }
        if (wantChapters) {
            plans += ExtractOutput(
                mode = ExtractMode.Chapters,
                sourceId = null,
                displayName = unique("$base - Chapters.xml"),
                mimeType = "application/xml",
                label = "Chapters (XML)",
            )
        }
        if (wantTags) {
            plans += ExtractOutput(
                mode = ExtractMode.Tags,
                sourceId = null,
                displayName = unique("$base - Tags.xml"),
                mimeType = "application/xml",
                label = "Tags (XML)",
            )
        }
        return plans
    }

    /**
     * @param outputDir directory for the intermediate extraction files. When null, [displayPaths]
     * is only used to produce a readable preview command.
     */
    fun buildExtractCommand(
        sourcePath: String,
        outputs: List<ExtractOutput>,
        outputDir: String? = null,
    ): List<String> {
        fun target(output: ExtractOutput): String {
            if (outputDir != null) return "$outputDir/${output.displayName}"
            return output.displayName
        }
        val args = mutableListOf(sourcePath)
        var currentMode: ExtractMode? = null
        for (output in outputs) {
            if (output.mode != currentMode) {
                args += output.mode.cli
                currentMode = output.mode
            }
            args += when (output.mode) {
                ExtractMode.Chapters, ExtractMode.Tags -> target(output)
                else -> "${output.sourceId ?: continue}:${target(output)}"
            }
        }
        return args
    }

    fun previewExtractCommand(
        sourcePath: String,
        sourceName: String,
        outputs: List<ExtractOutput>,
        destinationLabel: String,
    ): String {
        val maps = LinkedHashMap<String, String>()
        maps[sourcePath] = sourceName
        for (output in outputs) maps[output.displayName] = "$destinationLabel/${output.displayName}"
        val args = buildExtractCommand(sourcePath, outputs, null)
        return formatCommand(MKVEXTRACT, args, maps)
    }

    // -----------------------------------------------------------------------------------------
    // mkvpropedit
    // -----------------------------------------------------------------------------------------

    /**
     * @param chaptersXmlPath null leaves chapters untouched, an empty string removes all chapters,
     * and any other value replaces chapters with that XML file.
     */
    fun buildPropEditCommand(
        draft: EditDraft,
        chaptersXmlPath: String? = null,
        extraArgs: String = "",
    ): List<String> {
        val args = mutableListOf(draft.sourcePath)

        if (draft.titleChanged) {
            args += "--edit"
            args += "info"
            val newTitle = draft.title.trim()
            if (newTitle.isEmpty()) {
                args += "--delete"
                args += "title"
            } else {
                args += "--set"
                args += "title=$newTitle"
            }
        }

        for (track in draft.tracks) {
            if (!track.changed) continue
            args += "--edit"
            args += "track:${track.trackId + 1}"
            if (track.name != track.originalName) {
                val newName = track.name.trim()
                if (newName.isEmpty()) {
                    args += "--delete"
                    args += "name"
                } else {
                    args += "--set"
                    args += "name=$newName"
                }
            }
            if (track.language != track.originalLanguage) {
                args += "--set"
                args += "language=${track.language.trim().ifBlank { "und" }}"
            }
            if (track.defaultFlag != track.originalDefault) {
                args += "--set"
                args += "flag-default=${if (track.defaultFlag) 1 else 0}"
            }
            if (track.forcedFlag != track.originalForced) {
                args += "--set"
                args += "flag-forced=${if (track.forcedFlag) 1 else 0}"
            }
        }

        if (chaptersXmlPath != null) {
            args += "--chapters"
            args += if (chaptersXmlPath.isEmpty()) "" else chaptersXmlPath
        }

        args += tokenizeArgs(extraArgs)
        return args
    }

    fun previewPropEditCommand(
        draft: EditDraft,
        chaptersXmlPath: String?,
        destinationName: String,
        extraArgs: String = "",
    ): String {
        val maps = LinkedHashMap<String, String>()
        maps[draft.sourcePath] = "${draft.sourceName} (working copy)"
        if (chaptersXmlPath != null && chaptersXmlPath.isNotEmpty()) maps[chaptersXmlPath] = "chapters.xml"
        maps["__xml__"] = "chapters.xml"
        val args = buildPropEditCommand(draft, chaptersXmlPath, extraArgs)
        return formatCommand(MKVPROPEDIT, args, maps)
    }

    // -----------------------------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------------------------

    private fun formatNumber(value: Double): String {
        if (value == value.roundToLong().toDouble()) return value.roundToLong().toString()
        return "%.3f".format(value).trimEnd('0').trimEnd('.')
    }

    /** Splits a user supplied argument line like a POSIX shell, keeping quoted spaces together. */
    fun tokenizeArgs(input: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var quote: Char? = null
        var hasToken = false
        var index = 0
        while (index < input.length) {
            val ch = input[index]
            when {
                quote != null -> {
                    if (ch == quote) {
                        quote = null
                    } else if (ch == '\\' && quote == '"' && index + 1 < input.length) {
                        index++
                        current.append(input[index])
                    } else {
                        current.append(ch)
                    }
                }
                ch == '\'' || ch == '"' -> {
                    quote = ch
                    hasToken = true
                }
                ch == '\\' && index + 1 < input.length -> {
                    index++
                    current.append(input[index])
                    hasToken = true
                }
                ch.isWhitespace() -> {
                    if (hasToken) {
                        result += current.toString()
                        current.clear()
                        hasToken = false
                    }
                }
                else -> {
                    current.append(ch)
                    hasToken = true
                }
            }
            index++
        }
        if (hasToken) result += current.toString()
        return result
    }

    private val SAFE_ARG = Regex("[A-Za-z0-9_@%+=:,./-]+")

    fun quoteArg(arg: String): String {
        if (arg.isEmpty()) return "''"
        if (SAFE_ARG.matches(arg)) return arg
        return "'" + arg.replace("'", "'\\''") + "'"
    }

    fun formatCommand(program: String, args: List<String>, displayPaths: Map<String, String>? = null): String {
        val shown = args.map { displayPaths?.get(it) ?: it }
        return (listOf(program) + shown).joinToString(" ") { quoteArg(it) }
    }
}
