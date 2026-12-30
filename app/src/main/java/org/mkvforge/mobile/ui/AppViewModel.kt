// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.ui

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.mkvforge.mobile.BuildConfig
import org.mkvforge.mobile.data.AppPreferences
import org.mkvforge.mobile.data.FileBrowser
import org.mkvforge.mobile.data.FileStager
import org.mkvforge.mobile.engine.CommandBuilder
import org.mkvforge.mobile.engine.EngineStatus
import org.mkvforge.mobile.engine.EngineStressTest
import org.mkvforge.mobile.engine.Identification
import org.mkvforge.mobile.engine.Inspection
import org.mkvforge.mobile.engine.MediaInfoProbe
import org.mkvforge.mobile.engine.MediaInfoReport
import org.mkvforge.mobile.engine.StressReport
import org.mkvforge.mobile.engine.ToolEngine
import org.mkvforge.mobile.job.CopyItem
import org.mkvforge.mobile.job.JobKind
import org.mkvforge.mobile.job.JobManager
import org.mkvforge.mobile.job.JobStatus
import org.mkvforge.mobile.job.JobRequest
import org.mkvforge.mobile.log.AppLog
import org.mkvforge.mobile.log.CrashLogger
import org.mkvforge.mobile.model.AttachmentDraft
import org.mkvforge.mobile.model.ChapterDraft
import org.mkvforge.mobile.model.ExtraFileDraft
import org.mkvforge.mobile.model.MuxDraft
import org.mkvforge.mobile.model.RecentFile
import org.mkvforge.mobile.model.SourceDraft
import org.mkvforge.mobile.model.ThemeMode
import org.mkvforge.mobile.model.ThemePalette
import org.mkvforge.mobile.model.TrackDraft
import org.mkvforge.mobile.model.TrackRef
import org.mkvforge.mobile.model.buildChaptersXml
import org.mkvforge.mobile.model.buildTrackDrafts
import org.mkvforge.mobile.model.sanitizeFileName
import org.mkvforge.mobile.updates.AppRelease
import org.mkvforge.mobile.updates.AppUpdateChecker
import org.mkvforge.mobile.updates.AppUpdateInstaller
import org.mkvforge.mobile.updates.CoreUpdateChecker
import org.mkvforge.mobile.updates.CoreUpdateNotifier
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

@Immutable
data class MuxUiState(
    val draft: MuxDraft = MuxDraft(),
    val tab: Int = 0,
    val chapters: List<ChapterDraft> = emptyList(),
)

@Immutable
data class InspectUiState(
    val loading: Boolean = false,
    val loadingName: String? = null,
    val info: Identification? = null,
    val mediaInfo: MediaInfoReport? = null,
    val tree: String? = null,
    val treeError: String? = null,
    val error: String? = null,
    val tab: Int = 0,
    val localPath: String? = null,
    val sourceName: String? = null,
    val convertedWithFfmpeg: Boolean = false,
    val conversionError: String? = null,
)

@Immutable
data class ExtractUiState(
    val loading: Boolean = false,
    val loadingName: String? = null,
    val error: String? = null,
    val info: Identification? = null,
    val sourceId: String? = null,
    val sourcePath: String? = null,
    val sourceName: String? = null,
    val selectedTrackIds: Set<Int> = emptySet(),
    val selectedTimestampIds: Set<Int> = emptySet(),
    val selectedAttachmentIds: Set<Int> = emptySet(),
    val wantChapters: Boolean = false,
    val wantTags: Boolean = false,
)

@Immutable
data class StressUiState(
    val running: Boolean = false,
    val progress: String = "",
    val report: StressReport? = null,
)

@Immutable
data class LogRecorderUiState(
    val recording: Boolean = false,
    val secondsLeft: Int = 0,
    val lineCount: Int = 0,
    val text: String = "",
    val finished: Boolean = false,
)

@Immutable
data class StorageUiState(
    val loading: Boolean = false,
    val stagedBytes: Long = 0L,
    val cacheBytes: Long = 0L,
    val otherBytes: Long = 0L,
    val totalBytes: Long = 0L,
)

@Immutable
data class CoreUpdateUiState(
    val checking: Boolean = false,
    val checked: Boolean = false,
    val latestVersion: String? = null,
    val releaseUrl: String? = null,
    val updateAvailable: Boolean = false,
    val ffmpegLatestVersion: String? = null,
    val ffmpegReleaseUrl: String? = null,
    val ffmpegUpdateAvailable: Boolean = false,
    val ffmpegError: String? = null,
    val mediaInfoLatestVersion: String? = null,
    val mediaInfoReleaseUrl: String? = null,
    val mediaInfoUpdateAvailable: Boolean = false,
    val mediaInfoError: String? = null,
    val error: String? = null,
)

