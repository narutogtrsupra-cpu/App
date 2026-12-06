package com.auria.music.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.auria.music.domain.model.AccountMode
import com.auria.music.domain.model.StreamQuality
import com.auria.music.domain.model.ThemeMode
import com.auria.music.domain.model.UserPreferences
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SettingsRepositoryImplTest {

    @get:Rule val folder = TemporaryFolder()

    private fun TestScope.store(): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(scope = backgroundScope) { File(folder.root, "test.preferences_pb") }

    @Test fun emptyStoreGivesDefaults() = runTest {
        assertEquals(UserPreferences(), SettingsRepositoryImpl(store()).preferences.first())
    }

    @Test fun valuesRoundTrip() = runTest {
        val repo = SettingsRepositoryImpl(store())
        repo.setThemeMode(ThemeMode.Light)
        repo.setAmoled(false)
        repo.setAccent("Rose")
        repo.setStreamQuality(StreamQuality.Lossless)
        repo.setDynamicColor(true)
        repo.setArtworkColors(false)
        repo.setFadeSeconds(6)
        repo.completeOnboarding(AccountMode.Guest)

        assertEquals(
            UserPreferences(
                themeMode = ThemeMode.Light,
                amoled = false,
                accentName = "Rose",
                onboardingCompleted = true,
                accountMode = AccountMode.Guest,
                streamQuality = StreamQuality.Lossless,
                dynamicColor = true,
                artworkColors = false,
                fadeSeconds = 6,
            ),
            repo.preferences.first(),
        )
    }

    @Test fun fadeSecondsAreClamped() = runTest {
        val repo = SettingsRepositoryImpl(store())
        repo.setFadeSeconds(500)
        assertEquals(12, repo.preferences.first().fadeSeconds)
        repo.setFadeSeconds(-3)
        assertEquals(0, repo.preferences.first().fadeSeconds)
    }

    @Test fun unknownStoredEnumNamesFallBackToDefaults() = runTest {
        val store = store()
        store.edit {
            it[stringPreferencesKey("theme_mode")] = "Neon"
            it[stringPreferencesKey("stream_quality")] = "Ultra"
        }
        val prefs = SettingsRepositoryImpl(store).preferences.first()
        assertEquals(UserPreferences().themeMode, prefs.themeMode)
        assertEquals(StreamQuality.Standard, prefs.streamQuality)
        assertTrue(prefs.fadeSeconds in 0..12)
    }
}
