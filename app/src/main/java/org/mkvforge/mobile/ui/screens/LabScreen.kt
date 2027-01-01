// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.sp
import org.mkvforge.mobile.engine.CommandBuilder
import org.mkvforge.mobile.engine.EngineStatus
import org.mkvforge.mobile.engine.Identification
import org.mkvforge.mobile.job.JobStatus
import org.mkvforge.mobile.model.AppendMode
import org.mkvforge.mobile.model.ChapterDraft
import org.mkvforge.mobile.model.ContainerFormat
import org.mkvforge.mobile.model.DurationUnit
import org.mkvforge.mobile.model.ExportFormat
import org.mkvforge.mobile.model.MuxDraft
import org.mkvforge.mobile.model.SourceDraft
import org.mkvforge.mobile.model.SplitMode
import org.mkvforge.mobile.model.TrackDraft
import org.mkvforge.mobile.model.TrackKind
import org.mkvforge.mobile.model.TrackRef
import org.mkvforge.mobile.model.formatBytes
import org.mkvforge.mobile.model.formatChapterTimestamp
import org.mkvforge.mobile.model.formatDuration
import org.mkvforge.mobile.model.languageLabel
import org.mkvforge.mobile.model.parseTimeToMs
import org.mkvforge.mobile.model.trackKind
import org.mkvforge.mobile.ui.ExtractUiState
import org.mkvforge.mobile.ui.MuxUiState
import org.mkvforge.mobile.ui.components.Banner
import org.mkvforge.mobile.ui.components.CommandPreview
import org.mkvforge.mobile.ui.components.DestinationRow
import org.mkvforge.mobile.ui.components.EmptyStateCard
import org.mkvforge.mobile.ui.components.FeatureRow
import org.mkvforge.mobile.ui.components.InfoChip
import org.mkvforge.mobile.ui.components.LanguagePickerDialog
import org.mkvforge.mobile.ui.components.LocalBottomDockInset
import org.mkvforge.mobile.ui.components.MiniStat
import org.mkvforge.mobile.ui.components.PillTabs
import org.mkvforge.mobile.ui.components.PrimaryActionButton
import org.mkvforge.mobile.ui.components.ScreenHeader
import org.mkvforge.mobile.ui.components.ScreenHorizontalPadding
import org.mkvforge.mobile.ui.components.SectionHeader
import org.mkvforge.mobile.ui.components.SoftIconButton
import org.mkvforge.mobile.ui.components.ToggleRow
import org.mkvforge.mobile.ui.components.TrackKindBadge
import org.mkvforge.mobile.ui.components.WorkbenchCard
import org.mkvforge.mobile.ui.components.trackKindColors
import org.mkvforge.mobile.ui.components.trackKindIcon
import org.mkvforge.mobile.ui.theme.LocalLiteMode

private val LAB_TABS = listOf("Tracks", "Metadata", "Chapters & extras", "Output", "Extract")

/** Index of the Output tab in [LAB_TABS]. */
private const val LAB_TAB_OUTPUT = 3

/** Index of the Extract tab in [LAB_TABS]. */
private const val LAB_TAB_EXTRACT = 4

