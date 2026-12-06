package com.auria.music.ui.theme

import com.auria.music.domain.model.ThemeMode
import com.auria.music.testutil.FakeSettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ThemeSettingsViewModelTest {

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun settingsActionsReachTheRepository() = runTest {
        val repo = FakeSettingsRepository()
        val vm = ThemeSettingsViewModel(repo)
        // The state is shared with WhileSubscribed, so something must be collecting it. An unconfined
        // dispatcher makes the collection start immediately instead of waiting for the test to yield.
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.preferences.collect() }

        vm.setThemeMode(ThemeMode.Light)
        vm.setAmoled(false)
        vm.setAccent(AccentColor.Rose)
        vm.setDynamicColor(true)
        vm.setArtworkColors(false)
        vm.setFadeSeconds(4)

        val prefs = vm.preferences.value
        assertEquals(ThemeMode.Light, prefs.themeMode)
        assertEquals(false, prefs.amoled)
        assertEquals("Rose", prefs.accentName)
        assertTrue(prefs.dynamicColor)
        assertEquals(false, prefs.artworkColors)
        assertEquals(4, prefs.fadeSeconds)
    }

    @Test fun accentLookupFallsBackToViolet() {
        assertEquals(AccentColor.Ocean, AccentColor.fromName("Ocean"))
        assertEquals(AccentColor.Violet, AccentColor.fromName("does-not-exist"))
    }
}
