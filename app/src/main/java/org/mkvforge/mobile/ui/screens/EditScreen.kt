// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.mkvforge.mobile.engine.EngineStatus
import org.mkvforge.mobile.job.JobStatus
import org.mkvforge.mobile.model.ChapterDraft
import org.mkvforge.mobile.model.EditDraft
import org.mkvforge.mobile.model.TrackEditDraft
import org.mkvforge.mobile.model.formatChapterTimestamp
import org.mkvforge.mobile.model.languageLabel
import org.mkvforge.mobile.model.parseTimeToMs
import org.mkvforge.mobile.ui.EditUiState
import org.mkvforge.mobile.ui.components.Banner
import org.mkvforge.mobile.ui.components.CommandPreview
import org.mkvforge.mobile.ui.components.DestinationRow
import org.mkvforge.mobile.ui.components.EmptyStateCard
import org.mkvforge.mobile.ui.components.InfoChip
import org.mkvforge.mobile.ui.components.LanguagePickerDialog
import org.mkvforge.mobile.ui.components.PillTabs
import org.mkvforge.mobile.ui.components.PrimaryActionButton
import org.mkvforge.mobile.ui.components.ScreenHeader
import org.mkvforge.mobile.ui.components.ScreenHorizontalPadding
import org.mkvforge.mobile.ui.components.SectionHeader
import org.mkvforge.mobile.ui.components.SoftIconButton
import org.mkvforge.mobile.ui.components.TrackKindBadge
import org.mkvforge.mobile.ui.components.WorkbenchCard
import org.mkvforge.mobile.ui.screens.FlagPill

private val EDIT_TABS = listOf("Header", "Chapters", "Command")

