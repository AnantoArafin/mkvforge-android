// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallMerge
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.mkvforge.mobile.BuildConfig
import org.mkvforge.mobile.updates.CoreUpdateChecker
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import org.mkvforge.mobile.engine.CommandBuilder
import org.mkvforge.mobile.engine.EngineStatus
import org.mkvforge.mobile.job.JobKind
import org.mkvforge.mobile.job.JobManager
import org.mkvforge.mobile.job.JobStatus
import org.mkvforge.mobile.model.ThemeMode
import org.mkvforge.mobile.ui.components.AppBackground
import org.mkvforge.mobile.ui.components.Banner
import org.mkvforge.mobile.ui.components.DestinationRow
import org.mkvforge.mobile.ui.components.PrimaryActionButton
import org.mkvforge.mobile.ui.components.ScreenHorizontalPadding
import org.mkvforge.mobile.ui.components.WorkbenchCard
import org.mkvforge.mobile.ui.screens.EditScreen
import org.mkvforge.mobile.ui.screens.ExtractScreen
import org.mkvforge.mobile.ui.screens.HomeScreen
import org.mkvforge.mobile.ui.screens.InspectScreen
import org.mkvforge.mobile.ui.screens.MuxScreen
import org.mkvforge.mobile.ui.theme.MkvTheme
import org.mkvforge.mobile.ui.theme.Tangerine

private fun destinationIcon(destination: AppDestination): ImageVector = when (destination) {
    AppDestination.Home -> Icons.Rounded.Home
    AppDestination.Mux -> Icons.Rounded.CallMerge
    AppDestination.Inspect -> Icons.Rounded.Search
    AppDestination.Extract -> Icons.Rounded.CallSplit
    AppDestination.Edit -> Icons.Rounded.Tune
}

