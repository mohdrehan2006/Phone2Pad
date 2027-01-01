# Release and validation checklist

## Current development baseline (2027-01-01)

- [x] Latest `main` audited at `c24ab3068eb53ac95e06aae05b1935ebd2f96db8`; no changes were made to PR #11 or #12.
- [x] Android debug build and all 14 JVM tests passed. The APK hash matched the installed build on the Pixel 7a. All 36 Windows companion tests passed.
- [x] Built the Android instrumentation APK and ran its package identity smoke test on the Pixel 7a on 2027-01-02. One test passed.
- [x] Built and extracted the preview ZIP on the development laptop. Verified archive integrity, APK hash, both Windows launchers, the two bundled presets and Tk dashboard startup for both transport selections.
- [x] Latest remote UI and joystick responsiveness work, including PlayStation shoulder/face spacing and Xbox Guide settings toggle, is on PR #13 at `7396f51`; the responsiveness APK was installed on the authorized Pixel 7a.
- [x] Inspected PlayStation and Xbox in landscape on the Pixel 7a: system bars hidden, no visible control collisions, PlayStation gear and Xbox Guide long-press both opened and closed settings.
- [x] Reduced analog lag risk in code: stick cap snaps to the held pointer and springs only on release; continuous network snapshots coalesce at a 16 ms active cadence while button edges are preserved. Build and 14/14 JVM tests pass.
- [x] Installed and launched the responsiveness build on the Pixel 7a.
- [x] User reports the joystick feels better after the update; this is a subjective hands-on result, not a measured latency benchmark.
- [x] Added a state regression test: releasing one concurrently held face button preserves the other button and both active stick axes.
- [ ] Compare physical joystick tracking and RTT on the Pixel over both transports; no physical latency result is claimed yet.
- [x] Wi-Fi receiver bound to `192.168.1.10:45820`; explicit Wi-Fi launch logged an authenticated Player 1 session. No firewall changes were needed. The normal `start.bat` launcher now starts Wi-Fi explicitly; `start-usb.bat` remains USB-only.
- [x] Repeated Wi-Fi QR session authenticated Player 1 at 21:32:26.
- [x] Completed one five-minute foreground Wi-Fi TCP soak: Player 1 authenticated at 22:02:09 and all 11 checks stayed established from PC `192.168.1.10` to Pixel `192.168.1.6`, with no disconnect or re-authentication. Windows currently labels the network Public; no Public-profile inbound rule was added.
- [x] User confirmed the Windows dashboard responded to stick/button movement over the foreground Wi-Fi session.
- [x] User confirmed a face button and both sticks appeared together in the Windows dashboard over Wi-Fi, and each cleared correctly when released.
- [x] Two USB cable reconnect cycles recovered: the first restored ADB, reverse mapping and Player 1; the second required accepting Android’s USB-debugging prompt, then restored the mapping and session.
- [x] Completed one five-minute USB foreground soak: all 11 checks kept the Pixel on ADB, the reverse mapping active, and Player 1 established.
- [x] User confirmed the Windows dashboard tracked USB button/stick movement and cleared each after release.
- [x] User confirmed all eight D-pad directions and both L2/R2 trigger inputs appeared in the dashboard over USB.
- [x] On the Pixel 7a over USB, an ADB touch held Xbox A while the app was sent to the background. The receiver logged Player 1 disconnecting and authenticated again when the app returned to the foreground. The button appeared neutral on return.
- [x] Repeated physical USB cable removal and reconnection on the Pixel 7a. The companion logged Player 1 disconnecting and automatically authenticating again. The user confirmed the dashboard cleared a held button when the cable was removed.
- [x] With keyboard output armed, the Windows companion logged output disarming after a physical USB disconnect. Player 1 authenticated again without another arm event.
- [x] Windows regression test confirms that disconnect releases a held keyboard mapping through a mock injector and that fresh input after reconnect leaves output disabled. The Windows suite passed 36 tests.
- [x] Physical USB keyboard smoke test on Pixel 7a: with keyboard output armed, Xbox A produced two spaces in a blank Notepad tab. On cable removal, the companion disarmed and recovered the session without rearming. After reconnect, Windows reported Space up and the tab stayed at two spaces.
- [x] User confirmed that pressing F12 while keyboard output was enabled changed the companion to Output disabled on the connected Pixel and Windows setup.
- [x] Windows XInput recognized the virtual Xbox controller using the existing ViGEmBus driver and vgamepad 0.2.0. A, left stick and right trigger registered and returned to neutral in a local smoke test.
- [x] User confirmed movement and attacks worked, and that both Phone2Pad PlayStation and Xbox layouts worked in Dragon Ball FighterZ on Steam using virtual Xbox over Wi-Fi.
- [x] User confirmed movement and action buttons worked in their God of War III setup using virtual Xbox over Wi-Fi. During the monitored session the companion recorded two peer disconnects followed by reauthentication and output re-enabling; the cause of the interruptions was not established.
- [x] Wi-Fi recovery on Pixel 7a: user reported automatic reconnection after switching Wi-Fi off and back on. The companion logged a timeout and Player 1 authentication again; the resulting TCP connection was established over Wi-Fi.
- [ ] Repeat cable recovery/soaks and test more control combinations. Backgrounding closes the controller socket on `ON_STOP` by design.
- [x] Verified one physical face-button plus dual-stick multi-touch session over Wi-Fi; controls cleared when released.
- [ ] Repeat multi-touch on both controller layouts and additional input combinations; verify USB input delivery and repeat the cable-recovery/soak checks before native gamepad integration.

