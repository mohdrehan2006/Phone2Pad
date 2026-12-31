"""Output adapters. Real OS input is constructed only after the operator arms it."""
import ctypes
from ctypes import wintypes
import json
import os
from dataclasses import asdict, dataclass, field
from protocol import BUTTONS, State

DEFAULT_MAP = {
    "DPAD_UP": "UP", "DPAD_DOWN": "DOWN", "DPAD_LEFT": "LEFT", "DPAD_RIGHT": "RIGHT",
    "LEFT_SHOULDER": "Q", "RIGHT_SHOULDER": "E", "L3": "SHIFT", "R3": "CTRL",
    "FACE_TOP": "R", "FACE_RIGHT": "ESC", "FACE_BOTTOM": "SPACE", "FACE_LEFT": "F",
    "VIEW": "TAB", "MENU": "ENTER", "GUIDE": None, "SHARE": "TAB",
    "KEYBOARD": None, "SETTINGS": None,
}
KEYS = {**{chr(c): c for c in range(65, 91)}, **{str(n): 48+n for n in range(10)},
        "UP": 0x26, "DOWN": 0x28, "LEFT": 0x25, "RIGHT": 0x27,
        "SPACE": 0x20, "ENTER": 0x0D, "ESC": 0x1B, "TAB": 0x09,
        "SHIFT": 0x10, "CTRL": 0x11, "LMB": None, "RMB": None}
XBOX_NAMES = {
    "DPAD_UP": "XUSB_GAMEPAD_DPAD_UP", "DPAD_DOWN": "XUSB_GAMEPAD_DPAD_DOWN",
    "DPAD_LEFT": "XUSB_GAMEPAD_DPAD_LEFT", "DPAD_RIGHT": "XUSB_GAMEPAD_DPAD_RIGHT",
    "LEFT_SHOULDER": "XUSB_GAMEPAD_LEFT_SHOULDER", "RIGHT_SHOULDER": "XUSB_GAMEPAD_RIGHT_SHOULDER",
    "L3": "XUSB_GAMEPAD_LEFT_THUMB", "R3": "XUSB_GAMEPAD_RIGHT_THUMB",
    "FACE_TOP": "XUSB_GAMEPAD_Y", "FACE_RIGHT": "XUSB_GAMEPAD_B",
    "FACE_BOTTOM": "XUSB_GAMEPAD_A", "FACE_LEFT": "XUSB_GAMEPAD_X",
    "VIEW": "XUSB_GAMEPAD_BACK", "SHARE": "XUSB_GAMEPAD_BACK",
    "MENU": "XUSB_GAMEPAD_START", "GUIDE": "XUSB_GAMEPAD_GUIDE",
}


@dataclass
class Profile:
    name: str = "Keyboard + mouse"
    buttons: dict = field(default_factory=lambda: dict(DEFAULT_MAP))
    playstation_buttons: dict = field(default_factory=lambda: dict(DEFAULT_MAP))
    virtual_buttons: dict = field(default_factory=lambda: {b: b for b in XBOX_NAMES})
    left_stick: bool = True
    right_stick: bool = True
    motion_mouse: bool = False
    trigger_keys: list = field(default_factory=lambda: ["RMB", "LMB"])
    mouse_speed: float = 700
    threshold: float = .45

    def to_json(self):
        return json.dumps({"version": 1, **asdict(self)}, indent=2)

    @classmethod
    def from_json(cls, text):
        if len(text) > 32768:
            raise ValueError("Profile exceeds 32 KB")
        raw = json.loads(text)
        if not isinstance(raw, dict) or raw.get("version") != 1:
            raise ValueError("Unknown profile version")
        data = {k: v for k, v in raw.items() if k != "version"}
        profile = cls(**data)
        if not isinstance(profile.name, str) or not 1 <= len(profile.name) <= 80:
            raise ValueError("Invalid profile name")
        for mapping in (profile.buttons, profile.playstation_buttons):
            if not isinstance(mapping, dict) or any(k not in BUTTONS or (v is not None and (not isinstance(v, str) or v not in KEYS)) for k,v in mapping.items()):
                raise ValueError("Invalid keyboard mapping")
        if not isinstance(profile.virtual_buttons, dict) or any(k not in BUTTONS or (v is not None and (not isinstance(v, str) or v not in XBOX_NAMES)) for k,v in profile.virtual_buttons.items()):
            raise ValueError("Invalid virtual mapping")
        if not isinstance(profile.trigger_keys, list) or len(profile.trigger_keys) != 2 or any(v is not None and (not isinstance(v, str) or v not in KEYS) for v in profile.trigger_keys):
            raise ValueError("Invalid trigger mapping")
        for setting in (profile.left_stick, profile.right_stick, profile.motion_mouse):
            if type(setting) is not bool:
                raise ValueError("Invalid toggle")
        if type(profile.mouse_speed) not in (int,float) or not 30 <= profile.mouse_speed <= 2500:
            raise ValueError("Mouse speed out of range")
        if type(profile.threshold) not in (int,float) or not .1 <= profile.threshold <= .95:
            raise ValueError("Threshold out of range")
        return profile


