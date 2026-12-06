# Testing (Phase 15)

## Run
- Unit tests (JVM, no device): `./gradlew testDebugUnitTest`
- Instrumented tests (emulator or device, API 26+): `./gradlew connectedDebugAndroidTest`
- In Android Studio: right-click `app/src/test` or `app/src/androidTest` > Run Tests.

## What is covered
| Test | Kind | Checks |
|---|---|---|
| `FadeVolumeTest` | unit | fade curve: start, end, middle, off, unknown length, short songs, out-of-range positions |
| `SafeApiCallTest` | unit | network, HTTP, JSON and unknown errors map to `AppError`; coroutine cancellation is rethrown |
| `JamendoMappersTest` | unit | DTO to `Track` mapping, dropped unplayable tracks, download link only when allowed, tolerant JSON parsing |
| `YouTubeMappersTest` | unit | ISO duration parsing, thumbnail choice |
| `SettingsRepositoryImplTest` | unit | DataStore defaults, round trip of every setting, fade clamping, unknown stored values |
| `ThemeSettingsViewModelTest` | unit | settings actions reach the repository; accent lookup fallback |
| `LibraryDaoTest` | instrumented | favorites toggle and order; playlist append, positions, duplicate skip, remove, cascade delete |
| `MigrationTest` | instrumented | hand-built v1 database migrates to v2 with `MIGRATION_1_2`, keeps search history, Room validates the schema |
| `TrackRowTest` | instrumented (Compose) | title and artist shown, click reported |

## What is NOT covered (honest gaps)
- `SleepTimerManager`, `Media3PlayerController`, `PlaybackService`, `EqualizerManager`: they use `SystemClock`, `MediaController` and `audiofx`, which need a device or Robolectric. Not included.
- Repositories that call the network (`CatalogRepositoryImpl`, `YouTubeRepositoryImpl`) and Google sign-in: no fake server was added.
- `LibraryRepositoryImpl` and `LocalMusicRepositoryImpl` (MediaStore) are not tested directly; only the DAO is.
- Most ViewModels and screens. Only one ViewModel and one composable are tested.
- No test was ever run by me. No Android SDK or Gradle plugin access exists in my environment.

## Notes
- `MigrationTest` does not use `MigrationTestHelper` because exported schema JSON files are not committed (`app/schemas` is absent from git). Commit them after your next build if you want the helper later.
- New test dependencies: `androidx.test:runner 1.6.2`, `androidx.test:core 1.6.1`, `androidx.test.ext:junit 1.2.1` (instrumented only).