## Verified in this development revision (2026-12-27)

- [x] Android debug build successful in Android Studio; installed and launched on Realme P1 (RMX3870).
- [x] Separate vector D-pad arrow segments; symmetric eight-direction and neutral geometry tests.
- [x] Android JVM unit suite: 10/10 passed against the compiled Android classes and local test dependencies (JUnit); Gradle test task should also be run by CI/maintainers.
- [x] Windows companion suite: 19/19 passed (signed loopback sockets, four slots, rejected authentication, malformed packets, stale timeout, mapping, QR and mocked outputs).
- [x] Desktop companion and QR window visually launched; manual token/IP/port entry removed from phone; desktop token/copy options removed.
- [x] USB relay launcher, private address validation and temporary relay cleanup implemented.
- [x] README, setup instructions and protocol/phase status reviewed.

## Connection diagnostics follow-up (2026-12-31)

- [x] Prioritize active physical LAN adapters; exclude loopback in LAN mode; allow refresh and explicit private IP.
- [x] Surface endpoint, cumulative TCP/authentication/error/capacity counts and signed capacity rejection.
- [x] Check the output watchdog before consuming queued input; test reconnect with a fresh session.
- [ ] Verify Windows adapter enumeration and dashboard layout on real Windows; test Wi-Fi selection across Ethernet, Wi-Fi, VPN, and hotspot.
- [x] Updated Android debug APK built, Gradle unit-test task passed, and installed/launched on the Realme P1.
- [ ] Verify refusal, timeout, stale QR and full-slot messages on real devices.
- [x] Debug package includes the network adapter module.

## Desktop redesign and USB recovery follow-up (2026-12-31)

- [x] Windows layout smoke check at 1180x810 and 1020x745 (no clipped controls); actual updated Realme app authenticated as Player 1 after inline QR scan and displayed RTT 4 ms (one acknowledgement sample).
- [ ] Confirm every live control and physical multi-touch in the new dashboard.
- [x] 30 companion tests pass on Windows, including mocked relay recovery and conflict handling.
- [x] Physical Realme USB transport: signed hello, welcome and controller state/ACK through ADB reverse using a test client (not the Android UI).
- [ ] Verify automatic ADB relay recovery after disconnect/reconnect with the same phone; confirm no rearm.
- [ ] Verify conflict handling, normal close cleanup and fresh-QR requirement after restart.
- [x] New debug ZIP contains the USB relay module, companion launcher, network module, and current APK; ZIP integrity verified.

## Dedicated USB / Wi-Fi selector (2026-12-31)

- [x] Normal launcher prefers an authorized wired ADB phone; explicit Wi-Fi and USB selection in one dashboard.
- [x] USB receiver binds loopback only and requires no Wi-Fi route; active receiver prevents transport switch.
- [x] 32 Windows unit tests passed, including authorized-device auto-selection and switch guard.
- [x] Normal launcher auto-selected USB; real phone authenticated as Player 1 over the cable; device removal caused stream disconnect. Phone was not associated with Wi-Fi when checked before pairing.
- [ ] Verify with phone Wi-Fi explicitly switched OFF and repeat cable reconnect with receiver left open.

## Controller ergonomics and visual mapping follow-up (2026-12-31)

