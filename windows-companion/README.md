# Windows companion

Run start.bat from a normal Windows desktop session. It starts Wi-Fi pairing explicitly, even when an authorized USB-debugging phone is attached. Use start-usb.bat for explicit USB, or use the Wi-Fi / USB cable buttons to select a transport after stopping the receiver. You can also run python app.py --pair for Wi-Fi. Python 3.10 or newer with Tk is sufficient for connectivity, live diagnostics and native Windows keyboard/mouse output. No administrative rights should be needed. Use a private trusted LAN only.

## Connection troubleshooting

The dashboard ranks active physical Windows adapters, preferring those with a gateway and Wi-Fi where applicable; virtual/VPN and link-local addresses are ranked lower. It detects addresses through a read-only PowerShell query, with a hostname fallback if the query fails. Select the actual interface shared with your phone; no ranking can know which network the phone uses. Stop the receiver and use Refresh IPs after changing Wi-Fi or hotspot. If no address is found, enter the PC's actual private IPv4 manually or use the USB launcher. LAN mode never defaults to loopback.

The connection card has an inline QR, bound endpoint, relay status and live counters (without displaying the secret as text). Counters reset on receiver start:
- **TCP 0:** traffic has not reached this listener; verify IP, network, guest isolation and trusted private firewall access, or ADB reverse for USB.
- **TCP > 0 but Paired 0:** a TCP connection reached the receiver; verify the current QR and look at the most recent notice. A pairing may still be in progress.
- **Pairing errors / Busy:** failed or aborted handshakes / capacity or pending-handshake limits. A valid fifth phone gets a signed slots-full response; existing players remain connected.
- **Paired:** cumulative successful handshakes (including reconnects), not simultaneous player count. Never automatically re-arm after reconnect.

The companion never changes firewall rules. A successful socket test on localhost does not establish Wi-Fi or USB connectivity. Actual Wi-Fi pairing was verified after a normal Windows desktop launch and user-approved scoped private-network firewall permission. If a managed execution session cannot accept LAN traffic, close that receiver and launch start.bat from the normal desktop. Do not disable firewall or allow public-network access.

## Output modes

- **Diagnostics only:** default; no keyboard, mouse or virtual controller output.
- **Keyboard + mouse:** locally arm a player, then focus a suitable game/application. Windows SendInput maps the left stick to WASD, right stick to relative mouse movement, buttons to keys and triggers to mouse clicks. Windows may reject input to an elevated or protected application. Do not run as administrator merely to bypass restrictions.
- **Virtual Xbox (optional):** adapter uses the documented vgamepad VX360Gamepad interface, and only when a user intentionally enables this backend. Both phone controller layouts map to Xbox button positions. It requires a compatible preinstalled vgamepad library and driver. This adapter is unverified on a real virtual device.

ViGEmBus was retired and will not receive updates. The upstream vgamepad library's Windows installation can install a driver automatically, so do not run its installer without reviewing the driver, license and approval. See upstream:
- https://docs.nefarius.at/projects/ViGEm/End-of-Life/
- https://github.com/yannbouteiller/vgamepad

A maintained, signed and redistributable replacement must be independently evaluated before shipping virtual gamepad support. This project does not bundle a kernel driver or claim that games recognize one.

## Mapping profiles

**Edit mapping** opens a visual editor. Select PlayStation, Xbox, Virtual Xbox or Sticks & triggers, then click a binding and choose a key/button in the picker (or press a supported keyboard key). Select **Unassigned** to disable a binding. Profile presets include default Keyboard + mouse and TekkenPlay Player 1. Name and Apply mapping to save; explicit Enable output is still required. The two keyboard layouts remain independent. Stick and motion toggles, mouse speed, trigger bindings and analog threshold can be changed without JSON editing. Existing JSON profiles remain importable/exportable; the active profile is stored locally in active-profile.json (ignored by Git).

Keyboard output uses physical Windows scan codes where available, with a virtual-key fallback. Native virtual Xbox mode still requires a separately approved driver. The local log records output arm/disarm/errors but does not record key presses.

## Safety and diagnostics

The receiver generates a new 128-bit secret for each start. No secret is written to diagnostic logs. Select the private LAN interface; The dashboard uses QR-only pairing; UDP discovery is disabled. The launcher starts the receiver and the operator can stop/restart it. Output requires a fresh connected player with centered controls and separate Enable output. F12 stops output; disconnect/timeout, overflow and slot/mode/profile changes disarm it. Output is not automatically rearmed after reconnect.

The diagnostics show current states, sequence gaps, and receiver inter-arrival intervals. These are not network packet-loss or end-to-end latency measurements. The phone reports round-trip acknowledgement time. CSV includes monotonic receiver timestamps, slot, sequence and sampled inter-arrival values. Use the documented test plan for physical verification.

## Tests

Run python -m unittest -v. The suite covers HMAC, validation, replay/session rejection, state mapping, release handling, profile validation, mocked virtual output, authenticated localhost stream and disconnect timeout. It does not invoke real OS input or install any driver.

Use Show pairing QR after starting the receiver. The QR includes the IP, port and strong token; it is the only pairing method exposed to users. The QR is a local secret; don't share it. For a USB debugging relay, use start-usb.bat.

## USB developer testing

Install Android SDK Platform Tools and connect one authorized USB debugging phone. Run start-usb.bat; it binds 127.0.0.1:45820 before managing the temporary ADB reverse mapping. Wait until the connection card says USB relay ready, then scan the inline QR. The receiver retains the same QR while running and automatically restores an absent mapping when the same authorized USB phone reconnects. It will not overwrite another target on the port or automatically switch to a different phone. Close normally to remove the exact Phone2Pad relay; an identical leftover mapping is adopted safely on the next start. A receiver restart still requires scanning a fresh QR. Physical USB pairing and heartbeat have been verified with the Android UI; repeated automatic cable-reconnect and sustained gameplay testing remain pending. See [release checklist](../documentation/testing/release-checklist.md).

## Desktop dashboard

The redesigned dark dashboard includes a Wi-Fi / USB cable selector. USB mode binds only 127.0.0.1:45820 and uses the authorized USB ADB reverse relay; it does not require Wi-Fi or a router. USB debugging and an authorized cable connection are currently required. The dashboard shows the inline pairing QR, selected endpoint, USB readiness, four player slots, live controller schematic and input metrics. Output remains disabled until explicitly armed. Local rotating companion.log records receiver/session/relay events without tokens or device serials; it is ignored by Git. Run the launcher from the normal Windows desktop rather than a temporary command execution session to keep it alive during phone testing.
