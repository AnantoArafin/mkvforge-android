// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CallMerge
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.mkvforge.mobile.engine.CommandBuilder
import org.mkvforge.mobile.engine.EngineStatus
import org.mkvforge.mobile.job.JobKind
import org.mkvforge.mobile.job.JobStatus
import org.mkvforge.mobile.model.ContainerFormat
import org.mkvforge.mobile.model.MuxDraft
import org.mkvforge.mobile.model.SourceDraft
import org.mkvforge.mobile.model.SplitMode
import org.mkvforge.mobile.model.TrackDraft
import org.mkvforge.mobile.model.formatBytes
import org.mkvforge.mobile.model.formatDuration
import org.mkvforge.mobile.model.languageLabel
import org.mkvforge.mobile.model.trackKind
import org.mkvforge.mobile.ui.MuxUiState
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
import org.mkvforge.mobile.ui.components.trackKindColors
import org.mkvforge.mobile.ui.components.trackKindIcon

private val MUX_TABS = listOf("Sources", "Tracks", "Output", "Extras", "Command")

@Composable
fun MuxScreen(
    state: MuxUiState,
    engine: EngineStatus,
    destinationUri: String?,
    destinationLabel: String,
    runningJob: JobStatus.Running?,
    onOpenSettings: () -> Unit,
    onSetTab: (Int) -> Unit,
    onAddSources: () -> Unit,
    onRemoveSource: (String) -> Unit,
    onUpdateDraft: ((MuxDraft) -> MuxDraft) -> Unit,
    onUpdateTrack: (String, Int, (TrackDraft) -> TrackDraft) -> Unit,
    onSetAllTracks: (String, Boolean) -> Unit,
    onAddChapter: () -> Unit,
    onRemoveChapter: () -> Unit,
    onAddTags: () -> Unit,
    onRemoveTags: () -> Unit,
    onAddAttachments: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onChooseDestination: () -> Unit,
    onStart: () -> Unit,
    onCancelJob: () -> Unit,
    onClearWorkspace: () -> Unit,
    onCopyCommand: () -> Unit,
) {
    val draft = state.draft
    val destinationSet = !destinationUri.isNullOrBlank()
    val validation = remember(draft) { draft.validationError() }
    val jobRunning = runningJob != null
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(start = ScreenHorizontalPadding, end = ScreenHorizontalPadding, top = 8.dp)) {
                ScreenHeader(
                    title = "Mux",
                    subtitle = "Combine media streams into one Matroska file.",
                    eyebrow = "Multiplexer",
                    actions = {
                        if (draft.sources.isNotEmpty() || draft.attachments.isNotEmpty()) {
                            SoftIconButton(Icons.Rounded.DeleteSweep, "Clear mux workspace", onClearWorkspace)
                        }
                        SoftIconButton(Icons.Rounded.Settings, "Settings and engine check", onOpenSettings)
                    },
                )
                Spacer(Modifier.height(14.dp))
            }
            PillTabs(tabs = MUX_TABS, selectedIndex = state.tab, onSelect = onSetTab)
            Spacer(Modifier.height(4.dp))

            when (state.tab) {
                0 -> SourcesTab(
                    draft = draft, engine = engine, runningJob = runningJob,
                    onAddSources = onAddSources, onRemoveSource = onRemoveSource, onCancelJob = onCancelJob,
                    onGoToTracks = { onSetTab(1) },
                )
                1 -> TracksTab(
                    draft = draft, runningJob = runningJob,
                    onUpdateTrack = onUpdateTrack, onSetAllTracks = onSetAllTracks,
                    onAddSources = onAddSources, onCancelJob = onCancelJob,
                )
                2 -> OutputTab(
                    draft = draft, destinationSet = destinationSet, destinationLabel = destinationLabel,
                    runningJob = runningJob, onUpdateDraft = onUpdateDraft,
                    onChooseDestination = onChooseDestination, onCancelJob = onCancelJob,
                )
                3 -> ExtrasTab(
                    draft = draft, runningJob = runningJob,
                    onUpdateDraft = onUpdateDraft, onAddChapter = onAddChapter, onRemoveChapter = onRemoveChapter,
                    onAddTags = onAddTags, onRemoveTags = onRemoveTags, onAddAttachments = onAddAttachments,
                    onRemoveAttachment = onRemoveAttachment, onCancelJob = onCancelJob,
                )
                else -> CommandTab(
                    draft = draft, engine = engine, destinationSet = destinationSet, destinationLabel = destinationLabel,
                    validation = validation, runningJob = runningJob, onUpdateDraft = onUpdateDraft,
                    onChooseDestination = onChooseDestination, onCopyCommand = onCopyCommand, onCancelJob = onCancelJob,
                )
            }
        }

        // Floating primary action, docked above the navigation bar.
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
                    Text("Output", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = draft.outputFileName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                PrimaryActionButton(
                    text = if (jobRunning) "Job running" else "Mux now",
                    icon = if (jobRunning) Icons.Rounded.Bolt else Icons.Rounded.PlayArrow,
                    onClick = { if (!jobRunning) onStart() },
                    enabled = !jobRunning,
                    height = 48.dp,
                )
            }
        }
    }
}

