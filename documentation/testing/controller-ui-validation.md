# Controller UI validation

## Historical baseline Android build

- `:app:assembleDebug` — passed.
- `:app:testDebugUnitTest` — passed.
- Both commands passed again after the metallic-rim/lower-arc refinement.

## Pixel 7a visual check

- Installed the debug APK on the connected Pixel 7a.
- Opened the PlayStation controller in landscape and inspected a settled screen capture.
- Confirmed the controller fills the landscape display and Android system bars are hidden during gameplay.
- Confirmed the updated D-pad, face-button spacing, stick size, and compact center row are visible without cropping.
- Confirmed the latest metallic stick rim and cyan lower arc on the unlocked Pixel.
- Used Android's single-pointer motion injection to check a face-button press, D-pad left press, left-stick movement and spring-back, and L2 press/release rendering.

The trigger check confirms pressed/released appearance only; it does not verify an analog pressure value. Android's `input motionevent` check used one pointer, so simultaneous multi-touch, input-value accuracy, latency, and Windows gameplay support remain unverified.

## Not tested in the baseline milestone

- Multiple fingers operating separate controls simultaneously.
- Windows pairing, networking, or PC input output.
- Any Windows game or virtual gamepad backend.
- Rotation transitions while a control is held.

## Current development revision

Updated debug APK installed on Realme P1 (RMX3870) on 2026-12-31. Both layouts have spaced vector arrows, corrected direction sectors, enlarged face buttons and four adjacent-pair combo zones. 12 Android JVM tests pass. The PlayStation screen was visually checked on the physical phone without overlap; simultaneous face-button/combo highlighting and neutral release were observed. Android window manager confirmed KEEP_SCREEN_ON. Xbox physical-screen checks, every rapid tap/pair through the PC receiver, real game combo response and a sustained awake-screen trial remain pending. See [release checklist](release-checklist.md).