def keyboard_keys(state, profile):
    mapping = profile.playstation_buttons if state.controller == "PLAYSTATION" else profile.buttons
    keys = {mapping.get(b) for b in state.buttons}
    if profile.left_stick:
        for value, positive, negative in ((state.lx, "D", "A"), (state.ly, "W", "S")):
            if value >= profile.threshold:
                keys.add(positive)
            elif value <= -profile.threshold:
                keys.add(negative)
    if state.lt >= profile.threshold:
        keys.add(profile.trigger_keys[0])
    if state.rt >= profile.threshold:
        keys.add(profile.trigger_keys[1])
    keys.discard(None)
    return keys


class Backend:
    def update(self, state):
        pass

    def tick(self, dt):
        pass

    def release(self):
        pass

    def close(self):
        self.release()


class Diagnostics(Backend):
    pass


class MouseInput(ctypes.Structure):
    _fields_ = [("dx", wintypes.LONG), ("dy", wintypes.LONG), ("mouseData", wintypes.DWORD),
                ("dwFlags", wintypes.DWORD), ("time", wintypes.DWORD), ("extra", ctypes.c_size_t)]


class KeyboardInput(ctypes.Structure):
    _fields_ = [("wVk", wintypes.WORD), ("wScan", wintypes.WORD), ("dwFlags", wintypes.DWORD),
                ("time", wintypes.DWORD), ("extra", ctypes.c_size_t)]


class HardwareInput(ctypes.Structure):
    _fields_ = [("uMsg", wintypes.DWORD), ("wParamL", wintypes.WORD), ("wParamH", wintypes.WORD)]


class InputUnion(ctypes.Union):
    _fields_ = [("mi", MouseInput), ("ki", KeyboardInput), ("hi", HardwareInput)]


class Input(ctypes.Structure):
    _fields_ = [("type", wintypes.DWORD), ("data", InputUnion)]


def keyboard_event(name, down, scan):
    """Construct a physical-key SendInput event, falling back to the virtual key."""
    flags = 0 if down else 0x0002  # KEYEVENTF_KEYUP
    if scan and (scan >> 8) in (0, 0xE0):
        flags |= 0x0008  # KEYEVENTF_SCANCODE
        if scan >> 8 == 0xE0:
            flags |= 0x0001  # KEYEVENTF_EXTENDEDKEY
        return Input(1, InputUnion(ki=KeyboardInput(0, scan & 0xFF, flags, 0, 0)))
    if name in ("UP", "DOWN", "LEFT", "RIGHT"):
        flags |= 0x0001
    return Input(1, InputUnion(ki=KeyboardInput(KEYS[name], 0, flags, 0, 0)))


