# CloneX Pro

Native Android application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room**, **DataStore**, **Android Keystore**, and **Storage Access Framework (SAF)**.

## Download APK via GitHub Actions

Every push to `main` (or manual run from the **Actions** tab) automatically:
1. Installs JDK 21 (Temurin) & Android SDK Platform 37 (`android-37.0`).
2. Generates an ephemeral `debug.keystore` matching `debugConfig` signing settings.
3. Builds the debug APK (`:app:assembleDebug`) with automatic transient-network retry.
4. Uploads `CloneXPro-debug.apk` under **Actions → Build Android APK → Artifacts** and publishes a direct `.apk` download under **Releases → CloneX Pro — Latest Debug APK**.

### Manual Build on GitHub
1. Open the **Actions** tab in this repository.
2. Select **Build Android APK** → **Run workflow** (optionally toggle **Run unit & Robolectric tests**).
3. Wait for the green checkmark, then download **`CloneXPro-debug.apk`** from **Releases** (direct installable `.apk`) or **Artifacts** (ZIP archive).

### Build Locally in Android Studio / CLI
```bash
# Ensure debug.keystore exists (auto-created in Android Studio)
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk
```

