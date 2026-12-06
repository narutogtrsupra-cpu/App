package com.auria.music.ui.theme

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auria.music.domain.model.ThemeMode
import com.auria.music.domain.model.UserPreferences
import com.auria.music.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Reads and changes the appearance settings. Used by onboarding now and by Settings in Phase 13. */
@HiltViewModel
class ThemeSettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = settingsRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setAmoled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAmoled(enabled) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setDynamicColor(enabled) }
    }

    fun setArtworkColors(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setArtworkColors(enabled) }
    }

    fun setFadeSeconds(seconds: Int) {
        viewModelScope.launch { settingsRepository.setFadeSeconds(seconds) }
    }

    fun setAccent(accent: AccentColor) {
        viewModelScope.launch { settingsRepository.setAccent(accent.name) }
    }
}
