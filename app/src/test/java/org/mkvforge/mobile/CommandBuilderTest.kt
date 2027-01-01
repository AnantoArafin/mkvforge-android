// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mkvforge.mobile.engine.AttachmentInfo
import org.mkvforge.mobile.engine.CommandBuilder
import org.mkvforge.mobile.engine.Identification
import org.mkvforge.mobile.engine.TrackInfo
import org.mkvforge.mobile.model.AppendMode
import org.mkvforge.mobile.model.AttachmentDraft
import org.mkvforge.mobile.model.ChapterDraft
import org.mkvforge.mobile.model.ContainerFormat
import org.mkvforge.mobile.model.EditDraft
import org.mkvforge.mobile.model.ExportFormat
import org.mkvforge.mobile.model.ExtraFileDraft
import org.mkvforge.mobile.model.MuxDraft
import org.mkvforge.mobile.model.SourceDraft
import org.mkvforge.mobile.model.SplitMode
import org.mkvforge.mobile.model.TrackDraft
import org.mkvforge.mobile.model.TrackEditDraft
import org.mkvforge.mobile.model.TrackRef
import org.mkvforge.mobile.model.buildChaptersXml
import org.mkvforge.mobile.model.formatChapterTimestamp
import org.mkvforge.mobile.model.parseTimeToMs
import org.mkvforge.mobile.model.sanitizeFileName

class CommandBuilderTest {

    private fun track(id: Int, type: String, codec: String, codecName: String = codec) = TrackInfo(
        id = id,
        type = type,
        codec = codec,
        codecName = codecName,
        name = null,
        language = null,
        languageIetf = null,
        defaultTrack = false,
        forcedTrack = false,
        properties = emptyMap(),
        rawProperties = emptyMap(),
    )

    private fun info(
        tracks: List<TrackInfo> = emptyList(),
        attachments: List<AttachmentInfo> = emptyList(),
    ) = Identification(
        fileName = "source.mkv",
        containerType = "Matroska version 4",
        isMatroska = true,
        isWebm = false,
        durationMs = 60_000,
        sizeBytes = 1_000_000,
        title = null,
        muxingApp = null,
        writingApp = null,
        dateUtc = null,
        tracks = tracks,
        attachments = attachments,
        chapters = emptyList(),
        errors = emptyList(),
        warnings = emptyList(),
        rawJson = "{}",
    )

    @Test
    fun muxCommandUsesSelectorsTrackOptionsAndGlobalFlags() {
        val source = SourceDraft(
            id = "s1",
            path = "/staging/a.mkv",
            name = "a.mkv",
            sizeBytes = 10,
            info = info(listOf(track(0, "video", "V_AV1", "AV1"), track(1, "audio", "A_AAC", "AAC"), track(2, "subtitles", "S_TEXT/UTF8", "SubRip (SRT)"))),
            tracks = listOf(
                TrackDraft(0, "video", "V_AV1", "AV1", included = true),
                TrackDraft(1, "audio", "A_AAC", "AAC", included = false),
                TrackDraft(2, "subtitles", "S_TEXT/UTF8", "SubRip (SRT)", included = true, name = "English SDH", language = "ger", defaultFlag = true, forcedFlag = true),
            ),
        )
        val draft = MuxDraft(
            sources = listOf(source),
            format = ContainerFormat.MKV,
            autoFormat = false,
            outputName = "Film",
            title = "My Film",
            attachments = listOf(AttachmentDraft("a", "/staging/cover.jpg", "cover.jpg", 5)),
            keepSourceAttachments = false,
            splitMode = SplitMode.Size,
            splitValue = "700",
            extraArgs = "--clusters-in-meta-seek",
        )

        val args = CommandBuilder.buildMuxCommand(draft, "/out/Film.mkv")

        assertEquals("--output", args[0])
        assertEquals("/out/Film.mkv", args[1])
        assertTrue(args.containsAll(listOf("--title", "My Film")))
        assertTrue(args.containsAll(listOf("--attach-file", "/staging/cover.jpg")))
        assertTrue(args.containsAll(listOf("--split", "size:700m")))
        assertTrue(args.contains("--clusters-in-meta-seek"))
        assertTrue(args.contains("--no-audio"))
        assertFalse(args.contains("--video-tracks"))
        assertFalse(args.contains("--subtitle-tracks"))
        assertTrue(args.contains("--no-attachments"))
        assertFalse(args.contains("--no-chapters"))
        assertFalse(args.contains("--no-global-tags"))
        assertTrue(args.containsAll(listOf("--track-name", "2:English SDH")))
        assertTrue(args.containsAll(listOf("--language", "2:ger")))
        assertTrue(args.containsAll(listOf("--default-track-flag", "2:1")))
        assertTrue(args.containsAll(listOf("--forced-display-flag", "2:1")))
        assertEquals("/staging/a.mkv", args.last())
    }

