package com.auria.music.ui.screens.settings

import android.content.Intent
import android.provider.Settings
import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auria.music.BuildConfig
import com.auria.music.R
import com.auria.music.domain.model.StreamQuality
import com.auria.music.domain.model.UserProfile
import com.auria.music.ui.components.AccentPicker
import com.auria.music.ui.components.SectionHeader
import com.auria.music.ui.components.ThemeModePicker
import com.auria.music.ui.library.LocalShowMessage
import com.auria.music.ui.player.EqualizerSheet
import com.auria.music.ui.player.EqualizerViewModel
import com.auria.music.ui.theme.AccentColor
import com.auria.music.ui.theme.Spacing
import com.auria.music.ui.theme.ThemeSettingsViewModel
import com.auria.music.ui.theme.supportsDynamicColor
import com.auria.music.domain.repository.MAX_FADE_SECONDS

private const val JAMENDO_URL = "https://www.jamendo.com"

@Composable
fun SettingsScreen(
    profile: UserProfile?,
    onOpenAccount: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenGallery: (() -> Unit)?,
    modifier: Modifier = Modifier,
    themeViewModel: ThemeSettingsViewModel = hiltViewModel(),
    viewModel: SettingsViewModel = hiltViewModel(),
    equalizerViewModel: EqualizerViewModel = hiltViewModel(),
) {
    val prefs by themeViewModel.preferences.collectAsStateWithLifecycle()
    val cacheBytes by viewModel.cacheBytes.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val showMessage = LocalShowMessage.current

    var showQualityDialog by remember { mutableStateOf(false) }
    var showFadeDialog by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }
    var confirmClearHistory by remember { mutableStateOf(false) }

    val historyCleared = stringResource(R.string.settings_history_cleared)
    val cacheCleared = stringResource(R.string.settings_cache_cleared)
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            showMessage(
                when (message) {
                    SettingsMessage.SearchHistoryCleared -> historyCleared
                    SettingsMessage.CacheCleared -> cacheCleared
                },
            )
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = Spacing.xxl),
    ) {
        item {
            Text(
                text = stringResource(R.string.nav_settings),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(start = Spacing.lg, end = Spacing.lg, top = Spacing.lg, bottom = Spacing.sm),
            )
        }

        // ---- Account ----
        item { SectionHeader(title = stringResource(R.string.settings_account)) }
        item {
            SettingsRow(
                icon = Icons.Rounded.AccountCircle,
                title = profile?.displayName ?: stringResource(R.string.settings_guest),
                subtitle = profile?.email ?: stringResource(R.string.settings_guest_subtitle),
                onClick = onOpenAccount,
            )
        }

        // ---- Appearance ----
        item { SectionHeader(title = stringResource(R.string.settings_appearance)) }
        item {
            Column(
                modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                ThemeModePicker(selected = prefs.themeMode, onSelect = themeViewModel::setThemeMode)
                AccentPicker(
                    selected = AccentColor.fromName(prefs.accentName),
                    onSelect = themeViewModel::setAccent,
                )
            }
        }
        item {
            SettingsSwitchRow(
                icon = Icons.Rounded.Palette,
                title = stringResource(R.string.settings_amoled),
                subtitle = stringResource(R.string.settings_amoled_subtitle),
                checked = prefs.amoled,
                onCheckedChange = themeViewModel::setAmoled,
            )
        }
        if (supportsDynamicColor()) {
            item {
                SettingsSwitchRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = stringResource(R.string.settings_dynamic_color),
                    subtitle = stringResource(R.string.settings_dynamic_color_subtitle),
                    checked = prefs.dynamicColor,
                    onCheckedChange = themeViewModel::setDynamicColor,
                )
            }
        }
        item {
            SettingsSwitchRow(
                icon = Icons.Rounded.Image,
                title = stringResource(R.string.settings_artwork_colors),
                subtitle = stringResource(R.string.settings_artwork_colors_subtitle),
                checked = prefs.artworkColors,
                onCheckedChange = themeViewModel::setArtworkColors,
            )
        }

        // ---- Playback ----
        item { SectionHeader(title = stringResource(R.string.settings_playback)) }
        item {
            SettingsRow(
                icon = Icons.Rounded.Equalizer,
                title = stringResource(R.string.eq_title),
                subtitle = stringResource(R.string.settings_eq_subtitle),
                onClick = { showEqualizer = true },
            )
        }
        item {
            SettingsRow(
                icon = Icons.Rounded.GraphicEq,
                title = stringResource(R.string.settings_quality),
                subtitle = stringResource(prefs.streamQuality.labelRes()),
                onClick = { showQualityDialog = true },
            )
        }
        item {
            SettingsRow(
                icon = Icons.Rounded.SwapHoriz,
                title = stringResource(R.string.settings_fade),
                subtitle = if (prefs.fadeSeconds == 0) {
                    stringResource(R.string.settings_fade_off)
                } else {
                    stringResource(R.string.settings_fade_seconds, prefs.fadeSeconds)
                },
                onClick = { showFadeDialog = true },
            )
        }
        item {
            SettingsRow(
                icon = Icons.Rounded.Notifications,
                title = stringResource(R.string.settings_notifications),
                subtitle = stringResource(R.string.settings_notifications_subtitle),
                onClick = {
                    try {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                        )
                    } catch (e: Exception) {
                        // No settings app to open.
                    }
                },
            )
        }

        // ---- Storage and privacy ----
        item { SectionHeader(title = stringResource(R.string.settings_storage)) }
        item {
            SettingsRow(
                icon = Icons.Rounded.History,
                title = stringResource(R.string.settings_clear_history),
                subtitle = stringResource(R.string.settings_clear_history_subtitle),
                onClick = { confirmClearHistory = true },
            )
        }
        item {
            SettingsRow(
                icon = Icons.Rounded.Image,
                title = stringResource(R.string.settings_clear_cache),
                subtitle = stringResource(
                    R.string.settings_clear_cache_subtitle,
                    Formatter.formatShortFileSize(context, cacheBytes),
                ),
                onClick = viewModel::clearImageCache,
            )
        }

        // ---- About ----
        item { SectionHeader(title = stringResource(R.string.settings_about)) }
        item {
            SettingsRow(
                icon = Icons.Rounded.Info,
                title = stringResource(R.string.app_name),
                subtitle = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
            )
        }
        item {
            SettingsRow(
                icon = Icons.Rounded.OpenInNew,
                title = stringResource(R.string.settings_jamendo),
                subtitle = stringResource(R.string.home_provider_credit),
                onClick = { onOpenUrl(JAMENDO_URL) },
            )
        }
        item {
            Text(
                text = stringResource(R.string.settings_libraries),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
            )
        }
        if (onOpenGallery != null) {
            item {
                SettingsRow(
                    icon = Icons.Rounded.Palette,
                    title = stringResource(R.string.settings_gallery),
                    subtitle = stringResource(R.string.settings_gallery_subtitle),
                    onClick = onOpenGallery,
                )
            }
        }
    }

    if (showQualityDialog) {
        QualityDialog(
            selected = prefs.streamQuality,
            onSelect = {
                viewModel.setStreamQuality(it)
                showQualityDialog = false
            },
            onDismiss = { showQualityDialog = false },
        )
    }

    if (showFadeDialog) {
        FadeDialog(
            seconds = prefs.fadeSeconds,
            onChange = themeViewModel::setFadeSeconds,
            onDismiss = { showFadeDialog = false },
        )
    }

    if (showEqualizer) {
        EqualizerSheet(viewModel = equalizerViewModel, onDismiss = { showEqualizer = false })
    }

    if (confirmClearHistory) {
        AlertDialog(
            onDismissRequest = { confirmClearHistory = false },
            title = { Text(stringResource(R.string.settings_clear_history_title)) },
            text = { Text(stringResource(R.string.settings_clear_history_message)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClearHistory = false
                    viewModel.clearSearchHistory()
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearHistory = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun FadeDialog(
    seconds: Int,
    onChange: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    // Keep the slider smooth while dragging and save only when the finger lifts.
    var value by remember(seconds) { mutableStateOf(seconds.toFloat()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_fade)) },
        text = {
            Column {
                Text(
                    text = if (value.toInt() == 0) {
                        stringResource(R.string.settings_fade_off)
                    } else {
                        stringResource(R.string.settings_fade_seconds, value.toInt())
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Slider(
                    value = value,
                    onValueChange = { value = it },
                    onValueChangeFinished = { onChange(value.toInt()) },
                    valueRange = 0f..MAX_FADE_SECONDS.toFloat(),
                    steps = MAX_FADE_SECONDS - 1,
                )
                Spacer(Modifier.height(Spacing.sm))
                Text(
                    text = stringResource(R.string.settings_fade_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_done)) }
        },
    )
}

@Composable
private fun QualityDialog(
    selected: StreamQuality,
    onSelect: (StreamQuality) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_quality)) },
        text = {
            Column {
                StreamQuality.entries.forEach { quality ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(quality) }
                            .padding(vertical = Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = quality == selected, onClick = { onSelect(quality) })
                        Column(modifier = Modifier.padding(start = Spacing.xs)) {
                            Text(
                                text = stringResource(quality.labelRes()),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(quality.detailRes()),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(Spacing.sm))
                Text(
                    text = stringResource(R.string.settings_quality_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

private fun StreamQuality.labelRes(): Int = when (this) {
    StreamQuality.DataSaver -> R.string.quality_data_saver
    StreamQuality.Standard -> R.string.quality_standard
    StreamQuality.Lossless -> R.string.quality_lossless
}

private fun StreamQuality.detailRes(): Int = when (this) {
    StreamQuality.DataSaver -> R.string.quality_data_saver_detail
    StreamQuality.Standard -> R.string.quality_standard_detail
    StreamQuality.Lossless -> R.string.quality_lossless_detail
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = Spacing.lg, vertical = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.width(Spacing.lg))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = Spacing.lg, vertical = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.width(Spacing.lg))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
