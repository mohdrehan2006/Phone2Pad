# Release and validation checklist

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

## Priority 1 — physical connection and controls

- [x] Real Android app authenticated twice over Wi-Fi after normal Windows desktop launch and a user-approved scoped Private-network firewall rule. First session disconnected; subsequent session authenticated; receiver then stopped. Long-duration Wi-Fi stability and individual controller inputs remain pending.
- [x] Wi-Fi troubleshooting: confirmed phone/PC same subnet and local receiver bind; user-approved Private inbound TCP 45820 rule verified. Managed terminal listener did not receive Wi-Fi TCP; normal desktop launch succeeded. Never disable firewall or expose public networks.
- [x] Actual updated Android app USB QR pairing and heartbeat verified on Realme P1; test client cleanup verified.
- [x] Receiver stop observed in local log; Phone2Pad ADB reverse mapping removed.
- [ ] Confirm physical cable disconnect/reconnect while the companion remains open.
- [ ] Test QR cancellation, unrelated QR, expired QR after receiver restart and re-pair; verify no manual token entry and no credential persistence.
- [ ] Verify PS/Xbox arrows and default spacing at target resolutions; Edit → Reset if an old saved custom layout overlaps.
- [ ] Confirm each button, hold/release, all eight D-pad directions, both sticks, triggers and simultaneous multi-touch; no stuck state after finger lift, background, lock or rotation.
- [ ] Verify named layout profiles, import/export, motion calibration and PC mapping profiles on real devices.

## Priority 2 — output and reliability

- [ ] In Diagnostics only mode, verify all live inputs and zero/neutral release.
- [ ] Test real keyboard/mouse mapping in a harmless target and confirm F12, disconnect and stale-state disarming (no automatic re-arm).
- [ ] Measure sustained Wi-Fi and USB session reliability, RTT, sequence gaps, recovery and battery over a defined trial; CSV is diagnostic, not screen-to-game latency.
- [ ] Test up to four physical phones and independent slots.
- [ ] Review maintained signed virtual-gamepad backend, license and compatibility; approve installation separately. Test Windows controller recognition and games before claiming native gamepad support.

## Priority 3 — release readiness

- [ ] Run Gradle test task and Android instrumentation tests in standard CI/dev environment.
- [ ] Validate fresh Windows setup with Python/Tk and Android scan module; test debug ZIP install instructions.
- [ ] Review threat model, optional encrypted transport, third-party dependencies/artwork licensing and project license.
- [ ] Maintainer review and merge; publish versioned release only after hardware acceptance.

A passed software test does not establish actual phone-to-PC connectivity, game recognition, latency or battery performance.
