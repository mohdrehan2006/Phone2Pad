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
- [ ] Build updated Android APK; verify refusal, timeout, stale QR and full-slot messages on real devices.
- [ ] Verify packaged companion includes the network adapter module.

## Priority 1 — physical connection and controls

- [ ] Launch companion from a normal Windows desktop session; scan Wi-Fi QR on same trusted Wi-Fi. Verify authenticated player slot and live packets. **Known blocker:** receiver listened locally but the phone reported PC unreachable/firewall; exact cause not established.
- [ ] If blocked, check correct Wi-Fi IPv4, guest-network isolation and trusted private firewall permission. Never disable firewall or expose public networks. Try USB development relay using `start-usb.bat`.
- [ ] Test USB pairing and normal close/relay cleanup on one authorized physical phone.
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
