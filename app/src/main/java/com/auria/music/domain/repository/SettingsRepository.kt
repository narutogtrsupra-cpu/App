package com.auria.music.domain.repository

import com.auria.music.domain.model.AccountMode
import com.auria.music.domain.model.StreamQuality
import com.auria.music.domain.model.ThemeMode
import com.auria.music.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    /** Emits the current preferences and every later change. Never throws for I/O errors. */
    val preferences: Flow<UserPreferences>

    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setAmoled(enabled: Boolean)
    suspend fun setAccent(name: String)

    suspend fun setDynamicColor(enabled: Boolean)
    suspend fun setArtworkColors(enabled: Boolean)

    /** 0 turns the fade between songs off; values are clamped to 0..[MAX_FADE_SECONDS]. */
    suspend fun setFadeSeconds(seconds: Int)

    suspend fun setAccountMode(mode: AccountMode)

    /** Applies to songs loaded from the catalog from now on; songs already in a queue keep their quality. */
    suspend fun setStreamQuality(quality: StreamQuality)

    /** Marks onboarding as done and records how the user chose to continue. */
    suspend fun completeOnboarding(accountMode: AccountMode)
}

const val MAX_FADE_SECONDS = 12