@Composable
fun LabScreen(
    state: MuxUiState,
    engine: EngineStatus,
    extract: ExtractUiState,
    extractPlan: List<CommandBuilder.ExtractOutput>,
    extractPreview: String,
    destinationUri: String?,
    destinationLabel: String,
    runningJob: JobStatus.Running?,
    onSetTab: (Int) -> Unit,
    onAddSingleSource: () -> Unit,
    onAddSources: () -> Unit,
    onRemoveSource: (String) -> Unit,
    onUpdateDraft: ((MuxDraft) -> MuxDraft) -> Unit,
    onUpdateTrack: (String, Int, (TrackDraft) -> TrackDraft) -> Unit,
    onSetAllTracks: (String, Boolean) -> Unit,
    onSetAllLabTracks: (Boolean) -> Unit,
    onMoveTrack: (Int, Int) -> Unit,
    onAddChapterFile: () -> Unit,
    onRemoveChapterFile: () -> Unit,
    onAddTags: () -> Unit,
    onRemoveTags: () -> Unit,
    onAddAttachments: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onPickTrackTimestamps: (String, Int) -> Unit,
    onClearTrackTimestamps: (String, Int) -> Unit,
    onUpdateChapter: (Int, (ChapterDraft) -> ChapterDraft) -> Unit,
    onAddChapter: () -> Unit,
    onRemoveChapter: (Int) -> Unit,
    onResetChapters: () -> Unit,
    onChooseDestination: () -> Unit,
    onStartMux: () -> Unit,
    onStartExtract: () -> Unit,
    onCancelJob: () -> Unit,
    onShowLog: () -> Unit = {},
    onClearWorkspace: () -> Unit,
    onCopyCommand: () -> Unit,
    onSelectExtractSource: (String) -> Unit,
    onToggleExtractTrack: (Int) -> Unit,
    onSetAllExtractTracks: (Boolean) -> Unit,
    onToggleExtractTimestamps: (Int) -> Unit,
    onToggleExtractAttachment: (Int) -> Unit,
    onSetExtractChapters: (Boolean) -> Unit,
    onSetExtractTags: (Boolean) -> Unit,
) {
    val draft = state.draft
    val destinationSet = !destinationUri.isNullOrBlank()
    val jobRunning = runningJob != null
    var renameOutputOpen by remember { mutableStateOf(false) }
    val bottomInset = LocalBottomDockInset.current
    val onExtractTab = state.tab == LAB_TAB_EXTRACT
    val dockVisible = when {
        draft.sources.isEmpty() -> false
        onExtractTab -> extract.info != null
        else -> true
    }
    val dockTitle: String
    val dockSubtitle: String
    val dockLabel: String
    if (onExtractTab) {
        dockTitle = "Extract"
        dockSubtitle = "${extractPlan.size} ${if (extractPlan.size == 1) "output file" else "output files"}"
        dockLabel = if (jobRunning) "Job running" else "Extract now"
    } else {
        dockTitle = "Output"
        dockSubtitle = draft.outputFileName + " · " + draft.finalExportFormat.label
        dockLabel = if (jobRunning) "Job running" else "Start job"
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(horizontal = ScreenHorizontalPadding).padding(top = 20.dp)) {
                ScreenHeader(
                    title = "Lab",
                    subtitle = if (draft.sources.isEmpty()) {
                        "Import one file or many, then edit tracks, metadata and output."
                    } else {
                        "Keep or drop tracks, change metadata and export."
                    },
                    eyebrow = "Mux · edit · extract",
                    actions = {
                        if (draft.sources.isNotEmpty() || draft.attachments.isNotEmpty()) {
                            SoftIconButton(Icons.Rounded.DeleteSweep, "Clear Lab workspace", onClearWorkspace)
                        }
                    },
                )
                if (draft.sources.isNotEmpty() || onExtractTab) {
                    Spacer(Modifier.height(12.dp))
                    if (draft.sources.isNotEmpty()) {
                        LabSourcesCard(
                            draft = draft,
                            onRemoveSource = onRemoveSource,
                            onAddSingleSource = onAddSingleSource,
                            onAddSources = onAddSources,
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    PillTabs(tabs = LAB_TABS, selectedIndex = state.tab, onSelect = onSetTab)
                    Spacer(Modifier.height(10.dp))
                }
                Spacer(Modifier.height(4.dp))
            }

            if (draft.sources.isEmpty() && !onExtractTab) {
                LabImportLanding(
                    bottomInset = bottomInset,
                    onPickOne = onAddSingleSource,
                    onPickMany = onAddSources,
                )
            } else when (state.tab) {
                0 -> LabTracksTab(
                    state = state,
                    engine = engine,
                    runningJob = runningJob,
                    bottomInset = bottomInset,
                    onRemoveSource = onRemoveSource,
                    onUpdateDraft = onUpdateDraft,
                    onUpdateTrack = onUpdateTrack,
                    onSetAllTracks = onSetAllTracks,
                    onSetAllLabTracks = onSetAllLabTracks,
                    onMoveTrack = onMoveTrack,
                    onCancelJob = onCancelJob,
                    onShowLog = onShowLog,
                )
                1 -> LabMetadataTab(
                    draft = draft,
                    runningJob = runningJob,
                    bottomInset = bottomInset,
                    onUpdateDraft = onUpdateDraft,
                    onUpdateTrack = onUpdateTrack,
                    onPickTrackTimestamps = onPickTrackTimestamps,
                    onClearTrackTimestamps = onClearTrackTimestamps,
                    onAddTags = onAddTags,
                    onRemoveTags = onRemoveTags,
                    onCancelJob = onCancelJob,
                    onShowLog = onShowLog,
                )
                2 -> LabChaptersExtrasTab(
                    state = state,
                    runningJob = runningJob,
                    bottomInset = bottomInset,
                    onUpdateDraft = onUpdateDraft,
                    onAddChapterFile = onAddChapterFile,
                    onRemoveChapterFile = onRemoveChapterFile,
                    onAddAttachments = onAddAttachments,
                    onRemoveAttachment = onRemoveAttachment,
                    onUpdateChapter = onUpdateChapter,
                    onAddChapter = onAddChapter,
                    onRemoveChapter = onRemoveChapter,
                    onResetChapters = onResetChapters,
                    onCancelJob = onCancelJob,
                    onShowLog = onShowLog,
                )
                LAB_TAB_OUTPUT -> {
                    // Build the command preview only when the Output tab is visible.
                    val previewCommand = remember(draft, state.chapters, destinationLabel, destinationSet) {
                        val base = CommandBuilder.previewMuxCommand(draft, if (destinationSet) destinationLabel else "Destination")
                        if (draft.needsFfmpeg) {
                            base + "\n" + CommandBuilder.previewFfmpegCommand(draft, if (destinationSet) destinationLabel else "Destination")
                        } else base
                    }
                    LabOutputTab(
                        draft = draft,
                        engine = engine,
                        previewCommand = previewCommand,
                        runningJob = runningJob,
                        bottomInset = bottomInset,
                        onUpdateDraft = onUpdateDraft,
                        onCopyCommand = onCopyCommand,
                        onCancelJob = onCancelJob,
                        onShowLog = onShowLog,
                        onOpenRename = { renameOutputOpen = true },
                    )
                }
                else -> LabExtractTab(
                    extract = extract,
                    sources = draft.sources,
                    engine = engine,
                    plan = extractPlan,
                    previewCommand = extractPreview,
                    destinationSet = destinationSet,
                    destinationLabel = destinationLabel,
                    runningJob = runningJob,
                    bottomInset = bottomInset,
                    onSelectSource = onSelectExtractSource,
                    onToggleTrack = onToggleExtractTrack,
                    onSetAllTracks = onSetAllExtractTracks,
                    onToggleTimestamps = onToggleExtractTimestamps,
                    onToggleAttachment = onToggleExtractAttachment,
                    onSetChapters = onSetExtractChapters,
                    onSetTags = onSetExtractTags,
                    onChooseDestination = onChooseDestination,
                    onCopyCommand = onCopyCommand,
                    onCancelJob = onCancelJob,
                    onShowLog = onShowLog,
                )
            }
        }

        if (dockVisible) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = ScreenHorizontalPadding, end = ScreenHorizontalPadding, bottom = bottomInset),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = if (LocalLiteMode.current) 0.dp else 12.dp,
                tonalElevation = 2.dp,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !onExtractTab, role = Role.Button) { renameOutputOpen = true }
                            .padding(vertical = 2.dp),
                    ) {
                        Text(dockTitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                dockSubtitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (!onExtractTab) {
                                Spacer(Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable(role = Role.Button) { renameOutputOpen = true }
                                        .padding(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Rename output file",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    PrimaryActionButton(
                        text = dockLabel,
                        icon = if (jobRunning) Icons.Rounded.Bolt else Icons.Rounded.PlayArrow,
                        onClick = {
                            if (!jobRunning) {
                                if (onExtractTab) onStartExtract() else onStartMux()
                            }
                        },
                        enabled = !jobRunning,
                        height = 48.dp,
                    )
                }
            }
        }

        if (renameOutputOpen && !onExtractTab) {
            OutputRenameDialog(
                currentName = draft.outputFileName,
                destinationSet = destinationSet,
                destinationLabel = destinationLabel,
                onChooseDestination = onChooseDestination,
                onDismiss = { renameOutputOpen = false },
                onApply = { name, extension ->
                    val format = ExportFormat.fromExtension(extension)
                    if (format != null) {
                        val container = format.matroskaContainer
                        onUpdateDraft { draftNow ->
                            if (container != null) {
                                draftNow.copy(
                                    autoFormat = false,
                                    format = container,
                                    exportFormat = format,
                                    outputName = "$name.$extension",
                                )
                            } else {
                                draftNow.copy(
                                    autoFormat = true,
                                    exportFormat = format,
                                    outputName = "$name.$extension",
                                )
                            }
                        }
                    }
                    renameOutputOpen = false
                },
            )
        }
    }
}

