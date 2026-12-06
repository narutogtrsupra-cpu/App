# Building Auria in the cloud (GitHub Actions), from a phone

The workflow file is `.github/workflows/android-build.yml`. It runs on GitHub's Ubuntu servers, so you need no computer.

**Status (what has actually been observed):** GitHub Actions run #47687095616 on commit `f843fc9` finished with a green result. In that run: the 27 unit tests passed, the debug APK built (about 27.7 MB), `apksigner verify` reported `Verifies` with the throw-away Android Debug key, the debug APK was uploaded as an artifact, and the release build (R8 and lint vital) compiled. The release APK in that run was **unsigned and not uploaded**, because no signing secrets exist yet. **No signed release APK has been produced or verified yet**, and **no APK has been installed or run on a device by me.**

The first runs failed and exposed real problems that are now fixed: Compose 1.13 needs `compileSdk` 37.1 or newer, the Room schema export argument was wrong (`room.schemaLocation`), a Kotlin compile error in `LocalMusicRepositoryImpl`, a malformed string resource, and one broken unit test. Earlier "it works" reports from local builds did not catch these, so treat the cloud run as the authority.

## What the workflow does
1. Installs JDK 17 and Android SDK Platform 37; caches Gradle (and checks the Gradle wrapper jar is genuine).
2. Runs the unit tests: `./gradlew testDebugUnitTest`.
3. Builds the **debug APK**: `./gradlew assembleDebug`, verifies its signature with `apksigner`, and uploads it as **auria-debug-apk**.
4. Builds the **release APK**: `./gradlew assembleRelease` (this runs R8 shrinking and lint, which the debug build does not).
   - If all four signing secrets exist, the APK is signed with your key, its signature is verified and compared with your keystore, and it is uploaded as **auria-release-apk** (plus **auria-release-mapping**).
   - If the secrets are missing, the release is built **unsigned** just to check that it compiles, and is **not** uploaded (an unsigned APK cannot be installed).
5. Deletes the keystore and key files from the runner at the end.

The summary at the bottom of each run states whether signature verification passed. An APK is only called signed there if `apksigner verify` succeeded.

Not run in the cloud: the instrumented tests (`connectedDebugAndroidTest`), because they need an emulator or phone.

## Start a build from your phone (GitHub mobile website)
1. Open https://github.com/narutogtrsupra-cpu/App in your phone browser and sign in. If the menus look cut down, use the browser menu > **Desktop site**.
2. Tap **Actions**. Choose **Android build** in the list.
3. Tap **Run workflow**, keep branch **main**, tap the green **Run workflow** button. (Every push to `main` also starts a build automatically.)
4. Wait. The first run takes roughly 10 to 25 minutes (estimate, not measured); later runs are faster thanks to the cache. Refresh the page. A green check means success, a red cross means failure.
5. If it failed: tap the run, tap the failed step (red), and copy the last lines of its log. Send them to me.

## Download and install the APK
1. Open the finished run (tap its name). Scroll to the **Artifacts** section at the bottom.
2. Tap **auria-debug-apk** (or **auria-release-apk**). You must be signed in. A `.zip` file downloads.
3. Open the **Files** app > **Downloads**, tap the zip, **Extract**, then tap the `.apk`.
4. Android asks to allow installs from this source (Chrome or Files): allow it once, then tap **Install**.
5. Artifacts are deleted after **14 days**.

### Debug or release?
| | Debug APK | Release APK |
|---|---|---|
| Needs secrets | none | 4 signing secrets |
| Package name | `com.auria.music.debug` | `com.auria.music` |
| Updating | **Signed with a new throw-away key on every run**, so Android refuses to install a newer one over an older one. Uninstall the old copy first (this deletes its data). | Same key every time, so it updates in place. |
| Google sign-in | Unreliable: the key changes every run, so the SHA-1 you register with Google keeps changing. | Works once its SHA-1 is registered (the run summary prints it). |
| Speed/size | Slower, bigger | Shrunk with R8 (not yet tested on a device) |

## Set up secrets (once)
Repository > **Settings** > **Secrets and variables** > **Actions** > **New repository secret**. Secret values are hidden after saving and masked in logs.

Optional API keys (without them the matching feature shows "not configured"):
- `JAMENDO_CLIENT_ID` (music catalog; without it Home and Search stay empty)
- `YOUTUBE_API_KEY`
- `GOOGLE_WEB_CLIENT_ID`

Release signing (all four are needed):
- `ANDROID_KEYSTORE_BASE64`: your keystore file as one line of base64
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`

### Making a keystore on a phone (not tested by me)
You need a one-time `.jks` file. One way on Android is Termux (install it from F-Droid or its GitHub releases page, not the old Play Store version):

    pkg update
    pkg install openjdk-17
    keytool -genkeypair -v -keystore release-keystore.jks -alias auria -keyalg RSA -keysize 2048 -validity 10000
    base64 -w0 release-keystore.jks

`keytool` asks for passwords and your details. The last command prints the keystore as one long line: select all of it, copy, and paste it as the `ANDROID_KEYSTORE_BASE64` secret. Then run `termux-setup-storage` and `cp release-keystore.jks ~/storage/downloads/`, and move that file to a safe place (cloud drive). **If you lose the keystore you can never update the app under the same key.** Never post the file, the base64 text or the passwords anywhere except GitHub secrets.

## Important security notes
- **Your repository is public.** On a public repository anyone signed in to GitHub can download its workflow artifacts. API keys are compiled into the APK, so anyone could extract them from a downloadable APK. Either restrict the keys in Google Cloud (YouTube key: Android app restriction with package and SHA-1, API restriction to YouTube Data API v3) or make the repository private (Settings > General > Danger zone), or leave the key secrets empty and accept "not configured" features.
- Never commit `keystore.properties`, `*.jks` or `local.properties` (they are git-ignored). The workflow creates them only on the runner and deletes them afterwards.
- Secrets are not given to pull requests, and the signing and key steps are skipped for them.
- A repository admin can still print secrets by editing the workflow, so only give write access to people you trust.

## Reference: what the workflow expects
- Gradle tasks used: `testDebugUnitTest`, `assembleDebug`, `assembleRelease` (all standard AGP tasks; the project has one module, `:app`).
- Release signing is read from `keystore.properties` by `app/build.gradle.kts` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`). The workflow writes that file from the secrets, with `storeFile` set to a temporary absolute path.
- Output paths: `app/build/outputs/apk/debug/*.apk`, `app/build/outputs/apk/release/app-release.apk`.
