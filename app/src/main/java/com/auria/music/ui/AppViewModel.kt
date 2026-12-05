package com.auria.music.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auria.music.domain.model.UserPreferences
import com.auria.music.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/**
 * Activity-level state. [preferences] is null only while DataStore is being read at
 * startup; the system splash screen stays up until it becomes non-null.
 */
@HiltViewModel
class AppViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
) : ViewModel() {

    val preferences: StateFlow<UserPreferences?> = settingsRepository.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
}
