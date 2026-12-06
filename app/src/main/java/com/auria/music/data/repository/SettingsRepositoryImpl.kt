package com.auria.music.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.auria.music.domain.model.AccountMode
import com.auria.music.domain.model.StreamQuality
import com.auria.music.domain.model.ThemeMode
import com.auria.music.domain.model.UserPreferences
import com.auria.music.domain.repository.MAX_FADE_SECONDS
import com.auria.music.domain.repository.SettingsRepository
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    override val preferences: Flow<UserPreferences> = dataStore.data
        .catch { error ->
            // A corrupted or unreadable file must not crash the app: fall back to defaults.
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { it.toUserPreferences() }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.name }
    }

    override suspend fun setAmoled(enabled: Boolean) {
        dataStore.edit { it[AMOLED] = enabled }
    }

    override suspend fun setAccent(name: String) {
        dataStore.edit { it[ACCENT] = name }
    }

    override suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { it[DYNAMIC_COLOR] = enabled }
    }

    override suspend fun setArtworkColors(enabled: Boolean) {
        dataStore.edit { it[ARTWORK_COLORS] = enabled }
    }

    override suspend fun setFadeSeconds(seconds: Int) {
        dataStore.edit { it[FADE_SECONDS] = seconds.coerceIn(0, MAX_FADE_SECONDS) }
    }

    override suspend fun setAccountMode(mode: AccountMode) {
        dataStore.edit { it[ACCOUNT_MODE] = mode.name }
    }

    override suspend fun setStreamQuality(quality: StreamQuality) {
        dataStore.edit { it[STREAM_QUALITY] = quality.name }
    }

    override suspend fun completeOnboarding(accountMode: AccountMode) {
        dataStore.edit {
            it[ONBOARDING_DONE] = true
            it[ACCOUNT_MODE] = accountMode.name
        }
    }

    private fun Preferences.toUserPreferences(): UserPreferences {
        val defaults = UserPreferences()
        return UserPreferences(
            themeMode = enumOrDefault(this[THEME_MODE], defaults.themeMode),
            amoled = this[AMOLED] ?: defaults.amoled,
            accentName = this[ACCENT] ?: defaults.accentName,
            onboardingCompleted = this[ONBOARDING_DONE] ?: defaults.onboardingCompleted,
            accountMode = enumOrDefault(this[ACCOUNT_MODE], defaults.accountMode),
            streamQuality = enumOrDefault(this[STREAM_QUALITY], defaults.streamQuality),
            dynamicColor = this[DYNAMIC_COLOR] ?: defaults.dynamicColor,
            artworkColors = this[ARTWORK_COLORS] ?: defaults.artworkColors,
            fadeSeconds = (this[FADE_SECONDS] ?: defaults.fadeSeconds).coerceIn(0, MAX_FADE_SECONDS),
        )
    }

    private companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AMOLED = booleanPreferencesKey("amoled")
        val ACCENT = stringPreferencesKey("accent")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val ACCOUNT_MODE = stringPreferencesKey("account_mode")
        val STREAM_QUALITY = stringPreferencesKey("stream_quality")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val ARTWORK_COLORS = booleanPreferencesKey("artwork_colors")
        val FADE_SECONDS = intPreferencesKey("fade_seconds")
    }
}

private inline fun <reified E : Enum<E>> enumOrDefault(name: String?, default: E): E =
    enumValues<E>().firstOrNull { it.name == name } ?: default