- [x] Controller screen uses Android keep-screen-on; transient pause neutralizes inputs; full background/exit still closes the connection.
- [x] Enlarged face cluster on Xbox and PlayStation; four diagonal one-thumb combo zones and atomic multi-touch union; center neutral.
- [x] Replaced JSON typing with visual click-to-bind editor; independent layouts, virtual targets, triggers, options and default/Tekken presets; JSON format remains compatible.
- [x] 35 Windows tests, 12 Android unit tests, updated debug APK build and data-preserving installation; visual editor smoke test (four tabs, key-picker click and Apply mapping).
- [x] Realme P1: updated PlayStation layout rendered without visible overlap; Android window manager reports KEEP_SCREEN_ON and Phone2Pad as hold-screen window; two face buttons and matching combo indicator highlighted together on physical handset.
- [ ] Verify display stays awake for a sustained trial, both layouts on physical screen, all rapid taps and two-button combinations through the receiver, and actual game response.
- [ ] Test the visual editor and presets in a normal Windows desktop session.

## Updated 4K controller references (2026-12-31)

- [x] Added the owner-provided PlayStation and Xbox 4K references to `documentation/design/references/`; implementation remains component-based Compose.
- [x] Repositioned PlayStation L2/R2 above L1/R1 and aligned the large controls and compact utility row to the updated reference; moved Xbox LT/RT above LB/RB.
- [x] Android debug build and 12/12 Android unit tests passed after the layout change.
- [x] Windows companion suite passed 35/35 on Python 3.14.11; the companion requires Python 3.10+ with Tk.
- [x] Built the debug bundle with the APK and complete Windows companion source.
- [x] Install the 4K layout build on the Pixel 7a and inspect both layouts in landscape. Immersive system bars are hidden; the added toolbar no longer covers the controller.
- [x] Verify PlayStation gear and Xbox Guide long-press toggle settings; edit-layout remains accessible from the panel.
- [x] Reinstall the newest cosmetic pass (filled D-pad arrowheads, hidden idle combo markers, brighter PS logo), fix the PlayStation Triangle/R1 collision, and inspect both layouts on the Pixel 7a.
- [ ] Verify remaining input combinations and game output with the updated APK and companion; preserve the pending USB recovery and repeated-session checks above.

## Priority 1 — physical connection and controls

- [x] Real Android app authenticated twice over Wi-Fi after normal Windows desktop launch and a user-approved scoped Private-network firewall rule. First session disconnected; subsequent session authenticated; receiver then stopped. Long-duration Wi-Fi stability and individual controller inputs remain pending.
- [x] Wi-Fi troubleshooting: confirmed phone/PC same subnet and local receiver bind; user-approved Private inbound TCP 45820 rule verified. Managed terminal listener did not receive Wi-Fi TCP; normal desktop launch succeeded. Never disable firewall or expose public networks.
- [x] Actual updated Android app USB QR pairing and heartbeat verified on Realme P1; test client cleanup verified.
- [x] Receiver stop observed in local log; Phone2Pad ADB reverse mapping removed.
- [x] Confirmed physical cable disconnect/reconnect while the companion remained open.
- [ ] Test QR cancellation, unrelated QR, expired QR after receiver restart and re-pair; verify no manual token entry and no credential persistence.
- [ ] Verify PS/Xbox arrows and default spacing at target resolutions; Edit → Reset if an old saved custom layout overlaps.
- [ ] Confirm each button, hold/release, all eight D-pad directions, both sticks, triggers and simultaneous multi-touch; no stuck state after finger lift, background, lock or rotation.
- [ ] Verify named layout profiles, import/export, motion calibration and PC mapping profiles on real devices.

## Priority 2 — output and reliability

- [ ] In Diagnostics only mode, verify all live inputs and zero/neutral release.
- [x] User reported working keyboard-mode gameplay in browser TekkenPlay after scan-code/preset fixes; native controller recognition is not established.
- [ ] Repeat real keyboard/mouse mapping and all rapid face-button combinations, and verify stale-state disarming.
- [ ] Measure sustained Wi-Fi and USB session reliability, RTT, sequence gaps, recovery and battery over a defined trial; CSV is diagnostic, not screen-to-game latency.
- [ ] Test up to four physical phones and independent slots.
- [ ] Evaluate a maintained virtual-gamepad backend and distribution licensing. Test additional games, complete control coverage and sustained sessions.

## Priority 3 — release readiness

- [x] Ran the Android Gradle JVM tests and the available instrumentation smoke test in the development environment.
- [ ] Validate fresh Windows setup with Python/Tk and Android scan module; test debug ZIP install instructions.
- [ ] Review threat model, optional encrypted transport, third-party dependencies/artwork licensing and project license.
- [ ] Maintainer acceptance review and versioned release after hardware validation; source integration is not a production release.

A passed software test does not establish actual phone-to-PC connectivity, game recognition, latency or battery performance.
