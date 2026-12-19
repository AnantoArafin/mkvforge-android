// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mkvforge.mobile.engine.IdentificationParser

class IdentificationParserTest {

    @Test
    fun parsesSchemaV20MatroskaContainerTypeNumberAndName() {
        val json = """
        {
          "container": {
            "properties": {"container_type": 17, "title": "My Film", "duration": 60000000000, "muxing_application": "libebml", "writing_application": "mkvmerge"},
            "recognized": true,
            "supported": true,
            "type": "Matroska"
          },
          "file_name": "film.mkv",
          "tracks": [
            {"codec": "V_MPEG4/ISO/AVC", "id": 0, "type": "video", "properties": {"default_track": true, "forced_track": false, "language": "eng"}}
          ],
          "attachments": [],
          "chapters": [],
          "errors": [],
          "warnings": []
        }
        """.trimIndent()
        val info = IdentificationParser.parse(json)
        assertTrue(info.isMatroska)
        assertFalse(info.isWebm)
        assertEquals("Matroska", info.containerType)
        assertEquals("My Film", info.title)
        assertEquals(60_000L, info.durationMs)
        assertEquals(1, info.tracks.size)
        assertTrue(info.tracks[0].defaultTrack)
    }

    @Test
    fun parsesSchemaV20NonMatroskaContainer() {
        val json = """
        {
          "container": {
            "properties": {"container_type": 1},
            "recognized": true,
            "supported": true,
            "type": "QuickTime/MP4"
          },
          "file_name": "clip.mp4",
          "tracks": [],
          "attachments": [],
          "chapters": [],
          "errors": [],
          "warnings": []
        }
        """.trimIndent()
        val info = IdentificationParser.parse(json)
        assertFalse(info.isMatroska)
        assertEquals("QuickTime/MP4", info.containerType)
    }

    @Test
    fun parsesOlderTextContainerType() {
        val json = """
        {
          "container": {
            "properties": {"container_type": "Matroska version 4"},
            "recognize": ["matroska", "webm"],
            "supported": ["matroska", "webm"]
          },
          "file_name": "old.mkv",
          "tracks": [],
          "attachments": [],
          "chapters": [],
          "errors": [],
          "warnings": []
        }
        """.trimIndent()
        val info = IdentificationParser.parse(json)
        assertTrue(info.isMatroska)
        assertEquals("Matroska version 4", info.containerType)
    }
}
