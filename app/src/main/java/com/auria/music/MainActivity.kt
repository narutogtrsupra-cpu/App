package com.auria.music

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.auria.music.ui.screens.gallery.ComponentGalleryScreen
import com.auria.music.ui.theme.AccentColor
import com.auria.music.ui.theme.AuriaTheme
import com.auria.music.ui.theme.ThemeMode
import dagger.hilt.android.AndroidEntryPoint

/**
 * Phase 3 entry point: shows the component gallery with live theme controls.
 * Phase 4 adds the splash screen and onboarding; Phase 5 replaces this with the
 * navigation host, and Phase 13 reads the theme values from DataStore.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var themeMode by rememberSaveable { mutableStateOf(ThemeMode.Dark) }
            var amoled by rememberSaveable { mutableStateOf(true) }
            var accent by rememberSaveable { mutableStateOf(AccentColor.Violet) }

            AuriaTheme(themeMode = themeMode, amoled = amoled, accent = accent) {
                ComponentGalleryScreen(
                    themeMode = themeMode,
                    onThemeModeChange = { themeMode = it },
                    amoled = amoled,
                    onAmoledChange = { amoled = it },
                    accent = accent,
                    onAccentChange = { accent = it },
                )
            }
        }
    }
}
