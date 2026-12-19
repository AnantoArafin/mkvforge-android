// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.ui

import android.app.Application
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import androidx.compose.runtime.Immutable
import org.mkvforge.mobile.data.AppPreferences
import org.mkvforge.mobile.data.FileStager
import org.mkvforge.mobile.engine.CommandBuilder
import org.mkvforge.mobile.engine.EngineStatus
import org.mkvforge.mobile.engine.EngineStressTest
import org.mkvforge.mobile.engine.Identification
import org.mkvforge.mobile.engine.Inspection
import org.mkvforge.mobile.engine.StressReport
import org.mkvforge.mobile.engine.ToolEngine
import org.mkvforge.mobile.job.CopyItem
import org.mkvforge.mobile.job.JobKind
import org.mkvforge.mobile.job.JobManager
import org.mkvforge.mobile.job.JobRequest
import org.mkvforge.mobile.model.AttachmentDraft
import org.mkvforge.mobile.model.ChapterDraft
import org.mkvforge.mobile.model.ContainerFormat
import org.mkvforge.mobile.model.EditDraft
import org.mkvforge.mobile.model.ExtraFileDraft
import org.mkvforge.mobile.model.MuxDraft
import org.mkvforge.mobile.model.RecentFile
import org.mkvforge.mobile.model.SourceDraft
import org.mkvforge.mobile.model.SplitMode
import org.mkvforge.mobile.model.ThemeMode
import org.mkvforge.mobile.model.TrackDraft
import org.mkvforge.mobile.model.TrackEditDraft
import org.mkvforge.mobile.log.AppLog
import org.mkvforge.mobile.model.buildChaptersXml
import org.mkvforge.mobile.model.buildTrackDrafts
import org.mkvforge.mobile.model.sanitizeFileName
import org.mkvforge.mobile.updates.CoreUpdateChecker
import org.mkvforge.mobile.updates.CoreUpdateNotifier
import java.io.File
import java.util.UUID

@Immutable
data class MuxUiState(
    val draft: MuxDraft = MuxDraft(),
    val tab: Int = 0,
)

@Immutable
data class InspectUiState(
    val loading: Boolean = false,
    val loadingName: String? = null,
    val info: Identification? = null,
    val tree: String? = null,
    val treeError: String? = null,
    val error: String? = null,
    val tab: Int = 0,
    val localPath: String? = null,
    val sourceName: String? = null,
)