    @Test
    fun muxCommandAppendsFilesAndWritesTrackTimingOptions() {
        val first = SourceDraft(
            id = "s1",
            path = "/staging/part1.mkv",
            name = "part1.mkv",
            sizeBytes = 10,
            info = info(listOf(track(0, "video", "V_AV1", "AV1"), track(1, "audio", "A_AAC", "AAC"))),
            tracks = listOf(
                TrackDraft(
                    0, "video", "V_AV1", "AV1",
                    delayMs = "250",
                    stretch = "25/24",
                    defaultDuration = "24000/1001",
                    fixBitstreamTiming = true,
                    timestampsFile = ExtraFileDraft("/staging/ts.txt", "ts.txt"),
                ),
                TrackDraft(1, "audio", "A_AAC", "AAC", delayMs = "-120"),
            ),
        )
        val second = SourceDraft(
            id = "s2",
            path = "/staging/part2.mkv",
            name = "part2.mkv",
            sizeBytes = 10,
            info = info(listOf(track(0, "video", "V_AV1", "AV1"))),
            tracks = listOf(TrackDraft(0, "video", "V_AV1", "AV1", included = false)),
        )
        val draft = MuxDraft(
            sources = listOf(first, second.copy(appendToPrevious = true)),
            outputName = "joined",
            appendMode = AppendMode.Track,
        )

        val args = CommandBuilder.buildMuxCommand(draft, "/out/joined.mkv")

        assertTrue(args.containsAll(listOf("--append-mode", "track")))
        val plusIndex = args.indexOf("+")
        assertTrue(plusIndex > 0)
        assertEquals("/staging/part1.mkv", args[plusIndex - 1])
        assertEquals("/staging/part2.mkv", args[plusIndex + 1])
        assertTrue(args.containsAll(listOf("--sync", "0:250,25/24")))
        assertTrue(args.containsAll(listOf("--sync", "1:-120")))
        assertTrue(args.containsAll(listOf("--timestamps", "0:/staging/ts.txt")))
        assertTrue(args.containsAll(listOf("--default-duration", "0:24000/1001fps")))
        assertTrue(args.containsAll(listOf("--fix-bitstream-timing-information", "0:1")))
        assertEquals(1, args.count { it == "+" })
        assertNull(draft.validationError())
        val preview = CommandBuilder.previewMuxCommand(draft, "Downloads")
        assertTrue(preview.contains(" part1.mkv + part2.mkv"))

        val badStretch = draft.copy(
            sources = listOf(first.copy(tracks = listOf(first.tracks[0].copy(stretch = "25/0"), first.tracks[1])), second.copy(appendToPrevious = true)),
        )
        assertTrue(badStretch.validationError() != null)
    }

