// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.mkvforge.mobile.engine.AttachmentInfo
import org.mkvforge.mobile.engine.EngineStatus
import org.mkvforge.mobile.engine.Identification
import org.mkvforge.mobile.engine.TrackInfo
import org.mkvforge.mobile.model.formatBytes
import org.mkvforge.mobile.model.formatDuration
import org.mkvforge.mobile.model.languageLabel
import org.mkvforge.mobile.ui.InspectUiState
import org.mkvforge.mobile.ui.components.Banner
import org.mkvforge.mobile.ui.components.CommandPreview
import org.mkvforge.mobile.ui.components.EmptyStateCard
import org.mkvforge.mobile.ui.components.InfoChip
import org.mkvforge.mobile.ui.components.PillTabs
import org.mkvforge.mobile.ui.components.ScreenHeader
import org.mkvforge.mobile.ui.components.ScreenHorizontalPadding
import org.mkvforge.mobile.ui.components.SectionHeader
import org.mkvforge.mobile.ui.components.SoftIconButton
import org.mkvforge.mobile.ui.components.StatTile
import org.mkvforge.mobile.ui.components.TrackKindBadge
import org.mkvforge.mobile.ui.components.WorkbenchCard

private val INSPECT_TABS = listOf("Overview", "Tracks", "Extras", "Element tree")

private val TRACK_DETAIL_KEYS = setOf(
    "pixel_dimensions", "display_dimensions", "video_fps", "default_duration",
    "channels", "sampling_frequency", "sampling_frequency_output", "bits_per_sample", "audio_channels", "audio_sampling_rate",
    "sub_charenc", "max_block_addition_id", "codec_private_length", "language_ietf", "enabled_track",
)