@Immutable
data class ExtractUiState(
    val loading: Boolean = false,
    val loadingName: String? = null,
    val error: String? = null,
    val info: Identification? = null,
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
data class CoreUpdateUiState(
    val checking: Boolean = false,
    val checked: Boolean = false,
    val latestVersion: String? = null,
    val releaseUrl: String? = null,
    val updateAvailable: Boolean = false,
    val error: String? = null,
)

@Immutable
data class EditUiState(
    val loading: Boolean = false,
    val loadingName: String? = null,
    val error: String? = null,
    val draft: EditDraft? = null,
    val tab: Int = 0,
    val extraArgs: String = "",
)

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = AppPreferences(application)
    private val stager = FileStager(application)

    private val _destination = MutableStateFlow<AppDestination>(AppDestination.Home)
    val destination: StateFlow<AppDestination> = _destination.asStateFlow()

    private val _themeMode = MutableStateFlow(prefs.themeMode)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _engine = MutableStateFlow(EngineStatus())
    val engine: StateFlow<EngineStatus> = _engine.asStateFlow()

    private val _mux = MutableStateFlow(MuxUiState())
    val mux: StateFlow<MuxUiState> = _mux.asStateFlow()

    private val _inspect = MutableStateFlow(InspectUiState())
    val inspect: StateFlow<InspectUiState> = _inspect.asStateFlow()

    private val _extract = MutableStateFlow(ExtractUiState())
    val extract: StateFlow<ExtractUiState> = _extract.asStateFlow()

    private val _edit = MutableStateFlow(EditUiState())
    val edit: StateFlow<EditUiState> = _edit.asStateFlow()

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

    private val _developerMode = MutableStateFlow(prefs.developerMode)
    val developerMode: StateFlow<Boolean> = _developerMode.asStateFlow()

    private val _coreUpdate = MutableStateFlow(CoreUpdateUiState())
    val coreUpdate: StateFlow<CoreUpdateUiState> = _coreUpdate.asStateFlow()
    private var coreUpdateJob: Job? = null

    private val _notificationPromptNeeded = MutableStateFlow(!prefs.notificationPromptShown)
    val notificationPromptNeeded: StateFlow<Boolean> = _notificationPromptNeeded.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            _engine.value = ToolEngine.probe()
        }
        if (prefs.developerMode) {
            checkCoreUpdates(manual = false)
        }
    }

    // ---------------------------------------------------------------------------------------
    // Navigation, theme, engine
    // ---------------------------------------------------------------------------------------

    fun navigate(target: AppDestination) {
        _destination.value = target
    }

    /** Called after the first-launch notification prompt is answered, so it never shows again. */
    fun finishNotificationPrompt() {
        prefs.notificationPromptShown = true
        _notificationPromptNeeded.value = false
    }

    fun notify(text: String) {
        AppLog.log("UI", text)
        _messages.tryEmit(text)
    }

    fun refreshEngine() {
        _engine.value = _engine.value.copy(checked = false, message = "Checking the native engine…")
        viewModelScope.launch(Dispatchers.IO) {
            _engine.value = ToolEngine.probe()
            notify(if (_engine.value.ready) "Engine is ready: ${_engine.value.toolCount} tools." else _engine.value.message ?: "Engine check failed.")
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
                else "Stress test failed. Open Settings to read the result."
            )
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
            val current = CoreUpdateChecker.BUNDLED_CORE_VERSION
            val result = runCatching { CoreUpdateChecker.fetchLatest() }
            val release = result.getOrNull()
            if (release == null) {
                val message = result.exceptionOrNull()?.message ?: "Could not check for core updates."
                AppLog.log("Updates", "Core update check failed: $message")
                _coreUpdate.value = CoreUpdateUiState(checking = false, checked = true, error = message)
                if (manual) notify("Core update check failed: $message")
                return@launch
            }
            val available = CoreUpdateChecker.isNewer(release.version, current)
            _coreUpdate.value = CoreUpdateUiState(
                checking = false,
                checked = true,
                latestVersion = release.version,
                releaseUrl = release.releaseUrl,
                updateAvailable = available,
            )
            AppLog.log("Updates", "Core update check: bundled=$current latest=${release.version} updateAvailable=$available")
            if (available && prefs.lastNotifiedCoreVersion != release.version) {
                val posted = CoreUpdateNotifier.show(getApplication(), release.version, release.releaseUrl, current)
                if (posted) prefs.lastNotifiedCoreVersion = release.version
            }
            if (manual) {
                notify(
                    if (available) "Core update available: v${release.version}."
                    else "Core libraries are up to date (v$current)."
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
            else "Notifications are blocked. Allow notifications for this app in Android settings."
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

    // ---------------------------------------------------------------------------------------
    // Destination folder and recents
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

    fun clearStagingAndHistory() {
        _recents.value = prefs.clearRecents()
        _mux.value = MuxUiState()
        _inspect.value = InspectUiState()
        _extract.value = ExtractUiState()
        _edit.value = EditUiState()
        viewModelScope.launch(Dispatchers.IO) {
            stager.cleanup(emptySet())
            notify("Staged files and history cleared.")
        }
    }

    // ---------------------------------------------------------------------------------------
    // Mux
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
        val app = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            val engine = ensureEngine()
            for ((index, uri) in uris.withIndex()) {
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
                    ).let { state.copy(draft = it, tab = if (first && index == 0) 0 else state.tab) }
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
                    val info = ToolEngine.identify(staged.path, staged.name, staged.sizeBytes)
                    if (info.tracks.isEmpty()) {
                        updateSource(id) {
                            it.copy(
                                preparing = false,
                                info = info,
                                error = info.errors.firstOrNull() ?: "No media tracks were found in this file.",
                            )
                        }
                        continue
                    }
                    updateSource(id) {
                        it.copy(preparing = false, error = null, info = info, tracks = buildTrackDrafts(info.tracks))
                    }
                    addRecentInternal(info, staged.path, staged.sizeBytes, "Added to mux")
                } catch (e: Exception) {
                    updateSource(id) {
                        it.copy(preparing = false, error = e.message ?: "Could not read this file.")
                    }
                }
            }
        }
    }

    fun removeMuxSource(id: String) {
        val removed = _mux.value.draft.sources.firstOrNull { it.id == id }
        _mux.update { state -> state.copy(draft = state.draft.copy(sources = state.draft.sources.filterNot { it.id == id })) }
        removed?.path?.takeIf { it.isNotBlank() }?.let { deleteIfUnused(it) }
    }

    private fun deleteIfUnused(path: String) {
        // Files referenced by recent files, the inspector, extractor or editor stay available.
        // Auxiliary chapter/tag/attachment copies are always safe to remove with their card.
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
                _mux.update { state -> state.copy(draft = state.draft.copy(chapterFile = file)) }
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

    fun setMuxTab(index: Int) {
        _mux.update { it.copy(tab = index) }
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

    fun setAllTracks(sourceId: String, included: Boolean) {
        _mux.update { state ->
            val sources = state.draft.sources.map { source ->
                if (source.id != sourceId) source else source.copy(tracks = source.tracks.map { it.copy(included = included) })
            }
            state.copy(draft = state.draft.copy(sources = sources))
        }
    }

    fun startMux() {
        val current = _mux.value.draft
        val engine = _engine.value
        val treeUri = _destinationUri.value
        val error = when {
            !engine.ready -> "The native engine is not ready. Open Engine check in Settings."
            else -> current.validationError()
        }
        if (error != null) {
            notify(error)
            return
        }
        if (treeUri.isNullOrBlank()) {
            notify("Choose an output folder first.")
            return
        }
        val args = CommandBuilder.buildMuxCommand(current, "__OUTPUT__")
        val preview = CommandBuilder.previewMuxCommand(current, _destinationLabel.value)
        val request = JobRequest(
            kind = JobKind.Mux,
            tool = CommandBuilder.MKVMERGE,
            args = args,
            displayCommand = preview,
            outputTreeUri = treeUri,
            outputFileName = current.outputFileName,
            title = current.outputFileName,
        )
        if (JobManager.start(request)) {
            setMuxTab(4)
        } else {
            notify("Another job is still running. Wait for it to finish or cancel it.")
        }
    }

    fun clearMuxWorkspace() {
        _mux.value.draft.sources.forEach { source -> if (source.path.isNotBlank()) deleteIfUnused(source.path) }
        _mux.value.draft.attachments.forEach { stager.deleteQuietly(it.path) }
        _mux.value.draft.chapterFile?.let { stager.deleteQuietly(it.path) }
        _mux.value.draft.tagsFile?.let { stager.deleteQuietly(it.path) }
        _mux.value = MuxUiState()
        notify("Mux workspace cleared.")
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
                AppLog.log("Import", "Staged ${staged.name} from the Inspect tab")
                loadSharedFile(staged.path, staged.name, staged.sizeBytes, action = "Inspected")
            } catch (e: Exception) {
                AppLog.log("Import", "Inspect import failed: ${e.message}")
                _inspect.value = InspectUiState(error = e.message ?: "Could not inspect this file.")
            }
        }
    }

    /**
     * Loads one file and fills Inspect, Extract and Edit from the same inspection result, so the
     * user does not need to import the file again on each tab.
     */
    private fun loadSharedFile(path: String, name: String, size: Long, action: String) {
        val result: Inspection = ToolEngine.inspect(path, name, size)
        val info = result.info
        _inspect.value = InspectUiState(
            loading = false,
            info = info,
            tree = result.tree,
            treeError = result.treeError,
            localPath = path,
            sourceName = name,
        )
        if (info.isMatroska) {
            _extract.value = ExtractUiState(
                info = info,
                sourcePath = path,
                sourceName = name,
                selectedTrackIds = info.tracks.map { it.id }.toSet(),
                selectedTimestampIds = emptySet(),
                selectedAttachmentIds = info.attachments.map { it.id }.toSet(),
                wantChapters = info.chapters.isNotEmpty(),
                wantTags = info.tracks.isNotEmpty() || info.attachments.isNotEmpty(),
            )
            _edit.value = EditUiState(
                draft = EditDraft.from(path, name, info),
                tab = 0,
                extraArgs = "",
            )
        } else {
            _extract.value = ExtractUiState(
                error = "This is not a Matroska or WebM file (${info.containerType}). Choose an .mkv, .webm, .mka, .mks or .mk3d file.",
                sourcePath = path,
                sourceName = name,
            )
            _edit.value = EditUiState(error = "Header editing needs a Matroska or WebM file (${info.containerType}).")
        }
        if (info.tracks.isNotEmpty() || info.containerType != "Unknown container") {
            addRecentInternal(info, path, size, action)
        }
        AppLog.log(
            "Import",
            "Loaded $name (${size} bytes) container=${info.containerType} tracks=${info.tracks.size} attachments=${info.attachments.size} path=$path",
        )
    }

    fun setInspectTab(index: Int) {
        _inspect.update { it.copy(tab = index) }
    }

    fun inspectToExtract() {
        val state = _inspect.value
        val info = state.info
        val path = state.localPath
        if (info == null || path == null) return
        if (!info.isMatroska) {
            notify("Extraction needs a Matroska or WebM file.")
            return
        }
        _extract.value = ExtractUiState(
            info = info,
            sourcePath = path,
            sourceName = state.sourceName ?: info.fileName,
            selectedTrackIds = info.tracks.map { it.id }.toSet(),
            selectedTimestampIds = emptySet(),
            selectedAttachmentIds = info.attachments.map { it.id }.toSet(),
            wantChapters = info.chapters.isNotEmpty(),
            wantTags = info.tracks.isNotEmpty() || info.attachments.isNotEmpty(),
        )
        _destination.value = AppDestination.Extract
    }

    fun inspectToEdit() {
        val state = _inspect.value
        val info = state.info
        val path = state.localPath
        if (info == null || path == null) return
        if (!info.isMatroska) {
            notify("Header editing needs a Matroska or WebM file.")
            return
        }
        _edit.value = EditUiState(
            draft = EditDraft.from(path, state.sourceName ?: info.fileName, info),
            tab = 0,
            extraArgs = "",
        )
        _destination.value = AppDestination.Edit
    }

    // ---------------------------------------------------------------------------------------
    // Extract
    // ---------------------------------------------------------------------------------------

    fun extractUri(uri: Uri) {
        _destination.value = AppDestination.Extract
        _extract.value = ExtractUiState(loading = true)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val meta = stager.queryMeta(uri)
                _extract.update { if (it.loading) it.copy(loadingName = meta.name) else it }
                val engine = ensureEngine()
                if (!engine.ready) throw IllegalStateException(engine.message ?: "The native engine is not ready.")
                val staged = stager.stage(uri, meta)
                AppLog.log("Import", "Staged ${staged.name} from the Extract tab")
                loadSharedFile(staged.path, staged.name, staged.sizeBytes, action = "Opened for extraction")
            } catch (e: Exception) {
                AppLog.log("Import", "Extract import failed: ${e.message}")
                _extract.value = ExtractUiState(error = e.message ?: "Could not analyse this file.")
            }
        }
    }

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
            info == null || sourcePath == null -> notify("Choose an MKV file first.")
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

    // ---------------------------------------------------------------------------------------
    // Edit (header + chapters)
    // ---------------------------------------------------------------------------------------

    fun editUri(uri: Uri) {
        _destination.value = AppDestination.Edit
        _edit.value = EditUiState(loading = true)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val meta = stager.queryMeta(uri)
                _edit.update { if (it.loading) it.copy(loadingName = meta.name) else it }
                val engine = ensureEngine()
                if (!engine.ready) throw IllegalStateException(engine.message ?: "The native engine is not ready.")
                val staged = stager.stage(uri, meta)
                AppLog.log("Import", "Staged ${staged.name} from the Edit tab")
                loadSharedFile(staged.path, staged.name, staged.sizeBytes, action = "Opened in editor")
            } catch (e: Exception) {
                AppLog.log("Import", "Edit import failed: ${e.message}")
                _edit.value = EditUiState(error = e.message ?: "Could not analyse this file.")
            }
        }
    }

    fun setEditTab(index: Int) {
        _edit.update { it.copy(tab = index) }
    }

    fun setEditExtraArgs(value: String) {
        _edit.update { it.copy(extraArgs = value) }
    }

    fun updateEditDraft(transform: (EditDraft) -> EditDraft) {
        _edit.update { state -> state.copy(draft = state.draft?.let(transform)) }
    }

    fun updateEditTrack(trackId: Int, transform: (TrackEditDraft) -> TrackEditDraft) {
        updateEditDraft { draft ->
            draft.copy(tracks = draft.tracks.map { if (it.trackId == trackId) transform(it) else it })
        }
    }

    fun updateChapter(index: Int, transform: (ChapterDraft) -> ChapterDraft) {
        updateEditDraft { draft ->
            if (index !in draft.chapters.indices) draft else draft.copy(
                chapters = draft.chapters.mapIndexed { i, chapter -> if (i == index) transform(chapter) else chapter },
                chaptersDirty = true,
            )
        }
    }

    fun addChapter() {
        updateEditDraft { draft ->
            val last = draft.chapters.lastOrNull()
            val start = last?.let { it.endMs ?: (it.startMs + 60_000L) } ?: 0L
            draft.copy(
                chapters = draft.chapters + ChapterDraft(start, start + 60_000L, "Chapter ${draft.chapters.size + 1}"),
                chaptersDirty = true,
            )
        }
    }

    fun removeChapter(index: Int) {
        updateEditDraft { draft ->
            if (index !in draft.chapters.indices) draft else draft.copy(
                chapters = draft.chapters.filterIndexed { i, _ -> i != index },
                chaptersDirty = true,
            )
        }
    }

    fun editDestinationName(): String {
        val draft = _edit.value.draft ?: return "edited.mkv"
        val name = draft.sourceName
        val ext = name.substringAfterLast('.', "").lowercase()
        return if (ext in setOf("mkv", "webm", "mka", "mks", "mk3d")) name else "$name.mkv"
    }

    fun previewEditCommand(): String {
        val state = _edit.value
        val draft = state.draft ?: return ""
        val chaptersPreview = when {
            !draft.chaptersDirty -> null
            draft.chapters.isEmpty() -> ""
            else -> "chapters.xml"
        }
        return CommandBuilder.previewPropEditCommand(draft, chaptersPreview, editDestinationName(), state.extraArgs)
    }

    fun startEdit() {
        val state = _edit.value
        val draft = state.draft
        val treeUri = _destinationUri.value
        when {
            !_engine.value.ready -> notify("The native engine is not ready.")
            draft == null -> notify("Choose an MKV file first.")
            treeUri.isNullOrBlank() -> notify("Choose an output folder first.")
            !draft.hasChanges -> notify("Nothing has changed yet. Edit the title, a track or the chapter list first.")
            else -> {
                val xmlContent: String?
                val chaptersToken: String?
                when {
                    !draft.chaptersDirty -> {
                        xmlContent = null
                        chaptersToken = null
                    }
                    draft.chapters.isEmpty() -> {
                        xmlContent = null
                        chaptersToken = ""
                    }
                    else -> {
                        xmlContent = buildChaptersXml(draft.chapters)
                        chaptersToken = "__CHAPTERS_XML__"
                    }
                }
                val args = CommandBuilder.buildPropEditCommand(
                    draft = draft,
                    chaptersXmlPath = chaptersToken,
                    displayPaths = null,
                    extraArgs = state.extraArgs,
                )
                val outputName = editDestinationName()
                val mime = when (outputName.substringAfterLast('.', "").lowercase()) {
                    "webm" -> "video/webm"
                    "mka" -> "audio/x-matroska"
                    "mks" -> "application/x-matroska"
                    "mk3d" -> "video/x-matroska-3d"
                    else -> "video/x-matroska"
                }
                val request = JobRequest(
                    kind = JobKind.Edit,
                    tool = CommandBuilder.MKVPROPEDIT,
                    args = args,
                    displayCommand = previewEditCommand(),
                    outputTreeUri = treeUri,
                    copyPlan = listOf(CopyItem(draft.sourcePath, outputName, mime)),
                    chaptersXml = xmlContent,
                    title = draft.sourceName,
                )
                if (!JobManager.start(request)) {
                    notify("Another job is still running. Wait for it to finish or cancel it.")
                }
            }
        }
    }
}
