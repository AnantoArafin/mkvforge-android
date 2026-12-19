// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.mkvforge.mobile.engine.CommandBuilder
import org.mkvforge.mobile.engine.EngineStatus
import org.mkvforge.mobile.engine.Identification
import org.mkvforge.mobile.engine.TrackInfo
import org.mkvforge.mobile.job.JobStatus
import org.mkvforge.mobile.model.formatBytes
import org.mkvforge.mobile.model.formatDuration
import org.mkvforge.mobile.model.languageLabel
import org.mkvforge.mobile.ui.ExtractUiState
import org.mkvforge.mobile.ui.components.Banner
import org.mkvforge.mobile.ui.components.CommandPreview
import org.mkvforge.mobile.ui.components.DestinationRow
import org.mkvforge.mobile.ui.components.EmptyStateCard
import org.mkvforge.mobile.ui.components.InfoChip
import org.mkvforge.mobile.ui.components.PrimaryActionButton
import org.mkvforge.mobile.ui.components.ScreenHeader
import org.mkvforge.mobile.ui.components.ScreenHorizontalPadding
import org.mkvforge.mobile.ui.components.SectionHeader
import org.mkvforge.mobile.ui.components.SoftIconButton
import org.mkvforge.mobile.ui.components.TrackKindBadge
import org.mkvforge.mobile.ui.components.WorkbenchCard

