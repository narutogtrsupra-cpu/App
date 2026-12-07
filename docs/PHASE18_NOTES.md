# Phase 18: Music discovery upgrade and Google sign-in repair

## 1. Findings before the change

- **Catalogue.** Jamendo only hosts Creative Commons music, so popular commercial songs are not in it. This
  is a property of the source, not a bug. Jamendo stays as an independent source.
- **Release signing.** The CI release APK is signed; its certificate SHA-1 is printed by the workflow.
- **Secrets.** `JAMENDO_CLIENT_ID` and `GOOGLE_WEB_CLIENT_ID` were set; `YOUTUBE_API_KEY` was not.
- **Google "Sign-in cancelled".** The exact cause cannot be confirmed from the repository or CI: Credential
  Manager reports several Cloud setup problems as a cancellation. The most likely causes are a missing Android
  OAuth client for `com.auria.music` + the release SHA-1, or an account that is not a test user. The code
  itself already used the Web client ID as the server client ID, which is correct.
- **This has not been tested against the real OAuth configuration.** Google sign-in must not be considered
  working until you have registered the Android client and tried it on a device.

## 2. What changed

### Discovery
- **All** is now the default search tab. It shows a YouTube section and a Jamendo section, each labelled
  with its source, each with its own loading, empty and error state, and "See all" to the full tab.
  The two catalogues have no shared ranking, so they are deliberately not merged into one list.
- YouTube search: `regionCode` is sent; results that are not embeddable, not public, still processing or
  blocked/not allowed in the device region are dropped before display (`isPlayableIn`).
- Channel names such as "Artist - Topic" show as "Artist". Titles and thumbnails come straight from the API.
- A 10-minute in-memory cache (20 searches) avoids repeating the 101-unit cost of the same search.
- Error classification from the response body: quota, invalid key, restricted key, API not enabled,
  other. Each has its own message and none includes the key.
- The player dialog reports a failed page load and keeps the **Open in YouTube** fallback.
- Playback is unchanged: official embedded player, foreground only. YouTube items are not in the queue,
  favourites or background playback.

### Google sign-in
- Failures are classified (`classifySignInFailure`): real cancel, quick cancel (likely setup problem, under
  1.5 s), setup error 28444, no account, no internet, provider unavailable, interrupted, other.
- An offline pre-check returns "no internet" instead of a misleading cancel.
- **Sign-in diagnostics** in the account panel shows package name, signing SHA-1, Web client ID set or not,
  Cloud project number and build type, so they can be compared with Cloud Console.
- Guest mode is unchanged.

## 3. Tests added
`YouTubeErrorsTest`, `YouTubeAvailabilityTest` (availability, channel cleanup, cache), `SignInFailuresTest`
(classification, fingerprint format, project number). Run by the existing CI `Unit tests` step.

## 4. What you must do
1. Add the secret `YOUTUBE_API_KEY` and restrict the key (see `docs/GOOGLE_SETUP.md`).
2. Register the Android OAuth client with the SHA-1 shown in Sign-in diagnostics.
3. Run the workflow with *build_release*, install the signed APK and test sign-in.

No signing files, keys or secrets were added to the repository or changed, and the release signing workflow
is untouched.

---

# Phase 18.1: YouTube connection state and player screen

There is no separate technical-audit file in the repository (the earlier audit was delivered in the
conversation), so the findings are recorded here.

## Bug 1: "Could not connect" after Google reported success

**Root cause (from the code).** `AuthViewModel.loadChannel` ran the optional YouTube channel lookup right after
Google granted access and mapped *every* failure of that lookup to one message, "Could not connect YouTube".
Nothing about the successful authorization was saved first, so authorization success and an optional API call were
treated as one operation. Any lookup failure (YouTube Data API not enabled, a key restriction, an HTTP 401/403, no
network) therefore looked like a failed connection, and the real reason was discarded.
In addition the channel call also sent the app's API key even though the user's OAuth token already authorizes it,
so a missing, wrong or restricted key could break a call that does not need a key.