    @Test
    fun muxPreviewUsesReadableNamesAndWebmSwitch() {
        val source = SourceDraft(
            id = "s1",
            path = "/staging/a.mkv",
            name = "a.mkv",
            sizeBytes = 10,
            info = info(listOf(track(0, "video", "V_VP9", "VP9"))),
            tracks = listOf(TrackDraft(0, "video", "V_VP9", "VP9")),
        )
        val draft = MuxDraft(sources = listOf(source), format = ContainerFormat.WEBM, autoFormat = false, outputName = "clip")
        val preview = CommandBuilder.previewMuxCommand(draft, "Downloads")
        assertTrue(preview.startsWith("mkvmerge --output Downloads/clip.webm --webm "))
        assertTrue(preview.endsWith(" a.mkv"))
    }

    @Test
    fun validationRejectsWebmWithIncompatibleCodecAndBadSplit() {
        val source = SourceDraft(
            id = "s1",
            path = "/a.mkv",
            name = "a.mkv",
            sizeBytes = 1,
            info = info(listOf(track(0, "audio", "A_AAC", "AAC"))),
            tracks = listOf(TrackDraft(0, "audio", "A_AAC", "AAC")),
        )
        val webm = MuxDraft(sources = listOf(source), format = ContainerFormat.WEBM, autoFormat = false, outputName = "clip")
        assertTrue(webm.validationError()!!.contains("WebM"))
        val opusSource = source.copy(info = info(listOf(track(0, "audio", "A_OPUS", "Opus"))), tracks = listOf(TrackDraft(0, "audio", "A_OPUS", "Opus")))
        val badSplit = MuxDraft(sources = listOf(opusSource), format = ContainerFormat.WEBM, autoFormat = false, outputName = "clip", splitMode = SplitMode.Duration, splitValue = "0")
        assertTrue(badSplit.validationError()!!.contains("duration"))
        assertNull(MuxDraft(sources = listOf(opusSource), format = ContainerFormat.WEBM, autoFormat = false, outputName = "clip").validationError())
    }

    @Test
    fun autoFormatFollowsKeptTracksLikeMkvmerge() {
        val video = TrackDraft(0, "video", "V_MPEG4/ISO/AVC", "H.264 / AVC")
        val audio = TrackDraft(1, "audio", "A_AAC", "AAC")
        val subs = TrackDraft(2, "subtitles", "S_TEXT/UTF8", "SubRip (SRT)")
        fun draft(vararg tracks: TrackDraft) = MuxDraft(
            sources = listOf(
                SourceDraft(
                    id = "s1", path = "/a.mkv", name = "a.mkv", sizeBytes = 1,
                    info = info(tracks.map { track(it.trackId, it.type, it.codec, it.codecName) }),
                    tracks = tracks.toList(),
                ),
            ),
            outputName = "out",
        )
        val all = draft(video, audio, subs)
        assertEquals(ContainerFormat.MKV, all.resolvedContainer)
        assertEquals("out.mkv", all.outputFileName)
        // Drop the video: Auto picks MKA.
        val audioOnly = draft(video.copy(included = false), audio, subs.copy(included = false))
        assertEquals(ContainerFormat.MKA, audioOnly.resolvedContainer)
        assertEquals("out.mka", audioOnly.outputFileName)
        // Drop video and audio: only subtitles remain, so Auto picks MKS.
        val subsOnly = draft(video.copy(included = false), audio.copy(included = false), subs)
        assertEquals(ContainerFormat.MKS, subsOnly.resolvedContainer)
        assertEquals("out.mks", subsOnly.outputFileName)
        assertNull(subsOnly.validationError())
        // No kept tracks: no auto container and a clear validation error.
        val none = draft(video.copy(included = false), audio.copy(included = false), subs.copy(included = false))
        assertNull(none.autoContainer())
        assertTrue(none.validationError()!!.contains("Enable at least one track"))
        // An extension left in the output name must not lock Auto to MKV.
        val namedMkv = draft(video.copy(included = false), audio, subs.copy(included = false)).copy(outputName = "Show.mkv")
        assertEquals(ContainerFormat.MKA, namedMkv.resolvedContainer)
        assertEquals("Show.mka", namedMkv.outputFileName)
    }

