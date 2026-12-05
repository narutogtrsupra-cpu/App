package com.auria.music.ui.theme

import androidx.compose.ui.graphics.Color

/** Raw brand colors. UI code should read colors from MaterialTheme, not from here. */
object AuriaPalette {
    val Black = Color(0xFF000000)
    val Charcoal = Color(0xFF121214)

    val OnDark = Color(0xFFF4F4F6)
    val OnDarkVariant = Color(0xFFA1A1AA)

    val LightBackground = Color(0xFFFAFAFC)
    val OnLight = Color(0xFF18181B)
    val OnLightVariant = Color(0xFF52525B)

    val ErrorDark = Color(0xFFF87171)
    val ErrorLight = Color(0xFFDC2626)
}

/**
 * Selectable accent colors (Settings, Phase 13). Each accent is a gradient pair:
 * [primary] drives buttons, sliders and highlights; [secondary] is the gradient end.
 * The enum name is what gets persisted in DataStore.
 */
enum class AccentColor(val label: String, val primary: Color, val secondary: Color) {
    Violet("Violet", Color(0xFF8B5CF6), Color(0xFF22D3EE)),
    Ocean("Ocean", Color(0xFF3B82F6), Color(0xFF22D3EE)),
    Rose("Rose", Color(0xFFF43F5E), Color(0xFFFB923C)),
    Sunset("Sunset", Color(0xFFF59E0B), Color(0xFFF43F5E)),
    Emerald("Emerald", Color(0xFF10B981), Color(0xFF22D3EE)),
    Orchid("Orchid", Color(0xFFD946EF), Color(0xFF8B5CF6));

    companion object {
        /** Maps a stored preset name back to an accent; unknown names fall back to Violet. */
        fun fromName(name: String): AccentColor = entries.firstOrNull { it.name == name } ?: Violet
    }
}
