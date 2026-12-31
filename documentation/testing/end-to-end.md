# End-to-end validation plan

## Automated and build verification

- Run Windows unittest suite; no OS input or driver changes. Verify HMAC, malformed/replayed packets, axis bounds, mapping, profile serialization, mock virtual backend, socket pair/timeout.
- Run Android :app:assembleDebug and :app:testDebugUnitTest. Install debug APK on physical device.
- Inspect dashboard at actual Windows screen scaling. Ensure all controls and metrics fit.

## Physical phone + PC checklist

1. Connect both devices to trusted Wi-Fi. Start receiver. Scan the displayed QR. Try an unrelated or expired QR separately; it must not allocate a slot. Confirm no manual token fields or copy/paste options exist.
2. Select Xbox/PlayStation and Continue. Verify player slot plus round-trip status. Dashboard should show live packet count.
3. Test each enlarged face button with rapid taps, each adjacent + combo zone, and opposite buttons using two fingers. Verify the PC receives both pressed states and releases together. Leave the controller visible beyond the usual idle display timeout, then repeat after a brief focus interruption and full background/return. Press face buttons while moving opposite stick; then two sticks plus trigger. Check simultaneous states, direction, analog range and complete neutral release. Test diagonal D-pad and opposing directions. Test app background/lock and USB unplug (Wi-Fi may remain connected).
4. With diagnostics, drag a control in Edit mode, verify no gameplay pressed state, resize/opacity, save named profile, exit/reopen/import it. Test tilt enable/calibrate then tilt gently.
5. Use Edit mapping to select a layout, choose key-picker buttons, verify independent bindings and apply the TekkenPlay Player 1 preset. Before real output, choose a harmless test target (e.g. blank Notepad for keyboard mapping), enable one connected player's output only after all controls are neutral. Verify release and F12. Do not test against protected/elevated applications.
6. Disconnect Wi-Fi while a button is held; confirm output disarms within timeout plus UI scheduling. Reconnect and verify it stays disarmed until manually enabled. Test additional phones for independent player slots.
7. For optional virtual controller, explicitly choose an approved signed backend first. In Windows joy.cpl verify sticks/buttons/triggers; then a compatible game. Do not claim recognition until tested.
8. Export diagnostic CSV for a 10-minute run. Record phone RTT, inter-arrival distribution and sequence gaps. TCP sequence gaps are not packet loss. For real button-to-game latency use external measurement/input-camera methodology. Compare recovery after Wi-Fi off/on and battery drain over a fixed trial. Record device, Windows version, network settings and trial length.

## Validation limits

A successful build or software-loopback test cannot establish real physical multi-touch, Wi-Fi reliability, Windows game recognition, real-world latency, or battery efficiency. Document observed results, not assumptions.