@Composable
fun EditScreen(
    state: EditUiState,
    engine: EngineStatus,
    previewCommand: String,
    destinationName: String,
    destinationUri: String?,
    destinationLabel: String,
    runningJob: JobStatus.Running?,
    onPickFile: () -> Unit,
    onOpenSettings: () -> Unit,
    onSetTab: (Int) -> Unit,
    onSetExtraArgs: (String) -> Unit,
    onUpdateDraft: ((EditDraft) -> EditDraft) -> Unit,
    onUpdateTrack: (Int, (TrackEditDraft) -> TrackEditDraft) -> Unit,
    onUpdateChapter: (Int, (ChapterDraft) -> ChapterDraft) -> Unit,
    onAddChapter: () -> Unit,
    onRemoveChapter: (Int) -> Unit,
    onChooseDestination: () -> Unit,
    onStart: () -> Unit,
    onCancelJob: () -> Unit,
    onCopyCommand: () -> Unit,
) {
    val draft = state.draft
    val destinationSet = !destinationUri.isNullOrBlank()
    val jobRunning = runningJob != null
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(horizontal = ScreenHorizontalPadding).padding(top = 16.dp)) {
                ScreenHeader(
                    title = "Edit",
                    subtitle = "Change the title, track names and flags, or rebuild the chapter list.",
                    eyebrow = "Header & chapters",
                    actions = {
                        SoftIconButton(Icons.Rounded.Settings, "Settings and engine check", onOpenSettings)
                    },
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(onClick = onPickFile, shape = RoundedCornerShape(18.dp), modifier = Modifier.height(46.dp)) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (draft == null) "Choose an MKV file" else "Open another file")
                    }
                    if (draft != null) {
                        InfoChip(
                            text = if (draft.hasChanges) "Unsaved edits" else "No changes",
                            container = if (draft.hasChanges) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            content = if (draft.hasChanges) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (draft != null) {
                    Spacer(Modifier.height(12.dp))
                    PillTabs(tabs = EDIT_TABS, selectedIndex = state.tab, onSelect = onSetTab)
                }
                Spacer(Modifier.height(6.dp))
            }

            when {
                state.loading -> Box(modifier = Modifier.fillMaxSize().padding(vertical = 48.dp), contentAlignment = Alignment.TopCenter) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(modifier = Modifier.size(42.dp), strokeWidth = 4.dp)
                        Spacer(Modifier.height(16.dp))
                        Text("Reading ${state.loadingName ?: "file"}…", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(4.dp))
                        Text("Copying to staging and reading the Matroska headers", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                state.error != null -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = ScreenHorizontalPadding, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item { Banner(state.error, isError = true) }
                    if (!engine.ready) item { Banner(engine.message ?: "The native engine is not ready.", isWarning = true) }
                }
                draft == null -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = ScreenHorizontalPadding, end = ScreenHorizontalPadding, top = 12.dp, bottom = 124.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Tune,
                            title = "Edit without remuxing",
                            body = "Open an MKV or WebM to change its segment title, track names, languages, default and forced flags, and chapters. mkvpropedit writes the changes in place on a working copy.",
                            actionLabel = "Choose an MKV file",
                            onAction = onPickFile,
                        )
                    }
                    item {
                        WorkbenchCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("What you can edit", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                EditHint(Icons.Rounded.Description, "Segment title", "The movie or show name shown by your player.")
                                EditHint(Icons.Rounded.Language, "Track metadata", "Name, language, default flag and forced flag for each track.")
                                EditHint(Icons.Rounded.MenuBook, "Chapters", "Add, rename, retime or remove chapters and write them into the file.")
                            }
                        }
                    }
                }
                else -> {
                    when (state.tab) {
                        0 -> EditHeaderTab(
                            draft = draft,
                            destinationSet = destinationSet,
                            destinationLabel = destinationLabel,
                            destinationName = destinationName,
                            runningJob = runningJob,
                            onUpdateDraft = onUpdateDraft,
                            onUpdateTrack = onUpdateTrack,
                            onChooseDestination = onChooseDestination,
                            onCancelJob = onCancelJob,
                        )
                        1 -> EditChaptersTab(
                            draft = draft,
                            destinationSet = destinationSet,
                            destinationLabel = destinationLabel,
                            destinationName = destinationName,
                            runningJob = runningJob,
                            onUpdateChapter = onUpdateChapter,
                            onAddChapter = onAddChapter,
                            onRemoveChapter = onRemoveChapter,
                            onChooseDestination = onChooseDestination,
                            onCancelJob = onCancelJob,
                        )
                        else -> EditCommandTab(
                            draft = draft,
                            engine = engine,
                            extraArgs = state.extraArgs,
                            previewCommand = previewCommand,
                            destinationSet = destinationSet,
                            destinationLabel = destinationLabel,
                            destinationName = destinationName,
                            runningJob = runningJob,
                            onSetExtraArgs = onSetExtraArgs,
                            onChooseDestination = onChooseDestination,
                            onCopyCommand = onCopyCommand,
                            onCancelJob = onCancelJob,
                        )
                    }
                }
            }
        }

        if (draft != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = ScreenHorizontalPadding, end = ScreenHorizontalPadding, bottom = 98.dp),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 12.dp,
                tonalElevation = 2.dp,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Save as", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(destinationName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.width(8.dp))
                    PrimaryActionButton(
                        text = if (jobRunning) "Job running" else "Apply",
                        icon = if (jobRunning) Icons.Rounded.Bolt else Icons.Rounded.Save,
                        onClick = { if (!jobRunning) onStart() },
                        enabled = !jobRunning,
                        height = 48.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun EditHint(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, body: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EditRunningBanner(job: JobStatus.Running, onCancel: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("${job.kind.label} · ${job.title}", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(job.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                TextButton(onClick = onCancel) { Text("Cancel") }
            }
            Spacer(Modifier.height(8.dp))
            if (job.progress != null) {
                LinearProgressIndicator(progress = { job.progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape), drawStopIndicator = {}, trackColor = MaterialTheme.colorScheme.surfaceContainerHighest)
            } else {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape), trackColor = MaterialTheme.colorScheme.surfaceContainerHighest)
            }
        }
    }
}