@Composable
fun MkvAppRoot(viewModel: AppViewModel) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    MkvTheme(themeMode = themeMode) {
        val context = LocalContext.current
        val destination by viewModel.destination.collectAsStateWithLifecycle()
        val destinationUri by viewModel.destinationUri.collectAsStateWithLifecycle()
        val destinationLabel by viewModel.destinationLabel.collectAsStateWithLifecycle()
        // Only collect finished jobs here so job progress does not recompose the whole app shell.
        val terminalFlow = remember {
            JobManager.status
                .map<JobStatus, JobStatus?> { status ->
                    when (status) {
                        is JobStatus.Succeeded, is JobStatus.Failed, is JobStatus.Cancelled -> status
                        else -> null
                    }
                }
                .distinctUntilChanged()
        }
        val terminalStatus by terminalFlow.collectAsStateWithLifecycle(initialValue = null)
        val snackbarHostState = remember { SnackbarHostState() }

        var showSettings by remember { mutableStateOf(false) }
        var dismissedJobId by remember { mutableStateOf<String?>(null) }

        // Read the permission again every time the app comes back, so a change made
        // in Android settings shows in the UI at once.
        var notificationsGranted by remember { mutableStateOf(hasNotificationPermission(context)) }
        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) notificationsGranted = hasNotificationPermission(context)
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }
        val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            notificationsGranted = hasNotificationPermission(context)
            viewModel.finishNotificationPrompt()
        }
        fun askNotifications() {
            if (Build.VERSION.SDK_INT >= 33 && !hasNotificationPermission(context)) {
                runCatching { notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }
            }
        }

        // The one-time prompt. The "shown" flag is saved only when the user answers it,
        // so nothing can hide the dialog before the user has seen it.
        val needsNotificationPrompt by viewModel.notificationPromptNeeded.collectAsStateWithLifecycle()

        val pickInspect = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) viewModel.inspectUri(uri)
        }
        val pickExtract = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) viewModel.extractUri(uri)
        }
        val pickEdit = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) viewModel.editUri(uri)
        }
        val pickMuxSources = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
            viewModel.addMuxSources(uris)
        }
        val pickMuxChapter = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) viewModel.addMuxChapter(uri)
        }
        val pickMuxTags = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) viewModel.addMuxTags(uri)
        }
        val pickMuxAttachments = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
            viewModel.addMuxAttachments(uris)
        }
        val pickDestination = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
            if (uri != null) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                    )
                }
                viewModel.onDestinationPicked(uri)
            }
        }
        val chooseDestination: () -> Unit = { runCatching { pickDestination.launch(null) } }
        val saveLogTxt = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri: Uri? ->
            if (uri != null) {
                val ok = runCatching {
                    context.contentResolver.openOutputStream(uri, "w")?.use { output ->
                        output.write(viewModel.exportLogText().toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open the selected file.")
                }.isSuccess
                viewModel.notify(if (ok) "Log saved as TXT file." else "Could not save the log file.")
            }
        }

        LaunchedEffect(Unit) {
            viewModel.messages.collect { message ->
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(message)
            }
        }

        if (needsNotificationPrompt) {
            AlertDialog(
                onDismissRequest = { viewModel.finishNotificationPrompt() },
                title = { Text("Allow notifications") },
                text = {
                    Text(
                        "MKV Forge shows one notification while a mux, extract or edit job runs, and when the job ends. " +
                            "This keeps the work running when you leave the app. You can change it later in Android settings.",
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= 33 && !hasNotificationPermission(context)) {
                                askNotifications()
                            } else {
                                viewModel.finishNotificationPrompt()
                            }
                        },
                    ) { Text("Allow") }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.finishNotificationPrompt() }) { Text("Not now") }
                },
            )
        }

        AppBackground {
            Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
                AnimatedContent(
                    targetState = destination,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = {
                        (fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 14 }) togetherWith fadeOut(tween(120))
                    },
                    label = "workbenchScreen",
                ) { screen ->
                    when (screen) {
                        AppDestination.Home -> HomeRoute(
                            viewModel = viewModel,
                            onOpenSettings = { showSettings = true },
                            onInspectFile = { runCatching { pickInspect.launch(arrayOf("*/*")) } },
                        )
                        AppDestination.Mux -> MuxRoute(
                            viewModel = viewModel,
                            onOpenSettings = { showSettings = true },
                            onAddSources = { runCatching { pickMuxSources.launch(arrayOf("*/*")) } },
                            onAddChapter = { runCatching { pickMuxChapter.launch(arrayOf("*/*")) } },
                            onAddTags = { runCatching { pickMuxTags.launch(arrayOf("*/*")) } },
                            onAddAttachments = { runCatching { pickMuxAttachments.launch(arrayOf("*/*")) } },
                            onChooseDestination = chooseDestination,
                            onAskNotifications = { askNotifications() },
                        )
                        AppDestination.Inspect -> InspectRoute(
                            viewModel = viewModel,
                            context = context,
                            onPickFile = { runCatching { pickInspect.launch(arrayOf("*/*")) } },
                            onOpenSettings = { showSettings = true },
                        )
                        AppDestination.Extract -> ExtractRoute(
                            viewModel = viewModel,
                            onPickFile = { runCatching { pickExtract.launch(arrayOf("*/*")) } },
                            onOpenSettings = { showSettings = true },
                            onChooseDestination = chooseDestination,
                            onAskNotifications = { askNotifications() },
                        )
                        AppDestination.Edit -> EditRoute(
                            viewModel = viewModel,
                            onPickFile = { runCatching { pickEdit.launch(arrayOf("*/*")) } },
                            onOpenSettings = { showSettings = true },
                            onChooseDestination = chooseDestination,
                            onAskNotifications = { askNotifications() },
                        )
                    }
                }

                BottomBar(
                    current = destination,
                    onSelect = viewModel::navigate,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, bottom = 104.dp),
                )
            }
        }

        if (showSettings) {
            SettingsRoute(
                viewModel = viewModel,
                notificationsAllowed = notificationsGranted,
                destinationUri = destinationUri,
                destinationLabel = destinationLabel,
                onDismiss = { showSettings = false },
                onSaveLogTxt = {
                    val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US).format(java.util.Date())
                    runCatching { saveLogTxt.launch("mkvforge-log-$stamp.txt") }
                },
                onChooseDestination = {
                    showSettings = false
                    chooseDestination()
                },
                onClearStaging = {
                    viewModel.clearStagingAndHistory()
                    showSettings = false
                },
                onAskNotifications = { askNotifications() },
            )
        }

        val terminal: JobStatus? = terminalStatus
        val terminalId = when (terminal) {
            is JobStatus.Succeeded -> terminal.id
            is JobStatus.Failed -> terminal.id
            is JobStatus.Cancelled -> terminal.id
            else -> null
        }
        if (terminal != null && terminalId != null && terminalId != dismissedJobId) {
            JobResultDialog(
                status = terminal,
                onDismiss = {
                    dismissedJobId = terminalId
                    JobManager.clearFinished()
                },
            )
        }
    }
}

