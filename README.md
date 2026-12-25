# BASHKA STUDIO AUTO CLICKER

Native Android cross-app UI testing auto clicker using Kotlin, Jetpack Compose, `WindowManager` overlays, and `AccessibilityService` (`GestureDescription`).

## Build APK
1. Open `BashkaStudioAutoClicker` in Android Studio (SDK 36, JDK 17).
2. Run `./gradlew assembleDebug` (or **Build -> Build Bundle(s) / APK(s) -> Build APK(s)**).
3. Install `app/build/outputs/apk/debug/app-debug.apk` via `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