@Composable
private fun RunningBanner(job: JobStatus.Running, onCancel: () -> Unit) {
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
                LinearProgressIndicator(
                    progress = { job.progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    drawStopIndicator = {},
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Sources
// ---------------------------------------------------------------------------------------------

@Composable
private fun SourcesTab(
    draft: MuxDraft,
    engine: EngineStatus,
    runningJob: JobStatus.Running?,
    onAddSources: () -> Unit,
    onRemoveSource: (String) -> Unit,
    onGoToTracks: () -> Unit,
    onCancelJob: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenHorizontalPadding, end = ScreenHorizontalPadding, top = 12.dp, bottom = 196.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!engine.ready && engine.checked) {
            item { Banner(engine.message ?: "The native engine is not ready.", isError = true) }
        }
        if (runningJob != null) item { RunningBanner(runningJob, onCancelJob) }
        if (draft.sources.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.CallMerge,
                    title = "Add your sources",
                    body = "Pick video, audio, subtitle or chapter files. mkvmerge reads MKV, MP4, MOV, AVI, WebM, MP3, FLAC, SRT, ASS, SUP and more.",
                    actionLabel = "Add source files",
                    onAction = onAddSources,
                )
            }
            item { HowItWorksCard() }
        } else {
            items(draft.sources.size, key = { index -> draft.sources[index].id }) { index ->
                SourceCard(index = index, source = draft.sources[index], onRemove = { onRemoveSource(draft.sources[index].id) })
            }
            item {
                FilledTonalButton(onClick = onAddSources, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(18.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Add more files")
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "${draft.readySources.sumOf { it.includedCount }} tracks selected across ${draft.readySources.size} ready ${if (draft.readySources.size == 1) "file" else "files"}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onGoToTracks) { Text("Pick tracks") }
                }
            }
        }
    }
}

@Composable
private fun HowItWorksCard() {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Three steps to a clean MKV", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            StepRow("1", "Add sources", "One or more media files. Each file can contribute any number of tracks.")
            StepRow("2", "Shape the tracks", "Rename tracks, set the language, and mark tracks as default or forced.")
            StepRow("3", "Mux", "mkvmerge writes a new file. The sources stay untouched.")
        }
    }
}

