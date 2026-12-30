# Protocol v1 & security

Transport: TCP IPv4 port 45820 by default, with newline-delimited UTF-8 JSON frames limited to 4096 bytes including newline. QR is the only pairing method exposed. Optional legacy receiver UDP discovery is disabled by default and unused by the two UIs. USB development relay binds 127.0.0.1:45820.

## Session

1. Windows starts a listener on the explicitly chosen private IPv4 address; creates random 32-lowercase-hex-character pairing token (128 bits). The QR provides the secret out of band, with no manual input.
2. Server sends unsigned {"type":"challenge","v":1,"nonce":"<32 hex>"}.
3. Client sends authenticated hello: type hello, v 1, session equal to server nonce, clientNonce (random 32 hex).
4. Server verifies signature and session, assigns an available slot 1–4, sends authenticated welcome echoing server session and client nonce and including slot. Client verifies the response before sending states. If all slots are occupied, the server may instead send an authenticated reject (type reject, v 1, session, clientNonce, reason slots_full) and close. The client verifies the same nonces and signature before reporting capacity; older clients report a generic pairing rejection and retry.
5. Client sends authenticated state messages with increasing sequence starting at 0 and waits for authenticated ack (type ack, v, session, seq). It submits changes as they occur and otherwise sends a full-state heartbeat approximately every 33 ms. Queued transitions are bounded; overflow coalesces to the newest state.
6. Each connection is independent. After 750 ms without valid input, output disarms but a transient pause may leave the session alive. The streaming socket timeout is 2.5 seconds; the client retries after about 1.8 seconds. A new random server nonce prevents old-session replay. Receiver disarms OS output on disconnect or timeout; no automatic rearm.

Every authenticated frame is an envelope:
{"body":"<the exact serialized JSON string>","mac":"<64 lower-case hex chars>"}
HMAC-SHA256 key = ASCII bytes of pairing token; signed content = exact UTF-8 bytes of body. Verify with constant-time compare. No canonicalization or JSON reserialization before signature validation.

## State payload

{"type":"state","v":1,"session":"<nonce>","seq":0,"controller":"XBOX","buttons":["FACE_BOTTOM"],"lx":0.0,"ly":0.0,"rx":0.0,"ry":0.0,"lt":0.0,"rt":0.0,"tiltX":0.0,"tiltY":0.0}

controller = XBOX or PLAYSTATION. Buttons are unique console-neutral names defined by ControllerButton/protocol.BUTTONS; D-pad opposites are neutralized on Android and rejected on receiver. Stick and tilt axes range [-1,1] (positive right/up); triggers range [0,1]. Values must be finite, valid JSON numbers. Edit/settings state, pairing token, player names and input history are not included in exported CSV. Server tracks sequences and receiver timestamps, not synchronized phone timestamps. RTT on phone includes entire acknowledgement roundtrip, not screen-to-game latency.

## Boundaries

- Integrity and authentication, not confidentiality: TCP payload is readable by a passive LAN observer. Use only a trusted private LAN; never port-forward.
- 128-bit random pairing token, independent session and client nonces; token not sent in plaintext and not stored on disk by application.
- QR validation accepts private/link-local IPv4 or USB loopback; public/wildcard addresses are rejected. Token authentication is the real pairing mechanism.
- Frame size and queue bounds, per-session timeout, slot cap, validation and explicit output arming reduce risks; this is not a formal security audit, encrypted transport or protection against all denial-of-service attacks.
- Windows Firewall access is a user decision. No firewall rules, antivirus exceptions or driver installations are automatically changed.
- No output if the server is stopped, player is disconnected or stale, event queue overflows, or F12 is pressed. A hard process/OS crash cannot guarantee synthesized key release; manually release any affected input and restart the app if required.

## QR pairing
QR payload is ASCII P2P1|<IPv4>|<port>|<32 hex token>. It supplies pairing details instead of weakening the random secret to a guessable short PIN. Treat the QR as a password. Scan using Google Code Scanner (on-device scanning in Google Play services). Valid settings apply automatically; no manual or clipboard pairing is exposed. QR does not bypass connectivity/firewall requirements.