@Composable
private fun HomeRoute(
    viewModel: AppViewModel,
    onOpenSettings: () -> Unit,
    onInspectFile: () -> Unit,
) {
    val engine by viewModel.engine.collectAsStateWithLifecycle()
    val recents by viewModel.recents.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val jobStatus by JobManager.status.collectAsStateWithLifecycle()
    HomeScreen(
        engine = engine,
        recents = recents,
        themeMode = themeMode,
        runningJob = jobStatus as? JobStatus.Running,
        onCycleTheme = viewModel::cycleTheme,
        onRefreshEngine = viewModel::refreshEngine,
        onOpenSettings = onOpenSettings,
        onNavigate = viewModel::navigate,
        onOpenRecent = viewModel::openRecent,
        onRemoveRecent = viewModel::removeRecent,
        onInspectFile = onInspectFile,
        onCancelJob = JobManager::cancel,
    )
}

@Composable
private fun MuxRoute(
    viewModel: AppViewModel,
    onOpenSettings: () -> Unit,
    onAddSources: () -> Unit,
    onAddChapter: () -> Unit,
    onAddTags: () -> Unit,
    onAddAttachments: () -> Unit,
    onChooseDestination: () -> Unit,
    onAskNotifications: () -> Unit,
) {
    val muxState by viewModel.mux.collectAsStateWithLifecycle()
    val engine by viewModel.engine.collectAsStateWithLifecycle()
    val destinationUri by viewModel.destinationUri.collectAsStateWithLifecycle()
    val destinationLabel by viewModel.destinationLabel.collectAsStateWithLifecycle()
    val jobStatus by JobManager.status.collectAsStateWithLifecycle()
    MuxScreen(
        state = muxState,
        engine = engine,
        onOpenSettings = onOpenSettings,
        destinationUri = destinationUri,
        destinationLabel = destinationLabel,
        runningJob = jobStatus as? JobStatus.Running,
        onSetTab = viewModel::setMuxTab,
        onAddSources = onAddSources,
        onRemoveSource = viewModel::removeMuxSource,
        onUpdateDraft = viewModel::updateMuxDraft,
        onUpdateTrack = viewModel::updateTrack,
        onSetAllTracks = viewModel::setAllTracks,
        onAddChapter = onAddChapter,
        onRemoveChapter = viewModel::removeMuxChapter,
        onAddTags = onAddTags,
        onRemoveTags = viewModel::removeMuxTags,
        onAddAttachments = onAddAttachments,
        onRemoveAttachment = viewModel::removeMuxAttachment,
        onChooseDestination = onChooseDestination,
        onStart = {
            onAskNotifications()
            viewModel.startMux()
        },
        onCancelJob = JobManager::cancel,
        onClearWorkspace = viewModel::clearMuxWorkspace,
        onCopyCommand = { viewModel.notify("Command copied to clipboard.") },
    )
}

@Composable
private fun InspectRoute(
    viewModel: AppViewModel,
    context: Context,
    onPickFile: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val inspectState by viewModel.inspect.collectAsStateWithLifecycle()
    val engine by viewModel.engine.collectAsStateWithLifecycle()
    InspectScreen(
        state = inspectState,
        engine = engine,
        onPickFile = onPickFile,
        onOpenSettings = onOpenSettings,
        onSetTab = viewModel::setInspectTab,
        onToExtract = viewModel::inspectToExtract,
        onToEdit = viewModel::inspectToEdit,
        onCopyJson = {
            inspectState.info?.rawJson?.let { copyToClipboard(context, "MKV JSON", it) }
            viewModel.notify("Identification JSON copied.")
        },
        onCopyTree = {
            inspectState.tree?.let { copyToClipboard(context, "mkvinfo tree", it) }
            viewModel.notify("mkvinfo element tree copied.")
        },
    )
}

