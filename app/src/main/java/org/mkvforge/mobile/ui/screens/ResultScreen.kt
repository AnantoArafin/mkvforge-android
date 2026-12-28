// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.mkvforge.mobile.job.JobStatus
import org.mkvforge.mobile.ui.components.PrimaryActionButton
import org.mkvforge.mobile.ui.components.ScreenHorizontalPadding

/** Full window inside the app that shows how a finished job went. */
@Composable
fun JobResultScreen(
    status: JobStatus,
    onDismiss: () -> Unit,
    onSaveLog: (String) -> Unit,
) {
    val context = LocalContext.current
    val succeeded = status is JobStatus.Succeeded
    val failed = status is JobStatus.Failed
    val cancelled = status is JobStatus.Cancelled
    val kindLabel = when (status) {
        is JobStatus.Succeeded -> status.kind.label
        is JobStatus.Failed -> status.kind.label
        is JobStatus.Cancelled -> status.kind.label
        else -> ""
    }
    val title = when {
        succeeded -> "$kindLabel finished"
        failed -> "$kindLabel failed"
        else -> "$kindLabel cancelled"
    }
    val elapsed = when (status) {
        is JobStatus.Succeeded -> status.elapsedMillis
        is JobStatus.Failed -> status.elapsedMillis
        is JobStatus.Cancelled -> status.elapsedMillis
        else -> 0L
    }
    val message = when (status) {
        is JobStatus.Succeeded -> status.message
        is JobStatus.Failed -> status.message
        is JobStatus.Cancelled -> "The job stopped before it finished. Nothing was saved."
        else -> ""
    }
    val outputs = (status as? JobStatus.Succeeded)?.outputs.orEmpty()
    val fullLog = when (status) {
        is JobStatus.Succeeded -> status.log.ifBlank { status.message }
        is JobStatus.Failed -> status.log.ifBlank { status.logTail }.ifBlank { status.message }
        else -> ""
    }
    val accent = when {
        succeeded -> MaterialTheme.colorScheme.primary
        failed -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.secondary
    }
    val logLines = remember(fullLog) { fullLog.lineSequence().filter { it.isNotBlank() }.toList() }
    var copied by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .padding(6.dp),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = ScreenHorizontalPadding),
        ) {
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = when {
                            succeeded -> Icons.Rounded.CheckCircle
                            failed -> Icons.Rounded.ErrorOutline
                            else -> Icons.Rounded.Close
                        },
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
                    Text(
                        if (cancelled) "Cancelled" else "Time taken: %.1f seconds".format(elapsed / 1000.0),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Surface(
                shape = MaterialTheme.shapes.large,
                color = if (failed) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (failed) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface,
                    )
                    outputs.forEach { name ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Download, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                name,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (failed) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (failed) "Error log" else "Job log",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                if (failed) {
                    Text(
                        "Errors are shown in red",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = MaterialTheme.shapes.large,
                color = Color(0xFF0B1116),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                ) {
                    if (logLines.isEmpty()) {
                        item {
                            Text(
                                "No log lines were recorded.",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp,
                                color = Color(0xFF93A6B2),
                            )
                        }
                    } else {
                        items(logLines) { line ->
                            val isErrorLine = line.contains("error", ignoreCase = true) ||
                                line.contains("failed", ignoreCase = true) ||
                                line.contains("invalid", ignoreCase = true) ||
                                line.startsWith("Error", ignoreCase = true)
                            val color = when {
                                failed && isErrorLine -> Color(0xFFFF6B6B)
                                failed -> Color(0xFFFFB4AB)
                                line.contains("warning", ignoreCase = true) -> Color(0xFFFFD28A)
                                else -> Color(0xFFDDF5B3)
                            }
                            Text(
                                text = line,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp,
                                lineHeight = 17.sp,
                                fontWeight = if (failed && isErrorLine) FontWeight.Bold else FontWeight.Normal,
                                color = color,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        copyToClipboard(context, "MKV Forge job log", fullLog)
                        copied = true
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                ) {
                    Text(if (copied) "Copied" else "Copy log", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onSaveLog(fullLog) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save log", maxLines = 1)
                }
            }
            Spacer(Modifier.height(10.dp))
            PrimaryActionButton(
                text = "Done",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                container = accent,
                content = if (failed) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(Modifier.height(10.dp))
        }
    }
}

/** Full window that shows the job log while the job is still running. */
@Composable
fun JobLiveLogScreen(
    job: JobStatus.Running,
    log: String,
    onCancel: () -> Unit,
    onHide: () -> Unit,
) {
    val context = LocalContext.current
    val logLines = remember(log) { log.lineSequence().filter { it.isNotBlank() }.toList() }
    val listState = rememberLazyListState()
    var copied by remember { mutableStateOf(false) }
    // True while the newest lines are on screen. Only then follow new output.
    var followTail by remember { mutableStateOf(true) }
    LaunchedEffect(listState) {
        snapshotFlow {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisible >= info.totalItemsCount - 3
        }.collect { follow -> followTail = follow }
    }
    // Follow the log at the bottom, but let the user scroll up to read older lines.
    LaunchedEffect(log) {
        if (followTail && logLines.isNotEmpty()) {
            listState.scrollToItem(logLines.lastIndex)
        }
    }
    val accent = MaterialTheme.colorScheme.primary
    val percent = job.progress?.let { (it * 100).toInt().coerceIn(0, 100) }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .padding(6.dp),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = ScreenHorizontalPadding),
        ) {
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${job.kind.label} running",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        job.detail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            if (job.progress != null) {
                LinearProgressIndicator(
                    progress = { job.progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                    color = accent,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    drawStopIndicator = {},
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                    color = accent,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Job log",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    if (percent != null) "Live · $percent%" else "Live",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                )
            }
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = MaterialTheme.shapes.large,
                color = Color(0xFF0B1116),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                ) {
                    if (logLines.isEmpty()) {
                        item {
                            Text(
                                "Waiting for the tool to write output…",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp,
                                color = Color(0xFF93A6B2),
                            )
                        }
                    } else {
                        items(logLines) { line ->
                            val isErrorLine = line.contains("error", ignoreCase = true) ||
                                line.contains("failed", ignoreCase = true) ||
                                line.contains("invalid", ignoreCase = true) ||
                                line.startsWith("Error", ignoreCase = true)
                            val color = when {
                                isErrorLine -> Color(0xFFFF6B6B)
                                line.contains("warning", ignoreCase = true) -> Color(0xFFFFD28A)
                                else -> Color(0xFFDDF5B3)
                            }
                            Text(
                                text = line,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp,
                                lineHeight = 17.sp,
                                fontWeight = if (isErrorLine) FontWeight.Bold else FontWeight.Normal,
                                color = color,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        copyToClipboard(context, "MKV Forge job log", log)
                        copied = true
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                ) {
                    Text(if (copied) "Copied" else "Copy log", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onHide,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                ) {
                    Text("Hide log", maxLines = 1)
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onCancel,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
            ) {
                Text("Cancel job", color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
}
