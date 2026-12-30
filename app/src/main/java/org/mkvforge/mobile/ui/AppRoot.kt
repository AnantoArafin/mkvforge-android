// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import org.mkvforge.mobile.data.FileBrowser
import org.mkvforge.mobile.job.JobManager
import org.mkvforge.mobile.job.JobStatus
import org.mkvforge.mobile.log.CrashLogger
import org.mkvforge.mobile.model.ThemeMode
import org.mkvforge.mobile.model.ThemePalette
import org.mkvforge.mobile.ui.components.AppBackground
import org.mkvforge.mobile.ui.components.FilePickerDialog
import org.mkvforge.mobile.ui.components.LocalBottomDockInset
import org.mkvforge.mobile.ui.components.LocalWideLayout
import org.mkvforge.mobile.ui.components.PickerMode
import org.mkvforge.mobile.ui.screens.HomeScreen
import org.mkvforge.mobile.ui.screens.InspectScreen
import org.mkvforge.mobile.ui.screens.JobLiveLogScreen
import org.mkvforge.mobile.ui.screens.JobResultScreen
import org.mkvforge.mobile.ui.screens.LabScreen
import org.mkvforge.mobile.ui.screens.SettingsScreen
import org.mkvforge.mobile.ui.theme.LocalLiteMode
import org.mkvforge.mobile.ui.theme.MkvTheme
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Index of the About card in the Settings accordion. */
private const val SETTINGS_ABOUT_INDEX = 5

/** One open request for the built-in file picker. */
private data class PickerRequest(
    val title: String,
    val mode: PickerMode,
    val systemLaunch: (() -> Unit)? = null,
    val onFiles: (List<Uri>) -> Unit = {},
    val onFolderPath: ((String) -> Unit)? = null,
)

private fun destinationIcon(destination: AppDestination): ImageVector = when (destination) {
    AppDestination.Home -> Icons.Rounded.Home
    AppDestination.Lab -> Icons.Rounded.Tune
    AppDestination.Inspect -> Icons.Rounded.Search
    AppDestination.Settings -> Icons.Rounded.Settings
}

@Composable
fun MkvAppRoot(viewModel: AppViewModel) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val palette by viewModel.palette.collectAsStateWithLifecycle()
    val dynamicColor by viewModel.dynamicColor.collectAsStateWithLifecycle()
    val liteMode by viewModel.liteMode.collectAsStateWithLifecycle()
    MkvTheme(themeMode = themeMode, dynamicColor = dynamicColor, palette = palette, liteMode = liteMode) {
        AppShell(viewModel)
    }
}