**What I could not determine from here:** which of those lookup failures happened on your phone. The new
behaviour shows the specific reason instead of hiding it.

**Fix.**
- `YouTubeConnectionManager` (new, UI-free): authorization success is saved first (`markYouTubeAuthorized`); the
  channel lookup is a separate step. A failed lookup leaves the connection **Connected** with a saved problem
  (no internet, API not enabled, key problem, quota, other) and a Retry button.
- Only a rejected token (401: expired or revoked) or a missing permission (403 insufficient scope) clears the
  connection, with its own message asking to connect again.
- `classifyYouTubeError` now also recognises `Unauthorized` and `PermissionDenied`.
- Requests that carry an OAuth `Authorization` header no longer add the API key.
- Network errors while asking Google for access are reported as "no internet", not a generic failure.
- State is persisted (`youtube_authorized`, optional channel name/photo, optional problem name) and rebuilt on
  restart by `Preferences.toYouTubeConnection()`. Access tokens, refresh tokens and API keys are never stored or
  logged; the token is used for one request in memory.
- The account panel shows: Connect, "Connecting..." progress, Connected (channel or "YouTube connected"), a
  problem line with Retry, "Checking YouTube..." progress, and Disconnect.

## Bug 2: tiny YouTube window

**Root cause.** `YouTubePlayerDialog` was a small dialog containing only a bare embed in a WebView: a title and an
"Open in YouTube" link, no channel, thumbnail, loading state, error state or expand control. Errors the player
reports (removed, private, region-blocked) were invisible because the page was loaded as a plain embed URL, so
the app could not hear the player.

**Fix.** The player now uses YouTube's official **IFrame Player API** (documented, supported) in a full-width 16:9
area, with Auria's own: heading, thumbnail while loading, spinner, title and channel, an expand/shrink toggle
(the dialog fills the screen), and Open in YouTube. The player's own controls are YouTube's. The IFrame API's
error codes are mapped (2 invalid, 5 player error, 100 unavailable/private/removed, 101/150 embedding or region
restriction, 153 missing referrer) to clear messages; retry is offered where it can help; a 20-second timeout and
page-load failure are handled. The screen states that the video is not part of the Auria queue and stops when you
leave the app, so it is never presented as local/Jamendo playback. No streams are extracted, no ads are bypassed
and no unofficial API is used. The native YouTube fullscreen button is turned off (`fs=0`) because Auria's expand
control replaces it.

## Files changed
`domain/common/Outcome.kt`, `domain/model/Account.kt`, `domain/repository/AccountRepository.kt`,
`domain/youtube/YouTubeConnectionManager.kt` (new), `data/account/AccountRepositoryImpl.kt`,
`data/remote/youtube/YouTubeErrors.kt`, `di/NetworkModule.kt`, `ui/account/{AuthViewModel,AuthMessages,AccountSheet}.kt`,
`ui/common/ErrorText.kt`, `ui/navigation/MainScreen.kt`, `ui/youtube/YouTubePlayerDialog.kt`,
`ui/youtube/YouTubePlayerState.kt` (new), `res/values/strings.xml`.
Not touched: OAuth client IDs, release keystore and signing config, package name, Jamendo playback.

## Tests
New: `YouTubeConnectionManagerTest` (authorize then restore after restart, lookup failure after successful
authorization, revoked/expired, missing permission, declined consent, retry, disconnect, old saved state),
`YouTubePlayerStateTest` (loading, ready, error codes, unavailable, timeout, retry, HTML safety),
extra cases in `YouTubeErrorsTest`. Results are the GitHub Actions run for the commit reported in the final
message.

## Remaining limitations (need a real device)
- Whether the YouTube Data API is enabled for your Cloud project, and why the lookup failed on your phone, can
  only be seen by connecting again: the panel now names the reason.
- The IFrame Player inside a WebView with the app package as base URL is the documented approach, but only a real
  device shows whether a given video plays, including error 153 behaviour and ads.
- Expand makes the dialog full-screen; it does not rotate the screen to landscape.
- YouTube items are still not in the queue, favourites or background playback (by design and by YouTube's terms).
