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

For the cloud build, add the key as the repository secret `YOUTUBE_API_KEY`
(Settings > Secrets and variables > Actions). The workflow never prints it.

> **The repository is public and an API key compiled into an APK can be extracted.** Always restrict
> the key: API restriction = *YouTube Data API v3*, application restriction = Android apps with package
> `com.auria.music` and your release SHA-1 (see section 4). An unrestricted key can be copied and its
> quota used up by someone else.

Quota: the default is 10,000 units per day. One search costs about 101 units (so roughly 99 searches a
day). Since Phase 18 the search screen's **All** and **YouTube** tabs both search YouTube, once per
submitted search; the Songs, Artists, Albums and Playlists tabs never do. Repeating the same search
within 10 minutes is answered from memory and costs nothing. When the quota runs out the app says so and
recovers the next day. Jamendo keeps working throughout, as it is an independent source.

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

### Checklist for the signed release APK built in GitHub Actions (phone-only setup)

Google sign-in only works for the **signed release APK** (package `com.auria.music`). A debug APK built in
CI is signed with a throw-away key that changes every run, so no fingerprint can ever match it.

1. In the app: open the account panel (avatar, top right) and tap **Sign-in diagnostics**. It shows the
   package name, the **signing certificate SHA-1** of the APK you are running and the Cloud project
   number taken from your Web client ID. These are not secrets. The same SHA-1 is printed in the
   *Verify release signature* step of the GitHub Actions run.
2. In Google Cloud Console, in the **same project** as your Web client (the project number must match):
   Credentials > Create credentials > OAuth client ID > **Android**, package name `com.auria.music`,
   SHA-1 exactly as shown in the diagnostics. One client per package + SHA-1 pair.
3. Check the **Web application** client is the one whose ID is in `GOOGLE_WEB_CLIENT_ID`. An Android
   client ID in that secret is wrong: it must be the Web one.
4. OAuth consent screen: while the app is in Testing, your Google account must be listed under **Test
   users**.
5. If you use Google Play App Signing for a Play Store release, Google re-signs the app, so also register
   the *app signing key* SHA-1 shown in Play Console.
6. Wait a few minutes after creating or editing a client, then try again.

### What the app can and cannot tell you

Android's Credential Manager reports some Cloud setup problems (missing Android client for this package
and SHA-1, account not a test user) as a plain "cancelled", the same result as pressing back. The app
cannot read the real reason. It therefore separates what it can observe:

| Message | Meaning |
|---|---|
| "Sign-in cancelled" | You dismissed the sheet after it had been open for a while. |
| "Google closed the sign-in almost instantly ..." | The sheet closed within about 1.5 seconds. A person cannot do that, so this is very likely a setup problem. It is a heuristic, not proof. |
| "Google did not accept this app setup" | Google returned its developer-console error (code 28444). |
| "No Google account found" | The device has no usable Google account. |
| "No internet" | There was no validated connection. |
| "Not available on this device" | Google Play services / the credential provider is missing or too old. |

Nothing in these messages contains a token or a client ID.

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
| Sign-in sheet fails immediately / "cancelled" without you pressing anything | Android OAuth client missing or wrong package/SHA-1, or the Web client ID is wrong, or the account is not a test user. Compare the Sign-in diagnostics with Cloud Console. Wait a few minutes after creating clients. |
| "YouTube search is not set up" | `YOUTUBE_API_KEY` empty. Add the secret and run the build again. |
| "YouTube rejected the YOUTUBE_API_KEY" | The key was mistyped or deleted. |
| "YouTube Data API v3 is not enabled" | Enable it in the project that owns the key (section 1). |
| "This YouTube key is restricted ..." | The key's application restriction does not include package `com.auria.music` with the release SHA-1 (or you are on a debug build). |
| "YouTube search has reached its daily limit" | Quota (10,000 units/day) used up; resets daily. Jamendo results still show. |
| Player shows "Error 153" | The embed did not get a valid referrer. Send me the exact message. |
