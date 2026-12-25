# Android app

This directory contains the Phone2Pad Android Studio project. It provides landscape PlayStation and Xbox controller interfaces built with Kotlin and Jetpack Compose. Controller input is currently held locally in the Android app; there is no phone-to-PC transport or Windows input output yet.

## Open and build

Open this `android-app` directory in Android Studio, then sync the Gradle project. From PowerShell, the same Gradle wrapper commands are:

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`. With a phone connected and USB debugging enabled, install it from this directory using:

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

The project is configured for `minSdk 24`, `targetSdk 37`, and `compileSdk 37`. Check the root [README](../README.md) for the current project status and validation limits.

## Source map

| File or directory | Purpose |
| --- | --- |
| `app/src/main/java/com/mohdrehan/phone2pad/MainActivity.kt` | App entry point and controller selection/navigation |
| `app/src/main/java/com/mohdrehan/phone2pad/ControllerComponents.kt` | PlayStation and Xbox layouts, reusable controls, touch handling, and settings panel |
| `app/src/main/java/com/mohdrehan/phone2pad/ControllerInput.kt` | Local button, D-pad, stick, trigger, haptic, sound, and dead-zone state |
| `app/src/main/java/com/mohdrehan/phone2pad/ui/theme/` | Compose colors, typography, and app theme |
| `app/src/main/res/drawable-nodpi/` | Individual controller symbols and button artwork |
| `app/src/main/AndroidManifest.xml` | Android application and activity configuration |

## Current interaction scope

- Button controls expose pressed and released states.
- The D-pad tracks the four cardinal and four diagonal directions.
- The left and right sticks maintain separate values, clamp movement to their bounds, apply the configured dead zone, and return to center after release.
- L2 and R2 derive local values from touch position, with a range of `0.0` to `1.0`.
- Haptics and click sounds can be toggled in the controller settings.

These values are not sent to a PC. The current Pixel 7a check covered rendering and selected single-pointer interactions. Simultaneous multi-touch and end-to-end game input still need validation.
