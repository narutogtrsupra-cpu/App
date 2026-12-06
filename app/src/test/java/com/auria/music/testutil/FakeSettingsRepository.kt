package com.auria.music.testutil

import com.auria.music.domain.model.AccountMode
import com.auria.music.domain.model.StreamQuality
import com.auria.music.domain.model.ThemeMode
import com.auria.music.domain.model.UserPreferences
import com.auria.music.domain.repository.MAX_FADE_SECONDS
import com.auria.music.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** In-memory settings for ViewModel tests. */
class FakeSettingsRepository(initial: UserPreferences = UserPreferences()) : SettingsRepository {
    val state = MutableStateFlow(initial)
    override val preferences: Flow<UserPreferences> = state

    override suspend fun setThemeMode(mode: ThemeMode) = state.update { it.copy(themeMode = mode) }
    override suspend fun setAmoled(enabled: Boolean) = state.update { it.copy(amoled = enabled) }
    override suspend fun setAccent(name: String) = state.update { it.copy(accentName = name) }
    override suspend fun setDynamicColor(enabled: Boolean) = state.update { it.copy(dynamicColor = enabled) }
    override suspend fun setArtworkColors(enabled: Boolean) = state.update { it.copy(artworkColors = enabled) }
    override suspend fun setFadeSeconds(seconds: Int) =
        state.update { it.copy(fadeSeconds = seconds.coerceIn(0, MAX_FADE_SECONDS)) }
    override suspend fun setAccountMode(mode: AccountMode) = state.update { it.copy(accountMode = mode) }
    override suspend fun setStreamQuality(quality: StreamQuality) = state.update { it.copy(streamQuality = quality) }
    override suspend fun completeOnboarding(accountMode: AccountMode) =
        state.update { it.copy(onboardingCompleted = true, accountMode = accountMode) }
}
