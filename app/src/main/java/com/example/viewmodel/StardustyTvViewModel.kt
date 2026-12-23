package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.AppScreen
import com.example.data.BookmarkItem
import com.example.data.DEFAULT_STARDUSTY_URL
import com.example.data.HistoryItem
import com.example.data.NetworkMonitor
import com.example.data.OsdMessage
import com.example.data.RemoteInputMode
import com.example.data.TvPreferencesStore
import com.example.data.TvSettings
import com.example.data.TvUiState
import com.example.data.UserAgentMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class StardustyTvViewModel(application: Application) : AndroidViewModel(application) {

    private val store = TvPreferencesStore(application)
    private val networkMonitor = NetworkMonitor(application)

    private val initialSettings = store.loadSettings()
    private val startScreen = if (initialSettings.autoLaunchStream) {
        AppScreen.STREAM
    } else {
        AppScreen.HOME
    }

    private val _uiState = MutableStateFlow(
        TvUiState(
            currentScreen = startScreen,
            settings = initialSettings,
            bookmarks = store.loadBookmarks(),
            history = store.loadHistory(),
            isOnline = networkMonitor.isCurrentlyOnline(),
            activeStreamUrl = initialSettings.homeUrl,
            pendingLoadUrl = if (startScreen == AppScreen.STREAM) initialSettings.homeUrl else null,
        )
    )
    val uiState: StateFlow<TvUiState> = _uiState.asStateFlow()

    private val screenHistory = mutableListOf<AppScreen>()
    private var osdJob: Job? = null

    init {
        viewModelScope.launch {
            networkMonitor.observeOnline().collect { online ->
                _uiState.update { it.copy(isOnline = online) }
            }
        }
    }

    fun navigateTo(screen: AppScreen) {
        val current = _uiState.value.currentScreen
        if (current == screen) {
            if (screen == AppScreen.STREAM) {
                _uiState.update { it.copy(isStreamDrawerOpen = false) }
            }
            return
        }
        if (screen == AppScreen.HOME) {
            screenHistory.clear()
        } else if (screenHistory.lastOrNull() != current) {
            screenHistory.add(current)
        }
        _uiState.update {
            it.copy(
                currentScreen = screen,
                isStreamDrawerOpen = false,
            )
        }
    }

    fun popScreen(): Boolean {
        val previous = if (screenHistory.isNotEmpty()) {
            screenHistory.removeAt(screenHistory.lastIndex)
        } else if (_uiState.value.currentScreen != AppScreen.HOME) {
            AppScreen.HOME
        } else {
            return false
        }
        _uiState.update {
            it.copy(
                currentScreen = previous,
                isStreamDrawerOpen = false,
            )
        }
        return true
    }

    fun openStream(url: String? = null) {
        val target = TvPreferencesStore.normalizeUrl(url ?: _uiState.value.settings.homeUrl)
        val current = _uiState.value.currentScreen
        if (current != AppScreen.STREAM && screenHistory.lastOrNull() != current) {
            screenHistory.add(current)
        }
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.STREAM,
                activeStreamUrl = target,
                pendingLoadUrl = target,
                hasPageError = false,
                isStreamDrawerOpen = false,
                isStreamChromeVisible = true,
            )
        }
    }

    fun consumePendingLoadUrl() {
        _uiState.update { it.copy(pendingLoadUrl = null) }
    }

    fun onWebPageStarted(url: String) {
        _uiState.update {
            it.copy(
                activeStreamUrl = url,
                isPageLoading = true,
                hasPageError = false,
            )
        }
    }

    fun onWebPageFinished(url: String, title: String?) {
        val cleanTitle = cleanPageTitle(title, url)
        _uiState.update { state ->
            state.copy(
                activeStreamUrl = if (url.isNotBlank()) url else state.activeStreamUrl,
                currentPageTitle = cleanTitle,
                isPageLoading = false,
                loadProgress = 100,
            )
        }
        if (url.startsWith("http", ignoreCase = true) && !_uiState.value.hasPageError) {
            recordHistory(url, cleanTitle)
        }
    }

    fun onWebTitleChanged(title: String) {
        val clean = cleanPageTitle(title, _uiState.value.activeStreamUrl)
        _uiState.update { it.copy(currentPageTitle = clean) }
    }

    fun onWebProgressChanged(progress: Int) {
        _uiState.update {
            it.copy(
                loadProgress = progress.coerceIn(0, 100),
                isPageLoading = progress in 1..99,
            )
        }
    }

    fun onWebNavigationChanged(canGoBack: Boolean, canGoForward: Boolean) {
        _uiState.update {
            it.copy(
                canGoBack = canGoBack,
                canGoForward = canGoForward,
            )
        }
    }

    fun onWebError() {
        _uiState.update {
            it.copy(
                hasPageError = true,
                isPageLoading = false,
            )
        }
    }

    fun clearPageError() {
        _uiState.update { it.copy(hasPageError = false) }
    }

    fun onPopupBlocked() {
        _uiState.update { it.copy(blockedPopupCount = it.blockedPopupCount + 1) }
        showOsd(getApplication<Application>().getString(R.string.status_popup_blocked), isWarning = true)
    }

    fun setVideoFullscreen(fullscreen: Boolean) {
        _uiState.update {
            it.copy(
                isVideoFullscreen = fullscreen,
                isStreamDrawerOpen = if (fullscreen) false else it.isStreamDrawerOpen,
                isStreamChromeVisible = !fullscreen,
            )
        }
        if (fullscreen) {
            showOsd(getApplication<Application>().getString(R.string.status_fullscreen_hint))
        }
    }

    fun toggleStreamDrawer() {
        _uiState.update {
            val next = !it.isStreamDrawerOpen
            it.copy(
                isStreamDrawerOpen = next,
                isStreamChromeVisible = if (next) true else it.isStreamChromeVisible,
            )
        }
    }

    fun setStreamDrawerOpen(open: Boolean) {
        _uiState.update { it.copy(isStreamDrawerOpen = open) }
    }

    fun toggleStreamChrome() {
        _uiState.update {
            val next = !it.isStreamChromeVisible
            it.copy(
                isStreamChromeVisible = next,
                isStreamDrawerOpen = if (!next) false else it.isStreamDrawerOpen,
            )
        }
    }

    fun toggleRemoteInputMode() {
        val next = if (_uiState.value.remoteInputMode == RemoteInputMode.CURSOR) {
            RemoteInputMode.SCROLL
        } else {
            RemoteInputMode.CURSOR
        }
        _uiState.update { it.copy(remoteInputMode = next) }
        val messageRes = if (next == RemoteInputMode.CURSOR) {
            R.string.status_mode_cursor_on
        } else {
            R.string.status_mode_scroll_on
        }
        showOsd(getApplication<Application>().getString(messageRes))
    }

    fun setRemoteInputMode(mode: RemoteInputMode) {
        _uiState.update { it.copy(remoteInputMode = mode) }
    }

    fun toggleBookmarkCurrentPage() {
        val state = _uiState.value
        val url = state.activeStreamUrl.ifBlank { state.settings.homeUrl }
        val exists = state.bookmarks.any { it.url == url }
        val updated = if (exists) {
            state.bookmarks.filterNot { it.url == url }
        } else {
            listOf(
                BookmarkItem(
                    url = url,
                    title = cleanPageTitle(state.currentPageTitle, url),
                    savedAtMs = System.currentTimeMillis(),
                )
            ) + state.bookmarks
        }
        store.saveBookmarks(updated)
        _uiState.update { it.copy(bookmarks = updated) }
        showOsd(
            getApplication<Application>().getString(
                if (exists) R.string.status_bookmark_removed else R.string.status_bookmark_saved
            )
        )
    }

    fun removeBookmark(url: String) {
        val updated = _uiState.value.bookmarks.filterNot { it.url == url }
        store.saveBookmarks(updated)
        _uiState.update { it.copy(bookmarks = updated) }
    }

    fun removeHistoryItem(url: String) {
        val updated = _uiState.value.history.filterNot { it.url == url }
        store.saveHistory(updated)
        _uiState.update { it.copy(history = updated) }
    }

    fun clearHistory() {
        store.saveHistory(emptyList())
        _uiState.update { it.copy(history = emptyList()) }
        showOsd(getApplication<Application>().getString(R.string.status_history_cleared))
    }

    private fun recordHistory(url: String, title: String) {
        val filtered = _uiState.value.history.filterNot { it.url == url }
        val updated = (listOf(HistoryItem(url, title, System.currentTimeMillis())) + filtered).take(80)
        store.saveHistory(updated)
        _uiState.update { it.copy(history = updated) }
    }

    fun updateSettings(transform: (TvSettings) -> TvSettings) {
        val updated = transform(_uiState.value.settings)
        store.saveSettings(updated)
        _uiState.update { it.copy(settings = updated) }
    }

    fun updateHomeUrl(raw: String) {
        val normalized = TvPreferencesStore.normalizeUrl(raw)
        updateSettings { it.copy(homeUrl = normalized) }
        showOsd(normalized)
    }

    fun resetHomeUrl() {
        updateSettings { it.copy(homeUrl = DEFAULT_STARDUSTY_URL) }
        showOsd(DEFAULT_STARDUSTY_URL)
    }

    fun cycleUserAgentMode() {
        val entries = UserAgentMode.entries
        val currentIdx = entries.indexOf(_uiState.value.settings.userAgentMode)
        val next = entries[(currentIdx + 1) % entries.size]
        updateSettings { it.copy(userAgentMode = next) }
    }

    fun showOsd(message: String, isWarning: Boolean = false, durationMs: Long = 2200L) {
        osdJob?.cancel()
        _uiState.update { it.copy(osdMessage = OsdMessage(text = message, isWarning = isWarning)) }
        osdJob = viewModelScope.launch {
            delay(durationMs)
            _uiState.update { it.copy(osdMessage = null) }
        }
    }

    private fun cleanPageTitle(title: String?, url: String): String {
        val trimmed = title?.trim().orEmpty()
        return if (trimmed.isNotEmpty() && !trimmed.equals("about:blank", ignoreCase = true)) {
            trimmed
        } else {
            url.removePrefix("https://").removePrefix("http://").removeSuffix("/")
                .ifBlank { "Stardusty" }
        }
    }
}
