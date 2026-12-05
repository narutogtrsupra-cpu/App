package com.auria.music.ui.screens.gallery

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auria.music.ui.theme.AccentColor
import com.auria.music.ui.theme.ThemeSettingsViewModel

/**
 * Connects the stateless gallery to persisted settings. This is the temporary "Main"
 * destination until Phase 5 replaces it with the real navigation shell and Home screen.
 */
@Composable
fun ComponentGalleryRoute(
    viewModel: ThemeSettingsViewModel = hiltViewModel(),
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    ComponentGalleryScreen(
        themeMode = prefs.themeMode,
        onThemeModeChange = viewModel::setThemeMode,
        amoled = prefs.amoled,
        onAmoledChange = viewModel::setAmoled,
        accent = AccentColor.fromName(prefs.accentName),
        onAccentChange = viewModel::setAccent,
    )
}
