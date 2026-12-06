# Phase 14: dynamic colors, fade between songs, polish

## What was added
- **Material You colors** (Settings > Appearance). Uses the wallpaper palette on Android 12 (API 31) and newer. The switch is hidden on older versions. Off by default, so the brand accent is unchanged. "Pure black background" still applies in dark mode.
- **Album art colors** (Settings > Appearance, on by default). The full player background is tinted with a color taken from the current album art (Palette on a 96 px copy, analysed off the main thread, cached per URL, animated over 600 ms). Falls back to the theme accent when the image cannot be loaded.
- **Fade between songs** (Settings > Playback, 0 to 12 seconds, off by default). `FadeController` in `PlaybackService` sets the player volume from the playback position. It fades the end of a song out and the next song in.
- Detail screens (genre, playlist) slide in slightly while fading; back reverses it.

## What this is not
- It is **not an overlapping crossfade**. The app uses a single ExoPlayer, so two songs are never audible at once. A real overlap needs a second player and gapless handover logic. The setting and its dialog say "fade", not "crossfade".
- Songs with unknown length (live streams) are not faded.
- YouTube results (embedded player) are not affected by any of these settings.

## Performance review (read, not measured)
- Lazy lists already use stable keys, artwork is a single `AsyncImage` with a placeholder underneath, press feedback runs in the graphics layer, and player position is passed as `State` so the seek bar does not recompose its parents. I changed none of these.
- No baseline profile was generated: that needs a device or emulator run. It is a good Phase 16 task.
- `Media3PlayerController.publish()` rebuilds the whole queue (up to 500 items) on each player event. This is not per tick, so it is acceptable, but it is the first place to look if long queues feel slow.

## Test steps
1. Settings > Appearance: turn on Material You colors (Android 12+). The whole app should adopt your wallpaper colors. Change wallpaper and reopen the app.
2. Play songs with different artwork. The full player's top gradient should change color with each song. Turn "Album art colors" off: it returns to the theme accent.
3. Settings > Playback > Fade between songs: set 5 seconds. Seek close to the end of a song: the volume should fall over the last 5 seconds, and the next song should start quietly and rise. Set Off: volume is full again immediately.
4. Open an Explore genre and a playlist: the screen slides in; back slides out.

## Not verified
Nothing here has been compiled or run in my environment (no Android SDK). `coil3.toBitmap` and the Material3 dynamic scheme APIs are used from memory of their signatures and need your build to confirm.
