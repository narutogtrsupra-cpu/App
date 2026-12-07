# Auria

A premium Android music app built with Kotlin, Jetpack Compose, Media3, Room, DataStore and Hilt.

Status: all 16 planned phases are committed. A GitHub Actions run has built the debug APK and passed the unit tests (see `docs/CLOUD_BUILD.md`). Still open: a signed release APK, and testing on a real device.

Docs: [`docs/CLOUD_BUILD.md`](docs/CLOUD_BUILD.md) (build in GitHub Actions, from a phone), [`docs/RELEASE.md`](docs/RELEASE.md) (build and sign on a computer), [`docs/TESTING.md`](docs/TESTING.md), [`docs/GOOGLE_SETUP.md`](docs/GOOGLE_SETUP.md), [`docs/OFFLINE_AND_LICENSING.md`](docs/OFFLINE_AND_LICENSING.md).

## Requirements

- Android Studio **Rabbit 2 (2026.2.2) or newer** (required by AGP 9.5)
- JDK 17 (the JDK bundled with Android Studio is fine)
- Android SDK Platform 37

## Setup

1. Open this folder in Android Studio and let Gradle sync.
   Android Studio downloads Gradle 9.6.0 from `gradle/wrapper/gradle-wrapper.properties`.
2. Copy the keys from `local.properties.example` into `local.properties`
   (or set environment variables with the same names; `local.properties` wins).
   `JAMENDO_CLIENT_ID` is needed for the music catalog and `GOOGLE_WEB_CLIENT_ID` for Google sign-in.
   Without them the app shows a "not set up" message and guest mode still works.
3. Run the `app` configuration on a device or emulator (Android 8.0 / API 26 or newer).

## Building without a computer

The workflow `.github/workflows/android-build.yml` runs unit tests and builds the APK on GitHub's servers.
See [`docs/CLOUD_BUILD.md`](docs/CLOUD_BUILD.md) for how to start it and download the APK from a phone.

## Modules and layout

Single `:app` module with strict layering: `ui` -> `domain` <- `data`
(package `com.auria.music`).
