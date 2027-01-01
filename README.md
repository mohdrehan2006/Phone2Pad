# Phone2Pad

Phone2Pad turns an Android phone into a Windows PC controller, with responsive PlayStation-style and Xbox-style layouts, QR-only pairing, authenticated input streaming and a Windows diagnostics and input-mapping companion.

**Development preview:** Android builds and installs on a physical phone. USB and Wi-Fi pairing have been verified. Windows recognized the virtual Xbox controller on the development laptop, and the user reported both Phone2Pad layouts working in Dragon Ball FighterZ on Steam. Extended reliability and broader device and game compatibility remain pending.

## Quick start

1. If you have the preview ZIP, extract it and install `Phone2Pad-debug.apk` on Android. Android Studio is only needed if you want to build the app from source. For a source build, open `android-app/` in Android Studio, sync with SDK 37 (minSdk 24), and run it on an authorized phone.
2. Install Python 3.10 or newer with Tkinter on Windows. Run `windows-companion/start.bat` from the Windows desktop for Wi-Fi, or `windows-companion/start-usb.bat` for USB.
3. For Wi-Fi, connect both devices to the same trusted network. If the PC has several network adapters, stop the receiver, select the IPv4 address shared with the phone's network, restart the receiver and click **Show pairing QR**. For USB, follow the setup below. Stop the receiver before switching transport.
4. In the phone app choose **Pair with PC → Scan QR**, scan the current code, select a controller and tap **Continue**. The Google Play services scanner module may require a one-time download.
5. Use **Diagnostics only** first. Confirm a connected player, button state, joystick axes, triggers and neutral release.
6. For keyboard/mouse testing, release controls, select one connected player, choose **Keyboard + mouse** and explicitly Enable output. Focus a harmless test target. F12, disconnect, stale state or Stop output disarms it.

If the phone cannot reach the PC, check the matching Wi-Fi network, correct IPv4 bind address, and trusted private firewall access. Do not disable the firewall or allow public-network exposure. Re-scan after restarting the receiver.

### USB cable mode

Install Android SDK Platform Tools on the PC, enable USB debugging on the phone, and accept the phone's authorization prompt. Run `windows-companion/start-usb.bat` and wait for **USB relay ready**, then scan the inline QR. The same authorized phone can reconnect without rescanning while the receiver stays open. If the phone requests USB debugging authorization again, accept it and wait for the relay to recover. Close the companion normally to remove the relay.

## Features

| Component | Status |
|---|---|
| Android controller | Independent D-pad arrows, larger face buttons with adjacent two-button combo zones, analog sticks, triggers, haptics and optional tilt; keep screen awake while playing |
| Pairing | QR-only interface, random secret, HMAC challenge-response, acknowledgements, heartbeat and reconnect |
| Companion | Four diagnostic player slots, live input display, profile editor and CSV diagnostics |
| Customisation | Layout move/resize/opacity, named profiles, JSON import/export, click-to-bind PC mapping editor and presets |
| Output | Keyboard/mouse output and optional virtual Xbox output; the user confirmed both Phone2Pad layouts worked in Dragon Ball FighterZ on Steam using virtual Xbox |
| Safety | Explicit arming, stale/disconnect/overflow failsafe, F12 |
| Verification | 36 Windows tests and 14 Android JVM tests passed. The APK matches the build checked on Pixel 7a. Wi-Fi and USB pairing, USB reconnect and output disarming have been verified. See the release checklist for remaining hardware tests. |

The PlayStation layout omits the touchpad by the product owner's design request. The editable component design is in [Figma](https://www.figma.com/design/Q3pc2PBCzwlp2KhT8TLEG5/Phone2Pad-Controller-Components?node-id=4-4). The layout is not claimed to be pixel-identical to a reference.

## Build and tests

```powershell
cd android-app
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
cd ..\windows-companion
python -m unittest -v
```

The APK is at `android-app/app/build/outputs/apk/debug/app-debug.apk`. Run `.\package-debug.ps1` from the repository root after building to create the preview ZIP in `release-debug/`. The ZIP includes the APK, Windows companion, two bundled mapping presets and documentation.

## Documentation

- [Android setup and source map](android-app/README.md)
- [Windows setup and mapping](windows-companion/README.md)
- [Project phase status](documentation/project-status.md)
- [Approved PlayStation and Xbox controller references](documentation/design/controller-references.md)
- [Release and validation checklist](documentation/testing/release-checklist.md)
- [End-to-end test plan](documentation/testing/end-to-end.md)
- [Protocol and security](documentation/protocol-v1.md)

## Security and release

The QR contains a 128-bit pairing secret supplied internally; it is not stored on disk or shown in text fields. It expires when the receiver restarts. HMAC authenticates the stream but does not encrypt TCP. Use a trusted private network, never port-forward, and do not share pairing QR screenshots. Windows firewall settings are not automatically changed. The optional virtual gamepad adapter requires an independently approved compatible backend; no driver is bundled or installed automatically.

No project license has been selected. Ask the project owner before reusing or redistributing the code. This is a debug/development revision, not a production release.
