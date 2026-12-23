package com.example

import android.annotation.SuppressLint
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets as ComposeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.data.AppScreen
import com.example.data.DEFAULT_STARDUSTY_URL
import com.example.data.RemoteInputMode
import com.example.player.StardustyWebViewFactory
import com.example.player.WebViewCallbacks
import com.example.ui.components.TvCompactBottomBar
import com.example.ui.components.TvOsdBanner
import com.example.ui.components.TvSideRail
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeHubScreen
import com.example.ui.screens.RemoteHelpScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StreamingScreen
import com.example.ui.theme.StardustyTvTheme
import com.example.viewmodel.StardustyTvViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: StardustyTvViewModel by viewModels()

    private lateinit var streamWebView: WebView
    private var customVideoView by mutableStateOf<View?>(null)
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null

    // Virtual Remote Cursor state
    private var cursorX by mutableFloatStateOf(480f)
    private var cursorY by mutableFloatStateOf(270f)
    private var cursorVisible by mutableStateOf(false)
    private var cursorClickPulseId by mutableLongStateOf(0L)
    private var cursorHideJob: Job? = null
    private var lastBackPressMs = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        streamWebView = StardustyWebViewFactory.create(
            context = this,
            initialSettings = viewModel.uiState.value.settings,
            popupGuardEnabledProvider = { viewModel.uiState.value.settings.popupGuardEnabled },
            callbacks = WebViewCallbacks(
                onPageStarted = { url -> viewModel.onWebPageStarted(url) },
                onPageFinished = { url, title -> viewModel.onWebPageFinished(url, title) },
                onTitleChanged = { title -> viewModel.onWebTitleChanged(title) },
                onProgressChanged = { progress -> viewModel.onWebProgressChanged(progress) },
                onNavigationStateChanged = { back, fwd -> viewModel.onWebNavigationChanged(back, fwd) },
                onPageError = { viewModel.onWebError() },
                onPopupBlocked = { viewModel.onPopupBlocked() },
                onShowCustomView = { view, callback -> enterFullscreenVideo(view, callback) },
                onHideCustomView = { exitFullscreenVideo() },
            ),
        )

        setContent {
            StardustyTvTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                // Keep WebView settings synced with persisted preferences
                LaunchedEffect(uiState.settings.textZoomPercent, uiState.settings.userAgentMode, uiState.settings.popupGuardEnabled) {
                    StardustyWebViewFactory.applySettings(streamWebView, uiState.settings)
                }

                // Keep screen awake during streaming or fullscreen video
                LaunchedEffect(uiState.currentScreen, uiState.isVideoFullscreen, uiState.settings.keepScreenOn) {
                    val shouldKeepOn = uiState.isVideoFullscreen ||
                        (uiState.currentScreen == AppScreen.STREAM && uiState.settings.keepScreenOn)
                    if (shouldKeepOn) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }

                // Load pending URL when navigating into streaming
                LaunchedEffect(uiState.pendingLoadUrl) {
                    val target = uiState.pendingLoadUrl
                    if (!target.isNullOrBlank()) {
                        viewModel.consumePendingLoadUrl()
                        streamWebView.loadUrl(target)
                        centerCursorInWebView()
                    }
                }

                // Handle Android Back consistently across screens, fullscreen video, drawer, and WebView
                BackHandler(enabled = true) {
                    handleBackNavigation()
                }

                StardustyTvAppShell(
                    uiState = uiState,
                    webView = streamWebView,
                    customVideoView = customVideoView,
                    cursorX = cursorX,
                    cursorY = cursorY,
                    cursorVisible = cursorVisible,
                    cursorClickPulseId = cursorClickPulseId,
                    onStartStreaming = { url -> viewModel.openStream(url) },
                    onNavigate = { screen -> viewModel.navigateTo(screen) },
                    onTogglePopupGuard = {
                        viewModel.updateSettings { it.copy(popupGuardEnabled = !it.popupGuardEnabled) }
                    },
                    onCycleZoom = {
                        val presets = listOf(85, 100, 115, 125, 140)
                        val idx = presets.indexOf(uiState.settings.textZoomPercent)
                        val next = presets[(idx + 1) % presets.size]
                        viewModel.updateSettings { it.copy(textZoomPercent = next) }
                        viewModel.showOsd("Zoom TV: $next%")
                    },
                    onCycleUserAgent = {
                        viewModel.cycleUserAgentMode()
                        viewModel.showOsd(getString(R.string.status_loading))
                    },
                    onBackWeb = {
                        if (streamWebView.canGoBack()) {
                            viewModel.clearPageError()
                            streamWebView.goBack()
                        } else {
                            viewModel.navigateTo(AppScreen.HOME)
                        }
                    },
                    onForwardWeb = {
                        if (streamWebView.canGoForward()) {
                            viewModel.clearPageError()
                            streamWebView.goForward()
                        }
                    },
                    onReloadWeb = {
                        viewModel.clearPageError()
                        val url = streamWebView.url
                        if (url.isNullOrBlank()) {
                            streamWebView.loadUrl(uiState.settings.homeUrl)
                        } else {
                            streamWebView.reload()
                        }
                    },
                    onLoadHomeSite = {
                        viewModel.clearPageError()
                        streamWebView.loadUrl(uiState.settings.homeUrl.ifBlank { DEFAULT_STARDUSTY_URL })
                    },
                    onToggleDrawer = { viewModel.toggleStreamDrawer() },
                    onToggleChrome = { viewModel.toggleStreamChrome() },
                    onToggleInputMode = {
                        viewModel.toggleRemoteInputMode()
                        if (viewModel.uiState.value.remoteInputMode == RemoteInputMode.CURSOR) {
                            revealCursorTemporarily()
                        }
                    },
                    onToggleBookmark = { viewModel.toggleBookmarkCurrentPage() },
                    onRemoveBookmark = { url -> viewModel.removeBookmark(url) },
                    onRemoveHistoryItem = { url -> viewModel.removeHistoryItem(url) },
                    onClearHistory = { viewModel.clearHistory() },
                    onUpdateSettings = { transform -> viewModel.updateSettings(transform) },
                    onSaveHomeUrl = { url -> viewModel.updateHomeUrl(url) },
                    onResetHomeUrl = { viewModel.resetHomeUrl() },
                    onClearCache = {
                        runCatching { streamWebView.clearCache(true) }
                        viewModel.showOsd(getString(R.string.status_cache_cleared))
                    },
                )
            }
        }
    }

    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val state = viewModel.uiState.value

        // Remote Menu / Info shortcut toggles TV Command Drawer anytime on Streaming screen
        if (state.currentScreen == AppScreen.STREAM &&
            event.action == KeyEvent.ACTION_DOWN &&
            (event.keyCode == KeyEvent.KEYCODE_MENU || event.keyCode == KeyEvent.KEYCODE_INFO)
        ) {
            if (!state.isVideoFullscreen) {
                viewModel.toggleStreamDrawer()
                return true
            }
        }

        // Hardware Media Keys control embedded HTML5 <video> element directly
        if (state.currentScreen == AppScreen.STREAM && event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                KeyEvent.KEYCODE_MEDIA_PLAY,
                KeyEvent.KEYCODE_MEDIA_PAUSE,
                -> {
                    StardustyWebViewFactory.toggleVideoPlayPause(streamWebView) { result ->
                        val resId = when (result) {
                            "play" -> R.string.status_media_play
                            "pause" -> R.string.status_media_pause
                            else -> null
                        }
                        if (resId != null) viewModel.showOsd(getString(resId))
                    }
                    return true
                }

                KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                    StardustyWebViewFactory.seekVideoBySeconds(streamWebView, 10) { ok ->
                        if (ok) viewModel.showOsd(getString(R.string.status_media_forward))
                    }
                    return true
                }

                KeyEvent.KEYCODE_MEDIA_REWIND -> {
                    StardustyWebViewFactory.seekVideoBySeconds(streamWebView, -10) { ok ->
                        if (ok) viewModel.showOsd(getString(R.string.status_media_rewind))
                    }
                    return true
                }
            }
        }

        // Virtual Remote Cursor & Scroll engine when actively streaming and drawer is closed
        if (state.currentScreen == AppScreen.STREAM &&
            !state.isStreamDrawerOpen &&
            !state.hasPageError &&
            state.isOnline
        ) {
            val isDpadDirection = event.keyCode == KeyEvent.KEYCODE_DPAD_UP ||
                event.keyCode == KeyEvent.KEYCODE_DPAD_DOWN ||
                event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT ||
                event.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
            val isCenterOk = event.keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                event.keyCode == KeyEvent.KEYCODE_ENTER

            if (state.remoteInputMode == RemoteInputMode.CURSOR) {
                if (isDpadDirection && event.action == KeyEvent.ACTION_DOWN) {
                    val accel = (1f + (event.repeatCount.coerceAtMost(14) * 0.24f))
                    val step = 22f * state.settings.cursorSpeed * accel
                    moveCursor(event.keyCode, step)
                    return true
                }
                if (isCenterOk) {
                    if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                        val targetView: View = customVideoView ?: streamWebView
                        cursorClickPulseId++
                        revealCursorTemporarily()
                        StardustyWebViewFactory.dispatchSyntheticTap(
                            targetView = targetView,
                            x = cursorX.coerceIn(0f, targetView.width.coerceAtLeast(1).toFloat()),
                            y = cursorY.coerceIn(0f, targetView.height.coerceAtLeast(1).toFloat()),
                        )
                        return true
                    }
                    if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount >= 10 && !state.isVideoFullscreen) {
                        // Holding OK opens the TV Command Drawer for remotes without a dedicated Menu key
                        viewModel.setStreamDrawerOpen(true)
                        return true
                    }
                }
            } else {
                // Scroll mode lets D-pad smoothly scroll movies & lists
                if (event.action == KeyEvent.ACTION_DOWN) {
                    when (event.keyCode) {
                        KeyEvent.KEYCODE_DPAD_DOWN -> {
                            StardustyWebViewFactory.scrollBy(streamWebView, 280)
                            return true
                        }
                        KeyEvent.KEYCODE_DPAD_UP -> {
                            StardustyWebViewFactory.scrollBy(streamWebView, -280)
                            return true
                        }
                    }
                }
            }
        }

        return super.dispatchKeyEvent(event)
    }

    private fun moveCursor(keyCode: Int, stepPx: Float) {
        val w = streamWebView.width.coerceAtLeast(320).toFloat()
        val h = streamWebView.height.coerceAtLeast(240).toFloat()
        val edgeMargin = 44f
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> cursorX = (cursorX - stepPx).coerceIn(0f, w)
            KeyEvent.KEYCODE_DPAD_RIGHT -> cursorX = (cursorX + stepPx).coerceIn(0f, w)
            KeyEvent.KEYCODE_DPAD_UP -> {
                cursorY = (cursorY - stepPx).coerceIn(0f, h)
                if (cursorY <= edgeMargin) {
                    StardustyWebViewFactory.scrollBy(streamWebView, -200)
                }
            }
            KeyEvent.KEYCODE_DPAD_DOWN -> {
                cursorY = (cursorY + stepPx).coerceIn(0f, h)
                if (cursorY >= h - edgeMargin) {
                    StardustyWebViewFactory.scrollBy(streamWebView, 200)
                }
            }
        }
        revealCursorTemporarily()
    }

    private fun centerCursorInWebView() {
        streamWebView.post {
            val w = streamWebView.width
            val h = streamWebView.height
            if (w > 0 && h > 0) {
                cursorX = w / 2f
                cursorY = h / 2f
            }
        }
    }

    private fun revealCursorTemporarily() {
        cursorVisible = true
        cursorHideJob?.cancel()
        cursorHideJob = lifecycleScope.launch {
            delay(5000L)
            cursorVisible = false
        }
    }

    private fun handleBackNavigation() {
        val state = viewModel.uiState.value
        when {
            customVideoView != null || state.isVideoFullscreen -> {
                exitFullscreenVideo()
            }
            state.currentScreen == AppScreen.STREAM && state.isStreamDrawerOpen -> {
                viewModel.setStreamDrawerOpen(false)
            }
            state.currentScreen == AppScreen.STREAM && streamWebView.canGoBack() -> {
                viewModel.clearPageError()
                streamWebView.goBack()
            }
            viewModel.popScreen() -> Unit
            else -> {
                val now = System.currentTimeMillis()
                if (now - lastBackPressMs < 2000L) {
                    finish()
                } else {
                    lastBackPressMs = now
                    viewModel.showOsd(getString(R.string.status_exit_prompt))
                }
            }
        }
    }

    private fun enterFullscreenVideo(view: View, callback: WebChromeClient.CustomViewCallback) {
        if (customVideoView != null) {
            callback.onCustomViewHidden()
            return
        }
        customVideoView = view
        customViewCallback = callback
        viewModel.setVideoFullscreen(true)
        setSystemBarsHidden(true)
    }

    private fun exitFullscreenVideo() {
        val cb = customViewCallback
        customViewCallback = null
        customVideoView = null
        cb?.onCustomViewHidden()
        viewModel.setVideoFullscreen(false)
        setSystemBarsHidden(false)
    }

    private fun setSystemBarsHidden(hidden: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val controller = window.insetsController ?: return
            if (hidden) {
                controller.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsets.Type.systemBars())
            } else {
                controller.show(WindowInsets.Type.systemBars())
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = if (hidden) {
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                    View.SYSTEM_UI_FLAG_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            } else {
                View.SYSTEM_UI_FLAG_VISIBLE
            }
        }
    }

    override fun onPause() {
        super.onPause()
        streamWebView.onPause()
    }

    override fun onResume() {
        super.onResume()
        streamWebView.onResume()
    }

    override fun onDestroy() {
        cursorHideJob?.cancel()
        exitFullscreenVideo()
        runCatching { streamWebView.destroy() }
        super.onDestroy()
    }
}

