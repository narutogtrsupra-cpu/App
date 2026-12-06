# Auria

A premium Android music app built with Kotlin, Jetpack Compose, Media3, Room, DataStore and Hilt.

Status: **Phase 16 of 16 (release preparation)**. See `docs/RELEASE.md` to build a signed APK and `docs/TESTING.md` for tests. See the phase plan in the project discussion.

## Requirements

- Android Studio **Rabbit 2 (2026.2.2) or newer** (required by AGP 9.5)
- JDK 17 (the JDK bundled with Android Studio is fine)
- Android SDK Platform 37

## Setup

1. Open this folder in Android Studio and let Gradle sync.
   Android Studio downloads Gradle 9.6.0 from `gradle/wrapper/gradle-wrapper.properties`.
2. Copy the keys from `local.properties.example` into `local.properties`.
   Keys are optional until the phase that uses them. The app shows a
   "not configured" state when a key is missing.
3. Run the `app` configuration on a device or emulator (Android 8.0 / API 26 or newer).

## Modules and layout

Single `:app` module with strict layering: `ui` -> `domain` <- `data`
(package `com.auria.music`).