@Composable
private fun AppShell(viewModel: AppViewModel) {
    val context = LocalContext.current
    val destination by viewModel.destination.collectAsStateWithLifecycle()
    val lite = LocalLiteMode.current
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
    var dismissedJobId by remember { mutableStateOf<String?>(null) }
    // Start with only the About section open.
    var settingsTab by rememberSaveable { mutableIntStateOf(SETTINGS_ABOUT_INDEX) }
    var pendingSaveLogText by remember { mutableStateOf<String?>(null) }
    var pendingSaveLogName by remember { mutableStateOf("") }
    var crashLog by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        crashLog = withContext(Dispatchers.IO) {
            CrashLogger.pendingCrash(context)
        }
    }
    var pickerRequest by remember { mutableStateOf<PickerRequest?>(null) }
    var storageAccess by remember { mutableStateOf(FileBrowser.hasStorageAccess(context)) }
    var hiddenLiveJobId by rememberSaveable { mutableStateOf<String?>(null) }
    // Only the running job id is read here, so progress updates do not redraw the app shell.
    val runningJobId by remember {
        JobManager.status
            .map<JobStatus, String?> { (it as? JobStatus.Running)?.id }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = (JobManager.status.value as? JobStatus.Running)?.id)

    // Read permissions and battery state again every time the app comes back.
    var notificationsGranted by remember { mutableStateOf(hasNotificationPermission(context)) }
    var batteryOptimized by remember { mutableStateOf(isBatteryOptimized(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsGranted = hasNotificationPermission(context)
                batteryOptimized = isBatteryOptimized(context)
                storageAccess = FileBrowser.hasStorageAccess(context)
                viewModel.onAppResumed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationsGranted = hasNotificationPermission(context)
    }
    fun askNotifications() {
        if (Build.VERSION.SDK_INT >= 33 && !hasNotificationPermission(context)) {
            runCatching { notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }
        }
    }
    fun openNotificationSettings() {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
            )
        }.onFailure {
            runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))) }
        }
    }
    fun disableBatteryOptimization() {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}")),
            )
        }.onFailure {
            runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
        }
    }

    val legacyStoragePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        storageAccess = FileBrowser.hasStorageAccess(context)
    }
    fun requestStorageAccess() {
        if (Build.VERSION.SDK_INT >= 30) {
            FileBrowser.openStorageAccessSettings(context)
        } else {
            runCatching {
                legacyStoragePermission.launch(
                    arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE),
                )
            }
        }
    }

    val pickInspect = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) viewModel.inspectUri(uri)
    }
    val pickLabSources = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        viewModel.addMuxSources(uris)
    }
    val pickLabSingleSource = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) viewModel.addMuxSources(listOf(uri))
    }
    val pickLabChapter = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) viewModel.addMuxChapter(uri)
    }
    val pickLabTags = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) viewModel.addMuxTags(uri)
    }
    var pendingTimestampsTarget by remember { mutableStateOf<Pair<String, Int>?>(null) }
    val pickLabTimestamps = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val target = pendingTimestampsTarget
        pendingTimestampsTarget = null
        if (uri != null && target != null) viewModel.setTrackTimestampsFile(target.first, target.second, uri)
    }
    val pickLabAttachments = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        viewModel.addMuxAttachments(uris)
    }
    var pendingAfterDestination by remember { mutableStateOf<(() -> Unit)?>(null) }
    val pickDestination = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            viewModel.onDestinationPicked(uri)
            val action = pendingAfterDestination
            pendingAfterDestination = null
            action?.invoke()
        } else {
            pendingAfterDestination = null
        }
    }
    fun chooseDestination(action: (() -> Unit)? = null) {
        pendingAfterDestination = action
        storageAccess = FileBrowser.hasStorageAccess(context)
        pickerRequest = PickerRequest(
            title = "Choose an output folder",
            mode = PickerMode.Folder,
            systemLaunch = { runCatching { pickDestination.launch(null) } },
            onFolderPath = { path ->
                viewModel.onDestinationPathPicked(path)
                val pending = pendingAfterDestination
                pendingAfterDestination = null
                pending?.invoke()
            },
        )
    }
    fun openFilePicker(
        title: String,
        mode: PickerMode,
        systemLaunch: () -> Unit,
        onFiles: (List<Uri>) -> Unit,
    ) {
        storageAccess = FileBrowser.hasStorageAccess(context)
        pickerRequest = PickerRequest(
            title = title,
            mode = mode,
            systemLaunch = systemLaunch,
            onFiles = onFiles,
        )
    }
    fun startWithDestinationCheck(block: () -> Unit) {
        val useDefault = viewModel.defaultFolderEnabled.value && !viewModel.destinationUri.value.isNullOrBlank()
        if (useDefault) {
            askNotifications()
            block()
        } else {
            chooseDestination {
                askNotifications()
                block()
            }
        }
    }

    // Logs save into a real folder picked with the built-in file picker, not the stock file manager.
    fun launchSaveLog(text: String) {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        pendingSaveLogText = text
        pendingSaveLogName = "mkvforge-log-$stamp.txt"
        storageAccess = FileBrowser.hasStorageAccess(context)
        pickerRequest = PickerRequest(
            title = "Choose a folder to save the log",
            mode = PickerMode.Folder,
            onFolderPath = { path ->
                val logText = pendingSaveLogText
                val fileName = pendingSaveLogName
                pendingSaveLogText = null
                if (logText != null && fileName.isNotBlank()) {
                    viewModel.saveLogFile(File(path, fileName), logText)
                }
            },
        )
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AppBackground {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val wide = maxWidth >= 720.dp
                val dockInset = if (wide) 18.dp else 92.dp
                CompositionLocalProvider(LocalWideLayout provides wide, LocalBottomDockInset provides dockInset) {
                    val content: @Composable () -> Unit = {
                        AnimatedContent(
                            targetState = destination,
                            modifier = Modifier.fillMaxSize(),
                            transitionSpec = {
                                if (lite) {
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else {
                                    (fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 14 }) togetherWith fadeOut(tween(120))
                                }
                            },
                            label = "workbenchScreen",
                        ) { screen ->
                            when (screen) {
                                AppDestination.Home -> HomeRoute(
                                    viewModel = viewModel,
                                    onShowLog = { hiddenLiveJobId = null },
                                    onInspectFile = {
                                        openFilePicker(
                                            title = "Choose a file to inspect",
                                            mode = PickerMode.File,
                                            systemLaunch = { runCatching { pickInspect.launch(arrayOf("*/*")) } },
                                        ) { uris -> uris.firstOrNull()?.let(viewModel::inspectUri) }
                                    },
                                )
                                AppDestination.Lab -> LabRoute(
                                    viewModel = viewModel,
                                    onShowLog = { hiddenLiveJobId = null },
                                    onAddSingleSource = {
                                        openFilePicker(
                                            title = "Add a source file",
                                            mode = PickerMode.File,
                                            systemLaunch = { runCatching { pickLabSingleSource.launch(arrayOf("*/*")) } },
                                        ) { viewModel.addMuxSources(it) }
                                    },
                                    onAddSources = {
                                        openFilePicker(
                                            title = "Add source files",
                                            mode = PickerMode.Files,
                                            systemLaunch = { runCatching { pickLabSources.launch(arrayOf("*/*")) } },
                                        ) { viewModel.addMuxSources(it) }
                                    },
                                    onAddChapter = {
                                        openFilePicker(
                                            title = "Choose a chapter file",
                                            mode = PickerMode.File,
                                            systemLaunch = { runCatching { pickLabChapter.launch(arrayOf("*/*")) } },
                                        ) { uris -> uris.firstOrNull()?.let(viewModel::addMuxChapter) }
                                    },
                                    onAddTags = {
                                        openFilePicker(
                                            title = "Choose a tags file",
                                            mode = PickerMode.File,
                                            systemLaunch = { runCatching { pickLabTags.launch(arrayOf("*/*")) } },
                                        ) { uris -> uris.firstOrNull()?.let(viewModel::addMuxTags) }
                                    },
                                    onPickTrackTimestamps = { sourceId, trackId ->
                                        openFilePicker(
                                            title = "Choose a timestamps file",
                                            mode = PickerMode.File,
                                            systemLaunch = {
                                                pendingTimestampsTarget = sourceId to trackId
                                                runCatching { pickLabTimestamps.launch(arrayOf("*/*")) }
                                            },
                                        ) { uris ->
                                            uris.firstOrNull()?.let { viewModel.setTrackTimestampsFile(sourceId, trackId, it) }
                                        }
                                    },
                                    onAddAttachments = {
                                        openFilePicker(
                                            title = "Choose attachment files",
                                            mode = PickerMode.Files,
                                            systemLaunch = { runCatching { pickLabAttachments.launch(arrayOf("*/*")) } },
                                        ) { viewModel.addMuxAttachments(it) }
                                    },
                                    onChooseDestination = { chooseDestination() },
                                    onStartMux = { startWithDestinationCheck { viewModel.startMux() } },
                                    onStartExtract = { startWithDestinationCheck { viewModel.startExtract() } },
                                )
                                AppDestination.Inspect -> InspectRoute(
                                    viewModel = viewModel,
                                    onPickFile = {
                                        openFilePicker(
                                            title = "Choose a file to inspect",
                                            mode = PickerMode.File,
                                            systemLaunch = { runCatching { pickInspect.launch(arrayOf("*/*")) } },
                                        ) { uris -> uris.firstOrNull()?.let(viewModel::inspectUri) }
                                    },
                                )
                                AppDestination.Settings -> SettingsRoute(
                                    viewModel = viewModel,
                                    settingsTab = settingsTab,
                                    onSetSettingsTab = { settingsTab = it },
                                    notificationsAllowed = notificationsGranted,
                                    batteryOptimized = batteryOptimized,
                                    onOpenNotificationSettings = { openNotificationSettings() },
                                    onDisableBatteryOptimization = { disableBatteryOptimization() },
                                    onSaveLogTxt = { launchSaveLog(viewModel.exportLogText()) },
                                    onChooseDestination = { chooseDestination() },
                                )
                            }
                        }
                    }

                    if (wide) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            NavRail(
                                current = destination,
                                onSelect = viewModel::navigate,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .statusBarsPadding()
                                    .navigationBarsPadding()
                                    .padding(start = 8.dp, top = 12.dp, bottom = 12.dp),
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .windowInsetsPadding(WindowInsets.statusBars)
                                    .navigationBarsPadding(),
                            ) {
                                Box(modifier = Modifier.fillMaxSize().widthIn(max = 1080.dp).align(Alignment.TopCenter)) {
                                    content()
                                }
                            }
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
                            content()
                            BottomBar(
                                current = destination,
                                onSelect = viewModel::navigate,
                                modifier = Modifier.align(Alignment.BottomCenter),
                            )
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 72.dp),
        )

        val liveJobId = runningJobId
        if (liveJobId != null && liveJobId != hiddenLiveJobId) {
            LiveJobWindow(jobId = liveJobId, onHide = { hiddenLiveJobId = liveJobId })
        }

        val terminal: JobStatus? = terminalStatus
        val terminalId = when (terminal) {
            is JobStatus.Succeeded -> terminal.id
            is JobStatus.Failed -> terminal.id
            is JobStatus.Cancelled -> terminal.id
            else -> null
        }
        if (terminal != null && terminalId != null && terminalId != dismissedJobId) {
            JobResultScreen(
                status = terminal,
                onDismiss = {
                    dismissedJobId = terminalId
                    JobManager.clearFinished()
                },
                onSaveLog = { text -> launchSaveLog(text) },
            )
        }

        val request = pickerRequest
        if (request != null) {
            val roots = FileBrowser.roots(context)
            FilePickerDialog(
                title = request.title,
                mode = request.mode,
                hasAccess = storageAccess,
                roots = roots,
                initialPath = if (request.mode == PickerMode.Folder) null else viewModel.lastImportFolder(),
                onRequestAccess = { requestStorageAccess() },
                onOpenSystemPicker = request.systemLaunch?.let { launch ->
                    {
                        pickerRequest = null
                        launch()
                    }
                },
                onPickFiles = { paths ->
                    pickerRequest = null
                    paths.firstOrNull()?.let { File(it).parentFile?.absolutePath }?.let(viewModel::rememberImportFolder)
                    request.onFiles(paths.map { Uri.fromFile(File(it)) })
                },
                onPickFolder = { path ->
                    pickerRequest = null
                    request.onFolderPath?.invoke(path)
                },
                onDismiss = {
                    pickerRequest = null
                    pendingAfterDestination = null
                    pendingSaveLogText = null
                },
            )
        }

        val lastCrash = crashLog
        if (lastCrash != null) {
            CrashDialog(
                logText = lastCrash,
                onCopy = {
                    copyToClipboard(context, "MKV Forge crash log", lastCrash)
                    viewModel.notify("Crash log copied.")
                },
                onSaveTxt = { launchSaveLog(lastCrash) },
                onDismiss = {
                    CrashLogger.clear(context)
                    crashLog = null
                },
            )
        }
    }
}