@Composable
private fun StardustyTvAppShell(
    uiState: com.example.data.TvUiState,
    webView: WebView,
    customVideoView: View?,
    cursorX: Float,
    cursorY: Float,
    cursorVisible: Boolean,
    cursorClickPulseId: Long,
    onStartStreaming: (String?) -> Unit,
    onNavigate: (AppScreen) -> Unit,
    onTogglePopupGuard: () -> Unit,
    onCycleZoom: () -> Unit,
    onCycleUserAgent: () -> Unit,
    onBackWeb: () -> Unit,
    onForwardWeb: () -> Unit,
    onReloadWeb: () -> Unit,
    onLoadHomeSite: () -> Unit,
    onToggleDrawer: () -> Unit,
    onToggleChrome: () -> Unit,
    onToggleInputMode: () -> Unit,
    onToggleBookmark: () -> Unit,
    onRemoveBookmark: (String) -> Unit,
    onRemoveHistoryItem: (String) -> Unit,
    onClearHistory: () -> Unit,
    onUpdateSettings: ((com.example.data.TvSettings) -> com.example.data.TvSettings) -> Unit,
    onSaveHomeUrl: (String) -> Unit,
    onResetHomeUrl: () -> Unit,
    onClearCache: () -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val isWide = maxWidth >= 700.dp
        val isStream = uiState.currentScreen == AppScreen.STREAM

        Box(modifier = Modifier.fillMaxSize()) {
            if (isStream) {
                StreamingScreen(
                    uiState = uiState,
                    webView = webView,
                    customVideoView = customVideoView,
                    cursorX = cursorX,
                    cursorY = cursorY,
                    cursorVisible = cursorVisible,
                    cursorClickPulseId = cursorClickPulseId,
                    onBackWeb = onBackWeb,
                    onForwardWeb = onForwardWeb,
                    onReloadWeb = onReloadWeb,
                    onLoadHomeSite = onLoadHomeSite,
                    onToggleDrawer = onToggleDrawer,
                    onToggleChrome = onToggleChrome,
                    onToggleInputMode = onToggleInputMode,
                    onToggleBookmark = onToggleBookmark,
                    onNavigate = onNavigate,
                )
            } else if (isWide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    TvSideRail(
                        currentScreen = uiState.currentScreen,
                        onNavigate = onNavigate,
                    )
                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        AppDestinationContent(
                            uiState = uiState,
                            showCompactBrand = false,
                            onStartStreaming = onStartStreaming,
                            onNavigate = onNavigate,
                            onTogglePopupGuard = onTogglePopupGuard,
                            onCycleZoom = onCycleZoom,
                            onCycleUserAgent = onCycleUserAgent,
                            onRemoveBookmark = onRemoveBookmark,
                            onRemoveHistoryItem = onRemoveHistoryItem,
                            onClearHistory = onClearHistory,
                            onUpdateSettings = onUpdateSettings,
                            onSaveHomeUrl = onSaveHomeUrl,
                            onResetHomeUrl = onResetHomeUrl,
                            onClearCache = onClearCache,
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        AppDestinationContent(
                            uiState = uiState,
                            showCompactBrand = true,
                            onStartStreaming = onStartStreaming,
                            onNavigate = onNavigate,
                            onTogglePopupGuard = onTogglePopupGuard,
                            onCycleZoom = onCycleZoom,
                            onCycleUserAgent = onCycleUserAgent,
                            onRemoveBookmark = onRemoveBookmark,
                            onRemoveHistoryItem = onRemoveHistoryItem,
                            onClearHistory = onClearHistory,
                            onUpdateSettings = onUpdateSettings,
                            onSaveHomeUrl = onSaveHomeUrl,
                            onResetHomeUrl = onResetHomeUrl,
                            onClearCache = onClearCache,
                        )
                    }
                    TvCompactBottomBar(
                        currentScreen = uiState.currentScreen,
                        onNavigate = onNavigate,
                    )
                }
            }

            // Floating global OSD pill
            TvOsdBanner(
                osdMessage = uiState.osdMessage,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(ComposeWindowInsets.safeDrawing)
                    .padding(top = if (isStream) 72.dp else 18.dp),
            )
        }
    }
}