@Composable
private fun ExtractRoute(
    viewModel: AppViewModel,
    onPickFile: () -> Unit,
    onChooseDestination: () -> Unit,
    onAskNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val extractState by viewModel.extract.collectAsStateWithLifecycle()
    val engine by viewModel.engine.collectAsStateWithLifecycle()
    val destinationUri by viewModel.destinationUri.collectAsStateWithLifecycle()
    val destinationLabel by viewModel.destinationLabel.collectAsStateWithLifecycle()
    val jobStatus by JobManager.status.collectAsStateWithLifecycle()
    val plan = remember(extractState) { viewModel.currentExtractPlan() }
    val previewCommand = remember(extractState, destinationLabel) { viewModel.previewExtractCommand() }
    ExtractScreen(
        state = extractState,
        engine = engine,
        plan = plan,
        previewCommand = previewCommand,
        destinationUri = destinationUri,
        destinationLabel = destinationLabel,
        runningJob = jobStatus as? JobStatus.Running,
        onPickFile = onPickFile,
        onOpenSettings = onOpenSettings,
        onToggleTrack = viewModel::toggleExtractTrack,
        onSetAllTracks = viewModel::setAllExtractTracks,
        onToggleTimestamps = viewModel::toggleExtractTimestamps,
        onToggleAttachment = viewModel::toggleExtractAttachment,
        onSetChapters = viewModel::setExtractChapters,
        onSetTags = viewModel::setExtractTags,
        onChooseDestination = onChooseDestination,
        onStart = {
            onAskNotifications()
            viewModel.startExtract()
        },
        onCancelJob = JobManager::cancel,
        onCopyCommand = { viewModel.notify("Command copied to clipboard.") },
    )
}

@Composable
private fun EditRoute(
    viewModel: AppViewModel,
    onPickFile: () -> Unit,
    onChooseDestination: () -> Unit,
    onAskNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val editState by viewModel.edit.collectAsStateWithLifecycle()
    val engine by viewModel.engine.collectAsStateWithLifecycle()
    val destinationUri by viewModel.destinationUri.collectAsStateWithLifecycle()
    val destinationLabel by viewModel.destinationLabel.collectAsStateWithLifecycle()
    val jobStatus by JobManager.status.collectAsStateWithLifecycle()
    val previewCommand = remember(editState) { viewModel.previewEditCommand() }
    val destinationName = remember(editState.draft) { viewModel.editDestinationName() }
    EditScreen(
        state = editState,
        engine = engine,
        previewCommand = previewCommand,
        destinationName = destinationName,
        destinationUri = destinationUri,
        destinationLabel = destinationLabel,
        runningJob = jobStatus as? JobStatus.Running,
        onPickFile = onPickFile,
        onOpenSettings = onOpenSettings,
        onSetTab = viewModel::setEditTab,
        onSetExtraArgs = viewModel::setEditExtraArgs,
        onUpdateDraft = viewModel::updateEditDraft,
        onUpdateTrack = viewModel::updateEditTrack,
        onUpdateChapter = viewModel::updateChapter,
        onAddChapter = viewModel::addChapter,
        onRemoveChapter = viewModel::removeChapter,
        onChooseDestination = onChooseDestination,
        onStart = {
            onAskNotifications()
            viewModel.startEdit()
        },
        onCancelJob = JobManager::cancel,
        onCopyCommand = { viewModel.notify("Command copied to clipboard.") },
    )
}

@Composable
private fun SettingsRoute(
    viewModel: AppViewModel,
    notificationsAllowed: Boolean,
    destinationUri: String?,
    destinationLabel: String,
    onDismiss: () -> Unit,
    onSaveLogTxt: () -> Unit,
    onChooseDestination: () -> Unit,
    onClearStaging: () -> Unit,
    onAskNotifications: () -> Unit,
) {
    val engine by viewModel.engine.collectAsStateWithLifecycle()
    val stress by viewModel.stress.collectAsStateWithLifecycle()
    val logRecorder by viewModel.logRecorder.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val developerMode by viewModel.developerMode.collectAsStateWithLifecycle()
    val coreUpdate by viewModel.coreUpdate.collectAsStateWithLifecycle()
    SettingsSheet(
        engine = engine,
        notificationsAllowed = notificationsAllowed,
        stress = stress,
        logRecorder = logRecorder,
        themeMode = themeMode,
        developerMode = developerMode,
        coreUpdate = coreUpdate,
        destinationSet = !destinationUri.isNullOrBlank(),
        destinationLabel = destinationLabel,
        onDismiss = onDismiss,
        onSetTheme = viewModel::setTheme,
        onRefreshEngine = viewModel::refreshEngine,
        onRunStressTest = viewModel::runStressTest,
        onEnableDeveloperMode = viewModel::enableDeveloperMode,
        onDisableDeveloperMode = viewModel::disableDeveloperMode,
        onCheckCoreUpdates = { viewModel.checkCoreUpdates(manual = true) },
        onSendTestNotification = viewModel::sendCoreUpdateTestNotification,
        onAskNotifications = onAskNotifications,
        onStartLogRecording = viewModel::startLogRecording,
        onStopLogRecording = viewModel::stopLogRecording,
        onSaveLogTxt = onSaveLogTxt,
        onChooseDestination = onChooseDestination,
        onClearStaging = onClearStaging,
    )
}

