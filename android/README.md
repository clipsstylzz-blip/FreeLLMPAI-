# Notes Master Pro for Android

A beginner-friendly, native Android notes app built with Kotlin and Jetpack Compose. The app works offline and stores notes locally on the device; it does not require an account, API key, paid service, or third-party SDK.

## Features

- Premium dark purple / electric-blue interface, with a light theme switch.
- English and Urdu interface toggle (including right-to-left layout).
- Dashboard counts, note search, folders, favorites, and pinned notes.
- Create and edit notes with debounced automatic local saving.
- To-do notes with individually checkable tasks.
- Voice-to-text notes through the Android speech recognition service available on the device.
- Export and restore a JSON backup using Android's file picker.
- Local persistence with Android SharedPreferences; no network permission or cloud sync.

## Open and run (free tools)

1. Install the latest stable **Android Studio** (free) and its Android SDK Platform 35 and Android SDK Build-Tools.
2. In Android Studio choose **Open**, then select this repository's `android/` directory.
3. Let Gradle sync. If prompted, install the Android SDK or accept the Android Gradle Plugin download.
4. Connect an Android phone with USB debugging enabled, or create a virtual device in Device Manager.
5. Press **Run ▶**. To create a Play Store bundle, use **Build → Generate Signed Bundle / APK → Android App Bundle** and create/store your signing key securely.

The first Gradle sync requires internet access to download free Android/Google Maven build dependencies. The installed app itself works offline. Target SDK and Play requirements can change; before publishing, update the SDK/toolchain as required by the current Play Console, choose a unique application ID, create store screenshots and a privacy policy that accurately describes local storage and speech recognition, and test on real devices.

## Backup and privacy

Notes and preferences stay in this app's private local storage. Use **⋮ → Back up notes** to save an export JSON in a location you choose, and **⋮ → Restore backup** to replace the current note collection from a backup. Keep backup files private; they are not encrypted by the app. Voice dictation uses the device's available speech recognition provider and its own privacy/connection behavior.

## Project structure

- `settings.gradle.kts`, `build.gradle.kts`: Gradle project setup.
- `app/`: native Android app source and manifest.

This is a native Android project, separate from the web/PWA files at the repository root.
