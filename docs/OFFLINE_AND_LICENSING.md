# Offline music and licensing (Phase 11)

## What works offline
- **Music on the phone** (Library > On this device): played straight from the device's own files through
  Media3. No network is used. Liked songs and playlists made from these files also work offline.
- Liked songs and playlists made from Jamendo songs are listed offline, but playing them needs a connection.

## Why the app does not download Jamendo songs itself
Jamendo's API terms, clause 3.3 ([terms](https://devportal.jamendo.com/api_terms_of_use)): "Applications must
not be specifically designed to cache the content nor offering an offline access to the content." An in-app
download manager or cache of Jamendo audio would break that rule, so it is not built.

Instead, for songs whose artist allows downloads (`audiodownload_allowed`), the song menu shows
"Download from Jamendo (opens browser)". That opens Jamendo's own download link, and the user saves the file
like any download. After saving, "Scan again" in Library > On this device lists it, as a normal local file.
The download link is only known for songs seen in live results (Home, Search, Explore); songs opened from
Liked songs or a playlist do not have it.

## YouTube
YouTube content is never downloaded, cached or played in the background (official embedded player only).

## Lyrics (Phase 12)
Lyrics are read only from Jamendo's API (`tracks/?include=lyrics`), which carries text supplied by the
artists. The field's format is not documented, so the app accepts a plain text value only and otherwise
reports "no lyrics". Songs from other sources (files on the device) have no licensed lyrics service in the
app, so the lyrics sheet says so instead of guessing. No third-party lyrics database is used.

## Equalizer (Phase 12)
Built on Android's own audio effects (equalizer, bass boost, virtualizer, loudness enhancer) attached to
the player's audio session. It affects music Auria plays itself (Jamendo and device files). YouTube's embedded
player is separate and cannot be processed.
