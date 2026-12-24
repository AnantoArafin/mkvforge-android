// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mkvforge.mobile.engine.IdentificationParser
import org.mkvforge.mobile.engine.MediaInfoProbe

class MediaInfoReportTest {

    private val sample = """
        General
        Complete name                            : /data/user/0/org.mkvforge.mobile/files/staging/abc_Movie.mkv
        Format                                   : Matroska
        Format version                           : Version 4
        File size                                : 1.23 GiB
        Duration                                 : 1 h 2 min
        Overall bit rate                         : 3 456 kb/s
        Writing application                      : mkvmerge v104.0 ('') 64-bit
        Writing library                          : libebml v1.4.7 + libmatroska v1.7.2

        Video
        ID                                       : 1
        Format                                   : AVC
        Format/Info                              : Advanced Video Codec
        Format profile                           : High@L4.1
        Format settings                          : CABAC / 4 Ref Frames
        Format settings, Reference frames        : 4 frames
        Width                                    : 1 920 pixels
        Height                                   : 1 080 pixels
        Frame rate                               : 23.976 FPS
        Language                                 : English
        Default                                  : Yes
        Forced                                   : No

        Audio #1
        ID                                       : 2
        Format                                   : AAC LC
        Channels                                 : 2 channels
        Sampling rate                            : 48.0 kHz
        Language                                 : Japanese
        Default                                  : Yes

        Audio #2
        ID                                       : 3
        Format                                   : AC-3
        Channels                                 : 6 channels
        Sampling rate                            : 48.0 kHz
        Language                                 : English
        Title                                    : Surround

        Text #1
        ID                                       : 4
        Format                                   : UTF-8
        Codec ID                                 : S_TEXT/UTF8
        Language                                 : English
        Default                                  : No
        Forced                                   : No

        Menu
        00:00:00.000                             : en:Chapter 1
        00:05:30.500                             : en:Chapter 2
    """.trimIndent()

    @Test
    fun parseSplitsSectionsAndKeepsMediaInfoTerms() {
        val report = MediaInfoProbe.parse(sample, "Movie.mkv")

        assertTrue(report.fromMediaInfo)
        assertEquals(listOf("General", "Video", "Audio", "Text", "Menu"), report.kinds)
        assertEquals(listOf("General", "Video", "Audio #1", "Audio #2", "Text #1", "Menu"), report.sections.map { it.title })

        val general = report.sectionsOf("General").single()
        assertEquals("Movie.mkv", general.fields.first { it.label == "Complete name" }.value)
        assertEquals("1 h 2 min", general.fields.first { it.label == "Duration" }.value)

        val video = report.sectionsOf("Video").single()
        assertEquals("High@L4.1", video.fields.first { it.label == "Format profile" }.value)
        assertEquals("1 920 pixels", video.fields.first { it.label == "Width" }.value)

        val audios = report.sectionsOf("Audio")
        assertEquals(2, audios.size)
        assertEquals("Surround", audios[1].fields.first { it.label == "Title" }.value)

        val menu = report.sectionsOf("Menu").single()
        assertEquals("00:05:30.500", menu.fields[1].label)
        assertEquals("en:Chapter 2", menu.fields[1].value)
    }

    @Test
    fun parseJoinsWrappedValueToPreviousRow() {
        val text = """
            General
            Format                                   : Matroska
            Title                                    : A long title that continues
                                                       on the next line

            Video
            Format                                   : HEVC
        """.trimIndent()
        val report = MediaInfoProbe.parse(text)
        val general = report.sectionsOf("General").single()
        assertEquals("A long title that continues\non the next line", general.fields.first { it.label == "Title" }.value)
    }

    @Test
    fun parseIgnoresRowBeforeFirstSection() {
        val report = MediaInfoProbe.parse("Noise : value\nGeneral\nFormat : Matroska")
        assertEquals(listOf("General"), report.kinds)
        assertEquals(1, report.sections.single().fields.size)
    }

    @Test
    fun fallbackBuildsSectionsFromIdentification() {
        val json = """
            {
              "file_name": "clip.mkv",
              "container": {"type": "Matroska", "properties": {"duration": 62500000000, "size": 1048576}},
              "tracks": [
                {"id": 0, "type": "video", "codec": "V_MPEG4/ISO/AVC", "properties": {"default_track": true, "forced_track": false}},
                {"id": 1, "type": "audio", "codec": "A_AAC", "properties": {"language": "jpn", "default_track": true}},
                {"id": 2, "type": "subtitles", "codec": "S_TEXT/UTF8", "properties": {"language": "eng", "default_track": false}}
              ],
              "chapters": [{"id": 1, "start": 5000000000, "end": 10000000000, "tags": {"title": "Intro"}}]
            }
        """.trimIndent()
        val info = IdentificationParser.parse(json)
        val report = MediaInfoProbe.fromIdentification(info)

        assertFalse(report.fromMediaInfo)
        assertEquals(listOf("General", "Video", "Audio", "Text", "Menu"), report.kinds)
        val audio = report.sectionsOf("Audio").single()
        assertEquals("AAC", audio.fields.first { it.label == "Format" }.value)
        assertEquals("Yes", audio.fields.first { it.label == "Default" }.value)
        val menu = report.sectionsOf("Menu").single()
        assertEquals("00:00:05.000", menu.fields.single().label)
        assertEquals("Intro", menu.fields.single().value)
    }

    @Test
    fun mediaInfoTimeUsesMediaInfoFormat() {
        assertEquals("00:00:00.000", MediaInfoProbe.mediaInfoTime(0))
        assertEquals("01:02:03.456", MediaInfoProbe.mediaInfoTime(3_723_456))
    }
}