@Composable
fun ExtractScreen(
    state: ExtractUiState,
    engine: EngineStatus,
    plan: List<CommandBuilder.ExtractOutput>,
    previewCommand: String,
    destinationUri: String?,
    destinationLabel: String,
    runningJob: JobStatus.Running?,
    onPickFile: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleTrack: (Int) -> Unit,
    onSetAllTracks: (Boolean) -> Unit,
    onToggleTimestamps: (Int) -> Unit,
    onToggleAttachment: (Int) -> Unit,
    onSetChapters: (Boolean) -> Unit,
    onSetTags: (Boolean) -> Unit,
    onChooseDestination: () -> Unit,
    onStart: () -> Unit,
    onCancelJob: () -> Unit,
    onCopyCommand: () -> Unit,
) {
    val destinationSet = !destinationUri.isNullOrBlank()
    val jobRunning = runningJob != null
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = ScreenHorizontalPadding, end = ScreenHorizontalPadding, top = 16.dp, bottom = 198.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                ScreenHeader(
                    title = "Extract",
                    subtitle = "Pull tracks, attachments, chapters and tags out of an MKV. No quality is lost.",
                    eyebrow = "Lossless demuxer",
                    actions = {
                        SoftIconButton(Icons.Rounded.Settings, "Settings and engine check", onOpenSettings)
                    },
                )
                Spacer(Modifier.height(12.dp))
                FilledTonalButton(onClick = onPickFile, shape = RoundedCornerShape(18.dp), modifier = Modifier.height(48.dp)) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (state.info == null) "Choose an MKV file" else "Choose another file")
                }
            }

            if (runningJob != null) {
                item { ExtractRunningCard(runningJob, onCancelJob) }
            }

            when {
                state.loading -> item { ExtractLoading(state.loadingName) }
                state.error != null -> item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Banner(state.error, isError = true)
                        if (!engine.ready) Banner(engine.message ?: "The native engine is not ready.", isWarning = true)
                    }
                }
                state.info == null -> item {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        EmptyStateCard(
                            icon = Icons.Rounded.CallSplit,
                            title = "Open an MKV to take it apart",
                            body = "mkvextract copies the streams out of a Matroska file. Choose the tracks you want, plus fonts, chapters or tags, then pick a destination folder.",
                            actionLabel = "Choose an MKV file",
                            onAction = onPickFile,
                        )
                        WorkbenchCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("What can come out?", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                ExtractHint(Icons.Rounded.Movie, "Video and audio", "Raw elementary streams: .h264, .h265, .aac, .ac3, .flac, .opus and more.")
                                ExtractHint(Icons.Rounded.Description, "Subtitles", "SubRip (.srt), ASS/SSA (.ass), WebVTT (.vtt) or image subtitles (.sup).")
                                ExtractHint(Icons.Rounded.AttachFile, "Attachments", "Fonts and cover art, with their original file names.")
                                ExtractHint(Icons.Rounded.MenuBook, "Chapters and tags", "Matroska XML documents you can edit or remux.")
                            }
                        }
                    }
                }
                else -> {
                    val info = state.info
                    item { ExtractFileCard(info, state.sourceName ?: info.fileName) }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeader(
                                title = "Tracks",
                                subtitle = "${state.selectedTrackIds.size} of ${info.tracks.size} selected",
                                trailing = {
                                    TextButton(onClick = {
                                        onSetAllTracks(state.selectedTrackIds.size != info.tracks.size)
                                    }) {
                                        Icon(Icons.Rounded.SelectAll, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (state.selectedTrackIds.size == info.tracks.size) "Clear" else "All")
                                    }
                                },
                            )
                            WorkbenchCard {
                                Column {
                                    info.tracks.forEachIndexed { index, track ->
                                        ExtractTrackRow(
                                            track = track,
                                            ordinal = index + 1,
                                            selected = track.id in state.selectedTrackIds,
                                            timestamps = track.id in state.selectedTimestampIds,
                                            onToggle = { onToggleTrack(track.id) },
                                            onToggleTimestamps = { onToggleTimestamps(track.id) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeader(title = "Extras", subtitle = "Attachments, chapters and container tags")
                            WorkbenchCard {
                                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                    info.attachments.forEach { attachment ->
                                        ExtractExtraRow(
                                            icon = Icons.Rounded.AttachFile,
                                            title = attachment.fileName,
                                            subtitle = "${attachment.contentType} · ${formatBytes(attachment.sizeBytes)}",
                                            checked = attachment.id in state.selectedAttachmentIds,
                                            enabled = true,
                                            onChange = { onToggleAttachment(attachment.id) },
                                        )
                                    }
                                    if (info.attachments.isEmpty()) {
                                        ExtractExtraRow(
                                            icon = Icons.Rounded.AttachFile,
                                            title = "No attachments",
                                            subtitle = "This file has no embedded fonts or pictures",
                                            checked = false,
                                            enabled = false,
                                            onChange = {},
                                        )
                                    }
                                    ExtractExtraRow(
                                        icon = Icons.Rounded.MenuBook,
                                        title = "Chapters",
                                        subtitle = if (info.chapters.isEmpty()) "No chapters in this file" else "${info.chapters.size} ${if (info.chapters.size == 1) "chapter" else "chapters"} → Matroska XML",
                                        checked = state.wantChapters,
                                        enabled = info.chapters.isNotEmpty(),
                                        onChange = onSetChapters,
                                    )
                                    ExtractExtraRow(
                                        icon = Icons.Rounded.Label,
                                        title = "Tags",
                                        subtitle = "Global and track tags → Matroska XML",
                                        checked = state.wantTags,
                                        enabled = true,
                                        onChange = onSetTags,
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeader(title = "Destination", subtitle = "${plan.size} ${if (plan.size == 1) "file" else "files"} will be created")
                            DestinationRow(
                                label = if (destinationSet) "Save to · $destinationLabel" else "Choose output folder",
                                sublabel = if (destinationSet) "Tap to change. Existing files are kept; new ones get a fresh name." else "Needed before extracting",
                                isSet = destinationSet,
                                onClick = onChooseDestination,
                                tag = "extract_destination",
                            )
                            if (plan.isNotEmpty()) {
                                WorkbenchCard {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        plan.forEach { output ->
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier.size(28.dp).clip(RoundedCornerShape(9.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        when (output.mode) {
                                                            CommandBuilder.ExtractMode.Tracks, CommandBuilder.ExtractMode.Timestamps -> Icons.Rounded.Movie
                                                            CommandBuilder.ExtractMode.Attachments -> Icons.Rounded.AttachFile
                                                            CommandBuilder.ExtractMode.Chapters -> Icons.Rounded.MenuBook
                                                            CommandBuilder.ExtractMode.Tags -> Icons.Rounded.Label
                                                        },
                                                        contentDescription = null,
                                                        modifier = Modifier.size(15.dp),
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                Spacer(Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(output.displayName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(output.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                Banner("Select at least one track, attachment, chapter set or tags to extract.", isWarning = true)
                            }
                        }
                    }
                    item {
                        CommandPreview(
                            command = previewCommand.ifBlank { "mkvextract <source.mkv> tracks …" },
                            onCopy = onCopyCommand,
                            note = "Exactly what runs on this device. Raw streams keep their original encoded data.",
                        )
                    }
                }
            }
        }

        if (state.info != null) {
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
                        Text("Extract", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "${plan.size} ${if (plan.size == 1) "output file" else "output files"}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    PrimaryActionButton(
                        text = if (jobRunning) "Job running" else "Extract now",
                        icon = if (jobRunning) Icons.Rounded.Bolt else Icons.Rounded.PlayArrow,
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
private fun ExtractLoading(name: String?) {
    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(modifier = Modifier.size(42.dp), strokeWidth = 4.dp)
            Spacer(Modifier.height(16.dp))
            Text("Reading ${name ?: "file"}…", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(4.dp))
            Text("Copying to staging and listing every track", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ExtractRunningCard(job: JobStatus.Running, onCancel: () -> Unit) {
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
private fun ExtractHint(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, body: String) {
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
private fun ExtractFileCard(info: Identification, sourceName: String) {
    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.tertiaryContainer, contentColor = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(15.dp)).background(MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Storage, contentDescription = null, modifier = Modifier.size(23.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(sourceName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(info.containerType, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.74f))
                }
                InfoChip(text = "MKV", container = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.12f), content = MaterialTheme.colorScheme.onTertiaryContainer)
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoChip("${info.tracks.size} tracks", container = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.10f), content = MaterialTheme.colorScheme.onTertiaryContainer)
                info.durationMs?.let { InfoChip(formatDuration(it), icon = Icons.Rounded.Schedule, container = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.10f), content = MaterialTheme.colorScheme.onTertiaryContainer) }
                info.sizeBytes?.let { InfoChip(formatBytes(it), container = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.10f), content = MaterialTheme.colorScheme.onTertiaryContainer) }
            }
        }
    }
}

@Composable
private fun ExtractTrackRow(
    track: TrackInfo,
    ordinal: Int,
    selected: Boolean,
    timestamps: Boolean,
    onToggle: () -> Unit,
    onToggleTimestamps: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(start = 6.dp, end = 10.dp, top = 6.dp, bottom = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = selected, onCheckedChange = { onToggle() })
            TrackKindBadge(track.type, size = 36.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(track.codecName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "Track $ordinal · ${languageLabel(track.displayLanguage)}" +
                        (if (!track.name.isNullOrBlank()) " · ${track.name}" else "") +
                        if (selected) " · .${org.mkvforge.mobile.engine.IdentificationParser.defaultExtension(track.type, track.codec)}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(
                onClick = onToggleTimestamps,
                shape = CircleShape,
                color = if (timestamps) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = if (timestamps) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Schedule, contentDescription = "Also extract timestamps for track $ordinal", modifier = Modifier.size(18.dp))
                }
            }
        }
        if (timestamps) {
            Text(
                "Also exports timestamps_v2 for this track",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 58.dp, top = 2.dp, bottom = 4.dp),
            )
        }
    }
}

@Composable
private fun ExtractExtraRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val contentColor = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    Row(
        modifier = Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = { onChange(!checked) }).padding(start = 6.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = onChange, enabled = enabled)
        Box(
            modifier = Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(if (enabled) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = contentColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.55f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