/** Live log window for the running job. It reads the job state here so the app shell stays still. */
@Composable
private fun LiveJobWindow(jobId: String, onHide: () -> Unit) {
    val jobStatus by JobManager.status.collectAsStateWithLifecycle()
    val log by JobManager.liveLog.collectAsStateWithLifecycle()
    val job = jobStatus as? JobStatus.Running ?: return
    if (job.id != jobId) return
    JobLiveLogScreen(
        job = job,
        log = log,
        onCancel = JobManager::cancel,
        onHide = onHide,
    )
}

@Composable
private fun HomeRoute(
    viewModel: AppViewModel,
    onShowLog: () -> Unit,
    onInspectFile: () -> Unit,
) {
    val engine by viewModel.engine.collectAsStateWithLifecycle()
    val recents by viewModel.recents.collectAsStateWithLifecycle()
    val destinationUri by viewModel.destinationUri.collectAsStateWithLifecycle()
    val destinationLabel by viewModel.destinationLabel.collectAsStateWithLifecycle()
    val defaultFolderEnabled by viewModel.defaultFolderEnabled.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val muxState by viewModel.mux.collectAsStateWithLifecycle()
    val jobStatus by JobManager.status.collectAsStateWithLifecycle()
    HomeScreen(
        engine = engine,
        recents = recents,
        destinationLabel = destinationLabel,
        destinationSet = !destinationUri.isNullOrBlank(),
        defaultFolderEnabled = defaultFolderEnabled,
        themeMode = themeMode,
        mux = muxState,
        runningJob = jobStatus as? JobStatus.Running,
        onCycleTheme = viewModel::cycleTheme,
        onRefreshEngine = viewModel::refreshEngine,
        onNavigate = viewModel::navigate,
        onOpenRecent = viewModel::openRecent,
        onRemoveRecent = viewModel::removeRecent,
        onClearRecents = viewModel::clearRecents,
        onInspectFile = onInspectFile,
        onCancelJob = JobManager::cancel,
        onShowLog = onShowLog,
    )
}

