package com.saqr.nazzil.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.saqr.nazzil.NazzilApp
import com.saqr.nazzil.R
import com.saqr.nazzil.data.DownloadTask
import com.saqr.nazzil.data.TaskStatus
import com.saqr.nazzil.di.AppContainer
import com.saqr.nazzil.engine.UrlInput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** Top-level tabs shown in the bottom bar. */
enum class Tab { HOME, DOWNLOADS, SETTINGS }

/** Full-screen destinations pushed over the tab shell. */
sealed interface Screen {
    data object None : Screen
    data object Analyze : Screen
    data object Options : Screen
}

data class NavState(val tab: Tab = Tab.HOME, val screen: Screen = Screen.None)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val nazzilApp = app as NazzilApp
    val container: AppContainer = nazzilApp.container

    private val _nav = MutableStateFlow(NavState())
    val nav: StateFlow<NavState> = _nav.asStateFlow()

    private val _homeUrl = MutableStateFlow("")
    val homeUrl: StateFlow<String> = _homeUrl.asStateFlow()

    /** String resource id of the inline URL error, or null. */
    private val _homeError = MutableStateFlow<Int?>(null)
    val homeError: StateFlow<Int?> = _homeError.asStateFlow()

    val tasks: StateFlow<List<DownloadTask>> = container.taskStore.tasks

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
        startAnalysis(parsed)
    }

    /** Replaced in the analysis task; kept here so submitHomeUrl stays stable. */
    private fun startAnalysis(parsed: UrlInput.Parsed) {
        // Analysis is wired in Task 10.
    }

    fun selectTab(tab: Tab) {
        _nav.update { it.copy(tab = tab, screen = Screen.None) }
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

    /** Real open/share actions live in Task 12; for now jump to the downloads list. */
    fun openTask(task: DownloadTask) {
        selectTab(Tab.DOWNLOADS)
    }

    companion object {
        const val MAX_URL_INPUT = 4096
    }
}
