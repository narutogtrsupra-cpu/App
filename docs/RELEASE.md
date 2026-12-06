# Building a signed release APK

I could not build or sign anything for you: my environment has no Android SDK. These steps are for your machine. Nothing here has been run by me.

## 1. Create a release keystore (once)
Android Studio: Build > Generate Signed App Bundle / APK > Create new, or from a terminal:

    keytool -genkeypair -v -keystore release-keystore.jks -alias auria -keyalg RSA -keysize 2048 -validity 10000

**Back this file and its passwords up outside the repo.** If you lose it you can never update the app under the same signing identity (unless you use Play App Signing). `*.jks` and `keystore.properties` are git-ignored; never commit them.

## 2. Tell Gradle about it
Copy `keystore.properties.example` to `keystore.properties` and fill it in (`storeFile` is relative to the project root). Without this file, `assembleRelease` still works but produces an **unsigned** APK that cannot be installed.

## 3. Register the release certificate with Google (required for sign-in and the YouTube key)
Debug and release builds are signed by different keys and have different package names (`com.auria.music.debug` vs `com.auria.music`). Print the release SHA-1:

    keytool -list -v -keystore release-keystore.jks -alias auria

Then in Google Cloud Console (see `docs/GOOGLE_SETUP.md`):
- add an Android OAuth client for package `com.auria.music` with that SHA-1 (without it Google sign-in fails in release builds);
- add package `com.auria.music` and the SHA-1 to the YouTube API key's Android app restriction.

## 4. Build
    ./gradlew assembleRelease        # APK: app/build/outputs/apk/release/app-release.apk
    ./gradlew bundleRelease          # AAB for Google Play

The Gradle wrapper (`gradlew`) is now committed. The wrapper downloads Gradle 9.6.0 on first use.

## 5. Verify the signature
    apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
(`apksigner` is in `<Android SDK>/build-tools/<version>/`.)

## 6. Test the release build on a real device (R8 is only active here)
Install it and go through: onboarding, Home loads, search, play a song with the screen off, notification controls, like and playlists, local music permission, equalizer, lyrics, settings (fade, colors), Google sign-in, a YouTube result. If something works in debug but crashes in release, it is almost certainly an R8 rule: send me the stack trace. `proguard-rules.pro` has not been tested against a real release build.

## Before publishing
- **Jamendo licence:** the catalog is Creative Commons, non-commercial. Do not charge, show ads, or sell the app with this catalog without a commercial licence from Jamendo. The app name must not contain "Jamendo". Keep the attribution links.
- **YouTube:** only the official embedded player is used, in the foreground. Review YouTube's API Services Terms and the Google Play policies before a public release; the Data API has a daily quota.
- **API keys** are compiled into the APK: restrict them in Google Cloud as above.
- Play Store listing needs a privacy policy (the app uses Google sign-in and network requests).
- Bump `versionCode` for every upload.