@Composable
private fun LabRoute(
    viewModel: AppViewModel,
    onShowLog: () -> Unit,
    onAddSingleSource: () -> Unit,
    onAddSources: () -> Unit,
    onAddChapter: () -> Unit,
    onAddTags: () -> Unit,
    onAddAttachments: () -> Unit,
    onPickTrackTimestamps: (String, Int) -> Unit,
    onChooseDestination: () -> Unit,
    onStartMux: () -> Unit,
    onStartExtract: () -> Unit,
) {
    val muxState by viewModel.mux.collectAsStateWithLifecycle()
    val engine by viewModel.engine.collectAsStateWithLifecycle()
    val extractState by viewModel.extract.collectAsStateWithLifecycle()
    val destinationUri by viewModel.destinationUri.collectAsStateWithLifecycle()
    val destinationLabel by viewModel.destinationLabel.collectAsStateWithLifecycle()
    val jobStatus by JobManager.status.collectAsStateWithLifecycle()
    val extractPlan = remember(extractState) { viewModel.currentExtractPlan() }
    val extractPreview = remember(extractState, destinationLabel) { viewModel.previewExtractCommand() }
    LabScreen(
        state = muxState,
        engine = engine,
        extract = extractState,
        extractPlan = extractPlan,
        extractPreview = extractPreview,
        destinationUri = destinationUri,
        destinationLabel = destinationLabel,
        runningJob = jobStatus as? JobStatus.Running,
        onSetTab = viewModel::setLabTab,
        onAddSingleSource = onAddSingleSource,
        onAddSources = onAddSources,
        onRemoveSource = viewModel::removeMuxSource,
        onUpdateDraft = viewModel::updateMuxDraft,
        onUpdateTrack = viewModel::updateTrack,
        onSetAllTracks = viewModel::setAllTracks,
        onSetAllLabTracks = viewModel::setAllLabTracks,
        onMoveTrack = viewModel::moveLabTrack,
        onAddChapterFile = onAddChapter,
        onRemoveChapterFile = viewModel::removeMuxChapter,
        onAddTags = onAddTags,
        onRemoveTags = viewModel::removeMuxTags,
        onAddAttachments = onAddAttachments,
        onRemoveAttachment = viewModel::removeMuxAttachment,
        onPickTrackTimestamps = onPickTrackTimestamps,
        onClearTrackTimestamps = viewModel::clearTrackTimestampsFile,
        onUpdateChapter = viewModel::updateLabChapter,
        onAddChapter = viewModel::addLabChapter,
        onRemoveChapter = viewModel::removeLabChapter,
        onResetChapters = viewModel::resetLabChapters,
        onChooseDestination = onChooseDestination,
        onStartMux = onStartMux,
        onStartExtract = onStartExtract,
        onCancelJob = JobManager::cancel,
        onShowLog = onShowLog,
        onClearWorkspace = viewModel::clearMuxWorkspace,
        onCopyCommand = { viewModel.notify("Command copied to clipboard.") },
        onSelectExtractSource = viewModel::selectExtractSource,
        onToggleExtractTrack = viewModel::toggleExtractTrack,
        onSetAllExtractTracks = viewModel::setAllExtractTracks,
        onToggleExtractTimestamps = viewModel::toggleExtractTimestamps,
        onToggleExtractAttachment = viewModel::toggleExtractAttachment,
        onSetExtractChapters = viewModel::setExtractChapters,
        onSetExtractTags = viewModel::setExtractTags,
    )
}

