package com.auria.music.ui.screens.onboarding

import androidx.lifecycle.ViewModel
import com.auria.music.domain.model.AccountMode
import com.auria.music.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    /**
     * Saves that onboarding is done. It is a suspend function on purpose: the screen waits
     * for the write to finish before navigating, because this ViewModel is cleared (and its
     * scope cancelled) as soon as the onboarding screen leaves the back stack.
     */
    suspend fun finish(accountMode: AccountMode) {
        settingsRepository.completeOnboarding(accountMode)
    }
}