    @Test
    fun explicitFfmpegFormatAndSplittingIsRejected() {
        val audio = TrackDraft(1, "audio", "A_AAC", "AAC")
        val source = SourceDraft(
            id = "s1", path = "/a.mkv", name = "a.mkv", sizeBytes = 1,
            info = info(listOf(track(1, "audio", "A_AAC", "AAC"))),
            tracks = listOf(audio),
        )
        val mp4 = MuxDraft(sources = listOf(source), outputName = "clip", exportFormat = ExportFormat.MP4)
        assertEquals(ExportFormat.MP4, mp4.finalExportFormat)
        assertTrue(mp4.needsFfmpeg)
        assertEquals("clip.mp4", mp4.outputFileName)
        assertEquals(ContainerFormat.MKA, mp4.resolvedContainer)
        assertNull(mp4.validationError())
        val badSplit = mp4.copy(splitMode = SplitMode.Size, splitValue = "700")
        assertTrue(badSplit.validationError()!!.contains("Splitting"))
        val explicitWebm = MuxDraft(sources = listOf(source), outputName = "clip", exportFormat = ExportFormat.WEBM)
        assertEquals(ContainerFormat.WEBM, explicitWebm.resolvedContainer)
        assertFalse(explicitWebm.needsFfmpeg)
        assertEquals("clip.webm", explicitWebm.outputFileName)
    }

    @Test
    fun ffmpegReadsSourceDirectlyOnlyWhenNothingIsEdited() {
        val audio = TrackDraft(1, "audio", "A_AAC", "AAC")
        val source = SourceDraft(
            id = "s1", path = "/a.mkv", name = "a.mkv", sizeBytes = 1,
            info = info(listOf(track(1, "audio", "A_AAC", "AAC"))),
            tracks = listOf(audio),
        )
        val plain = MuxDraft(sources = listOf(source), outputName = "clip", exportFormat = ExportFormat.MP4)
        assertTrue(plain.canConvertDirectly)
        assertFalse(plain.copy(exportFormat = ExportFormat.MKV).canConvertDirectly)
        assertFalse(plain.copy(title = "Title").canConvertDirectly)
        assertFalse(plain.copy(sources = listOf(source.copy(tracks = listOf(audio.copy(name = "English"))))).canConvertDirectly)
        assertFalse(plain.copy(sources = listOf(source.copy(tracks = listOf(audio.copy(included = false))))).canConvertDirectly)
        assertFalse(plain.copy(sources = listOf(source, source.copy(id = "s2"))).canConvertDirectly)
    }

    @Test
    fun ffmpegArgsUseStreamCopyAndMovTextForSubtitles() {
        val mp4 = CommandBuilder.buildFfmpegArgs("in.mkv", "out.mp4", ExportFormat.MP4, hasSubtitles = true)
        assertTrue(mp4.containsAll(listOf("-i", "in.mkv", "-c", "copy", "-c:s", "mov_text", "-movflags", "+faststart")))
        assertEquals("out.mp4", mp4.last())
        val audioOnly = CommandBuilder.buildFfmpegArgs("in.mkv", "out.m4a", ExportFormat.M4A, hasSubtitles = false)
        assertTrue(audioOnly.containsAll(listOf("-vn", "-sn", "-c:a", "copy")))
        assertFalse(audioOnly.contains("mov_text"))
        val ogg = CommandBuilder.buildFfmpegArgs("in.mkv", "out.ogg", ExportFormat.OGG, hasSubtitles = false)
        assertTrue(ogg.containsAll(listOf("-vn", "-sn", "-map", "0:a:0", "-c:a", "copy")))
    }

