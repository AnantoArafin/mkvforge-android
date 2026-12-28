// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.mkvforge.mobile.engine.EngineStatus
import org.mkvforge.mobile.job.JobStatus
import org.mkvforge.mobile.model.RecentFile
import org.mkvforge.mobile.model.ThemeMode
import org.mkvforge.mobile.model.formatBytes
import org.mkvforge.mobile.model.formatDuration
import org.mkvforge.mobile.model.formatRelativeTime
import org.mkvforge.mobile.ui.AppDestination
import org.mkvforge.mobile.ui.MuxUiState
import org.mkvforge.mobile.ui.components.BrandMark
import org.mkvforge.mobile.ui.components.InfoChip
import org.mkvforge.mobile.ui.components.LocalBottomDockInset
import org.mkvforge.mobile.ui.components.MiniStat
import org.mkvforge.mobile.ui.components.ScreenHorizontalPadding
import org.mkvforge.mobile.ui.components.SectionHeader
import org.mkvforge.mobile.ui.components.SoftIconButton
import org.mkvforge.mobile.ui.theme.LocalLiteMode
import org.mkvforge.mobile.ui.theme.Tangerine

private val ENGINE_VERSION_REGEX = Regex("v?([0-9]+\\.[0-9]+(?:\\.[0-9]+)?)")

/** Recent files shown on Home before the "show all" button. */
private const val RECENTS_PREVIEW = 1

private val HOME_TIPS = listOf(
    "Drag the handle in Tracks to change the track order before you mux.",
    "Drop the video track and leave format on Auto to get an audio-only MKA file.",
    "Tap Inspect on Home to read a file with the full MediaInfo library.",
    "Failed or cancelled jobs keep their working files, so you can try again.",
    "Set a default output folder in Settings → Storage to skip the save question.",
    "Long-press a button with a link to copy the link.",
)

@Composable
fun HomeScreen(
    engine: EngineStatus,
    recents: List<RecentFile>,
    destinationLabel: String,
    destinationSet: Boolean,
    defaultFolderEnabled: Boolean,
    themeMode: ThemeMode,
    mux: MuxUiState,
    runningJob: JobStatus.Running?,
    onCycleTheme: () -> Unit,
    onRefreshEngine: () -> Unit,
    onNavigate: (AppDestination) -> Unit,
    onOpenRecent: (RecentFile) -> Unit,
    onRemoveRecent: (RecentFile) -> Unit,
    onClearRecents: () -> Unit,
    onInspectFile: () -> Unit,
    onCancelJob: () -> Unit,
    onShowLog: () -> Unit = {},
) {
    var showAllRecents by rememberSaveable { mutableStateOf(false) }
    val visibleRecents = if (showAllRecents) recents else recents.take(RECENTS_PREVIEW)
    val draft = mux.draft
    val workspaceActive = draft.sources.isNotEmpty()
    val keptTracks = draft.orderedTracks.count { it.second.included }
    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = ScreenHorizontalPadding,
            end = ScreenHorizontalPadding,
            top = 8.dp,
            bottom = LocalBottomDockInset.current + 58.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandMark(size = 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MKV Forge",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "MATROSKA WORKBENCH",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 1.4.sp,
                    )
                }
                SoftIconButton(
                    icon = when (themeMode) {
                        ThemeMode.System -> Icons.Rounded.BrightnessAuto
                        ThemeMode.Light -> Icons.Rounded.LightMode
                        ThemeMode.Dark -> Icons.Rounded.DarkMode
                    },
                    contentDescription = "Change theme (${themeMode.label})",
                    onClick = onCycleTheme,
                )
            }
        }

        if (runningJob != null) {
            item { RunningJobStrip(job = runningJob, onCancel = onCancelJob, onShowLog = onShowLog) }
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (workspaceActive) Icons.Rounded.Tune else Icons.Rounded.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (workspaceActive) "Lab workspace" else "Start a job",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (workspaceActive) {
                                    "${draft.sources.size} ${if (draft.sources.size == 1) "file" else "files"} ready to mux"
                                } else {
                                    "Import files and keep every stream bit for bit"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (workspaceActive) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            MiniStat(
                                value = draft.sources.size.toString(),
                                label = "Files",
                                icon = Icons.Rounded.FolderOpen,
                                modifier = Modifier.weight(1f),
                                container = MaterialTheme.colorScheme.surfaceContainerHigh,
                            )
                            MiniStat(
                                value = keptTracks.toString(),
                                label = "Tracks",
                                icon = Icons.Rounded.Tune,
                                modifier = Modifier.weight(1f),
                                container = MaterialTheme.colorScheme.surfaceContainerHigh,
                            )
                            MiniStat(
                                value = draft.finalExportFormat.extension.uppercase(),
                                label = "Output",
                                icon = Icons.Rounded.Movie,
                                modifier = Modifier.weight(1f),
                                container = MaterialTheme.colorScheme.surfaceContainerHigh,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FilledTonalButton(
                            onClick = { onNavigate(AppDestination.Lab) },
                            modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (workspaceActive) "Open Lab" else "Import files")
                        }
                        OutlinedButton(
                            onClick = onInspectFile,
                            modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Inspect")
                        }
                    }
                }
            }
        }

        item {
            StatusCard(
                engine = engine,
                onRefreshEngine = onRefreshEngine,
            )
        }

        if (recents.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Recent files",
                    subtitle = "Tap to inspect. Files stay on this device.",
                    trailing = {
                        TextButton(onClick = onClearRecents) { Text("Clear all") }
                    },
                )
            }
            items(count = visibleRecents.size, key = { index -> visibleRecents[index].path }) { index ->
                val recent = visibleRecents[index]
                RecentFileCard(
                    recent = recent,
                    onClick = { onOpenRecent(recent) },
                    onRemove = { onRemoveRecent(recent) },
                )
            }
            if (recents.size > RECENTS_PREVIEW) {
                item {
                    TextButton(onClick = { showAllRecents = !showAllRecents }, modifier = Modifier.fillMaxWidth()) {
                        Icon(
                            if (showAllRecents) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (showAllRecents) {
                                "Show fewer"
                            } else {
                                "Show all ${recents.size} files"
                            },
                        )
                    }
                }
            }
        } else {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("No recent files", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "Imported and inspected files show up here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        item { TipCard() }

    }

    }
}

