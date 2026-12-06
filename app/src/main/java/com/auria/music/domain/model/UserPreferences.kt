package com.auria.music.domain.model

/**
 * App-wide preferences stored in DataStore. Phase 13 adds playback and storage
 * preferences to this class.
 *
 * [accentName] is the name of a UI accent preset (see ui.theme.AccentColor). It is a
 * String so the domain layer does not depend on Compose types.
 */
data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.Dark,
    val amoled: Boolean = true,
    val accentName: String = "Violet",
    val onboardingCompleted: Boolean = false,
    val accountMode: AccountMode = AccountMode.None,
    val streamQuality: StreamQuality = StreamQuality.Standard,
)
