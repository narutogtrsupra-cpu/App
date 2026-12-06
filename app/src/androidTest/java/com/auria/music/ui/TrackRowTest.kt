package com.auria.music.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.auria.music.ui.components.TrackRow
import com.auria.music.ui.theme.AuriaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class TrackRowTest {

    @get:Rule val compose = createComposeRule()

    @Test fun showsTitleAndArtistAndReportsClicks() {
        var clicks = 0
        compose.setContent {
            AuriaTheme {
                TrackRow(title = "Blue Hour", artist = "The Band", artworkUrl = null, onClick = { clicks++ })
            }
        }
        compose.onNodeWithText("The Band").assertExists()
        compose.onNodeWithText("Blue Hour").performClick()
        assertEquals(1, clicks)
    }
}
