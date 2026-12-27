# Ludo Dice Floating Helper
A floating dice tool for Android 8+ (including 14, 15, 16). It is independent of any game:
it cannot read, predict or change game or server dice results.

## Build on GitHub (no computer needed)
1. Create a repository and upload the contents of this folder, including `.github/workflows/build.yml`.
2. Open **Actions → Build APK** and wait for the green check.
3. Download the **LudoDiceHelper-debug-apk** artifact, unzip it, install the APK.

## Build in Android Studio
1. Open this folder, using JDK 17. If asked for a Gradle version, use 8.13.
2. **Build → Build APK(s)**. Output: `app/build/outputs/apk/debug/app-debug.apk`

The Gradle wrapper is not included. To add it, run `gradle wrapper --gradle-version 8.13`.

## Use
Tap **Start floating dice** and allow "Display over other apps". Drag the die, tap to open.
- **Min**: back to the floating button
- **Hide**: remove it; tap the notification (or Start) to show it again
- **Close**: stop the service

If Android blocks the permission for a sideloaded APK: Settings → Apps → Ludo Dice Helper →
⋮ → **Allow restricted settings**, then try again.

## New in 1.1
- **Lock / Unlock** keeps your number (local note only, no effect on any game). Tapping another number changes it. Roll is off while locked.
- Smaller 2×3 panel. Drag the title to move it and **◢** to resize.

**Updating:** APKs built on GitHub get a new debug signing key each time, so uninstall the old app before installing.