@Composable
private fun StatusCard(
    engine: EngineStatus,
    onRefreshEngine: () -> Unit,
) {
    val version = remember(engine.tools) {
        engine.tools.values.firstOrNull()?.let { ENGINE_VERSION_REGEX.find(it)?.groupValues?.get(1) }
    }
    val engineTone = when {
        engine.ready -> MaterialTheme.colorScheme.primary
        !engine.checked -> Tangerine
        else -> MaterialTheme.colorScheme.error
    }
    val engineValue = when {
        engine.ready -> "v${version ?: "104.0"} - Ready"
        !engine.checked -> "Checking…"
        else -> "Unavailable"
    }
    val mediaInfoTone = when {
        engine.mediaInfoVersion != null -> MaterialTheme.colorScheme.primary
        engine.checked -> MaterialTheme.colorScheme.error
        else -> Tangerine
    }
    val mediaInfoValue = when {
        engine.mediaInfoVersion != null -> "v${engine.mediaInfoVersion} - Ready"
        engine.checked -> "Unavailable"
        else -> "Checking…"
    }
    val ffmpegVersion = engine.ffmpegVersion?.let { ENGINE_VERSION_REGEX.find(it)?.groupValues?.get(1) }
    val ffmpegTone = when {
        engine.ffmpegReady -> MaterialTheme.colorScheme.primary
        engine.checked -> MaterialTheme.colorScheme.error
        else -> Tangerine
    }
    val ffmpegValue = when {
        engine.ffmpegReady -> ffmpegVersion?.let { "v$it - Ready" } ?: "Ready"
        engine.checked -> "Unavailable"
        else -> "Checking…"
    }
    Surface(
        onClick = onRefreshEngine,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                Text(
                    text = "Core packages",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "Status",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                    modifier = Modifier.weight(1f),
                )
            }
            StatusRow(
                icon = Icons.Rounded.Bolt,
                label = "MKV Tools",
                value = engineValue,
                tone = engineTone,
            )
            StatusRow(
                icon = Icons.Rounded.Info,
                label = "MediaInfo",
                value = mediaInfoValue,
                tone = mediaInfoTone,
            )
            StatusRow(
                icon = Icons.Rounded.Movie,
                label = "FFmpeg",
                value = ffmpegValue,
                tone = ffmpegTone,
            )
        }
    }
}

@Composable
private fun StatusRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    tone: Color,
) {
    Box(
        modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, contentDescription = null, tint = tone, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TipCard() {
    val tips = HOME_TIPS.take(5)
    val pagerState = rememberPagerState(pageCount = { tips.size })
    val lite = LocalLiteMode.current
    LaunchedEffect(pagerState, lite) {
        // Lite mode turns off the automatic tip animation.
        if (lite) return@LaunchedEffect
        while (true) {
            delay(4000)
            if (!pagerState.isScrollInProgress) {
                val next = (pagerState.currentPage + 1) % tips.size
                runCatching { pagerState.animateScrollToPage(next) }
            }
        }
    }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth(),
            ) { page ->
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "TIP",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.2.sp,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tips[page],
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalArrangement = Arrangement.End,
            ) {
                repeat(tips.size) { index ->
                    val selected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .size(if (selected) 5.dp else 3.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.35f),
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentFileCard(recent: RecentFile, onClick: () -> Unit, onRemove: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Movie, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = recent.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = listOfNotNull(
                        recent.containerType.substringBefore(" version").ifBlank { null },
                        "${recent.trackCount} ${if (recent.trackCount == 1) "track" else "tracks"}",
                        recent.durationMs?.let { formatDuration(it) },
                        formatBytes(recent.sizeBytes),
                        formatRelativeTime(recent.lastUsedMillis),
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.Transparent),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.material3.IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Remove from recent files", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
                }
            }
        }
    }
}

@Composable
private fun RunningJobStrip(job: JobStatus.Running, onCancel: () -> Unit, onShowLog: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("${job.kind.label} · ${job.title}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(job.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                TextButton(onClick = onShowLog) { Text("Log") }
                TextButton(onClick = onCancel) { Text("Cancel") }
            }
            Spacer(Modifier.height(8.dp))
            if (job.progress != null) {
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { job.progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    drawStopIndicator = {},
                )
            } else {
                androidx.compose.material3.LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
            }
        }
    }
}
