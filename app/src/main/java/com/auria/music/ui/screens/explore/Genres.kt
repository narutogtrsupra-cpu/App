package com.auria.music.ui.screens.explore

import androidx.compose.ui.graphics.Color

/**
 * A browsable genre. [tag] is the provider's tag used in the query, so it must stay lowercase
 * and exactly as the provider spells it. A genre with no tracks shows an empty state.
 */
data class Genre(val tag: String, val label: String, val color: Color)

object Genres {
    val all: List<Genre> = listOf(
        Genre("rock", "Rock", Color(0xFFE11D48)),
        Genre("pop", "Pop", Color(0xFFDB2777)),
        Genre("electronic", "Electronic", Color(0xFF7C3AED)),
        Genre("hiphop", "Hip-Hop", Color(0xFFEA580C)),
        Genre("jazz", "Jazz", Color(0xFFB45309)),
        Genre("classical", "Classical", Color(0xFF0F766E)),
        Genre("ambient", "Ambient", Color(0xFF2563EB)),
        Genre("lounge", "Lounge", Color(0xFF0891B2)),
        Genre("metal", "Metal", Color(0xFF475569)),
        Genre("folk", "Folk", Color(0xFF65A30D)),
        Genre("reggae", "Reggae", Color(0xFF16A34A)),
        Genre("blues", "Blues", Color(0xFF1D4ED8)),
        Genre("soundtrack", "Soundtrack", Color(0xFF9333EA)),
        Genre("country", "Country", Color(0xFFCA8A04)),
    )

    fun labelFor(tag: String): String =
        all.firstOrNull { it.tag == tag }?.label ?: tag.replaceFirstChar { it.uppercase() }
}