    @Test
    fun trackOrderIsWrittenAsMkvmergeTrackOrder() {
        val first = track(0, "video", "V_AV1", "AV1")
        val second = track(1, "audio", "A_AAC", "AAC")
        val source = SourceDraft(
            id = "s1", path = "/a.mkv", name = "a.mkv", sizeBytes = 1,
            info = info(listOf(first, second)),
            tracks = listOf(
                TrackDraft(0, "video", "V_AV1", "AV1"),
                TrackDraft(1, "audio", "A_AAC", "AAC"),
            ),
        )
        val reordered = MuxDraft(
            sources = listOf(source),
            outputName = "out",
            trackOrder = listOf(TrackRef("s1", 1), TrackRef("s1", 0)),
        )
        val args = CommandBuilder.buildMuxCommand(reordered, "/out/out.mkv")
        val index = args.indexOf("--track-order")
        assertTrue(index >= 0)
        assertEquals("0:1,0:0", args[index + 1])
        // Default order keeps the source order.
        val natural = CommandBuilder.buildMuxCommand(reordered.copy(trackOrder = emptyList()), "/out/out.mkv")
        assertEquals("0:0,0:1", natural[natural.indexOf("--track-order") + 1])
    }

    @Test
    fun generatedChapterXmlReplacesChaptersAndDirtyEmptyDropsThem() {
        val source = SourceDraft(
            id = "s1", path = "/a.mkv", name = "a.mkv", sizeBytes = 1,
            info = info(listOf(track(0, "video", "V_AV1", "AV1"))),
            tracks = listOf(TrackDraft(0, "video", "V_AV1", "AV1")),
        )
        val draft = MuxDraft(sources = listOf(source), outputName = "out", chaptersDirty = true)
        val withXml = CommandBuilder.buildMuxCommand(draft, "/out/out.mkv", chaptersXmlToken = "__CHAPTERS_XML__")
        assertTrue(withXml.containsAll(listOf("--chapters", "__CHAPTERS_XML__")))
        val dropped = CommandBuilder.buildMuxCommand(draft, "/out/out.mkv", dropChapters = true)
        assertTrue(dropped.contains("--no-chapters"))
    }

    @Test
    fun tokenizeArgsHandlesQuotesAndEscapes() {
        assertEquals(listOf("--title", "My Film", "--track-name", "0:John's cut", ""), CommandBuilder.tokenizeArgs("--title \"My Film\" --track-name '0:John'\\''s cut' \"\""))
        assertEquals(emptyList<String>(), CommandBuilder.tokenizeArgs("   "))
    }

    @Test
    fun extractPlanUsesCorrectExtensionsAndAttachmentIds() {
        val tracks = listOf(
            track(0, "video", "V_MPEG4/ISO/AVC", "H.264 / AVC"),
            track(1, "audio", "A_AAC", "AAC"),
            track(2, "subtitles", "S_TEXT/UTF8", "SubRip (SRT)"),
        )
        val attachments = listOf(AttachmentInfo(id = 0, extractId = 1, fileName = "cover.jpg", sizeBytes = 100, contentType = "image/jpeg", description = "", uid = 9))
        val information = info(tracks, attachments)
        val plan = CommandBuilder.planExtraction(
            info = information,
            baseName = "Film.mkv",
            selectedTrackIds = setOf(0, 2),
            selectedTimestampIds = setOf(1),
            selectedAttachmentIds = setOf(0),
            wantChapters = true,
            wantTags = true,
        )
        assertEquals(
            listOf(
                CommandBuilder.ExtractMode.Tracks,
                CommandBuilder.ExtractMode.Tracks,
                CommandBuilder.ExtractMode.Timestamps,
                CommandBuilder.ExtractMode.Attachments,
                CommandBuilder.ExtractMode.Chapters,
                CommandBuilder.ExtractMode.Tags,
            ),
            plan.map { it.mode },
        )
        assertEquals("Film - Track 1 (H.264 _ AVC).h264", plan[0].displayName)
        assertEquals("Film - Track 3 (SubRip (SRT)).srt", plan[1].displayName)
        assertEquals(1, plan[3].sourceId)
        assertEquals("cover.jpg", plan[3].displayName)

        val args = CommandBuilder.buildExtractCommand("/staging/Film.mkv", plan, outputDir = "__JOB_DIR__")
        assertEquals(
            listOf(
                "/staging/Film.mkv",
                "tracks",
                "0:__JOB_DIR__/Film - Track 1 (H.264 _ AVC).h264",
                "2:__JOB_DIR__/Film - Track 3 (SubRip (SRT)).srt",
                "timestamps_v2",
                "1:__JOB_DIR__/Film - Track 2 timestamps.txt",
                "attachments",
                "1:__JOB_DIR__/cover.jpg",
                "chapters",
                "__JOB_DIR__/Film - Chapters.xml",
                "tags",
                "__JOB_DIR__/Film - Tags.xml",
            ),
            args,
        )
    }