@Composable
private fun EditHeaderTab(
    draft: EditDraft,
    destinationSet: Boolean,
    destinationLabel: String,
    destinationName: String,
    runningJob: JobStatus.Running?,
    onUpdateDraft: ((EditDraft) -> EditDraft) -> Unit,
    onUpdateTrack: (Int, (TrackEditDraft) -> TrackEditDraft) -> Unit,
    onChooseDestination: () -> Unit,
    onCancelJob: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenHorizontalPadding, end = ScreenHorizontalPadding, top = 10.dp, bottom = 198.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (runningJob != null) item { EditRunningBanner(runningJob, onCancelJob) }
        item {
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.tertiaryContainer, contentColor = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(21.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(draft.sourceName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(draft.info.containerType, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.74f))
                    }
                    InfoChip(text = "${draft.tracks.size} tracks", container = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.12f), content = MaterialTheme.colorScheme.onTertiaryContainer)
                }
            }
        }
        item {
            WorkbenchCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = "Segment title", subtitle = "Leave empty to remove the title from the file")
                    OutlinedTextField(
                        value = draft.title,
                        onValueChange = { value -> onUpdateDraft { it.copy(title = value) } },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Title") },
                        placeholder = { Text("No segment title") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                    )
                    if (draft.titleChanged) {
                        Text(
                            if (draft.title.trim().isEmpty()) "The title element will be deleted." else "Title will be written as “${draft.title.trim()}”.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
        item {
            SectionHeader(
                title = "Track headers",
                subtitle = "Changes apply in file order. Track numbers match mkvpropedit.",
            )
        }
        items(draft.tracks.size, key = { index -> draft.tracks[index].trackId }) { index ->
            val track = draft.tracks[index]
            EditTrackCard(
                ordinal = index + 1,
                track = track,
                onChange = { transform -> onUpdateTrack(track.trackId, transform) },
            )
        }
        item {
            DestinationRow(
                label = if (destinationSet) "Save to · $destinationLabel" else "Choose output folder",
                sublabel = if (destinationSet) "A new file, $destinationName, is saved. The original stays untouched." else "The edited copy is saved under a new name",
                isSet = destinationSet,
                onClick = onChooseDestination,
                tag = "edit_destination",
            )
        }
    }
}

@Composable
private fun EditTrackCard(
    ordinal: Int,
    track: TrackEditDraft,
    onChange: ((TrackEditDraft) -> TrackEditDraft) -> Unit,
) {
    var showLanguage by remember { mutableStateOf(false) }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (track.changed) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TrackKindBadge(track.type, size = 38.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.codecName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Track $ordinal · ${track.kind.label} · mkvpropedit track:${ordinal}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (track.changed) InfoChip("Edited", icon = Icons.Rounded.CheckCircle, container = MaterialTheme.colorScheme.primaryContainer, content = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Spacer(Modifier.height(10.dp))
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = track.name,
                    onValueChange = { value -> onChange { it.copy(name = value) } },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Track name") },
                    placeholder = { Text(track.originalName.ifBlank { "No track name" }) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                )
                Surface(
                    onClick = { showLanguage = true },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Language", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(languageLabel(track.language.ifBlank { "und" }), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FlagPill("Default", Icons.Rounded.Star, track.defaultFlag, onClick = { onChange { it.copy(defaultFlag = !it.defaultFlag) } }, modifier = Modifier.weight(1f))
                    FlagPill("Forced", Icons.Rounded.Flag, track.forcedFlag, onClick = { onChange { it.copy(forcedFlag = !it.forcedFlag) } }, modifier = Modifier.weight(1f))
                }
            }
        }
    }
    if (showLanguage) {
        LanguagePickerDialog(
            current = track.language.ifBlank { "und" },
            onSelect = { code ->
                onChange { it.copy(language = code) }
                showLanguage = false
            },
            onDismiss = { showLanguage = false },
        )
    }
}

