# Phone2Pad

Phone2Pad is an Android controller interface project for a future phone-to-PC gaming controller. The current milestone builds and validates the on-phone controller experience. Windows connectivity and PC game input have not been implemented.

## Current status

| Area | Status |
| --- | --- |
| Android app | Kotlin and Jetpack Compose app with PlayStation and Xbox controller screens |
| PlayStation interface | Responsive landscape layout with separate Compose controls, immersive display, and a compact center utility row |
| Local controls | Buttons, eight-way D-pad, two analog sticks, and L2/R2 trigger state are represented locally in the app |
| Feedback and settings | Press/release feedback, haptics, click sounds, and stick dead-zone setting |
| Device validation | Debug build and unit tests passed; selected single-pointer interactions were visually checked on a Pixel 7a |
| Multi-touch | Separate pointer handling exists; simultaneous multi-finger use still needs hands-on verification |
| Windows and gameplay | Not started; the app does not send input to a PC |

The PlayStation panel omits the touchpad following the product owner's updated design direction. The current screen is being refined against the supplied reference and is not claimed to be pixel-identical.

See the full [project checklist](documentation/project-status.md) and [controller validation notes](documentation/testing/controller-ui-validation.md) for detailed progress and known gaps.

## Run the Android app

Open the `android-app` directory in Android Studio and let Gradle sync. To build from PowerShell:

```powershell
cd android-app
.\gradlew.bat :app:assembleDebug
```

To run the existing local unit tests:

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

The debug APK is written to:

```text
android-app/app/build/outputs/apk/debug/app-debug.apk
```

To install it on a connected Android device with USB debugging enabled:

```powershell
adb install -r android-app\app\build\outputs\apk\debug\app-debug.apk
```

The controller screens are designed for landscape use. Device interaction, responsive sizing, multi-touch behavior, and haptics should be checked on a physical phone. Passing a build or unit test does not verify PC connectivity or gameplay input.

## Android implementation

- **Language/UI:** Kotlin, Jetpack Compose, Material 3
- **Android configuration:** `minSdk 24`, `targetSdk 37`, `compileSdk 37`
- **Controller UI:** independent Compose components; controller artwork is not a single flattened screen image
- **Input scope:** input state currently remains on the phone

The editable controller component design is available in [Figma](https://www.figma.com/design/Q3pc2PBCzwlp2KhT8TLEG5/Phone2Pad-Controller-Components?node-id=4-4).

## Repository map

```text
Phone2Pad/
├── README.md
├── android-app/                 # Android Studio / Gradle project
│   └── app/src/main/java/       # Compose screens, controls, and local input state
├── documentation/
│   ├── design/                  # Controller layout notes
│   ├── testing/                 # Build and device validation notes
│   └── project-status.md        # Phase-by-phase development checklist
└── windows-companion/           # Planned; Windows application is not implemented
```

The Android-specific setup and code map are in [`android-app/README.md`](android-app/README.md).

## Development sequence

1. Finish the Android controller UI and verify simultaneous multi-touch on device.
2. Define the phone-to-PC protocol and implement the Windows companion.
3. Add Windows input mapping and a virtual gamepad backend.
4. Validate end-to-end behavior in Windows controller tools and compatible games.
5. Measure latency, reliability, and battery use before making performance claims.

## License

No project license has been selected yet. Ask the project owner before reusing or redistributing the code.
