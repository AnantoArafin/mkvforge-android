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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                ) {
                    if (fullLog.isBlank()) {
                        Text(
                            "No log lines were recorded.",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.5.sp,
                            color = Color(0xFF93A6B2),
                        )
                    } else {
                        fullLog.lineSequence().forEach { line ->
                            if (line.isBlank()) return@forEach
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
                    modifier = Modifier.weight(1f).height(46.dp),
                ) {
                    Text(if (copied) "Copied" else "Copy log", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onSaveLog(fullLog) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).height(46.dp),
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

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
}
