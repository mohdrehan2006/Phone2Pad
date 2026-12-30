# Phone2Pad

Phone2Pad turns an Android phone into a Windows PC controller, with responsive PlayStation-style and Xbox-style layouts, QR-only pairing, authenticated input streaming and a Windows diagnostics and input-mapping companion.

**Development preview:** Android builds and installs on a physical phone. Windows loopback, physical USB transport, and Android Gradle JVM tests pass. Real Wi-Fi/USB pairing reliability, simultaneous physical touch and actual game input are not yet verified.

## Quick start

1. Open `android-app/` in Android Studio and sync Gradle. Use SDK 37 (minSdk 24). Connect an authorized Android phone and Run.
2. Install Python 3.10+ with Tkinter on Windows. Open `windows-companion/start.bat` from the normal Windows desktop session.
3. The launcher starts USB mode if a single authorized USB-debugging phone is attached; otherwise it starts Wi-Fi mode. Select Wi-Fi or USB cable directly in the companion after stopping the receiver. USB uses the cable, not Wi-Fi; Wi-Fi requires both devices on the same trusted private network. The receiver displays an inline QR on TCP port 45820. If necessary, stop the receiver, select the Wi-Fi adapter IPv4 address (see `ipconfig`), restart and click **Show pairing QR**.
4. In the phone app choose **Pair with PC → Scan QR**, scan the current code, select a controller and Continue. GPS or manual token entry is not required. The Google Play services scanner module may require a one-time download.
5. Use **Diagnostics only** first. Confirm a connected player, button state, joystick axes, triggers and neutral release.
6. For keyboard/mouse testing, release controls, select one connected player, choose **Keyboard + mouse** and explicitly Enable output. Focus a harmless test target. F12, disconnect, stale state or Stop output disarms it.

If the phone cannot reach the PC, check the matching Wi-Fi network, correct IPv4 bind address, and trusted private firewall access. Do not disable the firewall or allow public-network exposure. Re-scan after restarting the receiver.

### USB development fallback

Connect one authorized USB-debugging phone with Android SDK Platform Tools installed. Run `windows-companion/start-usb.bat` to start a local-only receiver and managed ADB reverse relay on TCP 45820. Wait for USB relay ready, then scan the inline QR. The same authorized phone can reconnect without rotating the QR while the receiver stays open. Close normally to remove the relay. Physical USB end-to-end validation remains pending.

## Features

| Component | Status |
|---|---|
| Android controller | Independent spaced D-pad arrows, eight directions, buttons, sticks, analog triggers, haptics and optional tilt |
| Pairing | QR-only interface, random secret, HMAC challenge-response, acknowledgements, heartbeat and reconnect |
| Companion | Four diagnostic player slots, live input display, profile editor and CSV diagnostics |
| Customisation | Layout move/resize/opacity, named profiles, JSON import/export and PC mapping |
| Output | Keyboard/mouse adapter; optional virtual Xbox adapter, both mock-tested |
| Safety | Explicit arming, stale/disconnect/overflow failsafe, F12 |
| Verification | 32 Windows tests passed; updated Android debug build and Gradle unit-test task passed; real USB and Wi-Fi Android QR pairing verified; manual controls, sustained stability and gameplay pending |

The PlayStation layout omits the touchpad by the product owner's design request. The editable component design is in [Figma](https://www.figma.com/design/Q3pc2PBCzwlp2KhT8TLEG5/Phone2Pad-Controller-Components?node-id=4-4). The layout is not claimed to be pixel-identical to a reference.

## Build and tests

```powershell
cd android-app
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
cd ..\windows-companion
python -m unittest -v
```

APK path: `android-app/app/build/outputs/apk/debug/app-debug.apk` (relative to repository root). Run `package-debug.ps1` from the repo root after building to create a local debug package.

## Documentation

- [Android setup and source map](android-app/README.md)
- [Windows setup and mapping](windows-companion/README.md)
- [Project phase status](documentation/project-status.md)
- [Release and validation checklist](documentation/testing/release-checklist.md)
- [End-to-end test plan](documentation/testing/end-to-end.md)
- [Protocol and security](documentation/protocol-v1.md)

## Security and release

The QR contains a 128-bit pairing secret supplied internally; it is not stored on disk or shown in text fields. It expires when the receiver restarts. HMAC authenticates the stream but does not encrypt TCP. Use a trusted private network, never port-forward, and do not share pairing QR screenshots. Windows firewall settings are not automatically changed. The optional virtual gamepad adapter requires an independently approved compatible backend; no driver is bundled or installed automatically.

No project license has been selected. Ask the project owner before reusing or redistributing the code. This is a debug/development revision, not a production release.
