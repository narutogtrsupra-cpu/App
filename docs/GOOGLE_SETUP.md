# Google sign-in and YouTube setup (Phase 9)

> Building in GitHub Actions from a phone? Put the same keys in repository **secrets** instead of `local.properties`. See `docs/CLOUD_BUILD.md`, which also explains why a cloud **debug** APK cannot use Google sign-in (its signing key changes every run) and the **release** APK can.

Everything here is optional. Without these keys the app still runs: Google sign-in and YouTube search
show a clear "not set up" message instead of failing.

## What each key does

| Key in `local.properties` | Used for |
|---|---|
| `GOOGLE_WEB_CLIENT_ID` | Google sign-in (Credential Manager). It is the **Web** OAuth client ID. |
| `YOUTUBE_API_KEY` | YouTube search (YouTube Data API v3). |

Signing in also needs an **Android** OAuth client in the same Google Cloud project. Its ID is not
copied anywhere: Google matches it automatically by package name and signing-key fingerprint.

## 1. Create the project and enable the API

1. Go to https://console.cloud.google.com and create a project (e.g. "Auria").
2. APIs & Services > Library > search **YouTube Data API v3** > Enable.

## 2. API key (YouTube search)

1. APIs & Services > Credentials > Create credentials > **API key**.
2. Put it in `local.properties`: `YOUTUBE_API_KEY=...`
3. Recommended: edit the key, set *API restrictions* to "YouTube Data API v3". You can also set
   *Application restrictions* to Android apps (package `com.auria.music.debug` plus your debug SHA-1;
   the app already sends the package name and fingerprint headers Google needs for this).

Quota: the default is 10,000 units per day. One search costs about 101 units (so roughly 99 searches a
day). The app only searches YouTube when you open the YouTube tab of a search, never in the background.
When the quota runs out the app says so and recovers the next day.

## 3. OAuth consent screen

1. APIs & Services > OAuth consent screen (Google Auth Platform > Branding / Audience in newer consoles).
2. User type **External**, fill in app name and your email.
3. Add the scope `.../auth/youtube.readonly` (sensitive scope).
4. While the app is in **Testing**, only accounts listed under **Test users** can sign in. Add your
   own Google account. Up to 100 test users are allowed. Test-mode authorizations expire after 7 days,
   so you may be asked to connect YouTube again.
5. To let anyone sign in, you must publish the app, and because `youtube.readonly` is a sensitive scope
   Google requires app verification first (privacy policy, a demo video, etc.). Not needed for development.

## 4. OAuth clients

Get your debug SHA-1 in Android Studio: Gradle panel > app > Tasks > android > **signingReport**
(or `./gradlew signingReport`), and copy the SHA-1 of the `debug` variant.

1. Credentials > Create credentials > OAuth client ID > **Android**
   - Package name: `com.auria.music.debug` (debug builds) 
   - SHA-1: your debug fingerprint
   - Create a second Android client with package `com.auria.music` and your *release* SHA-1 when you
     build the release APK (Phase 16). Create one client per package + fingerprint pair.
2. Credentials > Create credentials > OAuth client ID > **Web application**. No redirect URIs needed.
   Copy its **Client ID** into `local.properties`: `GOOGLE_WEB_CLIENT_ID=...apps.googleusercontent.com`

Then rebuild (Build > Rebuild Project) because the keys are compiled into `BuildConfig`.

## What the app does and does not do

- Sign-in shows your name and photo. Nothing is sent to any Auria server; there is none.
- Saved on the device: email, name, photo URL, YouTube channel title. No tokens are saved. The
  one-hour YouTube access token lives only in memory and is requested again when needed.
- "Connect YouTube" asks for **read-only** access and shows your channel name. To revoke access
  completely: https://myaccount.google.com/permissions
- Google sign-in does **not** give YouTube Music Premium features such as ad-free or background play,
  and no such feature is claimed or faked.
- YouTube videos play **only in YouTube's official embedded player**, in the foreground. The app does
  not extract streams, and YouTube audio does not go through Auria's player, equalizer, download or
  notification. The dialog closes when the app leaves the screen.
- Only videos the owner allows to be embedded are listed. A few may still refuse to play; the dialog
  has an "Open in YouTube" button for those.

## Common problems

| Symptom | Likely cause |
|---|---|
| "No Google account found" | No Google account on the device/emulator. Use an emulator image with Google Play and sign in. |
| Sign-in sheet fails immediately / "Failed" | Android OAuth client missing or wrong package/SHA-1, or the Web client ID is wrong, or the account is not a test user. Wait a few minutes after creating clients. |
| "YouTube search is not set up" | `YOUTUBE_API_KEY` empty. Rebuild after editing `local.properties`. |
| YouTube list shows a generic service error | API not enabled, or key restrictions do not match. Check the Logcat/Cloud Console API metrics. |
| Player shows "Error 153" | The embed did not get a valid referrer. Send me the exact message. |