@Composable
private fun StepRow(number: String, title: String, body: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier.size(28.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(number, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SourceCard(index: Int, source: SourceDraft, onRemove: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("%02d".format(index + 1), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(source.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(2.dp))
                    val meta = buildList {
                        add(formatBytes(source.sizeBytes))
                        source.info?.containerType?.let { add(it.substringBefore(" version")) }
                        source.durationMs?.let { add(formatDuration(it)) }
                        if (source.tracks.isNotEmpty()) add("${source.includedCount}/${source.tracks.size} tracks")
                    }.joinToString(" · ")
                    Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onRemove, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Remove source", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (source.preparing) {
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (source.copyProgress != null && source.path.isBlank()) {
                        LinearProgressIndicator(
                            progress = { source.copyProgress },
                            modifier = Modifier.weight(1f).height(8.dp).clip(CircleShape),
                            drawStopIndicator = {},
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("${(source.copyProgress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        LinearProgressIndicator(modifier = Modifier.weight(1f).height(8.dp).clip(CircleShape))
                        Spacer(Modifier.width(10.dp))
                        Text("Reading tracks…", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (!source.preparing && source.error != null) {
                Spacer(Modifier.height(12.dp))
                Banner(source.error, isError = true)
            }
            if (source.isReady && source.tracks.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    source.tracks.forEach { track ->
                        val kind = trackKind(track.type)
                        val (container, content) = trackKindColors(kind)
                        InfoChip(
                            text = track.codecName,
                            icon = trackKindIcon(kind),
                            container = if (track.included) container else MaterialTheme.colorScheme.surfaceContainerHigh,
                            content = if (track.included) content else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Tracks
// ---------------------------------------------------------------------------------------------

private sealed interface TrackRow {
    data class Header(val source: SourceDraft) : TrackRow
    data class Track(val sourceId: String, val sourceName: String, val track: TrackDraft) : TrackRow
}

@Composable
private fun TracksTab(
    draft: MuxDraft,
    runningJob: JobStatus.Running?,
    onUpdateTrack: (String, Int, (TrackDraft) -> TrackDraft) -> Unit,
    onSetAllTracks: (String, Boolean) -> Unit,
    onAddSources: () -> Unit,
    onCancelJob: () -> Unit,
) {
    val rows = remember(draft.sources) {
        buildList {
            for (source in draft.sources) {
                if (!source.isReady || source.info == null) continue
                add(TrackRow.Header(source))
                for (track in source.tracks) add(TrackRow.Track(source.id, source.name, track))
            }
        }
    }
    if (rows.isEmpty()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = ScreenHorizontalPadding, end = ScreenHorizontalPadding, top = 12.dp, bottom = 196.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (runningJob != null) item { RunningBanner(runningJob, onCancelJob) }
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Terminal,
                    title = "No tracks to configure yet",
                    body = "Add a source file on the Sources tab. mkvmerge will report every track it finds, and you can tune each one here.",
                    actionLabel = "Add source files",
                    onAction = onAddSources,
                )
            }
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenHorizontalPadding, end = ScreenHorizontalPadding, top = 12.dp, bottom = 196.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (runningJob != null) item { RunningBanner(runningJob, onCancelJob) }
        item { Banner("Only changed values are passed to mkvmerge. Clear a name to keep the source name; pick Undetermined to keep the source language.", isWarning = false) }
        items(rows.size) { index ->
            when (val row = rows[index]) {
                is TrackRow.Header -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, start = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(row.source.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${row.source.tracks.count { it.included }} of ${row.source.tracks.size} tracks enabled",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = { onSetAllTracks(row.source.id, true) }) { Text("All") }
                        TextButton(onClick = { onSetAllTracks(row.source.id, false) }) { Text("None") }
                    }
                }
                is TrackRow.Track -> {
                    TrackConfigCard(
                        track = row.track,
                        onChange = { transform -> onUpdateTrack(row.sourceId, row.track.trackId, transform) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackConfigCard(track: TrackDraft, onChange: ((TrackDraft) -> TrackDraft) -> Unit) {
    var showLanguage by remember { mutableStateOf(false) }
    val container by animateColorAsState(
        targetValue = if (track.included) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        label = "trackCardContainer",
    )
    Surface(
        shape = MaterialTheme.shapes.large,
        color = container,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (track.included) 0.4f else 0.2f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = track.included, onCheckedChange = { checked -> onChange { it.copy(included = checked) } })
                Spacer(Modifier.width(4.dp))
                TrackKindBadge(track.type, size = 38.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.codecName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "Track ${track.trackId + 1} · ${track.kind.label} · ${languageLabel(track.language.ifBlank { track.originalLanguage })}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                InfoChip(
                    text = if (track.included) "On" else "Off",
                    container = if (track.included) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    content = if (track.included) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (track.included) {
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = track.name,
                        onValueChange = { value -> onChange { it.copy(name = value) } },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Track name") },
                        placeholder = { Text(track.originalName.ifBlank { "Optional custom name" }) },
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
                                Text(languageLabel(track.language.ifBlank { track.originalLanguage }), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        FlagPill(
                            label = "Default",
                            icon = Icons.Rounded.Star,
                            selected = track.defaultFlag,
                            onClick = { onChange { it.copy(defaultFlag = !it.defaultFlag) } },
                            modifier = Modifier.weight(1f),
                        )
                        FlagPill(
                            label = "Forced",
                            icon = Icons.Rounded.Flag,
                            selected = track.forcedFlag,
                            onClick = { onChange { it.copy(forcedFlag = !it.forcedFlag) } },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
    if (showLanguage) {
        LanguagePickerDialog(
            current = track.language.ifBlank { track.originalLanguage },
            onSelect = { code ->
                onChange { it.copy(language = code) }
                showLanguage = false
            },
            onDismiss = { showLanguage = false },
        )
    }
}

@Composable
fun FlagPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Output
// ---------------------------------------------------------------------------------------------

@Composable
private fun OutputTab(
    draft: MuxDraft,
    destinationSet: Boolean,
    destinationLabel: String,
    runningJob: JobStatus.Running?,
    onUpdateDraft: ((MuxDraft) -> MuxDraft) -> Unit,
    onChooseDestination: () -> Unit,
    onCancelJob: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenHorizontalPadding, end = ScreenHorizontalPadding, top = 12.dp, bottom = 196.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (runningJob != null) item { RunningBanner(runningJob, onCancelJob) }
        item {
            WorkbenchCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Destination", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    OutlinedTextField(
                        value = draft.outputName,
                        onValueChange = { value -> onUpdateDraft { it.copy(outputName = value) } },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Output file name") },
                        placeholder = { Text("My movie") },
                        singleLine = true,
                        suffix = {
                            if (!draft.outputName.trim().endsWith(".${draft.format.extension}", ignoreCase = true)) {
                                Text(".${draft.format.extension}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                    )
                    DestinationRow(
                        label = if (destinationSet) "Output folder · $destinationLabel" else "Choose output folder",
                        sublabel = if (destinationSet) "Tap to pick a different folder" else "Needed before muxing. You pick it once.",
                        isSet = destinationSet,
                        onClick = onChooseDestination,
                        tag = "mux_destination",
                    )
                    OutlinedTextField(
                        value = draft.title,
                        onValueChange = { value -> onUpdateDraft { it.copy(title = value) } },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Segment title (optional)") },
                        placeholder = { Text("Shown as the file title in players") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                    )
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(title = "Container format", subtitle = "Choose the output family")
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ContainerFormat.entries.forEach { format ->
                        FormatCard(format = format, selected = draft.format == format, onClick = { onUpdateDraft { it.copy(format = format) } })
                    }
                }
            }
        }
        item {
            WorkbenchCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Split output", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SplitMode.entries.forEach { mode ->
                            FilterChip(
                                selected = draft.splitMode == mode,
                                onClick = {
                                    onUpdateDraft {
                                        it.copy(
                                            splitMode = mode,
                                            splitValue = when {
                                                mode == SplitMode.Size && it.splitValue.isBlank() -> "700"
                                                mode == SplitMode.Duration && it.splitValue.isBlank() -> "600"
                                                else -> it.splitValue
                                            },
                                        )
                                    }
                                },
                                label = { Text(mode.label) },
                                shape = CircleShape,
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer, selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer),
                            )
                        }
                    }
                    when (draft.splitMode) {
                        SplitMode.None -> Text(
                            "The whole file is written as one piece.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        SplitMode.Size -> {
                            OutlinedTextField(
                                value = draft.splitValue,
                                onValueChange = { value -> onUpdateDraft { it.copy(splitValue = value.filter { ch -> ch.isDigit() || ch == '.' }) } },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Target size per part") },
                                suffix = { Text("MB") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                supportingText = { Text("mkvmerge starts the next part at the next key frame.") },
                                shape = RoundedCornerShape(16.dp),
                            )
                            QuickValueRow(values = listOf("700" to "700 MB · CD", "2" to "2 GB", "4" to "4 GB", "8" to "8 GB")) { value -> onUpdateDraft { it.copy(splitValue = value) } }
                        }
                        SplitMode.Duration -> {
                            OutlinedTextField(
                                value = draft.splitValue,
                                onValueChange = { value -> onUpdateDraft { it.copy(splitValue = value.filter { ch -> ch.isDigit() || ch == '.' }) } },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Part length") },
                                suffix = { Text("seconds") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                supportingText = { Text("Each part starts at the key frame nearest to this time.") },
                                shape = RoundedCornerShape(16.dp),
                            )
                            QuickValueRow(values = listOf("300" to "5 min", "600" to "10 min", "1800" to "30 min", "3600" to "1 hour")) { value -> onUpdateDraft { it.copy(splitValue = value) } }
                        }
                    }
                }
            }
        }
        item {
            WorkbenchCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Keep from source files", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text("Turn off to drop these items from the output.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    ToggleRow("Chapters", "Chapters stored inside each source file", Icons.Rounded.MenuBook, draft.keepSourceChapters) { value -> onUpdateDraft { it.copy(keepSourceChapters = value) } }
                    ToggleRow("Global tags", "Statistics and custom tags from each source", Icons.Rounded.Label, draft.keepSourceTags) { value -> onUpdateDraft { it.copy(keepSourceTags = value) } }
                    ToggleRow("Attachments", "Fonts and cover art stored in each source", Icons.Rounded.AttachFile, draft.keepSourceAttachments) { value -> onUpdateDraft { it.copy(keepSourceAttachments = value) } }
                }
            }
        }
    }
}

@Composable
private fun QuickValueRow(values: List<Pair<String, String>>, onPick: (String) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        values.forEach { (value, label) ->
            Surface(onClick = { onPick(value) }, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun FormatCard(format: ContainerFormat, selected: Boolean, onClick: () -> Unit) {
    val container by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        label = "formatCard",
    )
    val content = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    Surface(
        onClick = onClick,
        modifier = Modifier.width(166.dp).height(118.dp),
        shape = MaterialTheme.shapes.large,
        color = container,
        contentColor = content,
        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(content.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(".${format.extension}", style = MaterialTheme.typography.labelSmall, color = content, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.weight(1f))
                if (selected) Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.weight(1f))
            Text(format.label, style = MaterialTheme.typography.titleSmall, color = content, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(format.blurb, style = MaterialTheme.typography.bodySmall, color = content.copy(alpha = 0.72f), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun ToggleRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(19.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

// ---------------------------------------------------------------------------------------------
// Extras
// ---------------------------------------------------------------------------------------------

@Composable
private fun ExtrasTab(
    draft: MuxDraft,
    runningJob: JobStatus.Running?,
    onUpdateDraft: ((MuxDraft) -> MuxDraft) -> Unit,
    onAddChapter: () -> Unit,
    onRemoveChapter: () -> Unit,
    onAddTags: () -> Unit,
    onRemoveTags: () -> Unit,
    onAddAttachments: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onCancelJob: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenHorizontalPadding, end = ScreenHorizontalPadding, top = 12.dp, bottom = 196.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (runningJob != null) item { RunningBanner(runningJob, onCancelJob) }
        item {
            AuxFileCard(
                icon = Icons.Rounded.MenuBook,
                title = "Chapters",
                emptyText = "No external chapter file. Source chapters are kept unless you turn them off on the Output tab.",
                fileName = draft.chapterFile?.name,
                setText = "Replaces all chapters in the output.",
                pickLabel = "Choose chapter file",
                changeLabel = "Replace",
                onPick = onAddChapter,
                onClear = onRemoveChapter,
            )
        }
        item {
            AuxFileCard(
                icon = Icons.Rounded.Label,
                title = "Global tags",
                emptyText = "No external global tags file. mkvmerge accepts Matroska XML tags.",
                fileName = draft.tagsFile?.name,
                setText = "Written as the segment's global tags.",
                pickLabel = "Choose global tags file",
                changeLabel = "Replace",
                onPick = onAddTags,
                onClear = onRemoveTags,
            )
        }
        item {
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(21.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Attachments", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("Fonts, cover art and other files to store inside the MKV", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    draft.attachments.forEach { attachment ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(attachment.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(formatBytes(attachment.sizeBytes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onRemoveAttachment(attachment.id) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove attachment", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    OutlinedButton(onClick = onAddAttachments, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(16.dp)) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add attachments")
                    }
                }
            }
        }
        item {
            WorkbenchCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Extra mkvmerge arguments", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "Power-user escape hatch. Arguments are added to the global options; quotes keep spaces together.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = draft.extraArgs,
                        onValueChange = { value -> onUpdateDraft { it.copy(extraArgs = value) } },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("--default-language eng --clusters-in-meta-seek") },
                        minLines = 2,
                        maxLines = 4,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontSize = 13.sp),
                        shape = RoundedCornerShape(16.dp),
                    )
                    Text("Per-file options belong on the source itself, so keep this to global switches.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun AuxFileCard(
    icon: ImageVector,
    title: String,
    emptyText: String,
    fileName: String?,
    setText: String,
    pickLabel: String,
    changeLabel: String,
    onPick: () -> Unit,
    onClear: () -> Unit,
) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.tertiaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(21.dp))
                }
                Spacer(Modifier.width(12.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
            }
            if (fileName == null) {
                Text(emptyText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FilledTonalButton(onClick = onPick, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(16.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(pickLabel)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(fileName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(setText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onClear) { Icon(Icons.Rounded.Close, contentDescription = "Remove $title", modifier = Modifier.size(18.dp)) }
                }
                TextButton(onClick = onPick) { Text(changeLabel) }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Command
// ---------------------------------------------------------------------------------------------

@Composable
private fun CommandTab(
    draft: MuxDraft,
    engine: EngineStatus,
    destinationSet: Boolean,
    destinationLabel: String,
    validation: String?,
    runningJob: JobStatus.Running?,
    onUpdateDraft: ((MuxDraft) -> MuxDraft) -> Unit,
    onChooseDestination: () -> Unit,
    onCopyCommand: () -> Unit,
    onCancelJob: () -> Unit,
) {
    val command = remember(draft, destinationSet, destinationLabel) {
        CommandBuilder.previewMuxCommand(draft, if (destinationSet) destinationLabel else "Destination")
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenHorizontalPadding, end = ScreenHorizontalPadding, top = 12.dp, bottom = 196.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (runningJob != null) item { RunningBanner(runningJob, onCancelJob) }
        item {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = if (validation == null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(44.dp).clip(CircleShape).background(
                                if (validation == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                            ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (validation == null) Icons.Rounded.Check else Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = if (validation == null) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (validation == null) "Ready to mux" else "Almost ready",
                                style = MaterialTheme.typography.titleLarge,
                                color = if (validation == null) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                text = validation ?: "${draft.outputFileName} · ${draft.format.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = (if (validation == null) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer).copy(alpha = 0.78f),
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    val stats = listOf(
                        "Sources" to draft.readySources.size.toString(),
                        "Tracks" to draft.readySources.sumOf { it.includedCount }.toString(),
                        "Attachments" to draft.attachments.size.toString(),
                        "Split" to draft.splitMode.label,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        stats.forEach { (label, value) ->
                            Column(
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(
                                    (if (validation == null) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer).copy(alpha = 0.08f),
                                ).padding(horizontal = 10.dp, vertical = 10.dp),
                            ) {
                                Text(value, style = MaterialTheme.typography.titleMedium, color = if (validation == null) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(label, style = MaterialTheme.typography.labelSmall, color = (if (validation == null) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer).copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
        if (!destinationSet) {
            item {
                DestinationRow(
                    label = "Choose output folder",
                    sublabel = "The finished file is saved here",
                    isSet = false,
                    onClick = onChooseDestination,
                )
            }
        }
        item {
            CommandPreview(
                command = command,
                onCopy = onCopyCommand,
                note = "This is the exact mkvmerge command. The staging folder paths stay on this device.",
            )
        }
        item {
            WorkbenchCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Terminal, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("What happens when you tap Mux now", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                    listOf(
                        "mkvmerge runs on this device using the bundled native engine.",
                        "Selected tracks are copied bit for bit. There is no re-encoding.",
                        "One job runs at a time and keeps going while you use other apps.",
                        "The result is saved to ${if (destinationSet) destinationLabel else "the folder you choose"}. Your source files are never changed.",
                    ).forEach { line ->
                        Row(verticalAlignment = Alignment.Top) {
                            Box(modifier = Modifier.padding(top = 6.dp).size(5.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                            Spacer(Modifier.width(10.dp))
                            Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (!engine.ready) Banner(engine.message ?: "The native engine is not ready.", isError = true)
                    if (draft.extraArgs.isNotBlank()) {
                        OutlinedTextField(
                            value = draft.extraArgs,
                            onValueChange = { value -> onUpdateDraft { it.copy(extraArgs = value) } },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Extra arguments") },
                            shape = RoundedCornerShape(16.dp),
                        )
                    }
                }
            }
        }
    }
}
