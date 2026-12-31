# Android app

Open `android-app/` in Android Studio and sync Gradle. Kotlin/Compose, minSdk 24, compile/target SDK 37.

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

Choose **Pair with PC → Scan QR**; validated settings apply automatically. The scanner uses Google Play services and may need its one-time module download. Offline mode keeps controls local. Re-scan when the PC receiver restarts. Android 17+ requests LAN access for LAN pairing; USB loopback is local.

| Source | Purpose |
|---|---|
| MainActivity.kt | Controller selection, transient pairing and landscape lifecycle |
| ControllerComponents.kt | Responsive controls, button/trigger/stick gestures and visual feedback |
| DPadGeometry.kt | Eight direction sectors, spaced segments and neutral center |
| FaceGeometry.kt | Enlarged face-button hit regions and adjacent two-button combo zones |
| ControllerInput.kt | Input snapshots, editing suppression and neutral release |
| ControllerConnection.kt | Private IPv4 QR parsing, HMAC, bounded TCP streaming and retry |
| ConnectionUi.kt | QR-only connection dialog and lifecycle client |
| LayoutEditor.kt | Drag/size/opacity and named JSON profiles |
| MotionControls.kt | Optional foreground tilt and calibration |

In Edit mode, select or drag a control, adjust size/opacity, save a named layout or use Reset to restore defaults. Done exits edit mode. While the controller screen is visible, Android keeps the display awake. Brief focus interruptions neutralize inputs but retain the socket; fully backgrounding or leaving the controller screen closes the session. Face buttons use an enlarged movable/resizable FACE_CLUSTER: tap a main button, tap a diagonal + zone for two adjacent buttons together, or use multiple fingers for other combinations. The center is neutral; earlier per-face layout offsets are preserved in stored JSON but no longer used. Do not share pairing QR images.

See [release validation checklist](../documentation/testing/release-checklist.md).