private fun hasNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
}

@Composable
private fun BottomBar(
    current: AppDestination,
    onSelect: (AppDestination) -> Unit,
    modifier: Modifier = Modifier,
    onLongPressSettings: (() -> Unit)? = null,
) {
    Surface(
        modifier = modifier.navigationBarsPadding().padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
        shape = RoundedCornerShape(30.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.97f),
        shadowElevation = 14.dp,
        tonalElevation = 3.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
    ) {
        Row(modifier = Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            AppDestination.entries.forEach { item ->
                val selected = item == current
                val container by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    label = "bottomBarItem",
                )
                val content by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "bottomBarContent",
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(container)
                        .clickable { onSelect(item) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(destinationIcon(item), contentDescription = item.label, tint = content, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                        color = content,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsSheet(
    engine: EngineStatus,
    notificationsAllowed: Boolean,
    stress: StressUiState,
    logRecorder: LogRecorderUiState,
    themeMode: ThemeMode,
    developerMode: Boolean,
    coreUpdate: CoreUpdateUiState,
    destinationSet: Boolean,
    destinationLabel: String,
    onDismiss: () -> Unit,
    onSetTheme: (ThemeMode) -> Unit,
    onRefreshEngine: () -> Unit,
    onRunStressTest: () -> Unit,
    onEnableDeveloperMode: () -> Unit,
    onDisableDeveloperMode: () -> Unit,
    onCheckCoreUpdates: () -> Unit,
    onSendTestNotification: () -> Unit,
    onAskNotifications: () -> Unit,
    onStartLogRecording: () -> Unit,
    onStopLogRecording: () -> Unit,
    onSaveLogTxt: () -> Unit,
    onChooseDestination: () -> Unit,
    onClearStaging: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenHorizontalPadding)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            BottomSheetDefaults.DragHandle()
            Text("Settings", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
            Text("Theme", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ThemeMode.entries.forEach { mode ->
                    val selected = mode == themeMode
                    Surface(
                        onClick = { onSetTheme(mode) },
                        modifier = Modifier.weight(1f),
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelLarge,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    }
                }
            }

            EngineSection(engine = engine, stress = stress, onRefreshEngine = onRefreshEngine, onRunStressTest = onRunStressTest)

            if (developerMode) {
                DeveloperSection(
                    coreUpdate = coreUpdate,
                    notificationsAllowed = notificationsAllowed,
                    onCheckCoreUpdates = onCheckCoreUpdates,
                    onSendTestNotification = onSendTestNotification,
                    onDisableDeveloperMode = onDisableDeveloperMode,
                    onAskNotifications = onAskNotifications,
                )
            }

            BugLogSection(
                log = logRecorder,
                onStart = onStartLogRecording,
                onStop = onStopLogRecording,
                onSaveTxt = onSaveLogTxt,
            )

            DestinationRow(
                label = if (destinationSet) "Output folder · $destinationLabel" else "Choose output folder",
                sublabel = "Used by Mux, Extract and Edit",
                isSet = destinationSet,
                onClick = onChooseDestination,
            )

            WorkbenchCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Staging storage", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "Picked files are copied to private staging storage so the native tools get real file paths. Clear it to free space and empty the recent files list.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = onClearStaging) { Text("Clear staged files and history") }
                }
            }

            AboutSection(
                developerMode = developerMode,
                onEnableDeveloperMode = onEnableDeveloperMode,
            )

            Banner(
                "MKV Forge is an independent app. It is not the official MKVToolNix app and it is not connected to the MKVToolNix project. The app is built with AI (vibe coded). The project owner provides the ideas, direction and bug reports.",
                isWarning = true,
            )

            Banner(
                "MKV Forge uses the mkvmerge, mkvinfo, mkvextract and mkvpropedit command line tools from MKVToolNix. Those tools are free software under the GNU GPL v2 or later. The app source code is also under the GNU GPL v2 or later. Open Licenses in About to read the notices.",
                isWarning = false,
            )
        }
    }
}