@Composable
fun InspectScreen(
    state: InspectUiState,
    engine: EngineStatus,
    onPickFile: () -> Unit,
    onOpenSettings: () -> Unit,
    onSetTab: (Int) -> Unit,
    onToExtract: () -> Unit,
    onToEdit: () -> Unit,
    onCopyJson: () -> Unit,
    onCopyTree: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = ScreenHorizontalPadding).padding(top = 16.dp, bottom = 8.dp)) {
                ScreenHeader(
                    title = "Inspect",
                    subtitle = "See what is inside any Matroska, WebM or media file.",
                    eyebrow = "File inspector",
                    actions = {
                        SoftIconButton(Icons.Rounded.Settings, "Settings and engine check", onOpenSettings)
                    },
                )
                Spacer(Modifier.height(14.dp))
                FilledTonalButton(onClick = onPickFile, shape = RoundedCornerShape(18.dp), modifier = Modifier.height(48.dp)) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (state.info == null) "Choose a media file" else "Inspect another file")
                }
            }
        }

        if (state.loading) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 56.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(modifier = Modifier.size(42.dp), strokeWidth = 4.dp)
                        Spacer(Modifier.height(16.dp))
                        Text("Reading ${state.loadingName ?: "file"}…", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(4.dp))
                        Text("Copying to staging and running mkvmerge -J", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else if (state.error != null) {
            item {
                Column(modifier = Modifier.padding(horizontal = ScreenHorizontalPadding, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Banner(state.error, isError = true)
                    if (!engine.ready) Banner(engine.message ?: "The native engine is not ready.", isWarning = true)
                }
            }
        } else if (state.info == null) {
            item {
                Column(modifier = Modifier.padding(horizontal = ScreenHorizontalPadding, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Search,
                        title = "No file loaded",
                        body = "Pick an MKV, WebM, MP4, MOV or audio file. You get a track list, codec details and, for Matroska files, the native mkvinfo element tree.",
                        actionLabel = "Choose a media file",
                        onAction = onPickFile,
                    )
                    InfoBannerRow(Icons.Rounded.Memory, "Powered by mkvmerge -J and mkvinfo", "Both tools run locally. Nothing is uploaded.")
                    InfoBannerRow(Icons.Rounded.CallSplit, "Turn insight into action", "Send the file straight to Extract or Edit from the header card.")
                }
            }
        } else {
            val info = state.info
            item {
                Column(modifier = Modifier.padding(horizontal = ScreenHorizontalPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FileHeroCard(info)
                    if (info.errors.isNotEmpty()) Banner(info.errors.joinToString("\n"), isError = true)
                    if (info.warnings.isNotEmpty()) Banner(info.warnings.joinToString("\n"), isWarning = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        FilledTonalButton(
                            onClick = onToExtract,
                            enabled = info.isMatroska,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Icon(Icons.Rounded.CallSplit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Extract")
                        }
                        OutlinedButton(
                            onClick = onToEdit,
                            enabled = info.isMatroska,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit header")
                        }
                    }
                    if (!info.isMatroska) {
                        Text(
                            "Extract and Edit need a Matroska or WebM file. Source analysis for ${info.containerType} still works here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
            item { PillTabs(tabs = INSPECT_TABS, selectedIndex = state.tab, onSelect = onSetTab) }
            item { Spacer(Modifier.height(12.dp)) }
            when (state.tab) {
                0 -> overviewItems(info)
                1 -> trackItems(info)
                2 -> extrasItems(info, state.treeError)
                else -> treeItems(state.tree, state.treeError, state.info.fileName, onCopyTree)
            }
        }
    }
}

@Composable
private fun InfoBannerRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, body: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun FileHeroCard(info: Identification) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(46.dp).clip(RoundedCornerShape(15.dp)).background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(25.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(info.fileName, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        info.containerType,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.74f),
                    )
                }
            }
            if (!info.title.isNullOrBlank()) {
                Spacer(Modifier.height(14.dp))
                Text("“${info.title}”", style = MaterialTheme.typography.titleMedium, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                StatTile(
                    value = info.tracks.size.toString(),
                    label = "Tracks",
                    icon = Icons.Rounded.Movie,
                    container = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.10f),
                    content = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    value = formatDuration(info.durationMs),
                    label = "Duration",
                    icon = Icons.Rounded.Schedule,
                    container = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.10f),
                    content = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    value = formatBytes(info.sizeBytes),
                    label = "Size",
                    icon = Icons.Rounded.Storage,
                    container = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.10f),
                    content = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.overviewItems(info: Identification) {
    item {
        Column(modifier = Modifier.padding(horizontal = ScreenHorizontalPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            WorkbenchCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Track mix", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MixTile("Video", info.videoTracks.size, MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer, Modifier.weight(1f))
                        MixTile("Audio", info.audioTracks.size, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, Modifier.weight(1f))
                        MixTile("Subs", info.subtitleTracks.size, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, Modifier.weight(1f))
                        MixTile("Other", info.otherTracks.size, MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
                    }
                }
            }
            WorkbenchCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Container details", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    DetailRow("Container", info.containerType)
                    DetailRow("Segment title", info.title ?: "Not set")
                    DetailRow("Muxing app", info.muxingApp ?: "Not recorded")
                    DetailRow("Writing app", info.writingApp ?: "Not recorded")
                    DetailRow("Date (UTC)", info.dateUtc ?: "Not recorded")
                    DetailRow("Duration", if (info.durationMs != null) "${info.durationMs} ms (${formatDuration(info.durationMs)})" else "Not recorded")
                    DetailRow("Size", info.sizeBytes?.let { "$it bytes (${formatBytes(it)})" } ?: "Unknown")
                    DetailRow("Attachments", info.attachments.size.toString())
                    DetailRow("Chapters", info.chapters.size.toString())
                    DetailRow("Identification format", "mkvmerge JSON v20")
                }
            }
        }
    }
}

@Composable
private fun MixTile(label: String, count: Int, container: Color, content: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(16.dp)).background(container).padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(count.toString(), style = MaterialTheme.typography.headlineSmall, color = content, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = content.copy(alpha = 0.75f), maxLines = 1)
    }
}