@Composable
private fun EditChaptersTab(
    draft: EditDraft,
    destinationSet: Boolean,
    destinationLabel: String,
    destinationName: String,
    runningJob: JobStatus.Running?,
    onUpdateChapter: (Int, (ChapterDraft) -> ChapterDraft) -> Unit,
    onAddChapter: () -> Unit,
    onRemoveChapter: (Int) -> Unit,
    onChooseDestination: () -> Unit,
    onCancelJob: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenHorizontalPadding, end = ScreenHorizontalPadding, top = 10.dp, bottom = 198.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (runningJob != null) item { EditRunningBanner(runningJob, onCancelJob) }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (draft.chapters.isEmpty()) "No chapters" else "${draft.chapters.size} ${if (draft.chapters.size == 1) "chapter" else "chapters"}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = if (draft.chaptersDirty) "Chapter list edited. Apply to write it into the file." else "Edit titles and times, then apply.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FilledTonalButton(onClick = onAddChapter, shape = RoundedCornerShape(16.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }
        if (draft.chaptersDirty && draft.chapters.isEmpty() && draft.info.chapters.isNotEmpty()) {
            item { Banner("All chapters will be removed from the saved file. mkvpropedit receives --chapters with an empty name.", isWarning = true) }
        }
        if (draft.chapters.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.MenuBook,
                    title = "Build a chapter menu",
                    body = "Add a chapter for each scene or segment. Give it a title and a start time; the end time is optional but recommended. Times accept HH:MM:SS.mmm, MM:SS.mmm or seconds.",
                    actionLabel = "Add first chapter",
                    onAction = onAddChapter,
                    compact = true,
                )
            }
        } else {
            items(draft.chapters.size) { index ->
                ChapterEditCard(
                    index = index,
                    chapter = draft.chapters[index],
                    onChange = { transform -> onUpdateChapter(index, transform) },
                    onRemove = { onRemoveChapter(index) },
                )
            }
        }
        item {
            OutlinedButton(onClick = onAddChapter, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add another chapter")
            }
        }
        item {
            DestinationRow(
                label = if (destinationSet) "Save to · $destinationLabel" else "Choose output folder",
                sublabel = if (destinationSet) "Saved as $destinationName. The original stays untouched." else "The edited copy is saved under a new name",
                isSet = destinationSet,
                onClick = onChooseDestination,
            )
        }
    }
}