private const val OWNER_NAME = "AnantoArafin"
private const val OWNER_URL = "https://github.com/AnantoArafin"
private const val REPO_URL = "https://github.com/AnantoArafin/mkvforge-android"
private const val OWNER_AVATAR_URL = "https://github.com/AnantoArafin.png?size=240"
private const val DEVELOPER_MODE_TAPS = 7

private object AvatarCache {
    val bitmaps = ConcurrentHashMap<String, ImageBitmap>()
}

@Composable
private fun rememberGitHubAvatar(url: String): ImageBitmap? {
    var bitmap by remember(url) { mutableStateOf(AvatarCache.bitmaps[url]) }
    LaunchedEffect(url) {
        if (bitmap != null) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 8000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "MKVForge-Android")
                    setRequestProperty("Accept", "image/png,image/*")
                }
                try {
                    connection.inputStream.use { stream -> BitmapFactory.decodeStream(stream)?.asImageBitmap() }
                } finally {
                    connection.disconnect()
                }
            }.getOrNull()
        }
        if (loaded != null) {
            AvatarCache.bitmaps[url] = loaded
            bitmap = loaded
        }
    }
    return bitmap
}

private fun openExternalUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

@Composable
private fun AboutSection(
    developerMode: Boolean,
    onEnableDeveloperMode: () -> Unit,
) {
    val context = LocalContext.current
    var versionTaps by remember(developerMode) { mutableIntStateOf(0) }
    var showLicenses by remember { mutableStateOf(false) }
    val avatar = rememberGitHubAvatar(OWNER_AVATAR_URL)
    WorkbenchCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("About", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    onClick = { openExternalUrl(context, OWNER_URL) },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.size(56.dp),
                ) {
                    if (avatar != null) {
                        Image(
                            bitmap = avatar,
                            contentDescription = "$OWNER_NAME GitHub avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Text(OWNER_NAME.take(1), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(OWNER_NAME, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "Project owner · ideas, direction and bug reports",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .clickable(enabled = !developerMode) {
                        versionTaps += 1
                        if (versionTaps >= DEVELOPER_MODE_TAPS) {
                            versionTaps = 0
                            onEnableDeveloperMode()
                        }
                    }
                    .padding(vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    "MKV Forge · version ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!developerMode && versionTaps >= 3) {
                    Text(
                        "Tap ${DEVELOPER_MODE_TAPS - versionTaps} more times to enable developer mode.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    "Unofficial build · made with AI (vibe coded)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "Native engine: MKVToolNix ${CoreUpdateChecker.BUNDLED_CORE_VERSION} command line tools (GPLv2+)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "App source: GNU GPL v2 or later",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "Interface: Jetpack Compose with Material 3 Expressive",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "Privacy: no analytics, no ads, no tracking, and no personal data collected. The app uses the internet only for the core update check (Codeberg) and the owner profile picture (GitHub).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "Source: every release includes MKVForge-source-vX.Y.Z.tar.gz. You can also ask for the source in GitHub Issues for at least 3 years after a release.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { openExternalUrl(context, REPO_URL) }) { Text("GitHub repository") }
                TextButton(onClick = { openExternalUrl(context, OWNER_URL) }) { Text("Owner profile") }
                TextButton(onClick = { showLicenses = true }) { Text("Licenses") }
            }
        }
    }
    if (showLicenses) {
        LicensesDialog(onClose = { showLicenses = false })
    }
}

@Composable
private fun LicensesDialog(onClose: () -> Unit) {
    val context = LocalContext.current
    val notice = remember {
        runCatching {
            val text = context.assets.open("NOTICE.md").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val gpl = context.assets.open("LICENSE").bufferedReader(Charsets.UTF_8).use { it.readText() }
            text + "\n\n" + gpl
        }.getOrElse { "The license text could not be read. Open the project repository to read it." }
    }
    val licenseNames = remember {
        runCatching {
            context.assets.list("licenses")?.sorted().orEmpty()
        }.getOrDefault(emptyList())
    }
    var openLicense by remember { mutableStateOf<String?>(null) }
    val openText = remember(openLicense) {
        openLicense?.let { name ->
            runCatching {
                context.assets.open("licenses/$name").bufferedReader(Charsets.UTF_8).use { it.readText() }
            }.getOrElse { "The license text could not be read. Open the project repository to read it." }
        }
    }
    Dialog(onDismissRequest = onClose) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    if (openLicense == null) "Licenses and source" else openLicense!!.removeSuffix(".txt"),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(10.dp))
                Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    if (openLicense == null) {
                        Text(
                            notice,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (licenseNames.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "Full license texts",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            licenseNames.forEach { name ->
                                TextButton(onClick = { openLicense = name }) {
                                    Text(name.removeSuffix(".txt"))
                                }
                            }
                        }
                    } else {
                        Text(
                            openText.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (openLicense != null) {
                        TextButton(onClick = { openLicense = null }) { Text("Back") }
                    }
                    TextButton(onClick = onClose) { Text("Close") }
                }
            }
        }
    }
}

