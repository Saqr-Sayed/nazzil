package com.saqr.nazzil.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.saqr.nazzil.R
import com.saqr.nazzil.data.DownloadTask
import com.saqr.nazzil.data.TaskFilter
import com.saqr.nazzil.engine.EngineState
import com.saqr.nazzil.ui.components.NazzilBottomBar
import com.saqr.nazzil.ui.components.PaperBackground
import com.saqr.nazzil.ui.screens.AnalyzeScreen
import com.saqr.nazzil.ui.screens.DownloadsScreen
import com.saqr.nazzil.ui.screens.EngineInitScreen
import com.saqr.nazzil.ui.screens.HomeScreen
import com.saqr.nazzil.ui.screens.OptionsScreen
import kotlinx.coroutines.launch

@Composable
fun NazzilRoot(viewModel: MainViewModel) {
    val container = viewModel.container
    val engineState by container.engine.state.collectAsStateWithLifecycle()
    val nav by viewModel.nav.collectAsStateWithLifecycle()
    val homeUrl by viewModel.homeUrl.collectAsStateWithLifecycle()
    val homeErrorRes by viewModel.homeError.collectAsStateWithLifecycle()
    val analysis by viewModel.analysis.collectAsStateWithLifecycle()
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val canDownload by viewModel.canDownload.collectAsStateWithLifecycle()
    val settings by container.settings.settings.collectAsStateWithLifecycle()
    val activeTask by viewModel.activeTask.collectAsStateWithLifecycle()
    val recentCompleted by viewModel.recentCompleted.collectAsStateWithLifecycle()
    val allTasks by viewModel.tasks.collectAsStateWithLifecycle()
    val filteredTasks by viewModel.filteredTasks.collectAsStateWithLifecycle()
    val taskFilter by viewModel.taskFilter.collectAsStateWithLifecycle()
    val homeError = homeErrorRes?.let { stringResource(it) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(Unit) { container.engine.initialize() }
    BackHandler(enabled = nav.screen != Screen.None) { viewModel.closeScreen() }

    PaperBackground {
        AnimatedContent(
            targetState = engineState is EngineState.Ready,
            transitionSpec = { fadeIn(tween(320)) togetherWith fadeOut(tween(200)) },
            label = "engineGate",
        ) { ready ->
            if (!ready) {
                EngineInitScreen(
                    phase = (engineState as? EngineState.Initializing)?.phase,
                    failedDetail = (engineState as? EngineState.Failed)?.detail,
                    onRetry = { scope.launch { container.engine.initialize() } },
                )
            } else {
                val version = (engineState as? EngineState.Ready)?.version
                when (nav.screen) {
                    Screen.Analyze -> AnalyzeScreen(
                        state = analysis,
                        draft = draft,
                        canDownload = canDownload,
                        outputFolder = settings.outputFolder,
                        messages = viewModel.messages,
                        onBack = viewModel::closeScreen,
                        onRetry = viewModel::retryAnalyze,
                        onSelectPreset = viewModel::selectPreset,
                        onSelectFormat = viewModel::selectFormat,
                        onClearSelectedFormat = viewModel::clearSelectedFormat,
                        onSetPlaylistMode = viewModel::setPlaylistMode,
                        onToggleEntry = viewModel::togglePlaylistEntry,
                        onSelectAllEntries = viewModel::selectAllEntries,
                        onSetPlaylistFolder = viewModel::setPlaylistFolder,
                        onOpenOptions = viewModel::openOptions,
                        onDownload = viewModel::enqueueAndStart,
                    )
                    Screen.Options -> OptionsScreen(
                        draft = draft,
                        hasPlaylist = (analysis as? AnalysisState.Success)?.isPlaylist == true,
                        cookiesName = settings.cookiesName,
                        onUpdate = viewModel::updateDraft,
                        onReset = viewModel::resetOptions,
                        onDone = { viewModel.applyOptions(draft) },
                        onBack = viewModel::closeScreen,
                    )
                    Screen.None -> TabShell(
                        viewModel = viewModel,
                        nav = nav,
                        version = version,
                        homeUrl = homeUrl,
                        homeError = homeError,
                        analyzing = analysis is AnalysisState.Loading,
                        activeTask = activeTask,
                        recentCompleted = recentCompleted,
                        allTasks = allTasks,
                        filteredTasks = filteredTasks,
                        taskFilter = taskFilter,
                        onOpenFile = { viewModel.openTask(context, it) },
                        onShareFile = { viewModel.shareTask(context, it) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TabShell(
    viewModel: MainViewModel,
    nav: NavState,
    version: String?,
    homeUrl: String,
    homeError: String?,
    analyzing: Boolean,
    activeTask: DownloadTask?,
    recentCompleted: List<DownloadTask>,
    allTasks: List<DownloadTask>,
    filteredTasks: List<DownloadTask>,
    taskFilter: TaskFilter,
    onOpenFile: (DownloadTask) -> Unit,
    onShareFile: (DownloadTask) -> Unit,
) {
    val stateHolder = rememberSaveableStateHolder()
    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = { NazzilBottomBar(selected = nav.tab, onSelect = viewModel::selectTab) },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            stateHolder.SaveableStateProvider(nav.tab.name) {
                when (nav.tab) {
                    Tab.HOME -> HomeScreen(
                        url = homeUrl,
                        onUrlChange = viewModel::onUrlChange,
                        onPaste = viewModel::pasteFromClipboard,
                        error = homeError,
                        engineVersion = version,
                        activeTask = activeTask,
                        recentCompleted = recentCompleted,
                        analyzing = analyzing,
                        onSubmit = viewModel::submitHomeUrl,
                        onOpenDownloads = viewModel::showDownloads,
                        onOpenRecent = onOpenFile,
                        onShowAllDownloads = viewModel::showDownloads,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Tab.DOWNLOADS -> DownloadsScreen(
                        allTasks = allTasks,
                        tasks = filteredTasks,
                        filter = taskFilter,
                        onFilterChange = viewModel::setTaskFilter,
                        messages = viewModel.messages,
                        onPause = viewModel::pauseTask,
                        onResume = viewModel::resumeTask,
                        onRetry = viewModel::retryTask,
                        onRemove = viewModel::removeTask,
                        onDeleteFile = viewModel::deleteFile,
                        onOpen = onOpenFile,
                        onShare = onShareFile,
                        onNewDownload = { viewModel.selectTab(Tab.HOME) },
                        modifier = Modifier.fillMaxSize(),
                    )
                    Tab.SETTINGS -> TabPlaceholder(stringResource(R.string.tab_settings))
                }
            }
        }
    }
}

@Composable
private fun TabPlaceholder(title: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.placeholder_coming_soon),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}