@Composable
private fun InspectRoute(
    viewModel: AppViewModel,
    onPickFile: () -> Unit,
) {
    val context = LocalContext.current
    val inspectState by viewModel.inspect.collectAsStateWithLifecycle()
    val engine by viewModel.engine.collectAsStateWithLifecycle()
    InspectScreen(
        state = inspectState,
        engine = engine,
        onPickFile = onPickFile,
        onSetTab = viewModel::setInspectTab,
        onToLab = viewModel::inspectToLab,
        onToExtract = viewModel::inspectToExtract,
        onCopyTree = {
            inspectState.tree?.let { copyToClipboard(context, "mkvinfo tree", it) }
            viewModel.notify("mkvinfo element tree copied.")
        },
    )
}

@Composable
private fun SettingsRoute(
    viewModel: AppViewModel,
    settingsTab: Int,
    onSetSettingsTab: (Int) -> Unit,
    notificationsAllowed: Boolean,
    batteryOptimized: Boolean,
    onOpenNotificationSettings: () -> Unit,
    onDisableBatteryOptimization: () -> Unit,
    onSaveLogTxt: () -> Unit,
    onChooseDestination: () -> Unit,
) {
    val engine by viewModel.engine.collectAsStateWithLifecycle()
    val stress by viewModel.stress.collectAsStateWithLifecycle()
    val logRecorder by viewModel.logRecorder.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val palette by viewModel.palette.collectAsStateWithLifecycle()
    val dynamicColor by viewModel.dynamicColor.collectAsStateWithLifecycle()
    val liteMode by viewModel.liteMode.collectAsStateWithLifecycle()
    val destinationUri by viewModel.destinationUri.collectAsStateWithLifecycle()
    val destinationLabel by viewModel.destinationLabel.collectAsStateWithLifecycle()
    val defaultFolderEnabled by viewModel.defaultFolderEnabled.collectAsStateWithLifecycle()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val autoCheckAppUpdates by viewModel.autoCheckAppUpdates.collectAsStateWithLifecycle()
    val developerMode by viewModel.developerMode.collectAsStateWithLifecycle()
    val coreUpdate by viewModel.coreUpdate.collectAsStateWithLifecycle()
    val appUpdate by viewModel.appUpdate.collectAsStateWithLifecycle()
    val storage by viewModel.storage.collectAsStateWithLifecycle()
    SettingsScreen(
        tab = settingsTab,
        onSetTab = onSetSettingsTab,
        engine = engine,
        stress = stress,
        logRecorder = logRecorder,
        themeMode = themeMode,
        palette = palette,
        dynamicColor = dynamicColor,
        liteMode = liteMode,
        destinationSet = !destinationUri.isNullOrBlank(),
        destinationLabel = destinationLabel,
        defaultFolderEnabled = defaultFolderEnabled,
        notificationsAllowed = notificationsAllowed,
        notificationsEnabled = notificationsEnabled,
        batteryOptimized = batteryOptimized,
        developerMode = developerMode,
        coreUpdate = coreUpdate,
        appUpdate = appUpdate,
        autoCheckAppUpdates = autoCheckAppUpdates,
        storage = storage,
        onRefreshStorage = viewModel::refreshStorageInfo,
        onClearCache = viewModel::clearCache,
        onNotify = viewModel::notify,
        onSetTheme = viewModel::setTheme,
        onSetPalette = viewModel::setPalette,
        onSetDynamicColor = viewModel::setDynamicColor,
        onSetLiteMode = viewModel::setLiteMode,
        onSetDefaultFolder = viewModel::setDefaultFolderEnabled,
        onChooseDestination = onChooseDestination,
        onClearStaging = viewModel::clearStagingAndHistory,
        onSetNotificationsEnabled = viewModel::setNotificationsEnabled,
        onOpenNotificationSettings = onOpenNotificationSettings,
        onDisableBatteryOptimization = onDisableBatteryOptimization,
        onCheckAppUpdates = { viewModel.checkAppUpdates(manual = true) },
        onStartAppUpdate = viewModel::startAppUpdate,
        onSetAutoCheckAppUpdates = viewModel::setAutoCheckAppUpdates,
        onSetPreferredInstaller = viewModel::setPreferredInstaller,
        onRefreshEngine = viewModel::refreshEngine,
        onRunStressTest = viewModel::runStressTest,
        onEnableDeveloperMode = viewModel::enableDeveloperMode,
        onDisableDeveloperMode = viewModel::disableDeveloperMode,
        onCheckCoreUpdates = { viewModel.checkCoreUpdates(manual = true) },
        onSendTestNotification = viewModel::sendCoreUpdateTestNotification,
        onStartLogRecording = viewModel::startLogRecording,
        onStopLogRecording = viewModel::stopLogRecording,
        onSaveLogTxt = onSaveLogTxt,
    )
}