@Composable
private fun DeveloperSection(
    coreUpdate: CoreUpdateUiState,
    notificationsAllowed: Boolean,
    onCheckCoreUpdates: () -> Unit,
    onSendTestNotification: () -> Unit,
    onDisableDeveloperMode: () -> Unit,
    onAskNotifications: () -> Unit,
) {
    val context = LocalContext.current
    WorkbenchCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Developer mode", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text("Core library update alerts", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = onDisableDeveloperMode) { Text("Turn off") }
            }
            Text(
                "Bundled core · MKVToolNix ${CoreUpdateChecker.BUNDLED_CORE_VERSION}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            val status = when {
                coreUpdate.checking -> "Checking the latest core version…"
                coreUpdate.error != null -> "Check failed: ${coreUpdate.error}"
                coreUpdate.latestVersion != null -> "Latest core release · v${coreUpdate.latestVersion}"
                else -> "Latest core release · not checked yet"
            }
            Text(
                status,
                style = MaterialTheme.typography.bodySmall,
                color = if (coreUpdate.error != null) Tangerine else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (coreUpdate.updateAvailable && coreUpdate.latestVersion != null) {
                Banner(
                    "New MKVToolNix core libraries are available: v${coreUpdate.latestVersion}. This app bundles v${CoreUpdateChecker.BUNDLED_CORE_VERSION}. The app needs a new build with the updated tools and libraries.",
                    isWarning = false,
                )
                TextButton(onClick = { openExternalUrl(context, coreUpdate.releaseUrl ?: CoreUpdateChecker.RELEASES_PAGE) }) {
                    Text("Open core release page")
                }
            }
            Text(
                "Core dependencies: ${CoreUpdateChecker.BUNDLED_CORE_COMPONENTS.joinToString(", ")}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onCheckCoreUpdates, enabled = !coreUpdate.checking) {
                    Text(if (coreUpdate.checking) "Checking…" else "Check for core updates")
                }
                TextButton(onClick = onSendTestNotification) { Text("Test notification") }
            }
            if (!notificationsAllowed) {
                Text(
                    "Notifications are blocked for this app. Allow them so core update alerts can show.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Tangerine,
                )
                TextButton(onClick = onAskNotifications) { Text("Allow notifications") }
            }
        }
    }
}