@Composable
fun DetailRow(label: String, value: String, mono: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(112.dp),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = if (mono) FontFamily.Monospace else FontFamily.SansSerif,
                fontSize = if (mono) 13.sp else 14.sp,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.trackItems(info: Identification) {
    if (info.tracks.isEmpty()) {
        item {
            Column(modifier = Modifier.padding(horizontal = ScreenHorizontalPadding)) {
                Banner("mkvmerge did not find any tracks in this file.", isWarning = true)
            }
        }
        return
    }
    items(info.tracks.size) { index ->
        val track = info.tracks[index]
        Column(modifier = Modifier.padding(horizontal = ScreenHorizontalPadding, vertical = 6.dp)) {
            TrackDetailCard(index + 1, track)
        }
    }
}

@Composable
private fun TrackDetailCard(ordinal: Int, track: TrackInfo) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TrackKindBadge(track.type, size = 42.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.codecName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text("Track $ordinal · ID ${track.id} · ${track.codec}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                InfoChip(
                    text = track.typeLabel,
                    container = MaterialTheme.colorScheme.primaryContainer,
                    content = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                InfoChip(track.name ?: "Unnamed", icon = Icons.Rounded.Description, container = MaterialTheme.colorScheme.surfaceContainerHigh, content = MaterialTheme.colorScheme.onSurface)
                InfoChip(languageLabel(track.displayLanguage), icon = Icons.Rounded.Movie, container = MaterialTheme.colorScheme.surfaceContainerHigh, content = MaterialTheme.colorScheme.onSurfaceVariant)
                if (track.defaultTrack) InfoChip("Default", container = MaterialTheme.colorScheme.tertiaryContainer, content = MaterialTheme.colorScheme.onTertiaryContainer)
                if (track.forcedTrack) InfoChip("Forced", container = MaterialTheme.colorScheme.secondaryContainer, content = MaterialTheme.colorScheme.onSecondaryContainer)
            }
            val interesting = remember(track) {
                track.properties.keys.filter { key ->
                    key in TRACK_DETAIL_KEYS || (!key.startsWith("language") && !key.endsWith("_track") && key != "track_name")
                }.sorted()
            }
            if (interesting.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        interesting.forEach { key ->
                            val label = track.propertyLabel(key) ?: return@forEach
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                                Text(key.replace('_', ' '), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(128.dp))
                                Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.extrasItems(info: Identification, treeError: String?) {
    item {
        Column(modifier = Modifier.padding(horizontal = ScreenHorizontalPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            WorkbenchCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Attachments (${info.attachments.size})", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                    if (info.attachments.isEmpty()) {
                        Text("No attachments in this file.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        info.attachments.forEach { attachment -> AttachmentRow(attachment) }
                    }
                }
            }
            WorkbenchCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Chapters (${info.chapters.size})", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                    if (info.chapters.isEmpty()) {
                        Text("No chapters in this file.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        info.chapters.take(60).forEachIndexed { index, chapter ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text("%02d".format(index + 1), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(28.dp))
                                Text(chapter.title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(formatDuration(chapter.startMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (info.chapters.size > 60) {
                            Text("… and ${info.chapters.size - 60} more", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            if (!info.isMatroska) Banner("Element tree and container editing are only available for Matroska and WebM files.", isWarning = true)
            if (treeError != null) Text(treeError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AttachmentRow(attachment: AttachmentInfo) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(attachment.fileName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(attachment.contentType, formatBytes(attachment.sizeBytes), attachment.description.takeIf { it.isNotBlank() }).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.treeItems(tree: String?, treeError: String?, fileName: String, onCopy: () -> Unit) {
    item {
        Column(modifier = Modifier.padding(horizontal = ScreenHorizontalPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (tree.isNullOrBlank()) {
                EmptyStateCard(
                    icon = Icons.Rounded.Terminal,
                    title = "No element tree",
                    body = treeError ?: "mkvinfo did not return any elements for this file.",
                    compact = true,
                )
            } else {
                SectionHeader(
                    title = "mkvinfo tree",
                    subtitle = "${remember(tree) { tree.lines().size }} elements shown. Tree mode stops at the first cluster, like mkvinfo on the desktop.",
                    trailing = {
                        TextButton(onClick = onCopy) { Text("Copy") }
                    },
                )
                Surface(shape = MaterialTheme.shapes.large, color = Color(0xFF0B1116), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = tree,
                        color = Color(0xFFDDF5B3),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.5.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(16.dp),
                    )
                }
                Text(
                    "The complete JSON identification is in the Overview tab if you need to copy raw details.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
