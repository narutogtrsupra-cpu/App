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
    /** Use the wallpaper-based Material You palette (Android 12+ only; ignored on older versions). */
    val dynamicColor: Boolean = false,
    /** Tint the full player with colors taken from the album art. */
    val artworkColors: Boolean = true,
    /** Length of the fade out/in between songs in seconds; 0 turns it off. */
    val fadeSeconds: Int = 0,
)