private fun hasNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

private fun isBatteryOptimized(context: Context): Boolean {
    val result = runCatching {
        val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        power.isIgnoringBatteryOptimizations(context.packageName).not()
    }
    return result.getOrDefault(false)
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
}

/** Popup shown at startup when the last run ended in a crash. */
@Composable
private fun CrashDialog(
    logText: String,
    onCopy: () -> Unit,
    onSaveTxt: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth().heightIn(max = 580.dp),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    "The app crashed last time",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "This log shows what went wrong. Copy it or save it as a text file to report the problem.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = logText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onCopy) { Text("Copy log") }
                    TextButton(onClick = onSaveTxt) { Text("Save as TXT") }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("Close") }
                }
            }
        }
    }
}

@Composable
private fun BottomBar(
    current: AppDestination,
    onSelect: (AppDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lite = LocalLiteMode.current
    Surface(
        modifier = modifier.navigationBarsPadding().padding(start = 10.dp, end = 10.dp, bottom = 8.dp),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.97f),
        shadowElevation = if (lite) 0.dp else 14.dp,
        tonalElevation = 3.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
    ) {
        Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            AppDestination.entries.forEach { item ->
                val selected = item == current
                val targetContainer = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                val targetContent = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                val container = if (lite) targetContainer else animateColorAsState(targetContainer, label = "bottomBarItem").value
                val content = if (lite) targetContent else animateColorAsState(targetContent, label = "bottomBarContent").value
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(container)
                        .clickable { onSelect(item) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(destinationIcon(item), contentDescription = item.label, tint = content, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.height(2.dp))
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

/** Side navigation for tablets and phones in landscape. */
@Composable
private fun NavRail(
    current: AppDestination,
    onSelect: (AppDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lite = LocalLiteMode.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.97f),
        shadowElevation = if (lite) 0.dp else 10.dp,
        tonalElevation = 3.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppDestination.entries.forEach { item ->
                val selected = item == current
                val targetContainer = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                val targetContent = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                val container = if (lite) targetContainer else animateColorAsState(targetContainer, label = "railItem").value
                val content = if (lite) targetContent else animateColorAsState(targetContent, label = "railContent").value
                Column(
                    modifier = Modifier
                        .width(68.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(container)
                        .clickable { onSelect(item) }
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(destinationIcon(item), contentDescription = item.label, tint = content, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                        color = content,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
