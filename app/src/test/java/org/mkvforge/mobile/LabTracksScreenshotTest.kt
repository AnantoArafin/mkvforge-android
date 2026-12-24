// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mkvforge.mobile.engine.EngineStatus
import org.mkvforge.mobile.engine.Identification
import org.mkvforge.mobile.model.MuxDraft
import org.mkvforge.mobile.model.SourceDraft
import org.mkvforge.mobile.model.ThemeMode
import org.mkvforge.mobile.model.ThemePalette
import org.mkvforge.mobile.model.TrackDraft
import org.mkvforge.mobile.ui.ExtractUiState
import org.mkvforge.mobile.ui.MuxUiState
import org.mkvforge.mobile.ui.screens.LabScreen
import org.mkvforge.mobile.ui.theme.MkvTheme
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Renders the Lab track list with sample tracks, to check the layout without a phone. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi", application = TestApp::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LabTracksScreenshotTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun captureTrackList() {
        val tracks = listOf(
            TrackDraft(1, "video", "V_MPEG4/ISO/AVC", "H.264/AVC", language = "eng", defaultFlag = true, originalDefault = true),
            TrackDraft(2, "audio", "A_AC3", "AC-3", name = "English 5.1", language = "eng", defaultFlag = true, originalDefault = true),
            TrackDraft(3, "audio", "A_AAC", "AAC", included = false, name = "Commentary", language = "eng"),
            TrackDraft(4, "subtitles", "S_TEXT/UTF8", "SubRip/SRT", name = "English SDH", language = "eng", forcedFlag = true),
        )
        val info = Identification(
            fileName = "demo file.mkv",
            containerType = "Matroska",
            isMatroska = true,
            isWebm = false,
            durationMs = 5_400_000L,
            sizeBytes = 2_147_483_648,
            title = null,
            muxingApp = null,
            writingApp = null,
            dateUtc = null,
            tracks = emptyList(),
            attachments = emptyList(),
            chapters = emptyList(),
            errors = emptyList(),
            warnings = emptyList(),
            rawJson = "",
        )
        val source = SourceDraft(
            id = "source-1",
            path = "/tmp/demo.mkv",
            name = "demo file.mkv",
            sizeBytes = 2_147_483_648,
            info = info,
            tracks = tracks,
        )
        val state = MuxUiState(
            draft = MuxDraft(sources = listOf(source), outputName = "demo file"),
            tab = 0,
        )
        rule.setContent {
            MkvTheme(themeMode = ThemeMode.Dark, dynamicColor = false, palette = ThemePalette.Slate, liteMode = false) {
                LabScreen(
                    state = state,
                    engine = EngineStatus(checked = true, ready = true, tools = mapOf("mkvmerge" to "v104.0")),
                    extract = ExtractUiState(),
                    extractPlan = emptyList(),
                    extractPreview = "",
                    destinationUri = "content://test",
                    destinationLabel = "Movies",
                    runningJob = null,
                    onSetTab = {},
                    onAddSingleSource = {},
                    onAddSources = {},
                    onRemoveSource = {},
                    onUpdateDraft = {},
                    onUpdateTrack = { _, _, _ -> },
                    onSetAllTracks = { _, _ -> },
                    onSetAllLabTracks = {},
                    onMoveTrack = { _, _ -> },
                    onAddChapterFile = {},
                    onRemoveChapterFile = {},
                    onAddTags = {},
                    onRemoveTags = {},
                    onAddAttachments = {},
                    onRemoveAttachment = {},
                    onUpdateChapter = { _, _ -> },
                    onAddChapter = {},
                    onRemoveChapter = {},
                    onResetChapters = {},
                    onChooseDestination = {},
                    onStartMux = {},
                    onStartExtract = {},
                    onCancelJob = {},
                    onClearWorkspace = {},
                    onCopyCommand = {},
                    onSelectExtractSource = {},
                    onToggleExtractTrack = {},
                    onSetAllExtractTracks = {},
                    onToggleExtractTimestamps = {},
                    onToggleExtractAttachment = {},
                    onSetExtractChapters = {},
                    onSetExtractTags = {},
                )
            }
        }
        rule.waitForIdle()
        val view = rule.activity.window.decorView
        val width = view.width.takeIf { it > 0 } ?: 1080
        val height = view.height.takeIf { it > 0 } ?: 2400
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File("docs/images")
        dir.mkdirs()
        File(dir, "lab-tracks.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
