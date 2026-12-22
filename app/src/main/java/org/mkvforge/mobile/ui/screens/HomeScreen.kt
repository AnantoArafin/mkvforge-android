// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CallMerge
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.mkvforge.mobile.engine.EngineStatus
import org.mkvforge.mobile.job.JobKind
import org.mkvforge.mobile.job.JobStatus
import org.mkvforge.mobile.model.RecentFile
import org.mkvforge.mobile.model.ThemeMode
import org.mkvforge.mobile.model.formatBytes
import org.mkvforge.mobile.model.formatDuration
import org.mkvforge.mobile.model.formatRelativeTime
import org.mkvforge.mobile.ui.AppDestination
import org.mkvforge.mobile.ui.components.BrandMark
import org.mkvforge.mobile.ui.components.EmptyStateCard
import org.mkvforge.mobile.ui.components.InfoChip
import org.mkvforge.mobile.ui.components.ScreenHorizontalPadding
import org.mkvforge.mobile.ui.components.SectionHeader
import org.mkvforge.mobile.ui.components.SoftIconButton
import org.mkvforge.mobile.ui.theme.Aqua
import org.mkvforge.mobile.ui.theme.Ink
import org.mkvforge.mobile.ui.theme.Lime
import org.mkvforge.mobile.ui.theme.Tangerine

private val ENGINE_VERSION_REGEX = Regex("v?([0-9]+\\.[0-9]+(?:\\.[0-9]+)?)")