class WinInjector:
    def __init__(self):
        if os.name != "nt":
            raise OSError("Keyboard/mouse output requires Windows")
        self.user = ctypes.WinDLL("user32", use_last_error=True)
        self.user.SendInput.argtypes = (wintypes.UINT, ctypes.POINTER(Input), ctypes.c_int)
        self.user.SendInput.restype = wintypes.UINT
        self.user.MapVirtualKeyW.argtypes = (wintypes.UINT, wintypes.UINT)
        self.user.MapVirtualKeyW.restype = wintypes.UINT

    def send(self, event):
        if self.user.SendInput(1, ctypes.byref(event), ctypes.sizeof(Input)) != 1:
            raise OSError("SendInput rejected by Windows (possibly an elevated target)")

    def key(self, name, down):
        if name in ("LMB", "RMB"):
            flags = {"LMB": (2,4), "RMB": (8,16)}[name][not down]
            self.send(Input(0, InputUnion(mi=MouseInput(0, 0, 0, flags, 0, 0))))
        else:
            scan = self.user.MapVirtualKeyW(KEYS[name], 4)  # MAPVK_VK_TO_VSC_EX
            self.send(keyboard_event(name, down, scan))

    def move(self, dx, dy):
        if dx or dy:
            self.send(Input(0, InputUnion(mi=MouseInput(dx,dy,0,1,0,0))))


class KeyboardMouse(Backend):
    def __init__(self, profile, injector=None):
        self.profile = profile
        self.injector = injector or WinInjector()
        self.held = set()
        self.state = State()
        self.remainder = [0., 0.]

    def update(self, state):
        next_keys = keyboard_keys(state, self.profile)
        for key in sorted(self.held - next_keys):
            self.injector.key(key, False)
            self.held.remove(key)
        for key in sorted(next_keys - self.held):
            self.injector.key(key, True)
            self.held.add(key)
        self.state = state

    def tick(self, dt):
        x = self.state.rx if self.profile.right_stick else 0
        y = self.state.ry if self.profile.right_stick else 0
        if self.profile.motion_mouse:
            x += self.state.tilt_x
            y += self.state.tilt_y
        speed = self.profile.mouse_speed
        x = max(-1, min(1, x)) * speed * dt + self.remainder[0]
        y = -max(-1, min(1, y)) * speed * dt + self.remainder[1]
        dx, dy = int(x), int(y)
        self.remainder[:] = [x-dx,y-dy]
        self.injector.move(dx,dy)

    def release(self):
        # Attempt all releases, even if one operation fails.
        errors = []
        for key in sorted(self.held):
            try:
                self.injector.key(key, False)
                self.held.remove(key)
            except OSError as exc:
                errors.append(exc)
        self.state = State()
        self.remainder[:] = [0,0]
        if errors:
            raise errors[0]


class VirtualXbox(Backend):
    """Optional adapter for an already approved vgamepad installation; never installs a driver."""
    def __init__(self, profile, module=None, pad=None):
        if module is None:
            import vgamepad as module
        self.module = module
        self.pad = pad if pad is not None else module.VX360Gamepad()
        self.profile = profile

    def update(self, state):
        self.pad.reset()
        for source in state.buttons:
            target = self.profile.virtual_buttons.get(source)
            if target in XBOX_NAMES:
                self.pad.press_button(button=getattr(self.module.XUSB_BUTTON, XBOX_NAMES[target]))
        self.pad.left_joystick_float(x_value_float=state.lx, y_value_float=state.ly)
        self.pad.right_joystick_float(x_value_float=state.rx, y_value_float=state.ry)
        self.pad.left_trigger_float(value_float=state.lt)
        self.pad.right_trigger_float(value_float=state.rt)
        self.pad.update()

    def release(self):
        self.pad.reset()
        self.pad.update()


def emergency_pressed():
    return os.name == "nt" and bool(ctypes.windll.user32.GetAsyncKeyState(0x7B) & 0x8000)