/** Renames the output file and changes its extension (and with it the output format). */
@Composable
private fun OutputRenameDialog(
    currentName: String,
    destinationSet: Boolean,
    destinationLabel: String,
    onChooseDestination: () -> Unit,
    onDismiss: () -> Unit,
    onApply: (String, String) -> Unit,
) {
    val initialBase = currentName.substringBeforeLast('.', currentName).ifBlank { "output" }
    val initialExtension = currentName.substringAfterLast('.', "mkv").ifBlank { "mkv" }
    var name by remember { mutableStateOf(initialBase) }
    var extension by remember { mutableStateOf(initialExtension) }
    val cleanExtension = extension.trim().lowercase().removePrefix(".")
    val format = ExportFormat.fromExtension(cleanExtension)
    val cleanName = name.trim()
    val supported = ExportFormat.entries.filter { it != ExportFormat.Auto }.joinToString(", ") { it.extension }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    "Rename output",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    "Change the file name and the extension. The extension also picks the output format.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { value -> name = value },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("File name") },
                    placeholder = { Text("My movie") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                )
                OutlinedTextField(
                    value = extension,
                    onValueChange = { value ->
                        extension = value.trim().lowercase().removePrefix(".")
                            .filter { ch -> ch.isLetterOrDigit() }.take(5)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Extension") },
                    prefix = { Text(".") },
                    placeholder = { Text("mkv") },
                    singleLine = true,
                    isError = cleanExtension.isNotEmpty() && format == null,
                    supportingText = {
                        if (cleanExtension.isNotEmpty() && format == null) {
                            Text("Use one of: $supported")
                        } else {
                            Text("Output: ${cleanName.ifBlank { "output" }}.${cleanExtension.ifBlank { "mkv" }} · ${format?.label ?: "Auto"}")
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                )
                DestinationRow(
                    label = if (destinationSet) "Output folder · $destinationLabel" else "Choose output folder",
                    sublabel = if (destinationSet) "Tap to pick a different folder" else "Needed before starting a job",
                    isSet = destinationSet,
                    onClick = onChooseDestination,
                    tag = "rename_destination",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    FilledTonalButton(
                        onClick = { onApply(cleanName, cleanExtension) },
                        enabled = cleanName.isNotEmpty() && format != null,
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text("Rename")
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Shared small cards
// ---------------------------------------------------------------------------------------------

@Composable
private fun RunningBanner(job: JobStatus.Running, onCancel: () -> Unit, onShowLog: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("${job.kind.label} · ${job.title}", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(job.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                TextButton(onClick = onShowLog) { Text("Log") }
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
                FilledTonalButton(onClick = onPick, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(16.dp)) {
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
// Tracks tab: input files, keep/drop, drag to sort
// ---------------------------------------------------------------------------------------------

private class ReorderState {
    var index by mutableIntStateOf(-1)
        private set

    /** How far the dragged row has moved past its slot, in pixels. Draw the row with it. */
    var offset by mutableFloatStateOf(0f)
        private set

    fun start(itemIndex: Int) {
        index = itemIndex
        offset = 0f
    }

    /** Moves the row one slot each time the finger passes a row height, and keeps the rest of the pull. */
    fun drag(deltaY: Float, count: Int, stepPx: Float, onMove: (Int, Int) -> Unit) {
        if (index !in 0 until count || stepPx <= 0f) return
        offset += deltaY
        while (offset > stepPx && index < count - 1) {
            onMove(index, index + 1)
            index += 1
            offset -= stepPx
        }
        while (offset < -stepPx && index > 0) {
            onMove(index, index - 1)
            index -= 1
            offset += stepPx
        }
        if (index == 0 && offset < 0f) offset = 0f
        if (index == count - 1 && offset > 0f) offset = 0f
    }

    fun end() {
        index = -1
        offset = 0f
    }
}

@Composable
private fun LabTracksTab(
    state: MuxUiState,
    engine: EngineStatus,
    runningJob: JobStatus.Running?,
    bottomInset: androidx.compose.ui.unit.Dp,
    onRemoveSource: (String) -> Unit,
    onUpdateDraft: ((MuxDraft) -> MuxDraft) -> Unit,
    onUpdateTrack: (String, Int, (TrackDraft) -> TrackDraft) -> Unit,
    onSetAllTracks: (String, Boolean) -> Unit,
    onSetAllLabTracks: (Boolean) -> Unit,
    onMoveTrack: (Int, Int) -> Unit,
    onCancelJob: () -> Unit,
    onShowLog: () -> Unit,
) {
    val draft = state.draft
    val rows = draft.orderedTracks
    val density = LocalDensity.current
    val spacingPx = with(density) { 4.dp.toPx() }
    val reorder = remember { ReorderState() }
    val moveTrack by rememberUpdatedState(onMoveTrack)
    val rowCount by rememberUpdatedState(rows.size)
    var rowHeightPx by remember { mutableFloatStateOf(0f) }
    val stepPx by rememberUpdatedState(rowHeightPx + spacingPx)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenHorizontalPadding, end = ScreenHorizontalPadding, top = 10.dp, bottom = bottomInset + 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (engine.checked && !engine.ready) {
            item { Banner(engine.message ?: "The native engine is not ready.", isError = true) }
        }
        if (runningJob != null) item { RunningBanner(runningJob, onCancelJob, onShowLog) }

        if (draft.sources.size >= 2) {
            item { AppendFilesCard(draft = draft, onUpdateDraft = onUpdateDraft) }
        }

        if (rows.isNotEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Tracks · ${rows.count { it.second.included }} of ${rows.size} kept",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            "Drag the handle to change the output order. Tick a track to keep it." +
                                if (draft.hasAppend) " Appended files follow the first file of their group." else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = { onSetAllLabTracks(true) }) { Text("All") }
                    TextButton(onClick = { onSetAllLabTracks(false) }) { Text("None") }
                }
            }
            item {
                WorkbenchCard {
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Track",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                "D",
                                modifier = Modifier.width(32.dp),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                "F",
                                modifier = Modifier.width(32.dp),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.width(36.dp))
                        }
                        rows.forEachIndexed { index, pair ->
                            key("${pair.first.id}:${pair.second.trackId}") {
                                val source = pair.first
                                val track = pair.second
                                val itemIndex by rememberUpdatedState(index)
                                val handleModifier = Modifier.pointerInput(Unit) {
                                    detectDragGestures(
                                        onDragStart = { reorder.start(itemIndex) },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            reorder.drag(dragAmount.y, rowCount, stepPx) { from, to -> moveTrack(from, to) }
                                        },
                                        onDragEnd = { reorder.end() },
                                        onDragCancel = { reorder.end() },
                                    )
                                }
                                TrackRow(
                                    track = track,
                                    dragging = reorder.index == index,
                                    dragOffset = if (reorder.index == index) reorder.offset else 0f,
                                    onChange = { transform -> onUpdateTrack(source.id, track.trackId, transform) },
                                    onHeight = { height -> if (rowHeightPx == 0f) rowHeightPx = height.toFloat() },
                                    dragHandleModifier = handleModifier,
                                )
                            }
                            if (index != rows.lastIndex) Spacer(Modifier.height(4.dp))
                        }
                        Text(
                            "D = default · F = forced. Drag the handle to change the output order.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp),
                        )
                    }
                }
            }
        } else {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 3.dp)
                    Spacer(Modifier.width(12.dp))
                    Text("Reading tracks…", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/**
 * Append card on the Tracks tab. A file can join the file before it end to end. mkvmerge writes
 * the group as "first + second + third". The first file of a group sets the output tracks.
 */
@Composable
private fun AppendFilesCard(
    draft: MuxDraft,
    onUpdateDraft: ((MuxDraft) -> MuxDraft) -> Unit,
) {
    val anyAppend = draft.sources.drop(1).any { it.appendToPrevious }
    WorkbenchCard {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionHeader(
                title = "Append files",
                subtitle = "Join files end to end. The first file of a group sets the output tracks and options.",
            )
            draft.sources.forEachIndexed { index, source ->
                val appended = index > 0 && source.appendToPrevious
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f))
                        .then(
                            if (index > 0) {
                                Modifier.toggleable(
                                    value = appended,
                                    role = Role.Checkbox,
                                    onValueChange = { checked ->
                                        onUpdateDraft { current ->
                                            current.copy(
                                                sources = current.sources.map {
                                                    if (it.id == source.id) it.copy(appendToPrevious = checked) else it
                                                },
                                            )
                                        }
                                    },
                                )
                            } else Modifier,
                        )
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "%02d".format(index + 1),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            source.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            when {
                                index == 0 -> "First file"
                                appended -> "Appended to the previous file"
                                else -> "Starts a new output file"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (appended) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (index > 0) {
                        Checkbox(checked = appended, onCheckedChange = null)
                    }
                }
            }
            if (anyAppend) {
                Text("Append mode", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AppendMode.entries.forEach { mode ->
                        FilterChip(
                            selected = draft.appendMode == mode,
                            onClick = { onUpdateDraft { it.copy(appendMode = mode) } },
                            label = { Text(mode.label) },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer, selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer),
                        )
                    }
                }
                Text(
                    "Auto keeps the mkvmerge default. File starts each part after the longest track. Track starts each track by its own timestamps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val joined = draft.appendGroups.filter { it.size > 1 }.joinToString("\n") { group -> group.joinToString(" + ") { it.name } }
                if (joined.isNotBlank()) {
                    Text("Output files:\n$joined", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

/**
 * The imported files card. It starts collapsed after the first import, so the tabs and the
 * track list stay near the top. Adding more files opens a small dropdown.
 */
@Composable
private fun LabSourcesCard(
    draft: MuxDraft,
    onRemoveSource: (String) -> Unit,
    onAddSingleSource: () -> Unit,
    onAddSources: () -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var addMenuOpen by remember { mutableStateOf(false) }
    var lastCount by remember { mutableIntStateOf(draft.sources.size) }
    // Fold the list back up as soon as a new import lands.
    LaunchedEffect(draft.sources.size) {
        if (draft.sources.size > lastCount) expanded = false
        lastCount = draft.sources.size
    }
    WorkbenchCard {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { expanded = !expanded }
                        .padding(vertical = 2.dp),
                ) {
                    Text("Input files", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "${draft.sources.size} ${if (draft.sources.size == 1) "file" else "files"} · ${if (expanded) "tap to hide" else "tap to show"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Box {
                    FilledTonalButton(
                        onClick = { addMenuOpen = true },
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                    DropdownMenu(expanded = addMenuOpen, onDismissRequest = { addMenuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Add one file") },
                            leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                            onClick = {
                                addMenuOpen = false
                                onAddSingleSource()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Add many files") },
                            leadingIcon = { Icon(Icons.Rounded.FolderOpen, contentDescription = null) },
                            onClick = {
                                addMenuOpen = false
                                onAddSources()
                            },
                        )
                    }
                }
                Icon(
                    Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Hide file list" else "Show file list",
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .clickable { expanded = !expanded }
                        .padding(2.dp)
                        .rotate(if (expanded) 180f else 0f),
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    draft.sources.forEachIndexed { index, source ->
                        SourceRow(
                            index = index,
                            source = source,
                            onRemove = { onRemoveSource(source.id) },
                        )
                    }
                    Text(
                        "MP4, MOV, AVI and TS files open directly. mkvmerge makes a new MKV at export.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SourceRow(index: Int, source: SourceDraft, onRemove: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("%02d".format(index + 1), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(source.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val meta = buildList {
                        add(formatBytes(source.sizeBytes))
                        source.info?.containerType?.let { add(it.substringBefore(" version")) }
                        source.durationMs?.let { add(formatDuration(it)) }
                        if (source.tracks.isNotEmpty()) add("${source.includedCount}/${source.tracks.size} tracks kept")
                        if (index > 0 && source.appendToPrevious) add("appended")
                    }.joinToString(" · ")
                    Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onRemove, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Remove source", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (source.preparing) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (source.copyProgress != null && source.copyProgress < 1f) {
                        LinearProgressIndicator(
                            progress = { source.copyProgress },
                            modifier = Modifier.weight(1f).height(7.dp).clip(CircleShape),
                            drawStopIndicator = {},
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("${(source.copyProgress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        LinearProgressIndicator(modifier = Modifier.weight(1f).height(7.dp).clip(CircleShape))
                        Spacer(Modifier.width(10.dp))
                        Text("Reading tracks…", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (!source.preparing && source.error != null) {
                Spacer(Modifier.height(8.dp))
                Banner(source.error, isError = true)
            }
        }
    }
}

/**
 * One flat track row. The default and forced boxes sit in a column of their own at the right,
 * outside the old per-track card, so the row is a single line.
 */
@Composable
private fun TrackRow(
    track: TrackDraft,
    dragging: Boolean,
    dragOffset: Float,
    onChange: ((TrackDraft) -> TrackDraft) -> Unit,
    onHeight: (Int) -> Unit,
    dragHandleModifier: Modifier,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp)
            .then(if (dragging) Modifier.zIndex(1f) else Modifier)
            .graphicsLayer { translationY = dragOffset }
            .onSizeChanged { onHeight(it.height) }
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (dragging) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (track.included) 0.6f else 0.25f)
                },
            )
            .border(
                1.5.dp,
                if (dragging) MaterialTheme.colorScheme.primary else Color.Transparent,
                RoundedCornerShape(14.dp),
            )
            .padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = track.included, onCheckedChange = { checked -> onChange { it.copy(included = checked) } })
        TrackKindBadge(track.type, size = 28.dp)
        Spacer(Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(track.codecName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${track.kind.label} · ID ${track.trackId}" + if (track.name.isNotBlank()) " · ${track.name}" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        FlagBox("Default", track.defaultFlag) { value -> onChange { it.copy(defaultFlag = value) } }
        FlagBox("Forced", track.forcedFlag) { value -> onChange { it.copy(forcedFlag = value) } }
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .then(dragHandleModifier),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.DragHandle,
                contentDescription = "Drag to reorder",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** A bare flag box, so the default and forced boxes stay out of the track card. */
@Composable
private fun FlagBox(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(if (checked) MaterialTheme.colorScheme.primary else Color.Transparent)
                .border(1.5.dp, if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(12.dp))
            }
        }
    }
}

/** One compact track row in the Metadata tab. Tap the row to edit its name and language. */
@Composable
private fun TrackMetadataRow(
    track: TrackDraft,
    expanded: Boolean,
    onToggle: () -> Unit,
    onChange: ((TrackDraft) -> TrackDraft) -> Unit,
    onPickTimestamps: () -> Unit,
    onClearTimestamps: () -> Unit,
) {
    var showLanguage by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onToggle)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrackKindBadge(track.type, size = 26.dp)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    track.name.ifBlank { track.originalName.ifBlank { "No name" } },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (track.name.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${track.codecName} · ID ${track.trackId}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                Text(
                    languageLabel(track.language.ifBlank { track.originalLanguage }),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            Icon(
                Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Hide track settings" else "Edit track settings",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp).size(18.dp).rotate(if (expanded) 180f else 0f),
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = track.name,
                    onValueChange = { value -> onChange { it.copy(name = value) } },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Track name") },
                    placeholder = { Text(track.originalName.ifBlank { "No name" }) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                )
                Surface(
                    onClick = { showLanguage = true },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(17.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Language", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(languageLabel(track.language.ifBlank { track.originalLanguage }), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text("Timing", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = track.delayMs,
                        onValueChange = { value ->
                            onChange { it.copy(delayMs = value.filter { ch -> ch.isDigit() || ch == '-' || ch == '+' }.take(9)) }
                        },
                        modifier = Modifier.weight(1f),
                        label = { Text("Delay (ms)") },
                        placeholder = { Text("0") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                    )
                    OutlinedTextField(
                        value = track.stretch,
                        onValueChange = { value ->
                            onChange { it.copy(stretch = value.filter { ch -> ch.isDigit() || ch == '.' || ch == '/' }.take(12)) }
                        },
                        modifier = Modifier.weight(1f),
                        label = { Text("Stretch") },
                        placeholder = { Text("25/24") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                    )
                }
                Text(
                    "Delay moves the track in milliseconds; a negative value moves it earlier. Stretch (o/p) fixes a steady drift, for example 25/24 or 1.001.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = track.defaultDuration,
                    onValueChange = { value ->
                        onChange { it.copy(defaultDuration = value.filter { ch -> ch.isDigit() || ch == '.' || ch == '/' }.take(12)) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Default duration") },
                    placeholder = { Text("25") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    DurationUnit.entries.forEach { unit ->
                        FilterChip(
                            selected = track.defaultDurationUnit == unit,
                            onClick = { onChange { it.copy(defaultDurationUnit = unit) } },
                            label = { Text(unit.label) },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                        )
                    }
                }
                if (track.kind == TrackKind.Video) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .toggleable(
                                value = track.fixBitstreamTiming,
                                role = Role.Checkbox,
                                onValueChange = { value -> onChange { it.copy(fixBitstreamTiming = value) } },
                            )
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = track.fixBitstreamTiming, onCheckedChange = null)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Fix bitstream timing", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "Rewrites the frame rate stored in the video stream to match the default duration.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Surface(
                    onClick = onPickTimestamps,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(17.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Timestamps file", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                track.timestampsFile?.name ?: "None · tap to choose",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (track.timestampsFile == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (track.timestampsFile != null) {
                            IconButton(onClick = onClearTimestamps, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove timestamps file", modifier = Modifier.size(17.dp))
                            }
                        } else {
                            Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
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

/** The first Lab screen before any file is added. */
@Composable
private fun LabImportLanding(
    bottomInset: androidx.compose.ui.unit.Dp,
    onPickOne: () -> Unit,
    onPickMany: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenHorizontalPadding, end = ScreenHorizontalPadding, top = 14.dp, bottom = bottomInset + 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            WorkbenchCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Import media", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "Choose how to import. You can add more files later from the Tracks tab.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    PrimaryActionButton(
                        text = "Import one file",
                        icon = Icons.Rounded.Add,
                        onClick = onPickOne,
                        modifier = Modifier.fillMaxWidth(),
                        height = 48.dp,
                    )
                    FilledTonalButton(onClick = onPickMany, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(16.dp)) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import multiple files")
                    }
                    Text(
                        "MP4, MOV, AVI and TS files open directly, with no copy. The export is a new file at the folder you choose.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item {
            WorkbenchCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("What you can do", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    FeatureRow(Icons.Rounded.Tune, "Tracks", "Keep or drop tracks, set default and forced, drag into order")
                    FeatureRow(
                        icon = Icons.Rounded.Description,
                        title = "Metadata",
                        body = "Edit names and languages, one section for each track type",
                        container = MaterialTheme.colorScheme.tertiaryContainer,
                        content = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                    FeatureRow(
                        icon = Icons.Rounded.CallSplit,
                        title = "Output and extract",
                        body = "Export to many formats or pull tracks back out",
                        container = MaterialTheme.colorScheme.secondaryContainer,
                        content = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Metadata tab
// ---------------------------------------------------------------------------------------------

@Composable
private fun LabMetadataTab(
    draft: MuxDraft,
    runningJob: JobStatus.Running?,
    bottomInset: androidx.compose.ui.unit.Dp,
    onUpdateDraft: ((MuxDraft) -> MuxDraft) -> Unit,
    onUpdateTrack: (String, Int, (TrackDraft) -> TrackDraft) -> Unit,
    onPickTrackTimestamps: (String, Int) -> Unit,
    onClearTrackTimestamps: (String, Int) -> Unit,
    onAddTags: () -> Unit,
    onRemoveTags: () -> Unit,
    onCancelJob: () -> Unit,
    onShowLog: () -> Unit,
) {
    var expandedKey by remember { mutableStateOf<String?>(null) }
    var extraArgsOpen by rememberSaveable { mutableStateOf(false) }
    val rows = draft.orderedTracks
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenHorizontalPadding, end = ScreenHorizontalPadding, top = 10.dp, bottom = bottomInset + 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (runningJob != null) item { RunningBanner(runningJob, onCancelJob, onShowLog) }
        if (rows.isNotEmpty()) {
            item {
                WorkbenchCard {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)) {
                            Text("Tracks", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                            Text(
                                "${rows.size} ${if (rows.size == 1) "track" else "tracks"} · tap to edit",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        rows.forEach { (source, track) ->
                            val key = "${source.id}:${track.trackId}"
                            TrackMetadataRow(
                                track = track,
                                expanded = expandedKey == key,
                                onToggle = { expandedKey = if (expandedKey == key) null else key },
                                onChange = { transform -> onUpdateTrack(source.id, track.trackId, transform) },
                                onPickTimestamps = { onPickTrackTimestamps(source.id, track.trackId) },
                                onClearTimestamps = { onClearTrackTimestamps(source.id, track.trackId) },
                            )
                        }
                    }
                }
            }
        }
        item {
            WorkbenchCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = "Segment title", subtitle = "Shown as the file title in players. Leave empty to keep none.")
                    OutlinedTextField(
                        value = draft.title,
                        onValueChange = { value -> onUpdateDraft { it.copy(title = value) } },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Title") },
                        placeholder = { Text("No segment title") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                    )
                    Text(
                        "Default and forced flags are set on the Tracks tab. Keep or drop every track there too.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item {
            WorkbenchCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Keep from source files", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text("Turn off to drop these items from the output.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    ToggleRow("Chapters", "Chapters stored inside each source file", Icons.Rounded.MenuBook, draft.keepSourceChapters) { value -> onUpdateDraft { it.copy(keepSourceChapters = value) } }
                    ToggleRow("Global tags", "Statistics and custom tags from each source", Icons.Rounded.Label, draft.keepSourceTags) { value -> onUpdateDraft { it.copy(keepSourceTags = value) } }
                    ToggleRow("Attachments", "Fonts and cover art stored in each source", Icons.Rounded.AttachFile, draft.keepSourceAttachments) { value -> onUpdateDraft { it.copy(keepSourceAttachments = value) } }
                }
            }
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
            WorkbenchCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { extraArgsOpen = !extraArgsOpen }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Extra mkvmerge arguments", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                if (extraArgsOpen) "Power-user options for the output." else "Power-user options · tap to edit",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            Icons.Rounded.ExpandMore,
                            contentDescription = if (extraArgsOpen) "Hide extra arguments" else "Show extra arguments",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.rotate(if (extraArgsOpen) 180f else 0f),
                        )
                    }
                    AnimatedVisibility(visible = extraArgsOpen) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Arguments are added to the global options; quotes keep spaces together.",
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
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                                shape = RoundedCornerShape(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Chapters & extras tab
// ---------------------------------------------------------------------------------------------

@Composable
private fun LabChaptersExtrasTab(
    state: MuxUiState,
    runningJob: JobStatus.Running?,
    bottomInset: androidx.compose.ui.unit.Dp,
    onUpdateDraft: ((MuxDraft) -> MuxDraft) -> Unit,
    onAddChapterFile: () -> Unit,
    onRemoveChapterFile: () -> Unit,
    onAddAttachments: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onUpdateChapter: (Int, (ChapterDraft) -> ChapterDraft) -> Unit,
    onAddChapter: () -> Unit,
    onRemoveChapter: (Int) -> Unit,
    onResetChapters: () -> Unit,
    onCancelJob: () -> Unit,
    onShowLog: () -> Unit,
) {
    val draft = state.draft
    val chapters = state.chapters
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenHorizontalPadding, end = ScreenHorizontalPadding, top = 10.dp, bottom = bottomInset + 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (runningJob != null) item { RunningBanner(runningJob, onCancelJob, onShowLog) }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (chapters.isEmpty()) "No chapters" else "${chapters.size} ${if (chapters.size == 1) "chapter" else "chapters"}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        if (draft.chaptersDirty) "Chapter list edited. It is written into the output file." else "Edit titles and times. The original list comes from the first file.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (draft.chaptersDirty) {
                    TextButton(onClick = onResetChapters) { Text("Reset") }
                }
                FilledTonalButton(onClick = onAddChapter, shape = RoundedCornerShape(16.dp), contentPadding = PaddingValues(horizontal = 12.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }
        if (draft.chaptersDirty && chapters.isEmpty() && draft.chapterFile == null) {
            item { Banner("All chapters will be removed from the output file.", isWarning = true) }
        }
        if (chapters.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.MenuBook,
                    title = "Build a chapter menu",
                    body = "Add a chapter for each scene. Times accept HH:MM:SS.mmm, MM:SS.mmm or seconds.",
                    actionLabel = "Add first chapter",
                    onAction = onAddChapter,
                    compact = true,
                )
            }
        } else {
            items(chapters.size, key = { index -> "chapter-$index-${chapters[index].startMs}" }) { index ->
                ChapterEditCard(
                    index = index,
                    chapter = chapters[index],
                    onChange = { transform -> onUpdateChapter(index, transform) },
                    onRemove = { onRemoveChapter(index) },
                )
            }
            item {
                OutlinedButton(onClick = onAddChapter, modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp), shape = RoundedCornerShape(16.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add another chapter")
                }
            }
        }
        item {
            AuxFileCard(
                icon = Icons.Rounded.MenuBook,
                title = "Chapter file",
                emptyText = "No external chapter file. The chapter list above is used when you edit it.",
                fileName = draft.chapterFile?.name,
                setText = "Replaces the chapter list above and all source chapters.",
                pickLabel = "Choose chapter file",
                changeLabel = "Replace",
                onPick = onAddChapterFile,
                onClear = onRemoveChapterFile,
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
                            Text("Extra attachments", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("Fonts, cover art and other files to add to the output", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    OutlinedButton(onClick = onAddAttachments, modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp), shape = RoundedCornerShape(16.dp)) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add attachments")
                    }
                }
            }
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

// ---------------------------------------------------------------------------------------------
// Output tab: output format, split and the command preview
// ---------------------------------------------------------------------------------------------

@Composable
private fun LabOutputTab(
    draft: MuxDraft,
    engine: EngineStatus,
    previewCommand: String,
    runningJob: JobStatus.Running?,
    bottomInset: androidx.compose.ui.unit.Dp,
    onUpdateDraft: ((MuxDraft) -> MuxDraft) -> Unit,
    onCopyCommand: () -> Unit,
    onCancelJob: () -> Unit,
    onShowLog: () -> Unit,
    onOpenRename: () -> Unit,
) {
    val validation = remember(draft) { draft.validationError() }
    val finalFormat = draft.finalExportFormat
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenHorizontalPadding, end = ScreenHorizontalPadding, top = 10.dp, bottom = bottomInset + 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (runningJob != null) item { RunningBanner(runningJob, onCancelJob, onShowLog) }
        item {
            WorkbenchCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Output file", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "Will write: ${draft.outputFileName} · ${finalFormat.label}" +
                            if (draft.needsFfmpeg) " (mkvmerge makes Matroska, then FFmpeg moves the streams into the new container without re-encoding)" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = onOpenRename) { Text("Rename output or change folder") }
                }
            }
        }
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = if (validation == null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (validation == null) Icons.Rounded.CheckCircle else Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = if (validation == null) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (validation == null) "Ready to start" else "Almost ready",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (validation == null) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                text = validation ?: "${draft.includedTrackCount} tracks · ${draft.finalExportFormat.label} · ${draft.splitMode.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = (if (validation == null) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer).copy(alpha = 0.8f),
                            )
                        }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    title = "Output format",
                    subtitle = if (draft.autoFormat && draft.exportFormat == ExportFormat.Auto) {
                        "Auto uses your kept tracks: video → MKV, audio only → MKA, subtitles only → MKS"
                    } else {
                        "Pick a container. Matroska family is written by mkvmerge; other formats use FFmpeg stream copy."
                    },
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val autoSelected = draft.autoFormat && draft.exportFormat == ExportFormat.Auto
                    FilterChip(
                        selected = autoSelected,
                        onClick = { onUpdateDraft { it.copy(autoFormat = true, exportFormat = ExportFormat.Auto) } },
                        label = { Text("Auto") },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer, selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer),
                    )
                    ExportFormat.entries.filter { it != ExportFormat.Auto }.forEach { format ->
                        val selected = draft.exportFormat == format && !(format.needsFfmpeg && draft.autoFormat)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onUpdateDraft {
                                    val container = format.matroskaContainer
                                    if (container != null) {
                                        it.copy(autoFormat = false, format = container, exportFormat = format)
                                    } else {
                                        it.copy(autoFormat = true, exportFormat = format)
                                    }
                                }
                            },
                            label = { Text(".${format.extension}") },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer, selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer),
                        )
                    }
                }
                val autoNote = if (draft.autoFormat && draft.exportFormat == ExportFormat.Auto) {
                    "Auto result: ${draft.resolvedContainer.label} (.${draft.resolvedContainer.extension})"
                } else if (finalFormat.needsFfmpeg) {
                    "FFmpeg stream copy: ${finalFormat.label} (.${finalFormat.extension})"
                } else {
                    "Container: ${finalFormat.label} (.${finalFormat.extension})"
                }
                Text(autoNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                if (draft.needsFfmpeg && !engine.ffmpegReady && engine.checked) {
                    Banner("FFmpeg is not available on this device. Choose a Matroska format instead.", isError = true)
                }
            }
        }
        item {
            WorkbenchCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Split output", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    if (draft.needsFfmpeg) {
                        Text("Splitting works with Matroska output only.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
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
                            SplitMode.Size -> OutlinedTextField(
                                value = draft.splitValue,
                                onValueChange = { value -> onUpdateDraft { it.copy(splitValue = value.filter { ch -> ch.isDigit() || ch == '.' }) } },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Target size per part") },
                                suffix = { Text("MB") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(16.dp),
                            )
                            SplitMode.Duration -> OutlinedTextField(
                                value = draft.splitValue,
                                onValueChange = { value -> onUpdateDraft { it.copy(splitValue = value.filter { ch -> ch.isDigit() || ch == '.' }) } },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Part length") },
                                suffix = { Text("seconds") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(16.dp),
                            )
                        }
                    }
                }
            }
        }
        item {
            CommandPreview(
                command = previewCommand.ifBlank { "mkvmerge --output <file> …" },
                onCopy = onCopyCommand,
                note = "Paths stay on this device. Streams are copied bit for bit; nothing is re-encoded.",
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Extract tab
// ---------------------------------------------------------------------------------------------

@Composable
private fun LabExtractTab(
    extract: ExtractUiState,
    sources: List<SourceDraft>,
    engine: EngineStatus,
    plan: List<CommandBuilder.ExtractOutput>,
    previewCommand: String,
    destinationSet: Boolean,
    destinationLabel: String,
    runningJob: JobStatus.Running?,
    bottomInset: androidx.compose.ui.unit.Dp,
    onSelectSource: (String) -> Unit,
    onToggleTrack: (Int) -> Unit,
    onSetAllTracks: (Boolean) -> Unit,
    onToggleTimestamps: (Int) -> Unit,
    onToggleAttachment: (Int) -> Unit,
    onSetChapters: (Boolean) -> Unit,
    onSetTags: (Boolean) -> Unit,
    onChooseDestination: () -> Unit,
    onCopyCommand: () -> Unit,
    onCancelJob: () -> Unit,
    onShowLog: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenHorizontalPadding, end = ScreenHorizontalPadding, top = 10.dp, bottom = bottomInset + 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val readySources = sources.filter { it.isReady && it.info != null }
        if (readySources.size > 1) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    readySources.forEach { source ->
                        FilterChip(
                            selected = source.id == (extract.sourceId ?: readySources.first().id),
                            onClick = { onSelectSource(source.id) },
                            label = { Text(source.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer, selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer),
                        )
                    }
                }
            }
        }
        if (runningJob != null) item { RunningBanner(runningJob, onCancelJob, onShowLog) }
        when {
            extract.loading -> item {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(modifier = Modifier.size(38.dp), strokeWidth = 4.dp)
                        Spacer(Modifier.height(12.dp))
                        Text("Reading ${extract.loadingName ?: "file"}…", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            extract.error != null -> item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Banner(extract.error, isError = true)
                    if (!engine.ready) Banner(engine.message ?: "The native engine is not ready.", isWarning = true)
                }
            }
            extract.info == null -> item {
                EmptyStateCard(
                    icon = Icons.Rounded.Storage,
                    title = if (sources.any { it.preparing }) "Preparing the Lab file" else "No Lab file to extract from",
                    body = if (sources.any { it.preparing }) {
                        "Wait until the file finishes loading. Extract then shows its tracks, attachments, chapters and tags."
                    } else {
                        "Extract uses the files loaded in Lab. Add a Matroska file on the Tracks tab. Tracks, attachments, chapters and tags come out without quality loss."
                    },
                )
            }
            else -> {
                val info = extract.info
                item { ExtractFileCard(info, extract.sourceName ?: info.fileName) }
                if (!info.isMatroska) {
                    item { Banner("Extract works on Matroska files only. Mux this file to Matroska first.", isWarning = true) }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(
                            title = "Tracks",
                            subtitle = "${extract.selectedTrackIds.size} of ${info.tracks.size} selected",
                            trailing = {
                                TextButton(onClick = { onSetAllTracks(extract.selectedTrackIds.size != info.tracks.size) }) {
                                    Icon(Icons.Rounded.SelectAll, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (extract.selectedTrackIds.size == info.tracks.size) "Clear" else "All")
                                }
                            },
                        )
                        WorkbenchCard {
                            Column {
                                info.tracks.forEachIndexed { index, track ->
                                    ExtractTrackRow(
                                        track = track,
                                        ordinal = index + 1,
                                        selected = track.id in extract.selectedTrackIds,
                                        timestamps = track.id in extract.selectedTimestampIds,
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
                                        checked = attachment.id in extract.selectedAttachmentIds,
                                        enabled = true,
                                        onChange = { onToggleAttachment(attachment.id) },
                                    )
                                }
                                ExtractExtraRow(
                                    icon = Icons.Rounded.MenuBook,
                                    title = "Chapters",
                                    subtitle = if (info.chapters.isEmpty()) "No chapters in this file" else "${info.chapters.size} chapters → Matroska XML",
                                    checked = extract.wantChapters,
                                    enabled = info.chapters.isNotEmpty(),
                                    onChange = onSetChapters,
                                )
                                ExtractExtraRow(
                                    icon = Icons.Rounded.Label,
                                    title = "Tags",
                                    subtitle = "Global and track tags → Matroska XML",
                                    checked = extract.wantTags,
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
                        if (plan.isEmpty()) {
                            Banner("Select at least one track, attachment, chapter set or tags to extract.", isWarning = true)
                        } else {
                            WorkbenchCard {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    plan.take(20).forEach { output ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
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
                                            Spacer(Modifier.width(10.dp))
                                            Text(output.displayName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    if (plan.size > 20) {
                                        Text("… and ${plan.size - 20} more files", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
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
    track: org.mkvforge.mobile.engine.TrackInfo,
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
    }
}

@Composable
private fun ExtractExtraRow(
    icon: ImageVector,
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
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
