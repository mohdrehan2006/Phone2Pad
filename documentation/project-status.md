# Project status - development preview

Last reviewed: 2027-01-01. The latest Android and Windows development version includes the following changes. Individual software tests and reported hands-on observations are distinct from full release acceptance.

## Current work branch

`codex/controller-ui-4k` is based on the latest `main` commit `c24ab30` and now includes the 4K layout and latest cosmetic work (PR #13, latest code commit `2c41433`). It updates the PlayStation screen to the current 4K reference (L2/R2 above L1/R1, revised D-pad, face cluster, stick and compact middle-row positions) and moves Xbox LT/RT above LB/RB. It removes extra toolbar chrome during play while preserving settings and layout editing. The shared reference images are kept in `documentation/design/references/`. On 2027-01-01, the Android debug build and 12/12 unit tests passed; the Windows companion suite passed 35/35 on Python 3.14.11 and the default Python 3.14.9. The current debug APK was installed on the Pixel 7a and visually inspected in landscape: both controller screens fill the available display with system bars hidden, the PlayStation Triangle/R1 collision is cleared, and settings open and close from the PlayStation gear and Xbox Guide long-press. Full simultaneous physical multi-touch, PC pairing, and gameplay tests remain pending.

| Phase | Development status | Outstanding validation / decision |
| --- | --- | --- |
| 0 Repository audit | Source audited; local build and packaging workflow in place. | Maintainer acceptance and project licensing. |
| 1 Controller UI | Independent PS/Xbox Compose layouts; spaced D-pad arrows, enlarged face buttons and adjacent combo zones. | Actual Xbox-screen inspection, every rapid tap and pair in game. |
| 2 Local interaction | Atomic face combinations, multi-touch union, neutral release, tilt calibration and keep-screen-on while controller is foreground. | Sustained awake-screen trial, all inputs, background/rotation and sensor accuracy. |
| 3 Customisation | Android drag/resize/opacity and named profiles; visual click-to-bind Windows editor with independent layouts and presets. | Normal-desktop editor acceptance and complete profile roundtrip testing. |
| 4 Windows companion | Unified dark dashboard, inline QR, four diagnostic slots, output controls, logs and CSV export. | Full live-control coverage and multi-phone acceptance. |
| 5 Transport | QR-only authenticated TCP, Wi-Fi and USB cable mode via authorized ADB; receiver watchdog and reconnect diagnostics. Real pairing verified on both transports. | Sustained sessions, cable recovery, stale QR and capacity UI scenarios; encryption/security review. |
| 6 Mapping | Windows scan-code input, configurable keyboard/mouse mapping, visual picker, default and TekkenPlay presets. | Repeat keyboard game and combo tests; confirm disarm behavior. |
| 7 Virtual gamepad | Optional virtual Xbox adapter mock-tested; no kernel driver bundled. | Select maintained signed backend and verify actual Windows recognition and licensing. |
| 8 Gameplay | User reported keyboard-mode browser gameplay working. | Validate latest combo update in real game; test native controller if supported later. |
| 9 Performance | RTT, receiver intervals, sequence diagnostics and CSV. | Defined latency/reliability/battery benchmark. |
| 10 Advanced | Tilt, calibration, profiles and four independent diagnostic sessions; output selects one slot. | Multiple physical phones and simultaneous gamepad output design. |
| 11 Release | Setup, source, protocol, security, test plan and debug package available locally. | CI/instrumentation testing, fresh-machine install, owner acceptance, licensing and versioned release. |

## Validation recorded

- Android Gradle debug build and unit test task passed (12 tests); APK installed and launched on Realme P1 while preserving application data. Physical PlayStation face cluster and combo highlighting inspected. Keep-screen-on confirmed in Android window manager.
- Windows companion suite: 35 tests passed, including authenticated sockets, reconnect, relay handling, profile validation and mocked outputs. Visual editor smoke: four tabs, click-to-bind picker and Apply mapping.
- Wi-Fi QR pairing verified following a normal Windows launch and scoped private firewall permission. Android USB QR pairing and heartbeat verified; cable removal disconnected the stream. User reported both connection modes and keyboard-mode gameplay working before the latest ergonomics changes.
- Debug package ZIP integrity and inclusion of current companion modules, presets and APK verified locally. Private profiles, tokens, logs, signing keys and local SDK paths must be kept out of source control.
- Physical sustained operation, all latest face-button combinations in games, fresh setup, general battery/latency claims and actual virtual Xbox recognition remain pending. The foreground controller does not auto-sleep; intentionally exiting/backgrounding the controller still disconnects safely.

## Next steps

Use the [release and validation checklist](testing/release-checklist.md) and [end-to-end plan](testing/end-to-end.md). Stability is next: verify repeated USB cable recovery, sustained Wi-Fi/USB sessions, stale-input release and physical multi-touch on the authorized Pixel and Windows PC. Defer native gamepad integration until these stability checks are complete; it still needs a separate signed backend, licensing and Windows recognition decision.
