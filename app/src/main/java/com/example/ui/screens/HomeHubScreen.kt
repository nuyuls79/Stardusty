package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppScreen
import com.example.data.TvUiState
import com.example.data.UserAgentMode
import com.example.ui.components.TvActionButton
import com.example.ui.components.TvBrandMark
import com.example.ui.components.TvFocusableCard

@Composable
fun HomeHubScreen(
    uiState: TvUiState,
    showCompactBrand: Boolean,
    onStartStreaming: (String?) -> Unit,
    onNavigate: (AppScreen) -> Unit,
    onTogglePopupGuard: () -> Unit,
    onCycleZoom: () -> Unit,
    onCycleUserAgent: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primaryFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { primaryFocus.requestFocus() }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Atmospheric cosmic hero backdrop
        Image(
            painter = painterResource(id = R.drawable.img_hero_backdrop_1798013302857),
            contentDescription = stringResource(R.string.cd_hero_backdrop),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Left-to-right & bottom-to-top cinema scrims for effortless 10-foot legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background.copy(alpha = 0.96f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.78f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.30f),
                        ),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background.copy(alpha = 0.45f),
                            Color.Transparent,
                            MaterialTheme.colorScheme.background.copy(alpha = 0.92f),
                        ),
                    ),
                ),
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 700.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .verticalScroll(rememberScrollState())
                    .padding(
                        horizontal = if (isWide) 40.dp else 20.dp,
                        vertical = if (isWide) 28.dp else 20.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(if (isWide) 28.dp else 22.dp),
            ) {
                // Header row with connection badge & site address
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (showCompactBrand) {
                        TvBrandMark(compact = false)
                    } else {
                        SiteBadge(url = uiState.settings.homeUrl)
                    }

                    ConnectionStatusChip(isOnline = uiState.isOnline)
                }

                // Hero Headline Block
                Column(
                    modifier = Modifier.widthIn(max = 640.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.hero_kicker),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Text(
                        text = stringResource(R.string.hero_title),
                        style = if (isWide) {
                            MaterialTheme.typography.displayLarge
                        } else {
                            MaterialTheme.typography.displayMedium
                        },
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = stringResource(R.string.hero_subtitle),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TvActionButton(
                            text = stringResource(R.string.action_start_streaming),
                            icon = Icons.Rounded.PlayArrow,
                            isPrimary = true,
                            testTag = "start_streaming_button",
                            onClick = { onStartStreaming(uiState.settings.homeUrl) },
                            modifier = Modifier.focusRequester(primaryFocus),
                        )

                        if (isWide) {
                            TvActionButton(
                                text = stringResource(R.string.nav_remote_help),
                                icon = Icons.Rounded.Gamepad,
                                testTag = "home_remote_help_button",
                                onClick = { onNavigate(AppScreen.HELP) },
                            )
                        }
                    }
                }

                // Resume Last Watched Banner Card
                uiState.lastWatchedItem?.let { lastItem ->
                    TvFocusableCard(
                        onClick = { onStartStreaming(lastItem.url) },
                        testTag = "resume_last_watched_card",
                        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f),
                        contentPadding = PaddingValues(18.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.card_resume_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = lastItem.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = lastItem.url.removePrefix("https://").removePrefix("http://"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.action_resume_watching),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                }

                // Quick Access Controls Row
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.section_quick_access),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        item {
                            QuickStatusCard(
                                icon = Icons.Rounded.Shield,
                                title = stringResource(R.string.card_popup_guard),
                                value = stringResource(
                                    if (uiState.settings.popupGuardEnabled) {
                                        R.string.card_popup_guard_on
                                    } else {
                                        R.string.card_popup_guard_off
                                    }
                                ),
                                accentColor = if (uiState.settings.popupGuardEnabled) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                testTag = "quick_popup_guard_card",
                                onClick = onTogglePopupGuard,
                            )
                        }
                        item {
                            QuickStatusCard(
                                icon = Icons.Rounded.ZoomIn,
                                title = stringResource(R.string.card_display_zoom),
                                value = "${uiState.settings.textZoomPercent}%",
                                accentColor = MaterialTheme.colorScheme.secondary,
                                testTag = "quick_zoom_card",
                                onClick = onCycleZoom,
                            )
                        }
                        item {
                            val modeLabel = when (uiState.settings.userAgentMode) {
                                UserAgentMode.DESKTOP_HD -> stringResource(R.string.card_desktop_mode)
                                UserAgentMode.SMART_TV -> stringResource(R.string.card_tv_mode)
                                UserAgentMode.MOBILE -> stringResource(R.string.card_mobile_mode)
                            }
                            QuickStatusCard(
                                icon = Icons.Rounded.DesktopWindows,
                                title = stringResource(R.string.setting_user_agent_title),
                                value = modeLabel,
                                accentColor = MaterialTheme.colorScheme.primary,
                                testTag = "quick_mode_card",
                                onClick = onCycleUserAgent,
                            )
                        }
                        item {
                            QuickStatusCard(
                                icon = Icons.Rounded.Tv,
                                title = stringResource(R.string.brand_url_badge),
                                value = stringResource(R.string.card_android_compat),
                                accentColor = MaterialTheme.colorScheme.secondary,
                                testTag = "quick_compat_card",
                                onClick = { onNavigate(AppScreen.HELP) },
                            )
                        }
                    }
                }

                // Favorites Preview Carousel (only when user has saved items)
                if (uiState.bookmarks.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = stringResource(R.string.section_favorites),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(uiState.bookmarks.take(8), key = { it.url }) { bookmark ->
                                TvFocusableCard(
                                    onClick = { onStartStreaming(bookmark.url) },
                                    modifier = Modifier.width(220.dp),
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.86f),
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(
                                            imageVector = Icons.Rounded.Bookmark,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                        Text(
                                            text = bookmark.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun SiteBadge(url: String) {
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.84f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Tv,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = url.removePrefix("https://").removePrefix("http://").removeSuffix("/"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ConnectionStatusChip(isOnline: Boolean) {
    val dotColor = if (isOnline) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.error
    }
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.84f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(
                    if (isOnline) R.string.status_online else R.string.status_offline
                ),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun QuickStatusCard(
    icon: ImageVector,
    title: String,
    value: String,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    TvFocusableCard(
        onClick = onClick,
        testTag = testTag,
        modifier = Modifier.width(196.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.86f),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
