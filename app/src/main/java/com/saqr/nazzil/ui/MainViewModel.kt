package com.saqr.nazzil.ui

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.saqr.nazzil.NazzilApp
import com.saqr.nazzil.R
import com.saqr.nazzil.data.AppSettings
import com.saqr.nazzil.data.AppTheme
import com.saqr.nazzil.data.AutoUpdatePolicy
import com.saqr.nazzil.data.DownloadTask
import com.saqr.nazzil.data.TaskFilter
import com.saqr.nazzil.data.TaskStatus
import com.saqr.nazzil.data.filterTasks
import com.saqr.nazzil.di.AppContainer
import com.saqr.nazzil.downloads.DownloadService
import com.saqr.nazzil.downloads.FileActions
import com.saqr.nazzil.engine.AnalysisException
import com.saqr.nazzil.engine.AudioFormat
import com.saqr.nazzil.engine.DownloadArgsBuilder
import com.saqr.nazzil.engine.DownloadOptions
import com.saqr.nazzil.engine.ErrorClassifier
import com.saqr.nazzil.engine.ErrorCode
import com.saqr.nazzil.engine.FormatCatalog
import com.saqr.nazzil.engine.FormatRow
import com.saqr.nazzil.engine.InfoJsonReuse
import com.saqr.nazzil.engine.MediaInfo
import com.saqr.nazzil.engine.PlaylistMode
import com.saqr.nazzil.engine.PlaylistRules
import com.saqr.nazzil.engine.QualityPreset
import com.saqr.nazzil.engine.UpdateOutcome
import com.saqr.nazzil.engine.UrlInput
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Top-level tabs shown in the bottom bar. */
enum class Tab { HOME, DOWNLOADS, SETTINGS }

/** Full-screen destinations pushed over the tab shell. */
sealed interface Screen {
    data object None : Screen
    data object Analyze : Screen
    data object Options : Screen
}

data class NavState(val tab: Tab = Tab.HOME, val screen: Screen = Screen.None)

sealed interface AnalysisState {
    data object Idle : AnalysisState
    data object Loading : AnalysisState

    data class Success(
        val info: MediaInfo,
        val isPlaylist: Boolean,
        val rows: List<FormatRow>,
        val currentUrl: String,
        /** Playlist title when the analyzed response is a playlist (differs from [info] for watch+list). */
        val playlistTitle: String? = null,
        /** True when the URL carries both a video and a list, so "current video only" is available. */
        val watchAndList: Boolean = false,
        /** Raw analysis JSON of the single video, reused by downloads via --load-info-json. */
        val singleVideoJson: String? = null,
    ) : AnalysisState

