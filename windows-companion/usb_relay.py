"""Own the Phone2Pad ADB reverse relay for the lifetime of the receiver."""
import logging
import os
from pathlib import Path
import subprocess
import threading

from protocol import PORT

LOG = logging.getLogger("phone2pad")
ENDPOINT = f"tcp:{PORT}"


def relay_mapping(output):
    """Return the local target for our remote port, if any."""
    for line in output.splitlines():
        fields = line.split()
        if len(fields) >= 2 and fields[-2] == ENDPOINT:
            return fields[-1]
    return None


def adb_executable():
    sdk = Path(os.environ.get("LOCALAPPDATA", "")) / "Android" / "Sdk" / "platform-tools" / "adb.exe"
    return str(sdk) if sdk.is_file() else "adb"


def authorized_usb_available(runner=subprocess.run):
    """Select USB only when one authorized wired ADB device is present."""
    try:
        result = runner([adb_executable(), "-d", "get-state"], capture_output=True,
                        text=True, encoding="utf-8", errors="replace", timeout=2.5,
                        creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
        return result.returncode == 0 and result.stdout.strip() == "device"
    except (OSError, subprocess.SubprocessError):
        return False


class UsbRelay:
    """Reconnect a single authorized USB phone without changing the QR secret."""

    def __init__(self, runner=subprocess.run, interval=1.5):
        self.adb = adb_executable()
        self.runner = runner
        self.interval = interval
        self.serial = None
        self.owned = False
        self.ready = False
        self.message = "Waiting for USB debugging"
        self.stop_event = threading.Event()
        self.thread = None

    def command(self, *args):
        return self.runner([self.adb, *args], capture_output=True, text=True,
                           encoding="utf-8", errors="replace", timeout=2.5,
                           creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))

    def set_status(self, ready, message):
        if self.message != message:
            LOG.info("USB: %s", message)
        self.ready, self.message = ready, message

    def check_once(self):
        try:
            device = self.command("-d", "get-serialno")
            serial = device.stdout.strip()
            if device.returncode or not serial or serial == "unknown":
                self.set_status(False, "USB unavailable. Connect and authorize one phone.")
                return
            if self.serial is None:
                self.serial = serial
            if serial != self.serial:
                self.set_status(False, "Different phone attached. Restart the receiver to switch.")
                return
            listing = self.command("-s", self.serial, "reverse", "--list")
            if listing.returncode:
                self.set_status(False, "USB debugging unavailable. Unlock and authorize your phone.")
                return
            target = relay_mapping(listing.stdout)
            if target is not None and target != ENDPOINT:
                self.set_status(False, "USB port conflict. Another relay uses this port.")
                return
            if target is None:
                result = self.command("-s", self.serial, "reverse", "--no-rebind", ENDPOINT, ENDPOINT)
                if result.returncode:
                    self.set_status(False, "Unable to create USB relay. Retrying.")
                    return
            # Receiver already owns loopback port; an existing exact mapping
            # left by a previous Phone2Pad run can safely be adopted.
            self.owned = True
            self.set_status(True, "USB relay ready. Scan the current QR.")
        except (OSError, subprocess.SubprocessError):
            self.set_status(False, "ADB unavailable. Check cable and platform tools.")

    def run(self):
        try:
            while not self.stop_event.is_set():
                self.check_once()
                self.stop_event.wait(self.interval)
        finally:
            self.cleanup()

    def start(self):
        self.thread = threading.Thread(target=self.run, name="phone2pad-usb", daemon=True)
        self.thread.start()

    def cleanup(self):
        if not self.owned or not self.serial:
            return
        try:
            listing = self.command("-s", self.serial, "reverse", "--list")
            if listing.returncode == 0 and relay_mapping(listing.stdout) == ENDPOINT:
                self.command("-s", self.serial, "reverse", "--remove", ENDPOINT)
        except (OSError, subprocess.SubprocessError):
            pass
        self.owned = self.ready = False

    def stop(self):
        self.stop_event.set()
        if self.thread:
            # ADB calls have bounded timeouts; normal closure removes our mapping.
            self.thread.join(timeout=8)
