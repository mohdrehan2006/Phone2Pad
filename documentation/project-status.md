# Project status - development preview

Last reviewed: 2027-01-01. The latest Android and Windows development version includes the following changes. Individual software tests and reported hands-on observations are distinct from full release acceptance.

## Current work branch

`codex/controller-ui-4k` is based on the latest `main` commit `c24ab30` and includes the 4K controller layouts and latest cosmetic work (PR #13, latest code commit `7396f51`). It updates PlayStation shoulder, D-pad, face, stick and compact middle-row positions and moves Xbox LT/RT above LB/RB. It removes extra toolbar chrome during play while preserving settings and layout editing. On 2027-01-01, the Android debug build and all 14 JVM tests passed; the Windows companion suite passed 35/35 on Python 3.14.11. The responsiveness build was installed and launched on the Pixel 7a, and the user reported that the joystick feels better. A new state test confirms an individual button release preserves other held controls. Physical multi-touch, quantitative latency and sustained-session measurements remain pending.

| Phase | Development status | Outstanding validation / decision |
| --- | --- | --- |
| 0 Repository audit | Source audited; local build and packaging workflow in place. | Maintainer acceptance and project licensing. |
| 1 Controller UI | Independent PS/Xbox Compose layouts; spaced D-pad arrows, enlarged face buttons and adjacent combo zones. | Actual Xbox-screen inspection, every rapid tap and pair in game. |
| 2 Local interaction | Atomic face combinations, multi-touch union, independent touch release, neutral release, tilt calibration and keep-screen-on while controller is foreground. User confirmed one Wi-Fi test with a face button and both sticks held/moved together and released independently. | Repeat more input combinations and on USB; sustained awake-screen trial, background/rotation and sensor accuracy. |
| 3 Customisation | Android drag/resize/opacity and named profiles; visual click-to-bind Windows editor with independent layouts and presets. | Normal-desktop editor acceptance and complete profile roundtrip testing. |
| 4 Windows companion | Unified dark dashboard, inline QR, four diagnostic slots, output controls, logs and CSV export. | Full live-control coverage and multi-phone acceptance. |
| 5 Transport | QR-only authenticated TCP, Wi-Fi and USB cable mode via authorized ADB; receiver watchdog and reconnect diagnostics. USB and Wi-Fi modes authenticated; one five-minute foreground Wi-Fi session stayed established and the user confirmed button/stick input appeared in the Windows dashboard. | Repeat soak, USB cable recovery, stale QR and capacity UI scenarios; keep firewall access limited to trusted networks. |
| 6 Mapping | Windows scan-code input, configurable keyboard/mouse mapping, visual picker, default and TekkenPlay presets. | Repeat keyboard game and combo tests; confirm disarm behavior. |
| 7 Virtual gamepad | Optional virtual Xbox adapter mock-tested; no kernel driver bundled. | Select maintained signed backend and verify actual Windows recognition and licensing. |
| 8 Gameplay | User reported keyboard-mode browser gameplay working. | Validate latest combo update in real game; test native controller if supported later. |
| 9 Performance | RTT, receiver intervals, sequence diagnostics and CSV; continuous stick samples now coalesce to the newest state and use a 16 ms active sample cadence. | Install and measure on Pixel/PC; define latency, reliability and battery benchmark. |
| 10 Advanced | Tilt, calibration, profiles and four independent diagnostic sessions; output selects one slot. | Multiple physical phones and simultaneous gamepad output design. |
| 11 Release | Setup, source, protocol, security, test plan and debug package available locally. | CI/instrumentation testing, fresh-machine install, owner acceptance, licensing and versioned release. |

## Validation recorded

- Android Gradle debug build and unit test task passed (12 tests); APK installed and launched on Realme P1 while preserving application data. Physical PlayStation face cluster and combo highlighting inspected. Keep-screen-on confirmed in Android window manager.
- Windows companion suite: 35 tests passed, including authenticated sockets, reconnect, relay handling, profile validation and mocked outputs. Visual editor smoke: four tabs, click-to-bind picker and Apply mapping.
- Wi-Fi QR pairing verified following a normal Windows launch and scoped private firewall permission. Android USB QR pairing and heartbeat verified; cable removal disconnected the stream. User reported both connection modes and keyboard-mode gameplay working before the latest ergonomics changes.
- Current Wi-Fi diagnosis: the PC listener started on `192.168.1.10:45820` and authenticated Player 1 in the companion log after explicit Wi-Fi launch; the client closed the stream about eight minutes later. Windows marks this Wi-Fi network Public, so no firewall changes were made. The previous normal launcher used `--auto`, which selected USB when a cable was attached; `start.bat` now starts explicit Wi-Fi and `start-usb.bat` remains the explicit USB path.
- Joystick responsiveness change: finger-held stick visuals use snap tracking with spring return only on release; network input coalesces continuous movement instead of queueing stale positions. Gradle build and all 14 JVM tests passed. User reports improved feel; Pixel latency and actual gameplay remain unmeasured.
- Multi-touch state regression: two face buttons and both sticks can remain active together; releasing one face button leaves the other button and stick axes intact. Unit test passes. The user also confirmed one physical Wi-Fi test with a face button and both sticks together and clean independent releases; additional combinations remain pending.
- Wi-Fi soak attempt: Player 1 authenticated at 21:49:58, disconnected at 21:51:05, re-authenticated at 21:51:09, then the peer closed at 21:51:58. The user confirmed switching apps during the run. Android intentionally closes the controller socket on `ON_STOP`, so this was expected background behavior, not evidence of Wi-Fi failure.
- Foreground Wi-Fi soak passed once: Player 1 authenticated at 22:02:09; 11 desktop TCP checks over five minutes all showed `192.168.1.10` established to the Pixel at `192.168.1.6`. No disconnect or re-authentication appeared in the receiver log. The user then confirmed stick/button movement appeared in the Windows dashboard. Further input combinations and USB recovery remain pending.
- Physical Wi-Fi multi-touch: the user confirmed the PC dashboard showed a face button and both sticks together, and cleared the controls as each was released. The TCP session remained established during four checks. This is user-observed input delivery; additional combinations and USB testing remain pending.
- Current USB check: ADB recognizes the Pixel 7a, `adb reverse` shows `tcp:45820 tcp:45820`, and the USB relay authenticated Player 1. Cable unplug/reconnect recovery remains untested.
- Debug package ZIP integrity and inclusion of current companion modules, presets and APK verified locally. Private profiles, tokens, logs, signing keys and local SDK paths must be kept out of source control.
- Physical sustained operation, all latest face-button combinations in games, fresh setup, general battery/latency claims and actual virtual Xbox recognition remain pending. The foreground controller does not auto-sleep; intentionally exiting/backgrounding the controller still disconnects safely.

## Next steps

Use the [release and validation checklist](testing/release-checklist.md) and [end-to-end plan](testing/end-to-end.md). Stability is next: repeat input combinations, verify USB cable recovery and sustained Wi-Fi/USB sessions, and test stale-input release. Defer native gamepad integration until these stability checks are complete; it still needs a separate signed backend, licensing and Windows recognition decision.
