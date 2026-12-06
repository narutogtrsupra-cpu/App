# Building, signing and testing the Auria release APK

**Status: none of these steps has been run by the author of this guide.** There is no APK, no signature and no test result yet. Every "expected" line below is what should happen, not something that was observed. If reality differs, trust reality and send the exact error.

Windows users: use `gradlew.bat` where the guide says `./gradlew`, and PowerShell or Command Prompt where it says "terminal". Mac and Linux: use Terminal.

## Part 0. What you need first (prerequisites)
1. **Android Studio**, recent enough for Android Gradle Plugin 9.5 (the README says Rabbit 2, 2026.2.2 or newer). Install it from developer.android.com/studio.
2. **Android SDK Platform 37.1** (the project compiles against API 37.1; Android Studio can download it when prompted) and the SDK Build-Tools: Android Studio > Settings > Languages & Frameworks > Android SDK > tick "Android 17 (API 37)" if it is listed under that name, plus "Android SDK Build-Tools", then Apply. Note the **Android SDK Location** shown at the top; you need it below.
3. **JDK 17.** Android Studio's bundled JDK is fine. `keytool` (used in Part 2) ships with it.
4. An **internet connection** for the first build (Gradle 9.6.0 and libraries download once).
5. Your **API keys** (see `docs/GOOGLE_SETUP.md` and `local.properties.example`):
   - `JAMENDO_CLIENT_ID` (the music catalog; without it Home and Search show "not configured")
   - `YOUTUBE_API_KEY` and `GOOGLE_WEB_CLIENT_ID` (optional; only for YouTube search and Google sign-in)
6. An **Android phone** (Android 8.0 / API 26 or newer) with a USB cable, or an emulator with Google Play for the sign-in test. A real phone is better for the screen-off playback test.

