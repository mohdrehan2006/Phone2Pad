# Project checklist — development version

Base: main 4d9d510. Development branch prepared for review. Labels: implemented, partial/validation pending, and blocked.

| Phase | Development status | Outstanding validation / decision |
| --- | --- | --- |
| 0 Repository audit | Audited tracked source and Windows placeholder; development workspace copy created. | Integrate reviewed patch into intended Git branch. |
| 1 Controller UI | Existing independent Compose PS/Xbox layouts retained; connection and editor controls added. | Updated reference matching and device visual/multi-touch acceptance remain. |
| 2 Local controller interaction | Full-state snapshots, input neutralization, tilt/calibration and release integrated. Touchpad remains omitted by product-owner direction. | Hands-on multi-touch, background/rotation, motion sensor accuracy. |
| 3 Customisation/profiles | Android drag/size/opacity, named layout persistence and JSON import/export; Windows per-layout remapping and profile persistence. | Hands-on edit/import/export validation, advanced remap acceptance. |
| 4 Windows companion | Tk dashboard, 4 slots, diagnostics, output configuration, profile and CSV export. | Live phone pairing and all UI interactions on target PC. |
| 5 Protocol/Wi-Fi | TCP state protocol, HMAC challenge-response, QR-only pairing, private IPv4 checks, ACK/heartbeat, retry, USB development fallback and output failsafe; documentation. | Actual LAN/USB pairing and reconnect behavior; security review; no encryption yet. |
| 6 Mapping | Validation and neutral common state, configurable keyboard/mouse output and mapping. | Real SendInput/game behavior; unit tests use a fake injector. |
| 7 Virtual gamepad | Optional adapter and fake-device test. ViGEmBus is retired; not bundled or installed. | Owner-approved maintained signed backend, real Windows controller recognition and licensing. |
| 8 Gameplay | Manual end-to-end checklist. | Real game and controller recognition tests required. |
| 9 Performance | RTT display, receiver intervals, sequences, diagnostics CSV. | Real latency, reliability, battery, recovery benchmark and additional transport decision. |
| 10 Advanced | Tilt, calibration, named profiles and 4 concurrent diagnostic player sessions; output chooses one slot. | Multiple simultaneous gamepad outputs and hands-on multi-phone tests. |
| 11 Release | Architecture, protocol, security, setup and verification docs; local debug packaging script. | Owner must select licence, approve driver/release and publish after hardware testing. |

## Observed validation (this development session)

- Original main debug application installed on Realme RMX3870 before modifications.
- Updated Android debug build succeeded in Android Studio, then installed on the same Realme; application launched.
- Windows dashboard visually inspected and receiver listening on the selected private LAN IPv4 address.
- 19 Windows automated tests passed, including real authenticated localhost socket handshake/full state/timeout. The virtual backend and keyboard injector tests use mocks; they do not prove OS recognition.
- 10 Android JVM unit tests passed against the current compiled Android classes with JUnit and local dependencies. Latest QR-only build succeeded and installed on Realme P1. The Gradle test task should be run in CI.
- Wi-Fi phone-to-PC physical verification, multi-touch/gameplay, virtual-controller recognition, battery and performance measurements are not yet established.

## Next steps

See the [release and validation checklist](testing/release-checklist.md). The desktop receiver started, but the real phone reported PC unreachable/firewall. That issue is not confirmed resolved; test a normal desktop launch and USB relay before gameplay.
