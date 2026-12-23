package com.example.ui.screens

import android.view.View
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.AppScreen
import com.example.data.RemoteInputMode
import com.example.data.TvUiState
import com.example.player.VirtualCursorOverlay
import com.example.ui.components.TvActionButton
import com.example.ui.components.TvBrandMark
import com.example.ui.components.TvIconChipButton

@Composable
fun StreamingScreen(
    uiState: TvUiState,
    webView: WebView,
    customVideoView: View?,
    cursorX: Float,
    cursorY: Float,
    cursorVisible: Boolean,
    cursorClickPulseId: Long,
    onBackWeb: () -> Unit,
    onForwardWeb: () -> Unit,
    onReloadWeb: () -> Unit,
    onLoadHomeSite: () -> Unit,
    onToggleDrawer: () -> Unit,
    onToggleChrome: () -> Unit,
    onToggleInputMode: () -> Unit,
    onToggleBookmark: () -> Unit,
    onNavigate: (AppScreen) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Persistent hardware-accelerated WebView
        AndroidView(
            factory = { webView },
            modifier = Modifier.fillMaxSize(),
        )

        // Error / Offline recovery overlay
        if (uiState.hasPageError || !uiState.isOnline) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 520.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WifiOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(56.dp),
                    )
                    Text(
                        text = stringResource(R.string.error_load_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = stringResource(R.string.error_load_desc),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TvActionButton(
                            text = stringResource(R.string.action_retry),
                            icon = Icons.Rounded.Refresh,
                            isPrimary = true,
                            testTag = "stream_retry_button",
                            onClick = onReloadWeb,
                        )
                        TvActionButton(
                            text = stringResource(R.string.action_go_home),
                            icon = Icons.Rounded.Home,
                            testTag = "stream_error_home_button",
                            onClick = { onNavigate(AppScreen.HOME) },
                        )
                    }
                }
            }
        }

        // Sleek floating top control bar (hidden during HTML5 fullscreen video or manually hidden)
        AnimatedVisibility(
            visible = !uiState.isVideoFullscreen && uiState.isStreamChromeVisible,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    shadowElevation = 8.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TvIconChipButton(
                            icon = Icons.Rounded.Menu,
                            contentDescription = stringResource(R.string.cd_open_drawer),
                            testTag = "stream_menu_button",
                            isActive = uiState.isStreamDrawerOpen,
                            onClick = onToggleDrawer,
                        )
                        TvIconChipButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            testTag = "stream_back_button",
                            onClick = onBackWeb,
                        )
                        TvIconChipButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = stringResource(R.string.action_forward),
                            testTag = "stream_forward_button",
                            onClick = onForwardWeb,
                        )
                        TvIconChipButton(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.action_reload),
                            testTag = "stream_reload_button",
                            onClick = onReloadWeb,
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp),
                        ) {
                            Text(
                                text = uiState.currentPageTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (uiState.isPageLoading) {
                                    "${stringResource(R.string.status_loading)} ${uiState.loadProgress}%"
                                } else {
                                    uiState.activeStreamUrl.removePrefix("https://").removePrefix("http://")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        TvIconChipButton(
                            icon = if (uiState.remoteInputMode == RemoteInputMode.CURSOR) {
                                Icons.Rounded.Mouse
                            } else {
                                Icons.Rounded.OpenWith
                            },
                            contentDescription = stringResource(R.string.cd_toggle_cursor),
                            label = if (uiState.remoteInputMode == RemoteInputMode.CURSOR) {
                                stringResource(R.string.action_mode_cursor)
                            } else {
                                stringResource(R.string.action_mode_scroll)
                            },
                            isActive = uiState.remoteInputMode == RemoteInputMode.CURSOR,
                            testTag = "stream_cursor_mode_button",
                            onClick = onToggleInputMode,
                        )

                        TvIconChipButton(
                            icon = if (uiState.isCurrentPageBookmarked) {
                                Icons.Rounded.Bookmark
                            } else {
                                Icons.Rounded.BookmarkBorder
                            },
                            contentDescription = stringResource(
                                if (uiState.isCurrentPageBookmarked) {
                                    R.string.action_remove_bookmark
                                } else {
                                    R.string.action_add_bookmark
                                }
                            ),
                            isActive = uiState.isCurrentPageBookmarked,
                            testTag = "stream_bookmark_button",
                            onClick = onToggleBookmark,
                        )

                        TvIconChipButton(
                            icon = Icons.Rounded.VisibilityOff,
                            contentDescription = stringResource(R.string.action_fullscreen_hide),
                            testTag = "stream_hide_bar_button",
                            onClick = onToggleChrome,
                        )
                    }
                }

                if (uiState.isPageLoading && uiState.loadProgress in 1..99) {
                    LinearProgressIndicator(
                        progress = { uiState.loadProgress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                }
            }
        }

        // Compact floating pill when bar is hidden so touch users can restore it easily
        AnimatedVisibility(
            visible = !uiState.isVideoFullscreen && !uiState.isStreamChromeVisible && !uiState.isStreamDrawerOpen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(12.dp),
        ) {
            TvIconChipButton(
                icon = Icons.Rounded.Menu,
                contentDescription = stringResource(R.string.action_open_menu),
                testTag = "stream_restore_bar_button",
                onClick = onToggleChrome,
            )
        }

        // Fullscreen HTML5 Video Container (for embedded movie players!)
        if (customVideoView != null) {
            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        setBackgroundColor(android.graphics.Color.BLACK)
                        keepScreenOn = true
                    }
                },
                update = { container ->
                    if (customVideoView.parent !== container) {
                        (customVideoView.parent as? FrameLayout)?.removeView(customVideoView)
                        container.removeAllViews()
                        container.addView(
                            customVideoView,
                            FrameLayout.LayoutParams(
                                FrameLayout.LayoutParams.MATCH_PARENT,
                                FrameLayout.LayoutParams.MATCH_PARENT,
                            ),
                        )
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Virtual Remote Cursor Overlay (shown when in Cursor mode & drawer closed)
        VirtualCursorOverlay(
            cursorX = cursorX,
            cursorY = cursorY,
            visible = cursorVisible &&
                !uiState.isStreamDrawerOpen &&
                uiState.remoteInputMode == RemoteInputMode.CURSOR,
            clickPulseId = cursorClickPulseId,
        )

        // Slide-over TV Command Drawer (toggled via Remote MENU button or top Menu chip)
        AnimatedVisibility(
            visible = uiState.isStreamDrawerOpen,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.56f)),
            )
        }

        AnimatedVisibility(
            visible = uiState.isStreamDrawerOpen,
            enter = slideInHorizontally { -it } + fadeIn(),
            exit = slideOutHorizontally { -it } + fadeOut(),
            modifier = Modifier.align(Alignment.CenterStart),
        ) {
            Surface(
                modifier = Modifier
                    .width(290.dp)
                    .fillMaxHeight(),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                shadowElevation = 18.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        TvBrandMark()
                        TvIconChipButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close_menu),
                            testTag = "drawer_close_button",
                            onClick = onToggleDrawer,
                        )
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                        modifier = Modifier.padding(vertical = 4.dp),
                    )

                    TvActionButton(
                        text = stringResource(R.string.action_open_site_home),
                        icon = Icons.Rounded.Home,
                        isPrimary = true,
                        testTag = "drawer_site_home_button",
                        onClick = {
                            onLoadHomeSite()
                            onToggleDrawer()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TvActionButton(
                        text = stringResource(
                            if (uiState.remoteInputMode == RemoteInputMode.CURSOR) {
                                R.string.action_mode_scroll
                            } else {
                                R.string.action_mode_cursor
                            }
                        ),
                        icon = if (uiState.remoteInputMode == RemoteInputMode.CURSOR) {
                            Icons.Rounded.OpenWith
                        } else {
                            Icons.Rounded.Mouse
                        },
                        testTag = "drawer_toggle_mode_button",
                        onClick = {
                            onToggleInputMode()
                            onToggleDrawer()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TvActionButton(
                        text = stringResource(
                            if (uiState.isCurrentPageBookmarked) {
                                R.string.action_remove_bookmark
                            } else {
                                R.string.action_add_bookmark
                            }
                        ),
                        icon = if (uiState.isCurrentPageBookmarked) {
                            Icons.Rounded.Bookmark
                        } else {
                            Icons.Rounded.BookmarkBorder
                        },
                        testTag = "drawer_bookmark_button",
                        onClick = onToggleBookmark,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TvActionButton(
                        text = stringResource(R.string.action_go_home),
                        icon = Icons.Rounded.Home,
                        testTag = "drawer_tv_home_button",
                        onClick = { onNavigate(AppScreen.HOME) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TvActionButton(
                        text = stringResource(R.string.nav_bookmarks),
                        icon = Icons.Rounded.Bookmark,
                        testTag = "drawer_bookmarks_button",
                        onClick = { onNavigate(AppScreen.BOOKMARKS) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TvActionButton(
                        text = stringResource(R.string.nav_remote_help),
                        icon = Icons.Rounded.Gamepad,
                        testTag = "drawer_help_button",
                        onClick = { onNavigate(AppScreen.HELP) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TvActionButton(
                        text = stringResource(R.string.nav_settings),
                        icon = Icons.Rounded.Settings,
                        testTag = "drawer_settings_button",
                        onClick = { onNavigate(AppScreen.SETTINGS) },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.setting_blocked_count, uiState.blockedPopupCount),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}