@Composable
private fun EngineSection(
    engine: EngineStatus,
    stress: StressUiState,
    onRefreshEngine: () -> Unit,
    onRunStressTest: () -> Unit,
) {
    WorkbenchCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Native engine", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        when {
                            engine.ready -> "Ready · ${engine.toolCount} tools · ${engine.abi}"
                            !engine.checked -> "Checking…"
                            else -> "Not ready · ${engine.abi}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (engine.ready) MaterialTheme.colorScheme.primary else Tangerine,
                    )
                }
                IconButton(onClick = onRefreshEngine) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Re-check native engine", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            val toolLabels = listOf(
                CommandBuilder.MKVMERGE to "mkvmerge · mux and identify",
                CommandBuilder.MKVINFO to "mkvinfo · element tree",
                CommandBuilder.MKVEXTRACT to "mkvextract · demux",
                CommandBuilder.MKVPROPEDIT to "mkvpropedit · edit headers",
            )
            toolLabels.forEach { (tool, label) ->
                val version = engine.tools[tool]
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier.size(9.dp).clip(CircleShape).background(
                            if (version != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        if (version != null) {
                            Text(version, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (version != null) Icon(Icons.Rounded.CheckCircle, contentDescription = "Working", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                }
            }
            if (engine.checked && !engine.ready && engine.message != null) {
                val context = LocalContext.current
                var copied by remember { mutableStateOf(false) }
                Banner(engine.message, isError = true)
                TextButton(onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("MKV Forge engine error", engine.message))
                    copied = true
                }) {
                    Text(if (copied) "Error message copied" else "Copy error message")
                }
            }
            TextButton(onClick = onRunStressTest, enabled = engine.ready && !stress.running) {
                Text(
                    if (stress.running) {
                        val progress = stress.progress
                        if (progress.isNotBlank()) "Running stress test… $progress" else "Running stress test…"
                    } else {
                        "Run stress test"
                    },
                )
            }
            val report = stress.report
            if (report != null) {
                val context = LocalContext.current
                var copied by remember { mutableStateOf(false) }
                Banner(report.asText(), isError = !report.ok)
                TextButton(onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("MKV Forge stress test", report.asText()))
                    copied = true
                }) {
                    Text(if (copied) "Stress result copied" else "Copy stress result")
                }
            }
        }
    }
}

@Composable
private fun BugLogSection(
    log: LogRecorderUiState,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onSaveTxt: () -> Unit,
) {
    WorkbenchCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Bug report log", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                "Records app activity for 60 seconds. Start a recording, repeat the problem, then copy the log text or save it as a .txt file.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (log.recording) {
                Text(
                    "Recording… ${log.secondsLeft} s left · ${log.lineCount} lines",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                TextButton(onClick = onStop) { Text("Stop recording now") }
            } else {
                TextButton(onClick = onStart) {
                    Text(if (log.finished) "Start a new 60-second recording" else "Start 60-second recording")
                }
            }
            if (log.finished && log.text.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = log.text,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .heightIn(max = 180.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                    )
                }
                val context = LocalContext.current
                var copied by remember { mutableStateOf(false) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("MKV Forge log", log.text))
                        copied = true
                    }) {
                        Text(if (copied) "Log text copied" else "Copy log text")
                    }
                    TextButton(onClick = onSaveTxt) { Text("Save as TXT file") }
                }
            }
        }
    }
}

@Composable
private fun JobResultDialog(status: JobStatus, onDismiss: () -> Unit) {
    val succeeded = status is JobStatus.Succeeded
    val failed = status is JobStatus.Failed
    val kindLabel = when (status) {
        is JobStatus.Succeeded -> status.kind.label
        is JobStatus.Failed -> status.kind.label
        is JobStatus.Cancelled -> status.kind.label
        else -> ""
    }
    val title = when {
        succeeded -> "$kindLabel complete"
        failed -> "$kindLabel failed"
        else -> "$kindLabel cancelled"
    }
    val accent = when {
        succeeded -> MaterialTheme.colorScheme.primary
        failed -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.secondary
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
            Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(46.dp).clip(CircleShape).background(accent.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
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
                        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                        val elapsed = (status as? JobStatus.Succeeded)?.elapsedMillis
                        Text(
                            text = when {
                                elapsed != null -> "Finished in %.1f s".format(elapsed / 1000.0)
                                failed -> "The native tool reported a problem"
                                else -> "The job stopped before it finished"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                when (status) {
                    is JobStatus.Succeeded -> {
                        Text(status.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        if (status.outputs.isNotEmpty()) {
                            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHighest, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    status.outputs.take(12).forEach { name ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    if (status.outputs.size > 12) {
                                        Text("… and ${status.outputs.size - 12} more files", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                    is JobStatus.Failed -> {
                        Text(status.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        if (status.logTail.isNotBlank()) {
                            Surface(shape = MaterialTheme.shapes.medium, color = Color(0xFF0B1116), modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = status.logTail,
                                    color = Color(0xFFDDF5B3),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 17.sp,
                                    modifier = Modifier.padding(12.dp).verticalScroll(rememberScrollState()),
                                )
                            }
                        }
                    }
                    is JobStatus.Cancelled -> Text(
                        "Nothing was saved. You can start the job again when you are ready.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    else -> Unit
                }
                PrimaryActionButton(text = "Done", onClick = onDismiss, modifier = Modifier.fillMaxWidth(), container = accent, content = if (failed) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
}
