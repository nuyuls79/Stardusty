package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.TvSettings
import com.example.data.TvUiState
import com.example.data.UserAgentMode
import com.example.ui.components.TvActionButton
import com.example.ui.components.TvFocusableCard
import com.example.ui.components.TvIconChipButton

@Composable
fun SettingsScreen(
    uiState: TvUiState,
    onUpdateSettings: ((TvSettings) -> TvSettings) -> Unit,
    onSaveHomeUrl: (String) -> Unit,
    onResetHomeUrl: () -> Unit,
    onClearCache: () -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var urlDraft by remember(uiState.settings.homeUrl) {
        mutableStateOf(uiState.settings.homeUrl)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Column(
            modifier = Modifier.widthIn(max = 760.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.settings_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Toggle Switches
            SettingToggleCard(
                title = stringResource(R.string.setting_auto_launch_title),
                description = stringResource(R.string.setting_auto_launch_desc),
                checked = uiState.settings.autoLaunchStream,
                testTag = "setting_auto_launch",
                onToggle = { onUpdateSettings { it.copy(autoLaunchStream = !it.autoLaunchStream) } },
            )
            SettingToggleCard(
                title = stringResource(R.string.setting_popup_guard_title),
                description = stringResource(R.string.setting_popup_guard_desc),
                checked = uiState.settings.popupGuardEnabled,
                testTag = "setting_popup_guard",
                onToggle = { onUpdateSettings { it.copy(popupGuardEnabled = !it.popupGuardEnabled) } },
            )
            SettingToggleCard(
                title = stringResource(R.string.setting_keep_screen_on_title),
                description = stringResource(R.string.setting_keep_screen_on_desc),
                checked = uiState.settings.keepScreenOn,
                testTag = "setting_keep_screen_on",
                onToggle = { onUpdateSettings { it.copy(keepScreenOn = !it.keepScreenOn) } },
            )

            // Cursor Speed Slider
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.setting_cursor_speed_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = String.format("%.1fx", uiState.settings.cursorSpeed),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Slider(
                        value = uiState.settings.cursorSpeed,
                        onValueChange = { speed -> onUpdateSettings { it.copy(cursorSpeed = speed) } },
                        valueRange = 0.5f..2.0f,
                        steps = 5,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }
            }

            // TV Display Zoom Presets
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.setting_zoom_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(85, 100, 115, 125, 140).forEach { zoom ->
                            TvIconChipButton(
                                icon = Icons.Rounded.Tv,
                                contentDescription = "$zoom%",
                                label = "$zoom%",
                                isActive = uiState.settings.textZoomPercent == zoom,
                                onClick = { onUpdateSettings { it.copy(textZoomPercent = zoom) } },
                            )
                        }
                    }
                }
            }

            // User-Agent Mode Selector
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.setting_user_agent_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        UserAgentMode.entries.forEach { mode ->
                            val label = when (mode) {
                                UserAgentMode.DESKTOP_HD -> stringResource(R.string.card_desktop_mode)
                                UserAgentMode.SMART_TV -> stringResource(R.string.card_tv_mode)
                                UserAgentMode.MOBILE -> stringResource(R.string.card_mobile_mode)
                            }
                            TvIconChipButton(
                                icon = Icons.Rounded.Tv,
                                contentDescription = label,
                                label = label,
                                isActive = uiState.settings.userAgentMode == mode,
                                onClick = { onUpdateSettings { it.copy(userAgentMode = mode) } },
                            )
                        }
                    }
                }
            }

            // Home URL Config
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.setting_home_url_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    OutlinedTextField(
                        value = urlDraft,
                        onValueChange = { urlDraft = it },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_url_input"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TvActionButton(
                            text = stringResource(R.string.setting_save_url),
                            icon = Icons.Rounded.Save,
                            isPrimary = true,
                            testTag = "save_url_button",
                            onClick = { onSaveHomeUrl(urlDraft) },
                        )
                        TvActionButton(
                            text = stringResource(R.string.setting_reset_url),
                            icon = Icons.Rounded.Refresh,
                            testTag = "reset_url_button",
                            onClick = {
                                onResetHomeUrl()
                                urlDraft = "https://stardusty.net"
                            },
                        )
                    }
                }
            }

            // Data & Storage Actions
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.setting_data_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.setting_blocked_count, uiState.blockedPopupCount),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TvActionButton(
                            text = stringResource(R.string.action_clear_cache),
                            icon = Icons.Rounded.CleaningServices,
                            testTag = "clear_cache_button",
                            onClick = onClearCache,
                        )
                        TvActionButton(
                            text = stringResource(R.string.action_clear_history),
                            icon = Icons.Rounded.Delete,
                            testTag = "settings_clear_history_button",
                            onClick = onClearHistory,
                        )
                    }
                    Text(
                        text = stringResource(R.string.setting_device_info),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingToggleCard(
    title: String,
    description: String,
    checked: Boolean,
    testTag: String,
    onToggle: () -> Unit,
) {
    TvFocusableCard(
        onClick = onToggle,
        testTag = testTag,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                ),
            )
        }
    }
}

@Composable
fun RemoteHelpScreen(
    onStartStreaming: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(
            modifier = Modifier.widthIn(max = 760.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.help_title),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )

            HelpGuideCard(
                icon = Icons.Rounded.Gamepad,
                title = stringResource(R.string.help_dpad_title),
                description = stringResource(R.string.help_dpad_desc),
            )
            HelpGuideCard(
                icon = Icons.Rounded.Mouse,
                title = stringResource(R.string.help_ok_title),
                description = stringResource(R.string.help_ok_desc),
            )
            HelpGuideCard(
                icon = Icons.Rounded.Menu,
                title = stringResource(R.string.help_menu_title),
                description = stringResource(R.string.help_menu_desc),
            )
            HelpGuideCard(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                title = stringResource(R.string.help_back_title),
                description = stringResource(R.string.help_back_desc),
            )
            HelpGuideCard(
                icon = Icons.Rounded.PlayArrow,
                title = stringResource(R.string.help_media_title),
                description = stringResource(R.string.help_media_desc),
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    text = stringResource(R.string.help_tip_fullscreen),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(18.dp),
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            TvActionButton(
                text = stringResource(R.string.action_start_streaming),
                icon = Icons.Rounded.PlayArrow,
                isPrimary = true,
                onClick = onStartStreaming,
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun HelpGuideCard(
    icon: ImageVector,
    title: String,
    description: String,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