@Composable
fun HomeScreen(
    engine: EngineStatus,
    recents: List<RecentFile>,
    themeMode: ThemeMode,
    runningJob: JobStatus.Running?,
    onCycleTheme: () -> Unit,
    onRefreshEngine: () -> Unit,
    onNavigate: (AppDestination) -> Unit,
    onOpenRecent: (RecentFile) -> Unit,
    onRemoveRecent: (RecentFile) -> Unit,
    onInspectFile: () -> Unit,
    onCancelJob: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenHorizontalPadding, end = ScreenHorizontalPadding, top = 8.dp, bottom = org.mkvforge.mobile.ui.components.LocalBottomDockInset.current + 26.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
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

        item {
            HeroCard(onNewLab = { onNavigate(AppDestination.Lab) }, onInspect = onInspectFile)
        }

        if (runningJob != null) {
            item {
                RunningJobStrip(job = runningJob, onCancel = onCancelJob)
            }
        }

        item {
            EngineStrip(engine = engine, onRefreshEngine = onRefreshEngine)
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(title = "Quick tools", subtitle = "Every tool, built for touch")
                QuickToolRow(
                    left = QuickTool(
                        title = "Inspect",
                        blurb = "Tracks, codecs and the element tree",
                        icon = Icons.Rounded.Search,
                        container = MaterialTheme.colorScheme.tertiaryContainer,
                        content = MaterialTheme.colorScheme.onTertiaryContainer,
                        onClick = { onInspectFile() },
                    ),
                    right = QuickTool(
                        title = "Lab",
                        blurb = "Mux, edit, convert and extract",
                        icon = Icons.Rounded.Tune,
                        container = MaterialTheme.colorScheme.secondaryContainer,
                        content = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = { onNavigate(AppDestination.Lab) },
                    ),
                )
                QuickToolRow(
                    left = QuickTool(
                        title = "Extract",
                        blurb = "Pull out tracks, fonts and chapters",
                        icon = Icons.Rounded.CallSplit,
                        container = MaterialTheme.colorScheme.primaryContainer,
                        content = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = { onNavigate(AppDestination.Lab) },
                    ),
                    right = QuickTool(
                        title = "Settings",
                        blurb = "Theme, jobs, updates and engine",
                        icon = Icons.Rounded.Settings,
                        container = MaterialTheme.colorScheme.surfaceContainerHighest,
                        content = MaterialTheme.colorScheme.onSurface,
                        onClick = { onNavigate(AppDestination.Settings) },
                    ),
                )
            }
        }

        item {
            SectionHeader(
                title = "Recent files",
                subtitle = if (recents.isEmpty()) null else "${recents.size} staged ${if (recents.size == 1) "file" else "files"}",
                trailing = if (recents.isNotEmpty()) {
                    { TextButton(onClick = onInspectFile) { Text("Open another") } }
                } else null,
            )
        }

        if (recents.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.FolderOpen,
                    title = "Your workbench is empty",
                    body = "Open an MKV, MP4 or WebM to inspect it. Or start a mux and add sources.",
                    actionLabel = "Open a media file",
                    onAction = onInspectFile,
                    compact = true,
                )
            }
        } else {
            items(recents.size, key = { index -> recents[index].path }) { index ->
                val recent = recents[index]
                RecentFileCard(
                    recent = recent,
                    onClick = { onOpenRecent(recent) },
                    onRemove = { onRemoveRecent(recent) },
                )
            }
        }

        item {
            Text(
                "MKV Forge is an independent app. It runs the MKVToolNix command line tools and is not affiliated with or endorsed by the MKVToolNix project. Built with AI tools: the project owner provides ideas, direction and bug reports.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Lossless by design", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "mkvmerge copies every stream bit for bit. Video and audio are never re-encoded, so muxing is fast and keeps the original quality.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroCard(onNewLab: () -> Unit, onInspect: () -> Unit) {
    val lite = org.mkvforge.mobile.ui.theme.LocalLiteMode.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .then(
                if (lite) {
                    Modifier.background(MaterialTheme.colorScheme.primaryContainer)
                } else {
                    Modifier.background(
                        Brush.linearGradient(
                            colors = listOf(Lime, Color(0xFF8DE8B4), Aqua),
                            start = Offset.Zero,
                            end = Offset.Infinite,
                        ),
                    )
                },
            ),
    ) {
        val ink = if (lite) MaterialTheme.colorScheme.onPrimaryContainer else Ink
        if (!lite) Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            drawCircle(color = Ink.copy(alpha = 0.07f), radius = w * 0.34f, center = Offset(w * 0.95f, h * 0.05f))
            drawCircle(color = Ink.copy(alpha = 0.06f), radius = w * 0.15f, center = Offset(w * 0.80f, h * 0.78f))
            drawRoundRect(
                color = Ink.copy(alpha = 0.08f),
                topLeft = Offset(w * 0.73f, h * 0.18f),
                size = Size(w * 0.22f, w * 0.22f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.07f),
            )
            drawCircle(
                color = Ink.copy(alpha = 0.35f),
                radius = w * 0.055f,
                center = Offset(w * 0.84f, h * 0.29f),
                style = Stroke(width = w * 0.018f),
            )
            // Oversized brand M tucked into the bottom-right corner.
            val mPath = Path().apply {
                moveTo(w * 0.70f, h * 0.92f)
                lineTo(w * 0.70f, h * 0.60f)
                lineTo(w * 0.80f, h * 0.76f)
                lineTo(w * 0.90f, h * 0.60f)
                lineTo(w * 0.90f, h * 0.92f)
            }
            drawPath(mPath, color = Ink.copy(alpha = 0.22f), style = Stroke(width = w * 0.03f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        }
        Column(modifier = Modifier.padding(22.dp)) {
            Surface(shape = CircleShape, color = ink.copy(alpha = 0.10f)) {
                Text(
                    text = "Core 104 · FFmpeg · native engine",
                    style = MaterialTheme.typography.labelSmall,
                    color = ink,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Remix your media.\nKeep every bit.",
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Black, fontSize = 31.sp, lineHeight = 34.sp),
                color = ink,
                modifier = Modifier.padding(end = 70.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Mux, inspect, extract, edit and convert media without re-encoding a single frame.",
                style = MaterialTheme.typography.bodyMedium,
                color = ink.copy(alpha = 0.78f),
                modifier = Modifier.padding(end = 54.dp),
            )
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(onClick = onNewLab, shape = CircleShape, color = if (lite) MaterialTheme.colorScheme.primary else ink, contentColor = if (lite) MaterialTheme.colorScheme.onPrimary else Lime) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("New Lab job", style = MaterialTheme.typography.labelLarge)
                    }
                }
                Surface(onClick = onInspect, shape = CircleShape, color = ink.copy(alpha = 0.12f), contentColor = ink) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Inspect", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun EngineStrip(engine: EngineStatus, onRefreshEngine: () -> Unit) {
    val ready = engine.ready
    val dotColor = when {
        ready -> MaterialTheme.colorScheme.primary
        !engine.checked -> Tangerine
        else -> MaterialTheme.colorScheme.error
    }
    val version = remember(engine.tools) {
        engine.tools.values.firstOrNull()?.let { ENGINE_VERSION_REGEX.find(it)?.groupValues?.get(1) }
    }
    Surface(
        onClick = onRefreshEngine,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(dotColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Box(modifier = Modifier.size(11.dp).clip(CircleShape).background(dotColor))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        ready -> "Native engine ready"
                        !engine.checked -> "Checking native engine…"
                        else -> "Native engine unavailable"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = when {
                        ready -> "Engine ${version ?: "104.0"} · ${engine.toolCount} tools" + (if (engine.ffmpegReady) " + FFmpeg" else "") + " · ${engine.abi}"
                        !engine.checked -> "Starting mkvmerge, mkvinfo, mkvextract and mkvpropedit"
                        else -> engine.message ?: "The bundled tools could not start."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (ready) 2 else 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            InfoChip(
                text = if (ready) "ARM64" else if (engine.checked) "CHECK" else "…",
                container = if (ready) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                content = if (ready) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private data class QuickTool(
    val title: String,
    val blurb: String,
    val icon: ImageVector,
    val container: Color,
    val content: Color,
    val onClick: () -> Unit,
)

@Composable
private fun QuickToolRow(left: QuickTool, right: QuickTool) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        QuickToolCard(left, Modifier.weight(1f))
        QuickToolCard(right, Modifier.weight(1f))
    }
}

@Composable
private fun QuickToolCard(tool: QuickTool, modifier: Modifier = Modifier) {
    Surface(
        onClick = tool.onClick,
        modifier = modifier.height(128.dp),
        shape = MaterialTheme.shapes.large,
        color = tool.container,
        contentColor = tool.content,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(tool.content.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(tool.icon, contentDescription = null, tint = tool.content, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.weight(1f))
            Text(tool.title, style = MaterialTheme.typography.titleMedium, color = tool.content)
            Spacer(Modifier.height(2.dp))
            Text(
                tool.blurb,
                style = MaterialTheme.typography.bodySmall,
                color = tool.content.copy(alpha = 0.74f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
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
private fun RunningJobStrip(job: JobStatus.Running, onCancel: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("${job.kind.label} · ${job.title}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(job.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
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