## Part 1. Get the code and check the project files
1. Get the latest code: `git pull` in your Auria folder (or clone https://github.com/narutogtrsupra-cpu/App). The latest Phase 16 commit is `a52001b` or newer.
2. Confirm these exist in the project root: `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`, `gradle/wrapper/gradle-wrapper.properties`. If `gradlew` is missing, your copy is older than Phase 16.
3. Mac/Linux only, if you get "permission denied" running `./gradlew`: run `chmod +x gradlew` once.
4. Open the folder in Android Studio and wait for **Gradle sync** to finish with no red errors. (The first sync downloads Gradle 9.6.0; this can take several minutes.)
5. Create or edit `local.properties` in the project root. It is git-ignored and must contain your SDK path and keys, for example:

       sdk.dir=C\:\\Users\\you\\AppData\\Local\\Android\\Sdk
       JAMENDO_CLIENT_ID=your_id
       YOUTUBE_API_KEY=your_key
       GOOGLE_WEB_CLIENT_ID=your_id.apps.googleusercontent.com

   Android Studio normally writes the `sdk.dir` line for you. **The keys are compiled into the app when you build**, so they must be in this file *before* Part 3. Changing them later needs a rebuild.

## Part 2. Run the tests first (recommended)
In the project folder terminal:

    ./gradlew testDebugUnitTest

Expected: `BUILD SUCCESSFUL`. Reports: `app/build/reports/tests/testDebugUnitTest/index.html`. With a phone or emulator connected (USB debugging on) you can also run `./gradlew connectedDebugAndroidTest`. If a test fails, stop and send me the failure text. These tests have never been run by me, so a failure may be a test bug, not an app bug.

## Part 3. Create your signing key (once)
A release APK must be signed. You make the key yourself; it never goes into git.
1. Open a terminal in the project root and run (Windows: use the full path to `keytool` inside Android Studio's `jbr\bin` folder if `keytool` is not found):

       keytool -genkeypair -v -keystore release-keystore.jks -alias auria -keyalg RSA -keysize 2048 -validity 10000

2. It asks for a keystore password, your name/organization details, and a key password. Write the passwords down in a password manager. Do not paste them in any chat.
3. **Back up `release-keystore.jks` and the passwords somewhere outside the project** (cloud drive, USB stick). If you lose them you cannot ship updates that install over this version.
4. Copy `keystore.properties.example` to `keystore.properties` and fill it in. Use forward slashes even on Windows:

       storeFile=release-keystore.jks
       storePassword=your keystore password
       keyAlias=auria
       keyPassword=your key password

5. `keystore.properties` and `*.jks` are in `.gitignore`. Run `git status` and confirm neither shows up. Never commit them.

If `keystore.properties` is missing or `storeFile` is empty, the release build is produced **unsigned** (see Part 4), and an unsigned APK cannot be installed.

## Part 4. Build the release APK
    ./gradlew assembleRelease

The first run is slow. Expected: `BUILD SUCCESSFUL`, and a file at:
- signed: `app/build/outputs/apk/release/app-release.apk`
- unsigned (no keystore.properties): `app/build/outputs/apk/release/app-release-unsigned.apk`

Two things can fail here that never ran in debug:
- **Lint "vital" checks** run automatically for release builds and stop the build on serious errors.
- **R8 shrinking** (`isMinifyEnabled = true`) can fail the build or break the app at runtime.

If the build fails, copy the **first error** from the terminal (or the Build tab in Android Studio) and send it. Keep `app/build/outputs/mapping/release/mapping.txt` from every build you distribute: it decodes crash stack traces.

For Google Play you want an app bundle instead: `./gradlew bundleRelease` (output `app/build/outputs/bundle/release/app-release.aab`).

## Part 5. Check the signature
`apksigner` is in `<Android SDK location>/build-tools/<version>/` (add that folder to PATH or type the full path):

    apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk

Expected: it prints `Verifies` and your certificate's SHA-256 / SHA-1. If it says the APK is not signed or the file is missing, you built the unsigned file: go back to Part 3. You can also print your key's fingerprints with:

    keytool -list -v -keystore release-keystore.jks -alias auria

The SHA-1 here must equal the one `apksigner` printed.

## Part 6. Register the release key with Google (only if you use sign-in or YouTube)
Release builds use package `com.auria.music` and your release key; debug builds use `com.auria.music.debug` and the debug key. Google treats them as different apps.
1. Google Cloud Console > Credentials > create an **Android** OAuth client: package `com.auria.music`, SHA-1 = your release SHA-1 from Part 5.
2. If you restricted the YouTube API key to Android apps, add package `com.auria.music` with the same SHA-1 there too.
3. If you later publish through **Google Play with Play App Signing**, Google re-signs the app with its own key. Also register the **App signing key SHA-1** shown in Play Console > Setup > App signing, or sign-in will fail for people who install from the Play Store.
4. Wait a few minutes after creating clients before testing.
5. While your consent screen is in Testing, only listed test users can sign in (see `docs/GOOGLE_SETUP.md`).

## Part 7. Install the APK on your phone
1. On the phone: Settings > About phone > tap **Build number** 7 times > Settings > Developer options > turn on **USB debugging**. Plug in the USB cable and accept the "Allow USB debugging" prompt.
2. In a terminal (`adb` is in `<Android SDK location>/platform-tools/`):

       adb devices                       # your phone should be listed as "device"
       adb install -r app/build/outputs/apk/release/app-release.apk

   Expected: `Success`. The release app installs **alongside** the debug app (different package names).
3. No USB? Copy the APK to the phone, open it in a file manager and allow "install unknown apps" for that file manager when asked.
4. "INSTALL_FAILED_UPDATE_INCOMPATIBLE" means an app with the same package but a different signing key is already installed: uninstall it first (this deletes its data).

## Part 8. Test the release build (fill this in yourself)
Run each check on the installed release app and write down pass or fail. Do not mark a step passed unless you saw it.

| # | Check | Result |
|---|---|---|
| 1 | App opens, splash then onboarding (first launch) or Home | |
| 2 | Home shows songs (needs JAMENDO_CLIENT_ID) | |
| 3 | Search finds songs; tapping plays | |
| 4 | Lock the screen: music keeps playing; notification and lock-screen controls work | |
| 5 | Headphones unplugged / Bluetooth: playback pauses or routes correctly | |
| 6 | Like a song, create a playlist, add songs, reopen the app: they are still there | |
| 7 | Library > Device: grant permission, local songs play | |
| 8 | Equalizer, bass boost, lyrics (lyrics may be missing for many tracks) | |
| 9 | Settings: stream quality, fade between songs (set 5 s, seek near the end), Material You colors (Android 12+), album art colors | |
| 10 | Sleep timer pauses playback | |
| 11 | Google sign-in works (needs Part 6) | |
| 12 | YouTube tab: a result plays in the embedded player | |
| 13 | Rotate the screen and background/foreground the app during playback: no crash | |
| 14 | Turn on airplane mode: friendly error, no crash | |

**If something works in debug but crashes in release**, it is most likely an R8 rule. Collect the log while it happens: `adb logcat -d > log.txt` right after the crash, and send me the lines around `FATAL EXCEPTION`.

## Part 9. Before you share or publish
- **Jamendo licence:** the catalog is Creative Commons, non-commercial. Do not charge, show ads, or sell this app with the catalog without a commercial licence from Jamendo. The app name must not contain "Jamendo". Keep the attribution links.
- **YouTube:** only the official embedded player is used, in the foreground. Read YouTube's API Services Terms and Google Play policies before a public release.
- **API keys are inside the APK** and can be extracted: restrict them in Google Cloud.
- A Play Store listing needs a privacy policy (Google sign-in, network use).
- Raise `versionCode` in `app/build.gradle.kts` for every upload.

## Known limits of this guide
- Gradle wrapper: `gradlew` and its jar were generated with Gradle 8.14.3 and are set to download Gradle 9.6.0 (`gradle-wrapper.properties`). You reported earlier phases building in Android Studio, which uses the same properties file, so this should resolve. Command-line `./gradlew` has not been run by me.
- The exact Android Studio menu names and the "Android 17 (API 37)" label may differ in your version.
- `proguard-rules.pro` has never been tested against a real release build.
