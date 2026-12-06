package com.auria.music

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auria.music.domain.model.UserPreferences
import com.auria.music.ui.AppViewModel
import com.auria.music.ui.navigation.AuriaNavHost
import com.auria.music.ui.theme.AccentColor
import com.auria.music.ui.theme.AuriaTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Single activity. The system splash stays on screen until saved settings are loaded, then
 * the Compose navigation host takes over (animated splash -> onboarding or main).
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val appViewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        splashScreen.setKeepOnScreenCondition { appViewModel.preferences.value == null }
        enableEdgeToEdge()

        setContent {
            val prefs by appViewModel.preferences.collectAsStateWithLifecycle()
            val current = prefs ?: UserPreferences()
            AuriaTheme(
                themeMode = current.themeMode,
                amoled = current.amoled,
                accent = AccentColor.fromName(current.accentName),
                dynamicColor = current.dynamicColor,
            ) {
                AuriaNavHost(appViewModel = appViewModel)
            }
        }
    }
}