    @Test
    fun propEditCommandSetsDeletesAndReplacesChapters() {
        val changedTrack = TrackEditDraft(
            trackId = 0,
            type = "video",
            codecName = "H.264 / AVC",
            name = "",
            language = "eng",
            defaultFlag = false,
            forcedFlag = true,
            originalName = "Old",
            originalLanguage = "jpn",
            originalDefault = true,
            originalForced = false,
        )
        val unchangedTrack = TrackEditDraft(
            trackId = 1,
            type = "audio",
            codecName = "AAC",
            name = "",
            language = "eng",
            defaultFlag = false,
            forcedFlag = false,
            originalName = "",
            originalLanguage = "eng",
            originalDefault = false,
            originalForced = false,
        )
        assertFalse(unchangedTrack.changed)
        val draft = EditDraft(
            sourcePath = "/staging/a.mkv",
            sourceName = "a.mkv",
            info = info().copy(title = "Original title"),
            title = "New title",
            tracks = listOf(changedTrack, unchangedTrack),
            chapters = emptyList(),
            chaptersDirty = true,
        )
        val args = CommandBuilder.buildPropEditCommand(draft, chaptersXmlPath = "chapters.xml")
        assertEquals(
            listOf(
                "/staging/a.mkv",
                "--edit", "info", "--set", "title=New title",
                "--edit", "track:1", "--delete", "name", "--set", "language=eng", "--set", "flag-default=0", "--set", "flag-forced=1",
                "--chapters", "chapters.xml",
            ),
            args,
        )
        assertTrue(draft.hasChanges)

        val removeArgs = CommandBuilder.buildPropEditCommand(
            draft.copy(title = ""),
            chaptersXmlPath = "",
            extraArgs = "--delete-attachment =1",
        )
        assertEquals(
            listOf(
                "/staging/a.mkv",
                "--edit", "info", "--delete", "title",
                "--edit", "track:1", "--delete", "name", "--set", "language=eng", "--set", "flag-default=0", "--set", "flag-forced=1",
                "--chapters", "",
                "--delete-attachment", "=1",
            ),
            removeArgs,
        )
    }

    @Test
    fun chapterXmlEscapesTextAndFormatsTimes() {
        val xml = buildChaptersXml(listOf(ChapterDraft(0L, 65_500L, "Rock & Roll <3")))
        assertTrue(xml.contains("<ChapterTimeStart>00:00:00.000000000</ChapterTimeStart>"))
        assertTrue(xml.contains("<ChapterTimeEnd>00:01:05.500000000</ChapterTimeEnd>"))
        assertTrue(xml.contains("<ChapterString>Rock &amp; Roll &lt;3</ChapterString>"))
        assertTrue(xml.contains("<EditionEntry>"))
    }

    @Test
    fun timeParsingAndFormattingRoundTrip() {
        assertEquals(65_500L, parseTimeToMs("00:01:05.500"))
        assertEquals(65_500L, parseTimeToMs("01:05.500"))
        assertEquals(90_000L, parseTimeToMs("90"))
        assertNull(parseTimeToMs("abc"))
        assertNull(parseTimeToMs("00:01:60"))
        assertEquals("00:01:05.500", formatChapterTimestamp(65_500))
        assertEquals("my_movie.mkv", sanitizeFileName("my/movie.mkv"))
    }
}