@Composable
private fun AppDestinationContent(
    uiState: com.example.data.TvUiState,
    showCompactBrand: Boolean,
    onStartStreaming: (String?) -> Unit,
    onNavigate: (AppScreen) -> Unit,
    onTogglePopupGuard: () -> Unit,
    onCycleZoom: () -> Unit,
    onCycleUserAgent: () -> Unit,
    onRemoveBookmark: (String) -> Unit,
    onRemoveHistoryItem: (String) -> Unit,
    onClearHistory: () -> Unit,
    onUpdateSettings: ((com.example.data.TvSettings) -> com.example.data.TvSettings) -> Unit,
    onSaveHomeUrl: (String) -> Unit,
    onResetHomeUrl: () -> Unit,
    onClearCache: () -> Unit,
) {
    when (uiState.currentScreen) {
        AppScreen.HOME -> HomeHubScreen(
            uiState = uiState,
            showCompactBrand = showCompactBrand,
            onStartStreaming = onStartStreaming,
            onNavigate = onNavigate,
            onTogglePopupGuard = onTogglePopupGuard,
            onCycleZoom = onCycleZoom,
            onCycleUserAgent = onCycleUserAgent,
        )
        AppScreen.BOOKMARKS -> BookmarksScreen(
            bookmarks = uiState.bookmarks,
            onOpenUrl = onStartStreaming,
            onRemoveBookmark = onRemoveBookmark,
            onStartStreaming = { onStartStreaming(uiState.settings.homeUrl) },
        )
        AppScreen.HISTORY -> HistoryScreen(
            history = uiState.history,
            onOpenUrl = onStartStreaming,
            onRemoveItem = onRemoveHistoryItem,
            onClearAll = onClearHistory,
            onStartStreaming = { onStartStreaming(uiState.settings.homeUrl) },
        )
        AppScreen.SETTINGS -> SettingsScreen(
            uiState = uiState,
            onUpdateSettings = onUpdateSettings,
            onSaveHomeUrl = onSaveHomeUrl,
            onResetHomeUrl = onResetHomeUrl,
            onClearCache = onClearCache,
            onClearHistory = onClearHistory,
        )
        AppScreen.HELP -> RemoteHelpScreen(
            onStartStreaming = { onStartStreaming(uiState.settings.homeUrl) },
        )
        AppScreen.STREAM -> Unit
    }
}
