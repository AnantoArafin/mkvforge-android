// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.ui.screens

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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Subtitles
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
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
import org.mkvforge.mobile.ui.components.EmptyStateCard
import org.mkvforge.mobile.ui.components.FeatureRow
import org.mkvforge.mobile.ui.components.InfoChip
import org.mkvforge.mobile.ui.components.LocalBottomDockInset
import org.mkvforge.mobile.ui.components.MiniStat
import org.mkvforge.mobile.ui.components.PillTabs
import org.mkvforge.mobile.ui.components.ScreenHeader
import org.mkvforge.mobile.ui.components.ScreenHorizontalPadding
import org.mkvforge.mobile.ui.components.SectionHeader
import org.mkvforge.mobile.ui.components.StatTile
import org.mkvforge.mobile.ui.components.TrackKindBadge
import org.mkvforge.mobile.ui.components.WorkbenchCard

private val INSPECT_TABS = listOf("General", "Video", "Audio", "Subtitles", "Chapters & extras", "Element tree")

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
    onSetTab: (Int) -> Unit,
    onToLab: () -> Unit,
    onToExtract: () -> Unit,
    onCopyTree: () -> Unit,
) {
    val bottomInset = LocalBottomDockInset.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomInset + 28.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = ScreenHorizontalPadding).padding(top = 16.dp, bottom = 8.dp)) {
                ScreenHeader(
                    title = "Inspect",
                    subtitle = "See what is inside any Matroska, WebM or media file.",
                    eyebrow = "File inspector",
                )
                Spacer(Modifier.height(12.dp))
                FilledTonalButton(onClick = onPickFile, shape = RoundedCornerShape(16.dp), modifier = Modifier.height(44.dp)) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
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
                        body = "Pick an MKV, WebM, MP4, MOV or audio file. The track list, codec details and element tree show up here.",
                        actionLabel = "Choose a media file",
                        onAction = onPickFile,
                        compact = true,
                    )
                    WorkbenchCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            SectionHeader(title = "What you get", subtitle = "All tools run locally. Nothing is uploaded.")
                            FeatureRow(Icons.Rounded.Movie, "Track list", "Every video, audio and subtitle track with its language and flags")
                            FeatureRow(
                                icon = Icons.Rounded.Memory,
                                title = "Codec details",
                                body = "Codec, resolution, channels, bit depth and more",
                                container = MaterialTheme.colorScheme.tertiaryContainer,
                                content = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                            FeatureRow(
                                icon = Icons.Rounded.Terminal,
                                title = "Element tree",
                                body = "The native mkvinfo tree for Matroska files",
                                container = MaterialTheme.colorScheme.secondaryContainer,
                                content = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                    SectionHeader(title = "Supported files", subtitle = "Matroska first, other containers when FFmpeg is ready")
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("MKV", "WebM", "MKA", "MKS", "MP4", "MOV", "AVI", "TS", "FLAC", "MP3").forEach { format ->
                            InfoChip(text = format, container = MaterialTheme.colorScheme.surfaceContainerHigh, content = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        } else {
            val info = state.info
            item {
                Column(modifier = Modifier.padding(horizontal = ScreenHorizontalPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FileHeroCard(info)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        MiniStat(
                            value = info.videoTracks.size.toString(),
                            label = "Video",
                            icon = Icons.Rounded.Movie,
                            modifier = Modifier.weight(1f),
                            container = MaterialTheme.colorScheme.tertiaryContainer,
                            content = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                        MiniStat(
                            value = info.audioTracks.size.toString(),
                            label = "Audio",
                            icon = Icons.Rounded.MusicNote,
                            modifier = Modifier.weight(1f),
                            container = MaterialTheme.colorScheme.secondaryContainer,
                            content = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        MiniStat(
                            value = info.subtitleTracks.size.toString(),
                            label = "Subtitles",
                            icon = Icons.Rounded.Subtitles,
                            modifier = Modifier.weight(1f),
                            container = MaterialTheme.colorScheme.primaryContainer,
                            content = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    if (info.errors.isNotEmpty()) Banner(info.errors.joinToString("\n"), isError = true)
                    if (info.warnings.isNotEmpty()) Banner(info.warnings.joinToString("\n"), isWarning = true)
                    if (state.convertedWithFfmpeg) {
                        Banner("FFmpeg made a Matroska working copy of this ${info.containerType} file. Lab and Extract use that copy.", isWarning = false)
                    } else if (state.conversionError != null) {
                        Banner(state.conversionError, isWarning = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        FilledTonalButton(
                            onClick = onToLab,
                            enabled = state.conversionError == null || info.isMatroska,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Use in Lab", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onToExtract,
                            enabled = state.conversionError == null || info.isMatroska,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Icon(Icons.Rounded.CallSplit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Extract", maxLines = 1)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
            item { PillTabs(tabs = INSPECT_TABS, selectedIndex = state.tab, onSelect = onSetTab) }
            item { Spacer(Modifier.height(12.dp)) }
            when (state.tab) {
                0 -> generalItems(info)
                1 -> trackTypeItems(info, "video")
                2 -> trackTypeItems(info, "audio")
                3 -> trackTypeItems(info, "subtitles")
                4 -> extrasItems(info, state.treeError, onCopyTree)
                else -> treeItems(state.tree, state.treeError, onCopyTree)
            }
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
                Text("“${info.title}”", style = MaterialTheme.typography.titleMedium, fontStyle = FontStyle.Italic)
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

private fun LazyListScope.generalItems(info: Identification) {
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
                    Text("General", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    DetailRow("Container", info.containerType)
                    DetailRow("Segment title", info.title ?: "Not set")
                    DetailRow("Muxing app", info.muxingApp ?: "Not recorded")
                    DetailRow("Writing app", info.writingApp ?: "Not recorded")
                    DetailRow("Date (UTC)", info.dateUtc ?: "Not recorded")
                    DetailRow("Duration", if (info.durationMs != null) "${info.durationMs} ms (${formatDuration(info.durationMs)})" else "Not recorded")
                    DetailRow("Size", info.sizeBytes?.let { "$it bytes (${formatBytes(it)})" } ?: "Unknown")
                    DetailRow("Attachments", info.attachments.size.toString())
                    DetailRow("Chapters", info.chapters.size.toString())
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

/** Shows all tracks of one type as separate cards, so any number of tracks stays readable. */
private fun LazyListScope.trackTypeItems(info: Identification, type: String) {
    val tracks = when (type) {
        "video" -> info.videoTracks
        "audio" -> info.audioTracks
        "subtitles" -> info.subtitleTracks
        else -> info.otherTracks
    }
    val label = when (type) {
        "video" -> "video"
        "audio" -> "audio"
        "subtitles" -> "subtitle"
        else -> "other"
    }
    if (tracks.isEmpty()) {
        item {
            Column(modifier = Modifier.padding(horizontal = ScreenHorizontalPadding)) {
                Banner("This file has no $label tracks.", isWarning = true)
            }
        }
        return
    }
    item {
        Column(modifier = Modifier.padding(horizontal = ScreenHorizontalPadding).padding(bottom = 4.dp)) {
            SectionHeader(
                title = "${label.replaceFirstChar { it.uppercase() }} tracks (${tracks.size})",
                subtitle = "Each track is shown separately with its own details.",
            )
        }
    }
    items(tracks.size) { index ->
        val track = tracks[index]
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

private fun LazyListScope.extrasItems(info: Identification, treeError: String?, onCopyTree: () -> Unit) {
    item {
        Column(modifier = Modifier.padding(horizontal = ScreenHorizontalPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
            if (treeError != null) {
                Text(treeError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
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

private fun LazyListScope.treeItems(tree: String?, treeError: String?, onCopy: () -> Unit) {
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
                    subtitle = "${tree.lines().size} elements shown. Tree mode stops at the first cluster, like mkvinfo on the desktop.",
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
            }
        }
    }
}