    data class Failed(val code: ErrorCode, val detail: String) : AnalysisState
}

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Running : UpdateUiState

    /** Message is kept as a resource id so the Activity-localized context renders it in the UI language. */
    data class Done(val messageRes: Int, val arg: String? = null, val success: Boolean) : UpdateUiState
}

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val nazzilApp = app as NazzilApp
    val container: AppContainer = nazzilApp.container

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _nav = MutableStateFlow(NavState())
    val nav: StateFlow<NavState> = _nav.asStateFlow()

    private val _homeUrl = MutableStateFlow("")
    val homeUrl: StateFlow<String> = _homeUrl.asStateFlow()

    /** String resource id of the inline URL error, or null. */
    private val _homeError = MutableStateFlow<Int?>(null)
    val homeError: StateFlow<Int?> = _homeError.asStateFlow()

    private val _analysis = MutableStateFlow<AnalysisState>(AnalysisState.Idle)
    val analysis: StateFlow<AnalysisState> = _analysis.asStateFlow()

    private val _draft = MutableStateFlow(DownloadOptions())
    val draft: StateFlow<DownloadOptions> = _draft.asStateFlow()

    val canDownload: StateFlow<Boolean> = combine(_analysis, _draft) { state, options ->
        state is AnalysisState.Success &&
            (options.playlistMode != PlaylistMode.SELECTED || options.playlistItems.isNotEmpty())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** One-shot string resource ids shown as snackbars on the analysis screen. */
    private val _messages = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val messages: SharedFlow<Int> = _messages.asSharedFlow()

    private var analysisJob: Job? = null
    private var enqueueJob: Job? = null

    init {
        // Process-death recovery: queued tasks left in SQLite must resume when the app is opened again.
        if (container.taskStore.snapshot().any { it.status == TaskStatus.QUEUED }) {
            runCatching { DownloadService.start(getApplication()) }
        }
        viewModelScope.launch { maybeAutoUpdateEngine() }
    }

    val tasks: StateFlow<List<DownloadTask>> = container.taskStore.tasks

    val settings: StateFlow<AppSettings> = container.settings.settings

    /** True while a download is queued or running; engine updates are blocked then. */
    val updatesBlocked: StateFlow<Boolean> = tasks
        .map { list -> list.any { it.status == TaskStatus.QUEUED || it.status.isActive } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _updateState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    private val _taskFilter = MutableStateFlow(TaskFilter.ALL)
    val taskFilter: StateFlow<TaskFilter> = _taskFilter.asStateFlow()

    val filteredTasks: StateFlow<List<DownloadTask>> =
        combine(tasks, _taskFilter) { list, filter -> filterTasks(list, filter) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activeTask: StateFlow<DownloadTask?> = tasks
        .map { list -> list.firstOrNull { it.status.isActive } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val recentCompleted: StateFlow<List<DownloadTask>> = tasks
        .map { list ->
            list.filter { it.status == TaskStatus.COMPLETED }
                .sortedByDescending { it.finishedAt ?: it.createdAt }
                .take(3)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onUrlChange(value: String) {
        _homeUrl.value = value.take(MAX_URL_INPUT)
        if (_homeError.value != null) _homeError.value = null
    }

    fun pasteFromClipboard(text: String) {
        val candidate = text.trim()
        if (candidate.isEmpty()) return
        val url = UrlInput.parse(candidate).getOrNull()?.url ?: candidate.take(MAX_URL_INPUT)
        _homeUrl.value = url
        _homeError.value = null
    }

    fun submitHomeUrl() {
        val parsed = UrlInput.parse(_homeUrl.value).getOrElse {
            _homeError.value = R.string.home_error_invalid
            return
        }
        _homeUrl.value = parsed.url
        _homeError.value = null
        _nav.update { it.copy(screen = Screen.Analyze) }
        analyze()
    }

    /** Analyze the current home URL; a new call cancels any analysis still in flight. */
    fun analyze() {
        val parsed = UrlInput.parse(_homeUrl.value).getOrElse {
            _homeError.value = R.string.home_error_invalid
            _nav.update { it.copy(screen = Screen.None) }
            return
        }
        _homeUrl.value = parsed.url
        _homeError.value = null
        analysisJob?.cancel()
        _analysis.value = AnalysisState.Loading
        _draft.value = DownloadOptions()
        analysisJob = viewModelScope.launch {
            val outcome = runAnalysis(parsed)
            if (!isActive) return@launch
            outcome.fold(
                onSuccess = { success ->
                    _draft.value = DownloadOptions(
                        quality = QualityPreset.BEST,
                        playlistMode = PlaylistRules.defaultMode(success.isPlaylist, success.watchAndList),
                        isPlaylistUrl = success.isPlaylist,
                        outputTemplate = container.settings.settings.value.defaultTemplate,
                        outputDir = container.settings.resolveOutputDir().absolutePath,
                    )
                    _analysis.value = success
                },
                onFailure = { error ->
                    val code = (error as? AnalysisException)?.code
                        ?: ErrorClassifier.classify(error.message.orEmpty())
                    val detail = error.message?.takeIf { it.isNotBlank() }
                        ?: error.javaClass.simpleName
                    _analysis.value = AnalysisState.Failed(code, detail)
                },
            )
        }
    }

    fun retryAnalyze() = analyze()

    /**
     * A watch+list link is analyzed twice: once flat for the playlist entries, once with
     * --no-playlist so the "current video only" mode has real metadata and formats.
     */
    private suspend fun runAnalysis(parsed: UrlInput.Parsed): Result<AnalysisState.Success> {
        val cookiesPath = container.settings.cookiesFile()?.absolutePath
        val firstResult = container.engine.analyze(parsed.url, cookiesPath = cookiesPath).getOrElse { return Result.failure(it) }
        val first = firstResult.info
        val isPlaylistResponse = PlaylistRules.isPlaylistResponse(first)

        if (parsed.hasVideoParam && parsed.hasListParam && isPlaylistResponse) {
            val videoResult = container.engine.analyze(parsed.url, noPlaylist = true, cookiesPath = cookiesPath).getOrNull()
            val video = videoResult?.info
            if (video != null) {
                val entries = first.entries.take(ANALYZE_ENTRY_LIMIT)
                val merged = video.copy(
                    entries = entries,
                    playlist_count = first.playlist_count ?: first.entries.size.takeIf { it > 0 },
                )
                return Result.success(
                    AnalysisState.Success(
                        info = merged,
                        isPlaylist = true,
                        rows = FormatCatalog.buildRows(merged.formats),
                        currentUrl = parsed.url,
                        playlistTitle = first.title?.takeIf { it.isNotBlank() },
                        watchAndList = true,
                        singleVideoJson = videoResult.rawJson,
                    ),
                )
            }
            // The playlist view still lets the user download the whole list.
            return Result.success(
                AnalysisState.Success(
                    info = first.copy(entries = first.entries.take(ANALYZE_ENTRY_LIMIT)),
                    isPlaylist = true,
                    rows = emptyList(),
                    currentUrl = parsed.url,
                    playlistTitle = first.title,
                    watchAndList = false,
                ),
            )
        }

        if (isPlaylistResponse) {
            val info = first.copy(entries = first.entries.take(ANALYZE_ENTRY_LIMIT))
            return Result.success(
                AnalysisState.Success(
                    info = info,
                    isPlaylist = true,
                    rows = emptyList(),
                    currentUrl = parsed.url,
                    playlistTitle = first.title,
                    watchAndList = false,
                ),
            )
        }

        return Result.success(
            AnalysisState.Success(
                info = first,
                isPlaylist = false,
                rows = FormatCatalog.buildRows(first.formats),
                currentUrl = parsed.url,
                singleVideoJson = firstResult.rawJson,
            ),
        )
    }

    // ---- Draft editing (analyze + options screens) ----

    fun updateDraft(transform: (DownloadOptions) -> DownloadOptions) {
        _draft.update(transform)
    }

    fun selectPreset(preset: QualityPreset) {
        _draft.update { o ->
            when (preset) {
                QualityPreset.AUDIO_MP3 -> o.copy(
                    quality = preset,
                    selectedFormatId = null,
                    selectedFormatVideoOnly = false,
                    customFormatExpr = "",
                    extractAudio = true,
                    audioFormat = AudioFormat.MP3,
                )
                QualityPreset.AUDIO_M4A -> o.copy(
                    quality = preset,
                    selectedFormatId = null,
                    selectedFormatVideoOnly = false,
                    customFormatExpr = "",
                    extractAudio = true,
                    audioFormat = AudioFormat.M4A,
                )
                QualityPreset.CUSTOM -> o.copy(quality = preset)
                else -> o.copy(
                    quality = preset,
                    selectedFormatId = null,
                    selectedFormatVideoOnly = false,
                    customFormatExpr = "",
                    extractAudio = false,
                )
            }
        }
    }

    fun selectFormat(row: FormatRow) {
        _draft.update { o ->
            o.copy(
                quality = QualityPreset.CUSTOM,
                selectedFormatId = row.formatId,
                selectedFormatVideoOnly = row.videoOnly,
                customFormatExpr = "",
                // An explicit video row wins over an earlier audio-extraction preset.
                extractAudio = if (row.hasVideo) false else o.extractAudio,
            )
        }
    }

    /** Back to the automatic preset; keeps audio extraction if the user enabled it in Options. */
    fun clearSelectedFormat() {
        _draft.update {
            it.copy(
                quality = QualityPreset.BEST,
                selectedFormatId = null,
                selectedFormatVideoOnly = false,
                customFormatExpr = "",
            )
        }
    }

    fun setCustomFormatExpression(value: String) {
        _draft.update {
            it.copy(
                customFormatExpr = value.take(MAX_FORMAT_EXPR),
                quality = QualityPreset.CUSTOM,
                selectedFormatId = null,
                selectedFormatVideoOnly = false,
            )
        }
    }

    fun setPlaylistMode(mode: PlaylistMode) {
        val success = _analysis.value as? AnalysisState.Success ?: return
        if (mode !in PlaylistRules.allowedModes(success.isPlaylist, success.watchAndList)) return
        _draft.update { it.copy(playlistMode = mode) }
    }

    /** [position] is 1-based, matching the order of the analyzed playlist entries. */
    fun togglePlaylistEntry(position: Int) {
        val success = _analysis.value as? AnalysisState.Success ?: return
        val count = success.info.entries.size
        if (position !in 1..count) return
        _draft.update { o ->
            val next = if (position in o.playlistItems) o.playlistItems - position else o.playlistItems + position
            o.copy(playlistItems = next.sorted())
        }
    }

    fun selectAllEntries() {
        val success = _analysis.value as? AnalysisState.Success ?: return
        val all = (1..success.info.entries.size).toList()
        _draft.update { o ->
            o.copy(playlistItems = if (o.playlistItems.containsAll(all) && all.isNotEmpty()) emptyList() else all)
        }
    }

    fun setPlaylistFolder(enabled: Boolean) {
        _draft.update { it.copy(playlistFolder = enabled) }
    }

    fun openOptions() {
        _nav.update { it.copy(screen = Screen.Options) }
    }

    fun applyOptions(updated: DownloadOptions) {
        _draft.value = updated
        _nav.update { it.copy(screen = Screen.Analyze) }
    }

    /** Restores defaults but keeps the current link's folder and playlist selection. */
    fun resetOptions() {
        _draft.update { cur ->
            DownloadOptions().copy(
                outputDir = cur.outputDir,
                isPlaylistUrl = cur.isPlaylistUrl,
                playlistMode = cur.playlistMode,
                playlistItems = cur.playlistItems,
                outputTemplate = container.settings.settings.value.defaultTemplate,
            )
        }
    }

    // ---- Enqueue ----

    fun enqueueAndStart() {
        val success = _analysis.value as? AnalysisState.Success ?: return
        val base = _draft.value
        if (base.playlistMode == PlaylistMode.SELECTED && base.playlistItems.isEmpty()) return
        if (enqueueJob?.isActive == true) return
        enqueueJob = viewModelScope.launch {
            val outDir = container.settings.resolveOutputDir()
            val created = withContext(Dispatchers.IO) { outDir.mkdirs() || outDir.isDirectory }
            if (!created) {
                _messages.tryEmit(R.string.analyze_error_output_dir)
                return@launch
            }
            val options = base.copy(
                outputDir = outDir.absolutePath,
                cookiesFile = container.settings.cookiesFile()?.absolutePath,
                isPlaylistUrl = success.isPlaylist,
            )
            val mode = options.playlistMode
            val multi = mode == PlaylistMode.ALL || mode == PlaylistMode.SELECTED
            val taskId = UUID.randomUUID().toString()
            val singleJson = success.singleVideoJson
            val infoPath = if (!multi && singleJson != null && InfoJsonReuse.canReuse(success.info, options)) {
                withContext(Dispatchers.IO) {
                    runCatching {
                        val dir = File(container.tempDir, taskId)
                        dir.mkdirs()
                        File(dir, InfoJsonReuse.INFO_FILE_NAME)
                            .also { it.writeText(singleJson) }
                            .absolutePath
                    }.getOrNull()
                }
            } else {
                null
            }
            val taskOptions = if (infoPath != null) options.copy(infoJsonFile = infoPath) else options
            val playlistTitle = success.playlistTitle?.takeIf { it.isNotBlank() }
            val rawTitle = when {
                mode == PlaylistMode.CURRENT -> success.info.title
                multi -> playlistTitle ?: success.info.title
                else -> success.info.title
            }
            val title = rawTitle?.takeIf { it.isNotBlank() } ?: success.currentUrl
            val itemCount = when (mode) {
                PlaylistMode.ALL -> (success.info.playlist_count ?: success.info.entries.size).takeIf { it > 0 }
                PlaylistMode.SELECTED -> options.playlistItems.size
                else -> 1
            }
            val now = System.currentTimeMillis()
            val task = DownloadTask(
                id = taskId,
                url = success.currentUrl,
                title = title,
                thumbnail = success.info.thumbnail,
                uploader = success.info.uploader ?: success.info.channel,
                durationSeconds = success.info.duration?.toLong(),
                qualityLabel = DownloadArgsBuilder.displayQuality(taskOptions),
                status = TaskStatus.QUEUED,
                // "Current only" downloads a single file, so it behaves like a single-video task.
                isPlaylist = multi,
                itemCount = itemCount,
                optionsJson = json.encodeToString(taskOptions),
                createdAt = now,
                updatedAt = now,
            )
            try {
                container.taskStore.create(task)
            } catch (e: Exception) {
                withContext(Dispatchers.IO) { runCatching { File(container.tempDir, taskId).deleteRecursively() } }
                _messages.tryEmit(R.string.analyze_error_enqueue)
                return@launch
            }
            DownloadService.start(getApplication())
            showDownloads()
            _analysis.value = AnalysisState.Idle
            _draft.value = DownloadOptions()
        }
    }

    fun selectTab(tab: Tab) {
        _nav.update { it.copy(tab = tab, screen = Screen.None) }
    }

    /** Opens the Downloads tab with the "All" filter so fresh or notified tasks are always visible. */
    fun showDownloads() {
        _taskFilter.value = TaskFilter.ALL
        _nav.value = NavState(tab = Tab.DOWNLOADS, screen = Screen.None)
    }

    fun closeScreen() {
        _nav.update {
            if (it.screen == Screen.Options) it.copy(screen = Screen.Analyze)
            else it.copy(screen = Screen.None)
        }
    }

    /** Share-sheet text lands in the home field; do not auto-analyze. */
    fun openSharedText(text: String) {
        val candidate = text.trim()
        if (candidate.isEmpty()) return
        val parsed = UrlInput.parse(candidate).getOrNull()
        _homeUrl.value = parsed?.url ?: candidate.take(MAX_URL_INPUT)
        _homeError.value = null
        _nav.value = NavState(tab = Tab.HOME, screen = Screen.None)
    }

    fun setTaskFilter(filter: TaskFilter) {
        _taskFilter.value = filter
    }

    /** Opens the log sheet for a stored task: its log is loaded from SQLite on demand. */
    fun loadTaskLog(id: String) {
        viewModelScope.launch { container.taskStore.loadLog(id) }
    }

    /** Opens the finished file with whichever app handles its MIME type. [context] must be the Activity. */
    fun openTask(context: Context, task: DownloadTask) {
        val intent = FileActions.viewIntent(context, task)
        if (intent == null) {
            toast(context, R.string.downloads_file_missing)
            return
        }
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            toast(context, R.string.downloads_no_app)
        }
    }

    /** Shares the finished file from the Activity context so Back returns to Nazzil. */
    fun shareTask(context: Context, task: DownloadTask) {
        val send = FileActions.shareIntent(context, task)
        if (send == null) {
            toast(context, R.string.downloads_file_missing)
            return
        }
        val chooser = Intent.createChooser(send, context.getString(R.string.downloads_share_chooser))
        try {
            context.startActivity(chooser)
        } catch (e: ActivityNotFoundException) {
            toast(context, R.string.downloads_no_app)
        }
    }

    /** Pauses an active task; the partial file stays on disk for a later resume. */
    fun pauseTask(id: String) {
        viewModelScope.launch {
            val task = container.taskStore.get(id) ?: return@launch
            if (!task.status.isActive) return@launch
            try {
                container.taskStore.markPaused(id)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                toast(getApplication(), R.string.downloads_save_failed)
                return@launch
            }
            DownloadService.stopProcess(getApplication(), id)
        }
    }

    /** Re-queues a paused or failed task and makes sure the service is running. */
    fun resumeTask(id: String) {
        viewModelScope.launch {
            try {
                container.taskStore.requeue(id) ?: return@launch
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                toast(getApplication(), R.string.downloads_save_failed)
                return@launch
            }
            DownloadService.start(getApplication())
        }
    }

    fun retryTask(id: String) = resumeTask(id)

    /** Removes a task from the list; any running process for it is cancelled first. */
    fun removeTask(id: String) {
        viewModelScope.launch {
            val task = container.taskStore.get(id) ?: return@launch
            val wasActive = task.status.isActive
            try {
                if (wasActive) container.taskStore.markPaused(id)
                container.taskStore.delete(id)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                toast(getApplication(), R.string.downloads_save_failed)
                return@launch
            }
            if (wasActive || task.status == TaskStatus.QUEUED) {
                DownloadService.stopProcess(getApplication(), id)
            }
            withContext(Dispatchers.IO) { runCatching { File(container.tempDir, id).deleteRecursively() } }
        }
    }

    /** Deletes the downloaded file (single, non-playlist, inside public Downloads) and keeps the record. */
    fun deleteFile(task: DownloadTask) {
        viewModelScope.launch {
            val root = container.settings.publicDownloadsDir()
            if (!FileActions.canDelete(task, root)) {
                _messages.tryEmit(R.string.downloads_delete_failed)
                return@launch
            }
            val file = File(task.outputPath!!)
            val deleted = withContext(Dispatchers.IO) {
                (file.isFile && file.delete()).also { removed ->
                    if (removed) MediaScannerConnection.scanFile(getApplication(), arrayOf(file.absolutePath), null, null)
                }
            }
            if (deleted) {
                try {
                    container.taskStore.clearOutput(task.id)
                    _messages.tryEmit(R.string.downloads_file_deleted)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    _messages.tryEmit(R.string.downloads_save_failed)
                }
            } else {
                _messages.tryEmit(R.string.downloads_delete_failed)
            }
        }
    }

    fun setTheme(theme: AppTheme) = container.settings.setTheme(theme)

    /** Saving is enough: the Activity is recreated by the caller and re-reads the language in attachBaseContext. */
    fun setLanguage(language: String) = container.settings.setLanguage(language)

    fun setOutputFolder(folder: String) = container.settings.setOutputFolder(folder)

    fun setMaxConcurrent(value: Int) = container.settings.setMaxConcurrent(value)

    fun setDefaultTemplate(template: String) = container.settings.setDefaultTemplate(template)

    fun setUpdateChannel(channel: String) = container.settings.setUpdateChannel(channel)

    fun setAutoUpdateEngine(enabled: Boolean) = container.settings.setAutoUpdateEngine(enabled)

    fun updateEngine() {
        startUpdate(container.settings.settings.value.updateChannel, silentFailure = false)
    }

    /** Auto-update always tracks the latest stable yt-dlp release, at most once per day. */
    private suspend fun maybeAutoUpdateEngine() {
        val now = System.currentTimeMillis()
        val enabled = container.settings.settings.value.autoUpdateEngine
        val busy = container.taskStore.hasActiveOrQueued()
        if (!AutoUpdatePolicy.shouldRun(enabled, busy, now, container.settings.lastAutoUpdateAt())) return
        container.settings.markAutoUpdateAttempt(now)
        startUpdate("stable", silentFailure = true)
    }

    private fun startUpdate(channel: String, silentFailure: Boolean) {
        if (_updateState.value is UpdateUiState.Running) return
        if (container.taskStore.hasActiveOrQueued()) {
            _updateState.value = UpdateUiState.Done(R.string.engine_update_busy, success = false)
            return
        }
        _updateState.value = UpdateUiState.Running
        viewModelScope.launch {
            val outcome = container.engine.update(channel)
            val result = when (outcome) {
                is UpdateOutcome.Updated ->
                    UpdateUiState.Done(R.string.engine_update_done, outcome.version, true)
                is UpdateOutcome.UpToDate ->
                    UpdateUiState.Done(R.string.engine_update_uptodate, outcome.version, true)
                is UpdateOutcome.RolledBack ->
                    UpdateUiState.Done(R.string.engine_update_rolled_back, outcome.detail.take(400), false)
                is UpdateOutcome.Failed ->
                    UpdateUiState.Done(R.string.engine_update_failed, outcome.detail.take(400), false)
            }
            _updateState.value = if (silentFailure && !result.success) UpdateUiState.Idle else result
        }
    }

    fun pickCookies(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val name = runCatching {
                    getApplication<Application>().contentResolver
                        .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                        ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
                }.getOrNull()
                container.settings.saveCookies(uri, name)
            }
            _messages.tryEmit(if (result.isSuccess) R.string.settings_cookies_saved else R.string.settings_cookies_failed)
        }
    }

    fun clearCookies() {
        container.settings.clearCookies()
        _messages.tryEmit(R.string.settings_cookies_cleared)
    }

    private fun toast(context: Context, resId: Int) {
        Toast.makeText(context, context.getString(resId), Toast.LENGTH_SHORT).show()
    }

    companion object {
        const val MAX_URL_INPUT = 4096
        const val MAX_FORMAT_EXPR = 512
        const val ANALYZE_ENTRY_LIMIT = 100
    }
}
