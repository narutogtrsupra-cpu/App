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