@Immutable
data class AppUpdateUiState(
    val checking: Boolean = false,
    val checked: Boolean = false,
    val latestVersion: String? = null,
    val releaseUrl: String? = null,
    val apkUrl: String? = null,
    val updateAvailable: Boolean = false,
    val error: String? = null,
    val installAllowed: Boolean = true,
    val downloading: Boolean = false,
    val downloadProgress: Int = -1,
    val downloadedVersion: String? = null,
    val installError: String? = null,
    val awaitingInstallPermission: Boolean = false,
    val installerPackage: String? = null,
)

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = AppPreferences(application)
    private val stager = FileStager(application)

    /** A Matroska working copy of the file open in Inspect, made by FFmpeg when needed. */
    private var inspectWorkingCopy: Prepared? = null

    private data class Prepared(
        val path: String,
        val info: Identification,
        val converted: Boolean,
        val convertError: String?,
    )

    private val _destination = MutableStateFlow<AppDestination>(AppDestination.Home)
    val destination: StateFlow<AppDestination> = _destination.asStateFlow()

    private val _themeMode = MutableStateFlow(prefs.themeMode)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _palette = MutableStateFlow(prefs.palette)
    val palette: StateFlow<ThemePalette> = _palette.asStateFlow()

    private val _dynamicColor = MutableStateFlow(prefs.dynamicColor)
    val dynamicColor: StateFlow<Boolean> = _dynamicColor.asStateFlow()

    private val _liteMode = MutableStateFlow(prefs.liteMode)
    val liteMode: StateFlow<Boolean> = _liteMode.asStateFlow()

    private val _notificationsEnabled = MutableStateFlow(prefs.notificationsEnabled)
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    private val _defaultFolderEnabled = MutableStateFlow(prefs.defaultFolderEnabled)
    val defaultFolderEnabled: StateFlow<Boolean> = _defaultFolderEnabled.asStateFlow()

    private val _autoCheckAppUpdates = MutableStateFlow(prefs.autoCheckAppUpdates)
    val autoCheckAppUpdates: StateFlow<Boolean> = _autoCheckAppUpdates.asStateFlow()

    private val _engine = MutableStateFlow(EngineStatus())
    val engine: StateFlow<EngineStatus> = _engine.asStateFlow()

    private val _mux = MutableStateFlow(MuxUiState())
    val mux: StateFlow<MuxUiState> = _mux.asStateFlow()

    private val _inspect = MutableStateFlow(InspectUiState())
    val inspect: StateFlow<InspectUiState> = _inspect.asStateFlow()

    private val _extract = MutableStateFlow(ExtractUiState())
    val extract: StateFlow<ExtractUiState> = _extract.asStateFlow()

    private val _recents = MutableStateFlow(prefs.getRecents())
    val recents: StateFlow<List<RecentFile>> = _recents.asStateFlow()

    private val _destinationUri = MutableStateFlow(prefs.destinationTreeUri)
    val destinationUri: StateFlow<String?> = _destinationUri.asStateFlow()

    private val _destinationLabel = MutableStateFlow(prefs.destinationLabel ?: "No folder selected")
    val destinationLabel: StateFlow<String> = _destinationLabel.asStateFlow()

    private val _stress = MutableStateFlow(StressUiState())
    val stress: StateFlow<StressUiState> = _stress.asStateFlow()

    private val _logRecorder = MutableStateFlow(LogRecorderUiState())
    val logRecorder: StateFlow<LogRecorderUiState> = _logRecorder.asStateFlow()
    private var logJob: Job? = null

    private val _storage = MutableStateFlow(StorageUiState())
    val storage: StateFlow<StorageUiState> = _storage.asStateFlow()

    private val _developerMode = MutableStateFlow(prefs.developerMode)
    val developerMode: StateFlow<Boolean> = _developerMode.asStateFlow()

    private val _coreUpdate = MutableStateFlow(CoreUpdateUiState())
    val coreUpdate: StateFlow<CoreUpdateUiState> = _coreUpdate.asStateFlow()
    private var coreUpdateJob: Job? = null

    private val _appUpdate = MutableStateFlow(AppUpdateUiState())
    val appUpdate: StateFlow<AppUpdateUiState> = _appUpdate.asStateFlow()
    private var appUpdateJob: Job? = null
    private var appDownloadJob: Job? = null
    private var latestAppRelease: AppRelease? = null

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    init {
        _appUpdate.value = AppUpdateUiState(
            installAllowed = AppUpdateInstaller.hasInstallPermission(application),
            installerPackage = prefs.preferredInstallerPackage,
        )
        viewModelScope.launch(Dispatchers.IO) {
            _engine.value = ToolEngine.probe()
        }
        if (prefs.developerMode) {
            checkCoreUpdates(manual = false)
        }
        if (prefs.autoCheckAppUpdates) {
            checkAppUpdates(manual = false)
        }
        if (JobManager.isRunning) {
            restoreLastFile()
        } else {
            // Working copies are temporary. Remove what an earlier session left behind.
            clearPrivateTempFiles()
        }
        viewModelScope.launch {
            JobManager.status.collect { status ->
                if (status is JobStatus.Succeeded) clearLabTempFiles(status.id)
            }
        }
    }

    private var lastClearedJobId: String? = null

    /** Deletes the app-private working copies. They act as temporary files for one session. */
    private fun clearPrivateTempFiles() {
        prefs.clearLastFile()
        prefs.clearRecents()
        _recents.value = emptyList()
        inspectWorkingCopy = null
        _inspect.value = InspectUiState()
        _mux.value = MuxUiState()
        _extract.value = ExtractUiState()
        viewModelScope.launch(Dispatchers.IO) { stager.cleanup(emptySet()) }
    }

    /**
     * Deletes the working copies after a job is saved. Output settings stay, so a new import
     * keeps the chosen format, split and file name. A running job is never touched.
     */
    private fun clearLabTempFiles(jobId: String) {
        if (jobId == lastClearedJobId) return
        lastClearedJobId = jobId
        if (JobManager.isRunning) return
        prefs.clearLastFile()
        prefs.clearRecents()
        _recents.value = emptyList()
        inspectWorkingCopy = null
        _inspect.value = InspectUiState()
        val draft = _mux.value.draft
        _mux.value = MuxUiState(
            draft = draft.copy(
                sources = emptyList(),
                trackOrder = emptyList(),
                attachments = emptyList(),
                chapterFile = null,
                tagsFile = null,
                chaptersDirty = false,
            ),
        )
        _extract.value = ExtractUiState()
        viewModelScope.launch(Dispatchers.IO) {
            stager.cleanup(emptySet())
            notify("Temporary working files deleted.")
        }
    }

    override fun onCleared() {
        super.onCleared()
        // Session ended. Remove the private working copies when no job still needs them.
        // File deletion runs on its own thread because onCleared runs on the main thread.
        if (!JobManager.isRunning) {
            prefs.clearLastFile()
            prefs.clearRecents()
            val stager = stager
            Thread({ stager.cleanup(emptySet()) }, "temp-cleanup").apply { isDaemon = true }.start()
        }
    }

    /**
     * Reloads the last opened file after the app process was recreated, for example when a job
     * kept running in the background. Without this, Inspect and Extract would ask for the file again.
     */
    private fun restoreLastFile() {
        val path = prefs.lastFilePath ?: return
        if (!File(path).isFile) {
            prefs.clearLastFile()
            return
        }
        val name = prefs.lastFileName ?: File(path).name
        _inspect.value = InspectUiState(loading = true, loadingName = name, localPath = path, sourceName = name)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loadSharedFile(path, name, File(path).length(), action = "Inspected")
                AppLog.log("Import", "Restored the last file after a restart: $path")
            } catch (e: Exception) {
                AppLog.log("Import", "Restore of the last file failed: ${e.message}")
                _inspect.value = InspectUiState(
                    error = e.message ?: "Could not reopen the last file.",
                    localPath = path,
                    sourceName = name,
                )
            }
        }
    }

    // ---------------------------------------------------------------------------------------
    // Navigation, theme, engine
    // ---------------------------------------------------------------------------------------

    fun navigate(target: AppDestination) {
        _destination.value = target
        if (target == AppDestination.Inspect) inspectLabSourceIfNeeded()
    }

    /** Shows the first ready Lab source in Inspect when Inspect has no file yet. */
    private fun inspectLabSourceIfNeeded() {
        val current = _inspect.value
        if (current.info != null || current.loading || current.error != null) return
        val source = _mux.value.draft.sources.firstOrNull { it.isReady && it.info != null } ?: return
        if (!File(source.path).isFile) return
        prefs.lastFilePath = source.path
        prefs.lastFileName = source.name
        _inspect.value = InspectUiState(loading = true, loadingName = source.name, localPath = source.path, sourceName = source.name)
        viewModelScope.launch(Dispatchers.IO) {
            val engine = ensureEngine()
            if (!engine.ready) {
                _inspect.value = InspectUiState(
                    error = engine.message ?: "The native engine is not ready.",
                    localPath = source.path,
                    sourceName = source.name,
                )
                return@launch
            }
            val result = runCatching { ToolEngine.inspect(source.path, source.name, source.sizeBytes) }.getOrNull()
            if (result == null) {
                _inspect.value = InspectUiState(
                    error = "Could not inspect this file.",
                    localPath = source.path,
                    sourceName = source.name,
                )
                return@launch
            }
            inspectWorkingCopy = Prepared(source.path, source.info ?: result.info, false, null)
            _inspect.value = InspectUiState(
                loading = false,
                info = result.info,
                mediaInfo = MediaInfoProbe.read(source.path, source.name) ?: MediaInfoProbe.fromIdentification(result.info),
                tree = result.tree,
                treeError = result.treeError,
                localPath = source.path,
                sourceName = source.name,
            )
        }
    }

    fun lastImportFolder(): String? = prefs.lastImportFolder

    fun rememberImportFolder(path: String) {
        if (path.isNotBlank()) prefs.lastImportFolder = path
    }

    fun notify(text: String) {
        AppLog.log("UI", text)
        _messages.tryEmit(text)
    }

    fun refreshEngine() {
        _engine.value = _engine.value.copy(checked = false, message = "Checking the native engine…")
        viewModelScope.launch(Dispatchers.IO) {
            _engine.value = ToolEngine.probe()
            notify(
                if (_engine.value.ready) {
                    "Engine is ready: ${_engine.value.toolCount} tools" + if (_engine.value.ffmpegReady) " + FFmpeg." else "."
                } else {
                    _engine.value.message ?: "Engine check failed."
                },
            )
        }
    }

    fun runStressTest() {
        if (_stress.value.running) return
        _stress.value = StressUiState(running = true, progress = "starting…")
        viewModelScope.launch(Dispatchers.IO) {
            val report = runCatching {
                EngineStressTest.execute { done, total ->
                    _stress.value = StressUiState(running = true, progress = "$done of $total launches")
                }
            }.getOrElse { e ->
                StressReport(
                    ok = false,
                    checks = listOf(StressReport.Check("Stress test crashed", false, e.message ?: e.javaClass.simpleName)),
                    launches = 0,
                    durationMs = 0,
                )
            }
            _stress.value = StressUiState(running = false, report = report)
            AppLog.log("Stress", report.asText())
            notify(
                if (report.ok) "Stress test passed: ${report.launches} launches."
                else "Stress test failed. Open Settings to read the result.",
            )
        }
    }

    // ---------------------------------------------------------------------------------------
    // Appearance and app settings
    // ---------------------------------------------------------------------------------------

    fun setTheme(mode: ThemeMode) {
        _themeMode.value = mode
        prefs.themeMode = mode
    }

    fun cycleTheme() {
        val next = when (_themeMode.value) {
            ThemeMode.System -> ThemeMode.Light
            ThemeMode.Light -> ThemeMode.Dark
            ThemeMode.Dark -> ThemeMode.System
        }
        setTheme(next)
        notify("Theme: ${next.label}")
    }

    fun setPalette(value: ThemePalette) {
        _palette.value = value
        prefs.palette = value
    }

    fun setDynamicColor(value: Boolean) {
        _dynamicColor.value = value
        prefs.dynamicColor = value
    }

    fun setLiteMode(value: Boolean) {
        _liteMode.value = value
        prefs.liteMode = value
    }

    fun setNotificationsEnabled(value: Boolean) {
        _notificationsEnabled.value = value
        prefs.notificationsEnabled = value
    }

    fun setDefaultFolderEnabled(value: Boolean) {
        _defaultFolderEnabled.value = value
        prefs.defaultFolderEnabled = value
    }

    fun setAutoCheckAppUpdates(value: Boolean) {
        _autoCheckAppUpdates.value = value
        prefs.autoCheckAppUpdates = value
        if (value) checkAppUpdates(manual = false)
    }

    // ---------------------------------------------------------------------------------------
    // App update checker
    // ---------------------------------------------------------------------------------------

    fun checkAppUpdates(manual: Boolean = true) {
        if (_appUpdate.value.checking) return
        _appUpdate.update { it.copy(checking = true, error = null, installError = null) }
        appUpdateJob?.cancel()
        appUpdateJob = viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val current = BuildConfig.VERSION_NAME
            val result = runCatching { AppUpdateChecker.fetchLatest() }
            val release = result.getOrNull()
            if (release == null) {
                val message = result.exceptionOrNull()?.message ?: "Could not check for app updates."
                AppLog.log("Updates", "App update check failed: $message")
                _appUpdate.update {
                    it.copy(
                        checking = false,
                        checked = true,
                        error = message,
                        installAllowed = AppUpdateInstaller.hasInstallPermission(app),
                    )
                }
                if (manual) notify("App update check failed: $message")
                return@launch
            }
            val available = AppUpdateChecker.isNewer(release.version, current)
            latestAppRelease = release
            val cached = if (available) AppUpdateInstaller.cachedApk(app, release.version, release.apkSize) else null
            _appUpdate.update {
                it.copy(
                    checking = false,
                    checked = true,
                    latestVersion = release.version,
                    releaseUrl = release.releaseUrl,
                    apkUrl = release.apkUrl,
                    updateAvailable = available,
                    error = null,
                    installAllowed = AppUpdateInstaller.hasInstallPermission(app),
                    downloadedVersion = if (cached != null) release.version else null,
                )
            }
            AppLog.log("Updates", "App update check: current=$current latest=${release.version} updateAvailable=$available apk=${release.apkUrl != null}")
            if (available && prefs.lastNotifiedAppVersion != release.version) {
                prefs.lastNotifiedAppVersion = release.version
                notify("New app version available: v${release.version}.")
            } else if (manual) {
                notify(if (available) "New app version available: v${release.version}." else "MKV Forge is up to date (v$current).")
            }
        }
    }

    /** Called when the app comes back to the front, for example from the install permission page. */
    fun onAppResumed() {
        val allowed = AppUpdateInstaller.hasInstallPermission(getApplication())
        _appUpdate.update { it.copy(installAllowed = allowed) }
        if (allowed && _appUpdate.value.awaitingInstallPermission) {
            _appUpdate.update { it.copy(awaitingInstallPermission = false) }
            startAppUpdate()
        }
    }

    /** Downloads the update APK, then opens the Android installer. Uses the cached APK when present. */
    fun startAppUpdate() {
        val app = getApplication<Application>()
        val state = _appUpdate.value
        if (state.downloading) return
        val release = latestAppRelease
        if (release == null || !state.updateAvailable || state.latestVersion == null) {
            notify("Check for updates first.")
            return
        }
        if (!AppUpdateInstaller.hasInstallPermission(app)) {
            val opened = AppUpdateInstaller.openInstallPermission(app)
            _appUpdate.update {
                it.copy(
                    installAllowed = false,
                    awaitingInstallPermission = opened,
                    installError = if (opened) null else "Open Android Settings > Apps > MKV Forge > Install unknown apps and turn it on.",
                )
            }
            if (!opened) notify("Could not open the install permission screen.")
            return
        }
        if (state.downloadedVersion == release.version) {
            val cached = AppUpdateInstaller.cachedApk(app, release.version, release.apkSize)
            if (cached != null) {
                installUpdate(release, cached)
                return
            }
            // The cache was cleared. Download the file again.
            _appUpdate.update { it.copy(downloadedVersion = null) }
        }
        if (release.apkUrl == null) {
            notify("This release has no APK file. Open the release page.")
            return
        }
        _appUpdate.update { it.copy(downloading = true, downloadProgress = -1, installError = null) }
        appDownloadJob?.cancel()
        appDownloadJob = viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                val file = AppUpdateInstaller.download(app, release) { percent ->
                    _appUpdate.update { if (it.downloading) it.copy(downloadProgress = percent) else it }
                }
                runCatching { AppUpdateInstaller.verifyApk(app, file, release) }.onFailure {
                    file.delete()
                    throw it
                }
                file
            }
            val file = result.getOrNull()
            if (file == null) {
                val message = result.exceptionOrNull()?.message ?: "Could not download the update."
                AppLog.log("Updates", "App update download failed: $message")
                _appUpdate.update {
                    it.copy(downloading = false, downloadProgress = -1, installError = "Download failed. $message")
                }
                notify("Update download failed: $message")
                return@launch
            }
            _appUpdate.update {
                it.copy(downloading = false, downloadProgress = 100, downloadedVersion = release.version, installError = null)
            }
            AppLog.log("Updates", "App update downloaded: ${file.absolutePath} (${file.length()} bytes)")
            notify("Update v${release.version} downloaded. Opening the installer…")
            installUpdate(release, file)
        }
    }

    fun setPreferredInstaller(packageName: String?) {
        prefs.preferredInstallerPackage = packageName
        _appUpdate.update { it.copy(installerPackage = packageName) }
    }

    private fun installUpdate(release: AppRelease, apk: File?) {
        val app = getApplication<Application>()
        val file = apk ?: AppUpdateInstaller.cachedApk(app, release.version, release.apkSize)
        if (file == null) {
            _appUpdate.update {
                it.copy(downloadedVersion = null, installError = "The saved update file is missing. Download it again.")
            }
            return
        }
        val check = runCatching { AppUpdateInstaller.verifyApk(app, file, release) }
        if (check.isFailure) {
            file.delete()
            _appUpdate.update {
                it.copy(
                    downloadedVersion = null,
                    installError = "The saved update file is not valid. Download it again.",
                )
            }
            return
        }
        val installerPackage = _appUpdate.value.installerPackage
        val opened = if (installerPackage == null) {
            runCatching { AppUpdateInstaller.install(app, file) }
        } else {
            runCatching {
                if (!AppUpdateInstaller.installExternal(app, file, installerPackage)) {
                    error("Could not open the selected installer.")
                }
            }
        }
        opened.onSuccess {
            AppLog.log("Updates", "Opened the installer for v${release.version}")
            _appUpdate.update { it.copy(installError = null) }
        }.onFailure { e ->
            val message = e.message ?: "Could not open the installer."
            AppLog.log("Updates", "Could not open the installer: $message")
            _appUpdate.update { it.copy(installError = "Could not open the installer. $message") }
            notify("Could not open the installer: $message")
        }
    }

    // ---------------------------------------------------------------------------------------
    // Developer mode and core library update check
    // ---------------------------------------------------------------------------------------

    fun enableDeveloperMode() {
        prefs.developerMode = true
        _developerMode.value = true
        AppLog.log("Developer", "Developer mode enabled")
        notify("Developer mode enabled.")
        checkCoreUpdates(manual = false)
    }

    fun disableDeveloperMode() {
        prefs.developerMode = false
        _developerMode.value = false
        coreUpdateJob?.cancel()
        _coreUpdate.value = CoreUpdateUiState()
        AppLog.log("Developer", "Developer mode disabled")
        notify("Developer mode turned off.")
    }

    fun checkCoreUpdates(manual: Boolean = true) {
        if (_coreUpdate.value.checking) return
        _coreUpdate.update { it.copy(checking = true, error = null) }
        coreUpdateJob?.cancel()
        coreUpdateJob = viewModelScope.launch(Dispatchers.IO) {
            val currentCore = CoreUpdateChecker.BUNDLED_CORE_VERSION
            val currentFfmpeg = CoreUpdateChecker.BUNDLED_FFMPEG_VERSION
            val currentMediaInfo = CoreUpdateChecker.BUNDLED_MEDIAINFO_VERSION
            val coreDeferred = async(Dispatchers.IO) { runCatching { CoreUpdateChecker.fetchLatest() } }
            val ffmpegDeferred = async(Dispatchers.IO) { runCatching { CoreUpdateChecker.fetchLatestFfmpeg() } }
            val mediaInfoDeferred = async(Dispatchers.IO) { runCatching { CoreUpdateChecker.fetchLatestMediaInfo() } }
            val coreResult = coreDeferred.await()
            val ffmpegResult = ffmpegDeferred.await()
            val mediaInfoResult = mediaInfoDeferred.await()
            val core = coreResult.getOrNull()
            val ffmpeg = ffmpegResult.getOrNull()
            val mediaInfo = mediaInfoResult.getOrNull()
            if (core == null && ffmpeg == null && mediaInfo == null) {
                val message = coreResult.exceptionOrNull()?.message
                    ?: ffmpegResult.exceptionOrNull()?.message
                    ?: mediaInfoResult.exceptionOrNull()?.message
                    ?: "Could not check for core updates."
                AppLog.log("Updates", "Core update check failed: $message")
                _coreUpdate.value = CoreUpdateUiState(checking = false, checked = true, error = message)
                if (manual) notify("Core update check failed: $message")
                return@launch
            }
            val coreAvailable = core != null && CoreUpdateChecker.isNewer(core.version, currentCore)
            val ffmpegAvailable = ffmpeg != null && CoreUpdateChecker.isNewer(ffmpeg, currentFfmpeg)
            val mediaInfoAvailable = mediaInfo != null && CoreUpdateChecker.isNewer(mediaInfo, currentMediaInfo)
            _coreUpdate.value = CoreUpdateUiState(
                checking = false,
                checked = true,
                latestVersion = core?.version,
                releaseUrl = core?.releaseUrl,
                updateAvailable = coreAvailable,
                ffmpegLatestVersion = ffmpeg,
                ffmpegReleaseUrl = if (ffmpeg != null) CoreUpdateChecker.FFMPEG_RELEASES_PAGE else null,
                ffmpegUpdateAvailable = ffmpegAvailable,
                ffmpegError = ffmpegResult.exceptionOrNull()?.message,
                mediaInfoLatestVersion = mediaInfo,
                mediaInfoReleaseUrl = if (mediaInfo != null) CoreUpdateChecker.MEDIAINFO_RELEASES_PAGE else null,
                mediaInfoUpdateAvailable = mediaInfoAvailable,
                mediaInfoError = mediaInfoResult.exceptionOrNull()?.message,
            )
            AppLog.log(
                "Updates",
                "Core update check: MKVToolNix bundled=$currentCore latest=${core?.version} available=$coreAvailable, " +
                    "FFmpeg bundled=$currentFfmpeg latest=$ffmpeg available=$ffmpegAvailable, " +
                    "MediaInfo bundled=$currentMediaInfo latest=$mediaInfo available=$mediaInfoAvailable",
            )
            if (core != null && coreAvailable && prefs.lastNotifiedCoreVersion != core.version) {
                val posted = CoreUpdateNotifier.show(getApplication(), core.version, core.releaseUrl, currentCore)
                if (posted) prefs.lastNotifiedCoreVersion = core.version
            }
            if (ffmpeg != null && ffmpegAvailable && prefs.lastNotifiedFfmpegVersion != ffmpeg) {
                val posted = CoreUpdateNotifier.showFfmpeg(getApplication(), ffmpeg, CoreUpdateChecker.FFMPEG_RELEASES_PAGE, currentFfmpeg)
                if (posted) prefs.lastNotifiedFfmpegVersion = ffmpeg
            }
            if (manual) {
                val found = buildList {
                    if (coreAvailable && core != null) add("MKVToolNix v${core.version}")
                    if (ffmpegAvailable && ffmpeg != null) add("FFmpeg v$ffmpeg")
                    if (mediaInfoAvailable && mediaInfo != null) add("MediaInfo v$mediaInfo")
                }
                notify(
                    if (found.isNotEmpty()) "Core update available: ${found.joinToString(", ")}."
                    else "Core libraries are up to date (MKVToolNix v$currentCore, FFmpeg v$currentFfmpeg, MediaInfo v$currentMediaInfo).",
                )
            }
        }
    }

    fun sendCoreUpdateTestNotification() {
        val ok = CoreUpdateNotifier.show(
            context = getApplication(),
            version = CoreUpdateChecker.BUNDLED_CORE_VERSION,
            releaseUrl = CoreUpdateChecker.RELEASES_PAGE,
            test = true,
        )
        notify(
            if (ok) "Test notification sent."
            else "Notifications are blocked. Allow notifications for this app in Android settings.",
        )
    }

    // ---------------------------------------------------------------------------------------
    // Bug report log recorder
    // ---------------------------------------------------------------------------------------

    fun startLogRecording() {
        if (_logRecorder.value.recording) return
        AppLog.startRecording(getApplication())
        _logRecorder.value = LogRecorderUiState(
            recording = true,
            secondsLeft = AppLog.RECORD_SECONDS,
            lineCount = AppLog.lineCount(),
        )
        logJob?.cancel()
        logJob = viewModelScope.launch {
            while (AppLog.isRecording()) {
                delay(250)
                _logRecorder.update {
                    it.copy(secondsLeft = AppLog.secondsLeft(), lineCount = AppLog.lineCount())
                }
            }
            finishLogRecording()
        }
    }

    fun stopLogRecording() {
        if (!AppLog.isRecording()) return
        AppLog.stopRecording()
        logJob?.cancel()
        logJob = null
        finishLogRecording()
    }

    fun exportLogText(): String = AppLog.exportText()

    private fun finishLogRecording() {
        AppLog.stopRecording()
        val lines = AppLog.lineCount()
        val text = AppLog.exportText()
        _logRecorder.value = LogRecorderUiState(
            recording = false,
            secondsLeft = 0,
            lineCount = lines,
            text = text,
            finished = true,
        )
        notify("Log recording finished: $lines lines.")
    }

    private fun ensureEngine(): EngineStatus {
        val current = _engine.value
        if (current.checked) return current
        val probed = ToolEngine.probe()
        _engine.value = probed
        return probed
    }

    // ---------------------------------------------------------------------------------------
    // Destination folder, staging and recents
    // ---------------------------------------------------------------------------------------

    fun onDestinationPicked(uri: Uri) {
        runCatching {
            getApplication<Application>().contentResolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
        val label = runCatching { DocumentFile.fromTreeUri(getApplication(), uri)?.name }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Selected folder"
        prefs.setDestination(uri.toString(), label)
        _destinationUri.value = uri.toString()
        _destinationLabel.value = label
        notify("Output folder: $label")
    }

    /** Sets the output folder from the built-in file picker. [path] is a real folder path. */
    fun onDestinationPathPicked(path: String) {
        val dir = File(path)
        if (!dir.isDirectory) {
            notify("That folder is not available.")
            return
        }
        if (!dir.canWrite()) {
            notify("That folder is read-only. Choose another folder.")
            return
        }
        val label = FileBrowser.folderLabel(path, FileBrowser.roots(getApplication()))
        prefs.setDestination(path, label)
        _destinationUri.value = path
        _destinationLabel.value = label
        notify("Output folder: $label")
    }

    private fun addRecentInternal(info: Identification, path: String, sizeBytes: Long, action: String) {
        val recent = RecentFile(
            name = info.fileName,
            path = path,
            sizeBytes = info.sizeBytes ?: sizeBytes,
            durationMs = info.durationMs,
            trackCount = info.tracks.size,
            containerType = info.containerType,
            lastUsedMillis = System.currentTimeMillis(),
            lastAction = action,
        )
        _recents.value = prefs.addRecent(recent)
    }

    fun openRecent(recent: RecentFile) {
        if (!File(recent.path).isFile) {
            _recents.value = prefs.removeRecent(recent.path)
            notify("That staged file is no longer available. Pick it again.")
            return
        }
        _destination.value = AppDestination.Inspect
        _inspect.value = InspectUiState(loading = true, loadingName = recent.name, localPath = recent.path, sourceName = recent.name)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val engine = ensureEngine()
                if (!engine.ready) throw IllegalStateException(engine.message ?: "The native engine is not ready.")
                loadSharedFile(recent.path, recent.name, recent.sizeBytes, action = "Inspected")
            } catch (e: Exception) {
                AppLog.log("Import", "Open recent failed for ${recent.name}: ${e.message}")
                _inspect.value = InspectUiState(
                    error = e.message ?: "Could not inspect this file.",
                    localPath = recent.path,
                    sourceName = recent.name,
                )
            }
        }
    }

    fun removeRecent(recent: RecentFile) {
        _recents.value = prefs.removeRecent(recent.path)
        notify("Removed from recent files.")
    }

    /** Clears the recent files list only. Staged files stay on the device. */
    fun clearRecents() {
        _recents.value = prefs.clearRecents()
        notify("Recent files cleared.")
    }

    fun clearStagingAndHistory() {
        prefs.clearLastFile()
        _recents.value = prefs.clearRecents()
        _mux.value = MuxUiState()
        _inspect.value = InspectUiState()
        _extract.value = ExtractUiState()
        viewModelScope.launch(Dispatchers.IO) {
            stager.cleanup(emptySet())
            refreshStorageInfo()
            notify("Staged files and history cleared.")
        }
    }

    private fun sizeOf(target: File): Long {
        if (!target.exists()) return 0L
        if (target.isFile) return target.length()
        return runCatching {
            target.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }.getOrDefault(0L)
    }

    /** Measures the app storage: staged working copies, cache and the rest of the app data. */
    fun refreshStorageInfo() {
        _storage.update { it.copy(loading = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val dataDir = app.applicationInfo.dataDir?.let(::File) ?: app.filesDir
            val stagingDir = File(app.filesDir, "staging")
            val staged = sizeOf(stagingDir)
            val cache = sizeOf(app.cacheDir)
            val total = sizeOf(dataDir)
            val other = (total - staged - cache).coerceAtLeast(0L)
            _storage.value = StorageUiState(
                loading = false,
                stagedBytes = staged,
                cacheBytes = cache,
                otherBytes = other,
                totalBytes = total,
            )
            AppLog.log("Storage", "App storage: total=$total staged=$staged cache=$cache other=$other")
        }
    }

    /** Deletes the app cache folders (temporary job files and downloaded updates). */
    fun clearCache() {
        if (JobManager.isRunning) {
            notify("Wait for the running job to finish before clearing the cache.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val cacheDir = getApplication<Application>().cacheDir
            var removed = 0L
            cacheDir.listFiles()?.forEach { child ->
                removed += sizeOf(child)
                runCatching { child.deleteRecursively() }
            }
            AppLog.log("Storage", "Cleared app cache: $removed bytes")
            refreshStorageInfo()
            notify("App cache cleared.")
        }
    }

    // ---------------------------------------------------------------------------------------
    // File preparation (import, optional FFmpeg conversion to Matroska)
    // ---------------------------------------------------------------------------------------

    /**
     * Builds a Matroska working copy of [path] with FFmpeg when the file is not Matroska.
     * mkvmerge can read many containers, but Lab editing, track flags and extraction need Matroska.
     */
    private fun prepareMatroska(path: String, name: String, size: Long): Prepared {
        val original = ToolEngine.inspect(path, name, size).info
        if (original.isMatroska) return Prepared(path, original, false, null)
        if (!ToolEngine.hasTool(CommandBuilder.FFMPEG)) {
            return Prepared(path, original, false, "The bundled FFmpeg tool is not available, so this ${original.containerType} file cannot be converted to Matroska.")
        }
        val base = sanitizeFileName(name.substringBeforeLast('.', name)).ifBlank { "converted" }
        val outPath = File(File(path).parentFile, "conv_${UUID.randomUUID().toString().take(6)}_$base.mkv").absolutePath
        val error = ToolEngine.convertToMatroska(path, outPath)
        if (error != null) {
            runCatching { File(outPath).delete() }
            return Prepared(path, original, false, "FFmpeg could not convert ${original.containerType} to Matroska. $error")
        }
        val convertedInfo = runCatching { ToolEngine.inspect(outPath, name, null).info }.getOrNull()
        if (convertedInfo == null || convertedInfo.tracks.isEmpty()) {
            runCatching { File(outPath).delete() }
            return Prepared(path, original, false, "The converted Matroska file could not be read.")
        }
        AppLog.log("Import", "Converted $name (${original.containerType}) to Matroska with FFmpeg: $outPath")
        return Prepared(outPath, convertedInfo.copy(fileName = name), true, null)
    }

    // ---------------------------------------------------------------------------------------
    // Lab (mux, edit, extract in one workspace)
    // ---------------------------------------------------------------------------------------

    private fun updateSource(id: String, transform: (SourceDraft) -> SourceDraft) {
        _mux.update { state ->
            val updated = state.draft.sources.map { if (it.id == id) transform(it) else it }
            state.copy(draft = state.draft.copy(sources = updated))
        }
    }

    private fun baseNameOf(name: String): String = name.substringBeforeLast('.', name).ifBlank { name }

    fun addMuxSources(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val engine = ensureEngine()
            for (uri in uris) {
                val id = UUID.randomUUID().toString()
                val meta = stager.queryMeta(uri)
                val displayName = meta.name
                val size = meta.sizeBytes ?: 0L
                _mux.update { state ->
                    val draft = state.draft
                    val first = draft.sources.isEmpty()
                    draft.copy(
                        sources = draft.sources + SourceDraft(
                            id = id,
                            path = "",
                            name = displayName,
                            sizeBytes = size,
                            preparing = true,
                        ),
                        outputName = if (first && draft.outputName.isBlank()) sanitizeFileName(baseNameOf(displayName)) else draft.outputName,
                    ).let { state.copy(draft = it) }
                }
                try {
                    val staged = stager.stage(uri, meta) { progress ->
                        updateSource(id) { it.copy(copyProgress = progress) }
                    }
                    if (_mux.value.draft.sources.none { it.id == id }) {
                        stager.deleteQuietly(staged.path)
                        continue
                    }
                    updateSource(id) {
                        it.copy(path = staged.path, name = staged.name, sizeBytes = staged.sizeBytes, preparing = true, copyProgress = 1f)
                    }
                    if (!engine.ready) {
                        updateSource(id) {
                            it.copy(preparing = false, error = "The native engine is not ready: ${engine.message ?: "unavailable"}")
                        }
                        continue
                    }
                    updateSource(id) { it.copy(preparing = true) }
                    val prepared = try {
                        prepareMatroska(staged.path, staged.name, staged.sizeBytes)
                    } catch (e: Exception) {
                        updateSource(id) {
                            it.copy(preparing = false, error = e.message ?: "Could not read this file.")
                        }
                        continue
                    }
                    val info = prepared.info
                    if (info.tracks.isEmpty()) {
                        updateSource(id) {
                            it.copy(
                                preparing = false,
                                info = info,
                                error = prepared.convertError ?: info.errors.firstOrNull() ?: "No media tracks were found in this file.",
                            )
                        }
                        continue
                    }
                    val usePath = if (prepared.converted) prepared.path else staged.path
                    updateSource(id) {
                        it.copy(
                            preparing = false,
                            error = null,
                            path = usePath,
                            info = info,
                            tracks = buildTrackDrafts(info.tracks),
                        )
                    }
                    // Fill the chapter editor from the first file that has chapters.
                    _mux.update { state ->
                        if (state.chapters.isEmpty() && !state.draft.chaptersDirty && info.chapters.isNotEmpty()) {
                            state.copy(chapters = info.chapters.map { ChapterDraft(it.startMs, it.endMs, it.title) })
                        } else state
                    }
                    addRecentInternal(info, staged.path, staged.sizeBytes, "Added to Lab")
                } catch (e: Exception) {
                    updateSource(id) {
                        it.copy(preparing = false, error = e.message ?: "Could not read this file.")
                    }
                } finally {
                    syncExtract()
                }
            }
        }
    }

    /** Adds an already prepared file (from Inspect) to the Lab as a new source. */
    private fun addPreparedSource(prepared: Prepared, name: String, sizeBytes: Long) {
        if (_mux.value.draft.sources.any { it.path == prepared.path }) return
        val id = UUID.randomUUID().toString()
        val info = prepared.info
        _mux.update { state ->
            val draft = state.draft
            val first = draft.sources.isEmpty()
            val source = SourceDraft(
                id = id,
                path = prepared.path,
                name = name,
                sizeBytes = sizeBytes,
                info = info,
                tracks = buildTrackDrafts(info.tracks),
                preparing = false,
                error = if (info.tracks.isEmpty()) "No media tracks were found in this file." else null,
            )
            val updated = draft.copy(
                sources = draft.sources + source,
                outputName = if (first && draft.outputName.isBlank()) sanitizeFileName(baseNameOf(name)) else draft.outputName,
            )
            if (state.chapters.isEmpty() && !draft.chaptersDirty && info.chapters.isNotEmpty()) {
                state.copy(draft = updated, chapters = info.chapters.map { ChapterDraft(it.startMs, it.endMs, it.title) })
            } else {
                state.copy(draft = updated)
            }
        }
        syncExtract()
    }

    fun removeMuxSource(id: String) {
        val removed = _mux.value.draft.sources.firstOrNull { it.id == id }
        _mux.update { state ->
            val draft = state.draft
            state.copy(
                draft = draft.copy(
                    sources = draft.sources.filterNot { it.id == id },
                    trackOrder = draft.trackOrder.filterNot { it.sourceId == id },
                ),
            )
        }
        removed?.tracks?.forEach { track -> track.timestampsFile?.let { stager.deleteQuietly(it.path) } }
        removed?.path?.takeIf { it.isNotBlank() }?.let { releaseSourceFile(it) }
        syncExtract()
    }

    /**
     * Drops a Lab working copy that is no longer used. Inspect, Extract and the recent list share
     * the same file, so they let go of it too. The file is then deleted from staging.
     */
    private fun releaseSourceFile(path: String) {
        if (_mux.value.draft.sources.any { it.path == path }) return
        val inspectState = _inspect.value
        if (inspectState.localPath == path || inspectWorkingCopy?.path == path) {
            inspectWorkingCopy = null
            _inspect.value = InspectUiState()
            if (prefs.lastFilePath == path) prefs.clearLastFile()
        }
        if (_recents.value.any { it.path == path }) {
            _recents.value = prefs.removeRecent(path)
        }
        stager.deleteQuietly(path)
    }

    private fun deleteIfUnused(path: String) {
        val used = prefs.getRecents().any { it.path == path }
        if (!used) stager.deleteQuietly(path)
    }

    private fun stageAuxFile(uri: Uri): ExtraFileDraft {
        val staged = stager.stage(uri)
        return ExtraFileDraft(staged.path, staged.name)
    }

    fun addMuxChapter(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val file = stageAuxFile(uri)
                _mux.update { state -> state.copy(draft = state.draft.copy(chapterFile = file, chaptersDirty = false)) }
            } catch (e: Exception) {
                notify(e.message ?: "Could not read the chapter file.")
            }
        }
    }

    fun addMuxTags(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val file = stageAuxFile(uri)
                _mux.update { state -> state.copy(draft = state.draft.copy(tagsFile = file)) }
            } catch (e: Exception) {
                notify(e.message ?: "Could not read the tags file.")
            }
        }
    }

    fun addMuxAttachments(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            for (uri in uris) {
                try {
                    val staged = stager.stage(uri)
                    val draft = AttachmentDraft(UUID.randomUUID().toString(), staged.path, staged.name, staged.sizeBytes)
                    _mux.update { state -> state.copy(draft = state.draft.copy(attachments = state.draft.attachments + draft)) }
                } catch (e: Exception) {
                    notify(e.message ?: "Could not read the attachment.")
                }
            }
        }
    }

    fun removeMuxChapter() {
        _mux.value.draft.chapterFile?.path?.let { stager.deleteQuietly(it) }
        _mux.update { state -> state.copy(draft = state.draft.copy(chapterFile = null)) }
    }

    fun removeMuxTags() {
        _mux.value.draft.tagsFile?.path?.let { stager.deleteQuietly(it) }
        _mux.update { state -> state.copy(draft = state.draft.copy(tagsFile = null)) }
    }

    fun removeMuxAttachment(id: String) {
        val target = _mux.value.draft.attachments.firstOrNull { it.id == id }
        _mux.update { state -> state.copy(draft = state.draft.copy(attachments = state.draft.attachments.filterNot { it.id == id })) }
        target?.path?.let { stager.deleteQuietly(it) }
    }

    fun setLabTab(index: Int) {
        _mux.update { it.copy(tab = index) }
        if (index == 4) syncExtract()
    }

    private fun extractStateFor(source: SourceDraft): ExtractUiState {
        val info = source.info ?: return ExtractUiState()
        return ExtractUiState(
            info = info,
            sourceId = source.id,
            sourcePath = source.path,
            sourceName = source.name,
            selectedTrackIds = info.tracks.map { it.id }.toSet(),
            selectedTimestampIds = emptySet(),
            selectedAttachmentIds = info.attachments.map { it.id }.toSet(),
            wantChapters = info.chapters.isNotEmpty(),
            wantTags = info.tracks.isNotEmpty() || info.attachments.isNotEmpty(),
        )
    }

    /** Extract uses the Lab sources. Rebuild its state when the selected source is new or removed. */
    private fun syncExtract() {
        val sources = _mux.value.draft.sources
        val ready = sources.filter { it.isReady && it.info != null }
        val current = _extract.value
        val keep = ready.firstOrNull { it.id == current.sourceId }
        if (keep != null) {
            if (current.info === keep.info) return
            _extract.value = extractStateFor(keep)
            return
        }
        val next = ready.firstOrNull()
        if (next != null) {
            _extract.value = extractStateFor(next)
            return
        }
        val firstError = sources.firstOrNull { it.error != null }
        if (current.info != null || current.sourceId != null || current.loading || firstError != null) {
            _extract.value = ExtractUiState(
                loading = false,
                error = firstError?.let { "${it.name}: ${it.error}" },
                sourceName = sources.firstOrNull()?.name,
            )
        }
    }

    fun selectExtractSource(id: String) {
        val source = _mux.value.draft.sources.firstOrNull { it.id == id && it.isReady && it.info != null } ?: return
        _extract.value = extractStateFor(source)
    }

    fun updateMuxDraft(transform: (MuxDraft) -> MuxDraft) {
        _mux.update { state -> state.copy(draft = transform(state.draft)) }
    }

    fun updateTrack(sourceId: String, trackId: Int, transform: (TrackDraft) -> TrackDraft) {
        _mux.update { state ->
            val sources = state.draft.sources.map { source ->
                if (source.id != sourceId) source else source.copy(
                    tracks = source.tracks.map { track -> if (track.trackId == trackId) transform(track) else track },
                )
            }
            state.copy(draft = state.draft.copy(sources = sources))
        }
    }

    /** Stages a timestamps file for mkvmerge --timestamps on one track. */
    fun setTrackTimestampsFile(sourceId: String, trackId: Int, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val staged = stageAuxFile(uri)
                val old = _mux.value.draft.sources.firstOrNull { it.id == sourceId }
                    ?.tracks?.firstOrNull { it.trackId == trackId }?.timestampsFile
                updateTrack(sourceId, trackId) { it.copy(timestampsFile = staged) }
                old?.path?.takeIf { it != staged.path }?.let { stager.deleteQuietly(it) }
            } catch (e: Exception) {
                notify(e.message ?: "Could not read the timestamps file.")
            }
        }
    }

    fun clearTrackTimestampsFile(sourceId: String, trackId: Int) {
        val old = _mux.value.draft.sources.firstOrNull { it.id == sourceId }
            ?.tracks?.firstOrNull { it.trackId == trackId }?.timestampsFile
        updateTrack(sourceId, trackId) { it.copy(timestampsFile = null) }
        old?.path?.let { stager.deleteQuietly(it) }
    }

    fun setAllTracks(sourceId: String, included: Boolean) {
        _mux.update { state ->
            val sources = state.draft.sources.map { source ->
                if (source.id != sourceId) source else source.copy(tracks = source.tracks.map { it.copy(included = included) })
            }
            state.copy(draft = state.draft.copy(sources = sources))
        }
    }

    fun setAllLabTracks(included: Boolean) {
        _mux.update { state ->
            val sources = state.draft.sources.map { source ->
                source.copy(tracks = source.tracks.map { it.copy(included = included) })
            }
            state.copy(draft = state.draft.copy(sources = sources))
        }
    }

    /** Moves a track in the output order. [from] and [to] are indexes in the full ordered list. */
    fun moveLabTrack(from: Int, to: Int) {
        _mux.update { state ->
            val order = state.draft.orderedTracks.map { TrackRef(it.first.id, it.second.trackId) }.toMutableList()
            if (from !in order.indices || to !in order.indices || from == to) return@update state
            val moved = order.removeAt(from)
            order.add(to, moved)
            state.copy(draft = state.draft.copy(trackOrder = order))
        }
    }

    // ---- Chapter editor in the Lab ----

    fun updateLabChapter(index: Int, transform: (ChapterDraft) -> ChapterDraft) {
        _mux.update { state ->
            if (index !in state.chapters.indices) state else state.copy(
                chapters = state.chapters.mapIndexed { i, chapter -> if (i == index) transform(chapter) else chapter },
                draft = state.draft.copy(chaptersDirty = true),
            )
        }
    }

    fun addLabChapter() {
        _mux.update { state ->
            val last = state.chapters.lastOrNull()
            val start = last?.let { it.endMs ?: (it.startMs + 60_000L) } ?: 0L
            state.copy(
                chapters = state.chapters + ChapterDraft(start, start + 60_000L, "Chapter ${state.chapters.size + 1}"),
                draft = state.draft.copy(chaptersDirty = true),
            )
        }
    }

    fun removeLabChapter(index: Int) {
        _mux.update { state ->
            if (index !in state.chapters.indices) state else state.copy(
                chapters = state.chapters.filterIndexed { i, _ -> i != index },
                draft = state.draft.copy(chaptersDirty = true),
            )
        }
    }

    fun resetLabChapters() {
        _mux.update { state ->
            val info = state.draft.sources.firstOrNull { it.isReady && it.info != null }?.info
            state.copy(
                chapters = info?.chapters?.map { ChapterDraft(it.startMs, it.endMs, it.title) }.orEmpty(),
                draft = state.draft.copy(chaptersDirty = false),
            )
        }
    }

    fun previewLabCommand(): String {
        val state = _mux.value
        val base = CommandBuilder.previewMuxCommand(state.draft, _destinationLabel.value)
        return if (state.draft.needsFfmpeg) {
            base + "\n" + CommandBuilder.previewFfmpegCommand(state.draft, _destinationLabel.value)
        } else base
    }

    fun startMux() {
        val state = _mux.value
        val draft = state.draft
        val engine = _engine.value
        val treeUri = _destinationUri.value
        val error = when {
            !engine.ready -> "The native engine is not ready. Open Settings → Engine."
            draft.needsFfmpeg && !engine.ffmpegReady -> "FFmpeg is not available, so ${draft.finalExportFormat.label} output cannot be written. Choose a Matroska format."
            else -> draft.validationError()
        }
        if (error != null) {
            notify(error)
            return
        }
        if (treeUri.isNullOrBlank()) {
            notify("Choose an output folder first.")
            return
        }

        val finalName = draft.outputFileName
        val needsFfmpeg = draft.needsFfmpeg
        val muxedName = if (needsFfmpeg) "muxed.mkv" else finalName

        val chaptersXml: String?
        val chaptersToken: String?
        val dropChapters: Boolean
        when {
            !draft.chaptersDirty -> {
                chaptersXml = null
                chaptersToken = null
                dropChapters = false
            }
            state.chapters.isEmpty() -> {
                chaptersXml = null
                chaptersToken = null
                dropChapters = true
            }
            else -> {
                chaptersXml = buildChaptersXml(state.chapters)
                chaptersToken = "__CHAPTERS_XML__"
                dropChapters = false
            }
        }

        val args = CommandBuilder.buildMuxCommand(
            draft = draft,
            outputPath = "__OUTPUT__",
            chaptersXmlToken = chaptersToken,
            dropChapters = dropChapters,
        )
        val convertArgs = if (needsFfmpeg) {
            CommandBuilder.buildFfmpegArgs(
                inputPath = "__MUXED__",
                outputPath = "__JOB_DIR__/$finalName",
                format = draft.finalExportFormat,
                hasSubtitles = CommandBuilder.hasIncludedSubtitles(draft),
            )
        } else null

        val request = JobRequest(
            kind = JobKind.Mux,
            tool = CommandBuilder.MKVMERGE,
            args = args,
            displayCommand = previewLabCommand(),
            outputTreeUri = treeUri,
            copyPlan = if (needsFfmpeg) {
                listOf(CopyItem("__JOB_DIR__/$finalName", finalName, mimeForName(finalName)))
            } else emptyList(),
            chaptersXml = chaptersXml,
            outputFileName = muxedName,
            title = finalName,
            convertTool = if (needsFfmpeg) CommandBuilder.FFMPEG else null,
            convertArgs = convertArgs,
        )
        if (JobManager.start(request)) {
            setLabTab(4)
        } else {
            notify("Another job is still running. Wait for it to finish or cancel it.")
        }
    }

    fun clearMuxWorkspace() {
        val draft = _mux.value.draft
        val paths = draft.sources.map { it.path }.filter { it.isNotBlank() }
        draft.attachments.forEach { stager.deleteQuietly(it.path) }
        draft.chapterFile?.let { stager.deleteQuietly(it.path) }
        draft.tagsFile?.let { stager.deleteQuietly(it.path) }
        draft.sources.forEach { source -> source.tracks.forEach { track -> track.timestampsFile?.let { stager.deleteQuietly(it.path) } } }
        _mux.value = MuxUiState()
        _extract.value = ExtractUiState()
        // Inspect shares the Lab working copies, so it is emptied together with the Lab.
        val inspectState = _inspect.value
        if (inspectState.info != null || inspectState.localPath != null || inspectWorkingCopy != null || inspectState.loading) {
            inspectWorkingCopy = null
            _inspect.value = InspectUiState()
            prefs.clearLastFile()
        }
        paths.forEach { path ->
            if (_recents.value.any { it.path == path }) _recents.value = prefs.removeRecent(path)
            stager.deleteQuietly(path)
        }
        notify("Lab workspace cleared.")
    }

    // ---------------------------------------------------------------------------------------
    // Inspect
    // ---------------------------------------------------------------------------------------

    fun inspectUri(uri: Uri) {
        _destination.value = AppDestination.Inspect
        _inspect.value = InspectUiState(loading = true)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val meta = stager.queryMeta(uri)
                _inspect.update { if (it.loading) it.copy(loadingName = meta.name) else it }
                val engine = ensureEngine()
                if (!engine.ready) throw IllegalStateException(engine.message ?: "The native engine is not ready.")
                val staged = stager.stage(uri, meta)
                AppLog.log("Import", "Staged ${staged.name} from Inspect")
                loadSharedFile(staged.path, staged.name, staged.sizeBytes, action = "Inspected")
            } catch (e: Throwable) {
                if (e !is CancellationException) {
                    // Save the crash so it can be shown on the next launch, even when the
                    // failure comes from native code that would otherwise leave no log.
                    runCatching { CrashLogger.saveCrash(getApplication(), "inspect", e) }
                }
                AppLog.log("Import", "Inspect import failed: ${e.javaClass.simpleName}: ${e.message}")
                _inspect.value = InspectUiState(error = e.message ?: "Could not inspect this file.")
                if (e is CancellationException) throw e
            }
        }
    }

    /** Opens a file from the Lab: adds it to the Lab workspace, then shows it in Inspect. */
    fun openInLab(uri: Uri) {
        _destination.value = AppDestination.Lab
        viewModelScope.launch(Dispatchers.IO) {
            addMuxSources(listOf(uri))
            _mux.update { it.copy(tab = 0) }
        }
    }

    /**
     * Loads one file, fills Inspect and Extract, and adds a Matroska working copy to the Lab.
     * A Lab source with the same name and size is used again instead of adding a second copy.
     * Non-Matroska files are converted to Matroska with FFmpeg first.
     */
    private fun loadSharedFile(path: String, name: String, size: Long, action: String) {
        prefs.lastFilePath = path
        prefs.lastFileName = name
        val result: Inspection = ToolEngine.inspect(path, name, size)
        val info = result.info
        val preparedBase = runCatching { prepareMatroska(path, name, size) }.getOrElse { e ->
            Prepared(path, info, false, e.message ?: "Could not prepare the file.")
        }
        val existing = _mux.value.draft.sources.firstOrNull { it.path == preparedBase.path }
            ?: _mux.value.draft.sources.firstOrNull { it.isReady && it.name == name && it.sizeBytes == size }
        val prepared: Prepared
        val source: SourceDraft?
        if (existing != null) {
            if (preparedBase.path != existing.path) deleteIfUnused(preparedBase.path)
            prepared = Prepared(
                path = existing.path,
                info = existing.info ?: preparedBase.info,
                converted = preparedBase.converted,
                convertError = preparedBase.convertError,
            )
            source = existing
        } else {
            prepared = preparedBase
            addPreparedSource(prepared, name, size)
            source = _mux.value.draft.sources.lastOrNull()
        }
        inspectWorkingCopy = prepared
        val mediaInfo = MediaInfoProbe.read(path, name) ?: MediaInfoProbe.fromIdentification(info)

        _inspect.value = InspectUiState(
            loading = false,
            info = info,
            mediaInfo = mediaInfo,
            tree = result.tree,
            treeError = result.treeError,
            localPath = path,
            sourceName = name,
            convertedWithFfmpeg = prepared.converted,
            conversionError = if (info.isMatroska) null else prepared.convertError,
        )
        val extractSourceId = source?.id
        if (prepared.info.tracks.isNotEmpty() || prepared.convertError == null) {
            _extract.value = extractStateFor(source ?: SourceDraft(id = "", path = prepared.path, name = name, sizeBytes = size, info = prepared.info))
        } else {
            _extract.value = ExtractUiState(
                error = prepared.convertError ?: "This ${info.containerType} file could not be opened for extraction.",
                sourceId = extractSourceId,
                sourcePath = path,
                sourceName = name,
            )
        }
        if (info.tracks.isNotEmpty() || info.containerType != "Unknown container") {
            addRecentInternal(info, path, size, action)
        }
        AppLog.log(
            "Import",
            "Loaded $name (${size} bytes) container=${info.containerType} tracks=${info.tracks.size} attachments=${info.attachments.size} converted=${prepared.converted} path=$path",
        )
    }

    fun setInspectTab(index: Int) {
        _inspect.update { it.copy(tab = index) }
    }

    /** Copies the inspected file (or its Matroska working copy) into the Lab workspace. */
    fun inspectToLab() {
        val state = _inspect.value
        val info = state.info
        val path = state.localPath
        if (info == null || path == null) return
        val prepared = inspectWorkingCopy ?: Prepared(path, info, false, null)
        val already = _mux.value.draft.sources.any { it.path == prepared.path }
        if (!already) addPreparedSource(prepared, state.sourceName ?: info.fileName, info.sizeBytes ?: 0L)
        _mux.update { it.copy(tab = 0) }
        _destination.value = AppDestination.Lab
    }

    fun inspectToExtract() {
        val path = _inspect.value.localPath
        if (path != null) {
            _mux.value.draft.sources.firstOrNull { it.path == path && it.isReady && it.info != null }?.let { source ->
                _extract.value = extractStateFor(source)
            }
        }
        _destination.value = AppDestination.Lab
        _mux.update { it.copy(tab = 4) }
    }

    /** Writes a log file into a folder picked with the built-in file picker. */
    fun saveLogFile(file: File, text: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                val parent = file.parentFile ?: error("The folder is not available.")
                if (!parent.isDirectory) error("The folder is not available.")
                if (!parent.canWrite()) error("The folder is read-only.")
                val bytes = text.toByteArray(Charsets.UTF_8)
                FileOutputStream(file).use { out ->
                    out.write(bytes)
                    out.flush()
                    runCatching { out.fd.sync() }
                }
                file.length()
            }
            result.onSuccess { size ->
                AppLog.log("Log", "Saved log ${file.absolutePath} ($size bytes)")
                notify("Log saved: ${file.name}")
            }.onFailure { e ->
                AppLog.log("Log", "Could not save log ${file.absolutePath}: ${e.message}")
                notify("Could not save the log file: ${e.message}")
            }
        }
    }

    // ---------------------------------------------------------------------------------------
    // Extract
    // ---------------------------------------------------------------------------------------

    fun toggleExtractTrack(id: Int) {
        _extract.update { it.copy(selectedTrackIds = it.selectedTrackIds.toggle(id)) }
    }

    fun toggleExtractTimestamps(id: Int) {
        _extract.update { it.copy(selectedTimestampIds = it.selectedTimestampIds.toggle(id)) }
    }

    fun toggleExtractAttachment(id: Int) {
        _extract.update { it.copy(selectedAttachmentIds = it.selectedAttachmentIds.toggle(id)) }
    }

    fun setExtractChapters(value: Boolean) {
        _extract.update { it.copy(wantChapters = value) }
    }

    fun setExtractTags(value: Boolean) {
        _extract.update { it.copy(wantTags = value) }
    }

    fun setAllExtractTracks(selected: Boolean) {
        _extract.update { state ->
            val ids = state.info?.tracks?.map { it.id }?.toSet().orEmpty()
            state.copy(selectedTrackIds = if (selected) ids else emptySet())
        }
    }

    private fun Set<Int>.toggle(id: Int): Set<Int> = if (id in this) this - id else this + id

    fun currentExtractPlan(): List<CommandBuilder.ExtractOutput> {
        val state = _extract.value
        val info = state.info ?: return emptyList()
        return CommandBuilder.planExtraction(
            info = info,
            baseName = state.sourceName ?: info.fileName,
            selectedTrackIds = state.selectedTrackIds,
            selectedTimestampIds = state.selectedTimestampIds,
            selectedAttachmentIds = state.selectedAttachmentIds,
            wantChapters = state.wantChapters,
            wantTags = state.wantTags,
        )
    }

    fun previewExtractCommand(): String {
        val state = _extract.value
        val sourcePath = state.sourcePath ?: return ""
        return CommandBuilder.previewExtractCommand(
            sourcePath = sourcePath,
            sourceName = state.sourceName ?: "source.mkv",
            outputs = currentExtractPlan(),
            destinationLabel = _destinationLabel.value,
        )
    }

    fun startExtract() {
        val state = _extract.value
        val info = state.info
        val sourcePath = state.sourcePath
        val treeUri = _destinationUri.value
        when {
            !_engine.value.ready -> notify("The native engine is not ready.")
            info == null || sourcePath == null -> notify("Choose a file first.")
            treeUri.isNullOrBlank() -> notify("Choose an output folder first.")
            else -> {
                val plan = currentExtractPlan()
                if (plan.isEmpty()) {
                    notify("Select at least one track, attachment, chapter or tag set.")
                    return
                }
                val args = CommandBuilder.buildExtractCommand(sourcePath, plan, outputDir = "__JOB_DIR__")
                val request = JobRequest(
                    kind = JobKind.Extract,
                    tool = CommandBuilder.MKVEXTRACT,
                    args = args,
                    displayCommand = previewExtractCommand(),
                    outputTreeUri = treeUri,
                    copyPlan = plan.map { CopyItem("__JOB_DIR__/${it.displayName}", it.displayName, it.mimeType) },
                    title = state.sourceName ?: info.fileName,
                )
                if (!JobManager.start(request)) {
                    notify("Another job is still running. Wait for it to finish or cancel it.")
                }
            }
        }
    }

    private fun mimeForName(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "mkv" -> "video/x-matroska"
        "webm" -> "video/webm"
        "mka" -> "audio/x-matroska"
        "mks" -> "application/x-matroska"
        "mk3d" -> "video/x-matroska-3d"
        "mp4" -> "video/mp4"
        "mov" -> "video/quicktime"
        "ts" -> "video/mp2t"
        "m4a" -> "audio/mp4"
        "avi" -> "video/x-msvideo"
        "flv" -> "video/x-flv"
        "ogg" -> "audio/ogg"
        else -> "application/octet-stream"
    }
}
