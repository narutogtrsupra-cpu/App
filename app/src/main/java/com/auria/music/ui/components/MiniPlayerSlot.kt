package com.auria.music.ui.components

import androidx.compose.runtime.Composable

/**
 * Reserved position for the persistent mini-player: it sits directly above the bottom
 * navigation bar on every main screen. Phase 7 builds the mini-player UI and Phase 8
 * feeds it playback state; until a player exists there is nothing to show, so this
 * deliberately renders nothing and takes no space.
 */
@Composable
fun MiniPlayerSlot() {
    // Phase 7: render the mini-player here when a track is loaded.
}
