# Controller UI validation

## Android build

- `:app:assembleDebug` — passed.
- `:app:testDebugUnitTest` — passed.

## Pixel 7a visual check

- Installed the debug APK on the connected Pixel 7a.
- Opened the PlayStation controller in landscape and inspected a settled screen capture.
- Confirmed the controller fills the landscape display and Android system bars are hidden during gameplay.
- Confirmed the updated D-pad, face-button spacing, stick size, and compact center row are visible without cropping.

This check covered rendering only. It does not establish simultaneous multi-touch correctness, trigger pressure accuracy, latency, or Windows gameplay support.

## Not tested in this milestone

- Multiple fingers operating separate controls simultaneously.
- Windows pairing, networking, or PC input output.
- Any Windows game or virtual gamepad backend.
- Rotation transitions while a control is held.