@Composable
private fun ChapterEditCard(
    index: Int,
    chapter: ChapterDraft,
    onChange: ((ChapterDraft) -> ChapterDraft) -> Unit,
    onRemove: () -> Unit,
) {
    var title by remember(chapter) { mutableStateOf(chapter.title) }
    var startText by remember(chapter.startMs) { mutableStateOf(formatChapterTimestamp(chapter.startMs)) }
    var endText by remember(chapter.endMs) { mutableStateOf(chapter.endMs?.let { formatChapterTimestamp(it) } ?: "") }
    var startError by remember { mutableStateOf(false) }
    var endError by remember { mutableStateOf(false) }
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("%02d".format(index + 1), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Text("Chapter ${index + 1}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.RemoveCircleOutline, contentDescription = "Remove chapter ${index + 1}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            OutlinedTextField(
                value = title,
                onValueChange = { value ->
                    title = value
                    onChange { it.copy(title = value) }
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Chapter title") },
                placeholder = { Text("Chapter ${index + 1}") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = startText,
                    onValueChange = { value ->
                        startText = value
                        val parsed = parseTimeToMs(value)
                        startError = parsed == null
                        if (parsed != null) onChange { it.copy(startMs = parsed) }
                    },
                    modifier = Modifier.weight(1f),
                    label = { Text("Start") },
                    isError = startError,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    shape = RoundedCornerShape(14.dp),
                )
                OutlinedTextField(
                    value = endText,
                    onValueChange = { value ->
                        endText = value
                        if (value.isBlank()) {
                            endError = false
                            onChange { it.copy(endMs = null) }
                        } else {
                            val parsed = parseTimeToMs(value)
                            endError = parsed == null
                            if (parsed != null) onChange { it.copy(endMs = parsed) }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    label = { Text("End (optional)") },
                    isError = endError,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                )
            }
            if (startError || endError) {
                Text("Use HH:MM:SS.mmm, MM:SS.mmm or a number of seconds.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun EditCommandTab(
    draft: EditDraft,
    engine: EngineStatus,
    extraArgs: String,
    previewCommand: String,
    destinationSet: Boolean,
    destinationLabel: String,
    destinationName: String,
    runningJob: JobStatus.Running?,
    onSetExtraArgs: (String) -> Unit,
    onChooseDestination: () -> Unit,
    onCopyCommand: () -> Unit,
    onCancelJob: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenHorizontalPadding, end = ScreenHorizontalPadding, top = 10.dp, bottom = 198.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (runningJob != null) item { EditRunningBanner(runningJob, onCancelJob) }
        item {
            val ready = draft.hasChanges && engine.ready
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = if (ready) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(44.dp).clip(CircleShape).background(if (ready) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(if (ready) Icons.Rounded.CheckCircle else Icons.Rounded.Tune, contentDescription = null, tint = if (ready) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondary, modifier = Modifier.size(24.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    !draft.hasChanges -> "Nothing to apply yet"
                                    !engine.ready -> "Engine is not ready"
                                    else -> "Changes are ready"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = if (ready) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                text = when {
                                    !draft.hasChanges -> "Edit the title, a track or the chapter list first."
                                    else -> "Saved as $destinationName${if (destinationSet) " in $destinationLabel" else ""}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = (if (ready) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer).copy(alpha = 0.78f),
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        EditStat("Title", if (draft.titleChanged) "Changed" else "Same", Modifier.weight(1f), ready)
                        EditStat("Tracks", "${draft.tracks.count { it.changed }} edited", Modifier.weight(1f), ready)
                        EditStat("Chapters", if (draft.chaptersDirty) "${draft.chapters.size} total" else "Same", Modifier.weight(1f), ready)
                    }
                }
            }
        }
        if (!destinationSet) {
            item { DestinationRow(label = "Choose output folder", sublabel = "The edited copy is saved here", isSet = false, onClick = onChooseDestination) }
        }
        if (!engine.ready) {
            item { Banner(engine.message ?: "The native engine is not ready. Open Settings → Engine check.", isError = true) }
        }
        item {
            CommandPreview(
                command = previewCommand.ifBlank { "mkvpropedit <file.mkv> …" },
                onCopy = onCopyCommand,
                note = "mkvpropedit changes a working copy in place. The copy is then saved to your folder under the new name.",
            )
        }
        item {
            WorkbenchCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Extra mkvpropedit arguments", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "Appended to the command for features outside this screen, such as --delete-attachment or per-track tag edits.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = extraArgs,
                        onValueChange = onSetExtraArgs,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("--edit track:a1 --set language=eng") },
                        minLines = 2,
                        maxLines = 4,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontSize = 13.sp),
                        shape = RoundedCornerShape(16.dp),
                    )
                }
            }
        }
        item {
            WorkbenchCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("How it runs", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    listOf(
                        "Your file is copied to private staging storage first.",
                        "mkvpropedit edits that copy in place, using track:1, track:2 and so on in file order.",
                        "The edited copy is saved to your folder. The original file is never changed.",
                    ).forEach { line ->
                        Row(verticalAlignment = Alignment.Top) {
                            Box(modifier = Modifier.padding(top = 6.dp).size(5.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                            Spacer(Modifier.width(10.dp))
                            Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditStat(label: String, value: String, modifier: Modifier = Modifier, primary: Boolean) {
    val content = if (primary) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
    Column(modifier = modifier.clip(RoundedCornerShape(16.dp)).background(content.copy(alpha = 0.08f)).padding(horizontal = 10.dp, vertical = 10.dp)) {
        Text(value, style = MaterialTheme.typography.titleSmall, color = content, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label, style = MaterialTheme.typography.labelSmall, color = content.copy(alpha = 0.7f), maxLines = 1)
    }
}
