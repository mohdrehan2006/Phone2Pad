"""Phone2Pad wire protocol v1. Standard library only."""
import hashlib
import hmac
import json
import math
import re
from dataclasses import dataclass

VERSION = 1
PORT = 45820
DISCOVERY_PORT = 45821
MAX_FRAME = 4096
TIMEOUT = 0.75
BUTTONS = frozenset(("DPAD_UP", "DPAD_DOWN", "DPAD_LEFT", "DPAD_RIGHT",
    "LEFT_SHOULDER", "RIGHT_SHOULDER", "L3", "R3", "FACE_TOP",
    "FACE_RIGHT", "FACE_BOTTOM", "FACE_LEFT", "VIEW", "MENU", "GUIDE",
    "SHARE", "KEYBOARD", "SETTINGS"))
HEX32 = re.compile(r"^[0-9a-f]{32}$")
HEX64 = re.compile(r"^[0-9a-f]{64}$")


class ProtocolError(ValueError):
    pass


def valid_token(token):
    return isinstance(token, str) and bool(HEX32.fullmatch(token))


def encode(obj, token):
    body = json.dumps(obj, separators=(",", ":"), ensure_ascii=True, allow_nan=False)
    signature = hmac.new(token.encode("ascii"), body.encode("utf-8"), hashlib.sha256).hexdigest()
    data = json.dumps({"body": body, "mac": signature}, separators=(",", ":")).encode("utf-8") + b"\n"
    if len(data) > MAX_FRAME:
        raise ProtocolError("Frame too large")
    return data


def decode(line, token):
    if not line or len(line) > MAX_FRAME or not line.endswith(b"\n"):
        raise ProtocolError("Invalid frame length")
    try:
        envelope = json.loads(line)
        body, signature = envelope["body"], envelope["mac"]
        if not isinstance(body, str) or not isinstance(signature, str) or not HEX64.fullmatch(signature):
            raise ProtocolError("Invalid envelope")
        expected = hmac.new(token.encode("ascii"), body.encode("utf-8"), hashlib.sha256).hexdigest()
        if not hmac.compare_digest(expected, signature):
            raise ProtocolError("Authentication failed")
        result = json.loads(body)
        if not isinstance(result, dict):
            raise ProtocolError("Invalid payload")
        return result
    except (ValueError, TypeError, KeyError, UnicodeError) as exc:
        raise ProtocolError(str(exc)) from exc


def number(value, minimum, maximum):
    if type(value) not in (int, float) or not minimum <= value <= maximum or not math.isfinite(value):
        raise ProtocolError("Invalid axis")
    return float(value)


@dataclass(frozen=True)
class State:
    controller: str = "XBOX"
    buttons: frozenset = frozenset()
    lx: float = 0
    ly: float = 0
    rx: float = 0
    ry: float = 0
    lt: float = 0
    rt: float = 0
    tilt_x: float = 0
    tilt_y: float = 0


def parse_state(obj, session, previous_seq):
    if obj.get("type") != "state" or obj.get("session") != session or (type(obj.get("v")) is not int or obj.get("v") != VERSION):
        raise ProtocolError("Wrong session or type")
    seq = obj.get("seq")
    if type(seq) is not int or not previous_seq < seq <= 2**63 - 1:
        raise ProtocolError("Non-monotonic sequence")
    controller = obj.get("controller")
    buttons = obj.get("buttons")
    if controller not in ("XBOX", "PLAYSTATION") or not isinstance(buttons, list) or len(buttons) > len(BUTTONS):
        raise ProtocolError("Invalid controller or buttons")
    if any(not isinstance(b, str) or b not in BUTTONS for b in buttons) or len(set(buttons)) != len(buttons):
        raise ProtocolError("Unknown or duplicate button")
    if {"DPAD_LEFT", "DPAD_RIGHT"} <= set(buttons) or {"DPAD_UP", "DPAD_DOWN"} <= set(buttons):
        raise ProtocolError("Conflicting D-pad directions")
    try:
        state = State(controller, frozenset(buttons), *(number(obj[k], -1, 1) for k in ("lx", "ly", "rx", "ry")),
                      *(number(obj[k], 0, 1) for k in ("lt", "rt")),
                      number(obj.get("tiltX", 0), -1, 1), number(obj.get("tiltY", 0), -1, 1))
    except KeyError as exc:
        raise ProtocolError("Missing axis") from exc
    return seq, state
