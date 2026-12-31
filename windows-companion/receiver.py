"""Authenticated LAN receiver; diagnostics only until a local operator arms output."""
import json
import logging
import queue
import secrets
import socket
import threading
import time
from dataclasses import dataclass
from protocol import (VERSION, PORT, DISCOVERY_PORT, MAX_FRAME, TIMEOUT, HEX32,
                      ProtocolError, State, encode, decode, parse_state, valid_token)


@dataclass(frozen=True)
class Event:
    slot: int
    kind: str
    value: object = None


LOG = logging.getLogger("phone2pad")


STREAM_TIMEOUT = 2.5  # transport retry threshold; output still disarms at 750 ms


class Receiver:
    def __init__(self, host, port=PORT, token=None, limit=4, discovery=False):
        self.host, self.port = host, port
        self.token = token or secrets.token_hex(16)
        if not valid_token(self.token):
            raise ValueError("Token must be 32 lowercase hexadecimal characters")
        self.limit = limit
        self.discovery = discovery
        self.events = queue.Queue(maxsize=2048)
        self.lock = threading.Lock()
        self.stop_event = threading.Event()
        self.clients = {}
        self.pending = set()
        self.listener = None
        self.discovery_socket = None
        self.threads = []
        self.overflow = threading.Event()
        self.stats = {"tcp": 0, "paired": 0, "rejected": 0, "busy": 0}

    def connection_stats(self):
        with self.lock:
            return dict(self.stats)

    def emit(self, event):
        try:
            self.events.put_nowait(event)
        except queue.Full:
            self.overflow.set()

    def start(self):
        if self.listener is not None:
            raise RuntimeError("Already started")
        listener = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
        try:
            listener.bind((self.host, self.port))
            listener.listen(8)
            listener.settimeout(.25)
        except Exception:
            listener.close()
            raise
        self.listener = listener
        self.port = listener.getsockname()[1]
        LOG.info("Receiver listening on local port %s", self.port)
        thread = threading.Thread(target=self.accept_loop, daemon=True)
        self.threads.append(thread)
        thread.start()
        if self.discovery:
            udp = None
            try:
                udp = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
                udp.bind(('', DISCOVERY_PORT))
                udp.settimeout(.25)
                self.discovery_socket = udp
                thread = threading.Thread(target=self.discovery_loop, daemon=True)
                self.threads.append(thread)
                thread.start()
            except OSError:
                if udp is not None:
                    udp.close()
                self.emit(Event(0, "notice", "Optional discovery unavailable; QR pairing still works."))

    def discovery_loop(self):
        udp = self.discovery_socket
        while not self.stop_event.is_set():
            try:
                message, address = udp.recvfrom(128)
                if message == b"PHONE2PAD_DISCOVER_V1":
                    response = json.dumps({"type": "phone2pad", "v": VERSION, "port": self.port, "host": self.host}).encode()
                    udp.sendto(response, address)
            except socket.timeout:
                continue
            except OSError:
                break

    def accept_loop(self):
        while not self.stop_event.is_set():
            try:
                conn, addr = self.listener.accept()
            except socket.timeout:
                continue
            except OSError:
                break
            with self.lock:
                if self.stop_event.is_set():
                    conn.close()
                    break
                self.stats["tcp"] += 1
                if len(self.pending) >= self.limit * 2:
                    self.stats["busy"] += 1
                    conn.close()
                    continue
                self.pending.add(conn)
            thread = threading.Thread(target=self.handle, args=(conn, addr), daemon=True)
            thread.start()

    @staticmethod
    def read_line(reader):
        line = reader.readline(MAX_FRAME + 1)
        if not line:
            raise EOFError
        if len(line) > MAX_FRAME or not line.endswith(b"\n"):
            raise ProtocolError("Oversized or unterminated frame")
        return line

    def handle(self, conn, address):
        slot = None
        stage = "pairing"
        try:
            with conn:
                conn.setsockopt(socket.IPPROTO_TCP, socket.TCP_NODELAY, 1)
                conn.setsockopt(socket.SOL_SOCKET, socket.SO_KEEPALIVE, 1)
                conn.settimeout(3)
                session = secrets.token_hex(16)
                with conn.makefile("rb") as reader:
                    conn.sendall(json.dumps({"type": "challenge", "v": VERSION, "nonce": session}).encode() + b"\n")
                    hello = decode(self.read_line(reader), self.token)
                    client_nonce = hello.get("clientNonce")
                    if (hello.get("type") != "hello" or type(hello.get("v")) is not int or hello.get("v") != VERSION
                        or hello.get("session") != session or not isinstance(client_nonce, str)
                        or not HEX32.fullmatch(client_nonce)):
                        raise ProtocolError("Invalid handshake")
                    with self.lock:
                        if self.stop_event.is_set():
                            return
                        slot = next((n for n in range(1, self.limit + 1) if n not in self.clients), None)
                        if slot is None:
                            self.stats["busy"] += 1
                        else:
                            self.clients[slot] = conn
                            self.pending.discard(conn)
                    if slot is None:
                        conn.sendall(encode({"type": "reject", "v": VERSION, "session": session,
                                            "clientNonce": client_nonce, "reason": "slots_full"}, self.token))
                        self.emit(Event(0, "notice", "All player slots occupied. Disconnect a phone to continue."))
                        return
                    conn.sendall(encode({"type": "welcome", "v": VERSION, "session": session,
                                        "clientNonce": client_nonce, "slot": slot}, self.token))
                    with self.lock:
                        self.stats["paired"] += 1
                    LOG.info("Player %s authenticated", slot)
                    self.emit(Event(slot, "connected", address[0]))
                    stage = "stream"
                    conn.settimeout(STREAM_TIMEOUT)
                    prev = -1
                    last = time.monotonic()
                    while not self.stop_event.is_set():
                        obj = decode(self.read_line(reader), self.token)
                        seq, state = parse_state(obj, session, prev)
                        now = time.monotonic()
                        if now - last > TIMEOUT:
                            self.emit(Event(slot, "stale", "Input paused; output disabled until re-armed."))
                        self.emit(Event(slot, "state", (state, now, seq, max(0, seq-prev-1))))
                        last, prev = now, seq
                        conn.sendall(encode({"type": "ack", "v": VERSION, "session": session, "seq": seq}, self.token))
        except (OSError, EOFError, ProtocolError, ValueError) as exc:
            if not self.stop_event.is_set():
                if stage == "pairing":
                    with self.lock:
                        self.stats["rejected"] += 1
                if isinstance(exc, ProtocolError):
                    reason = "Authentication or packet rejected" if stage == "pairing" else "Invalid input packet"
                elif isinstance(exc, TimeoutError):
                    reason = "Timed out waiting for " + ("pairing" if stage == "pairing" else "input")
                elif isinstance(exc, EOFError):
                    reason = "Peer closed the connection"
                else:
                    reason = "Socket ended (" + type(exc).__name__ + ")"
                msg = f"{stage.title()}: {reason}"
                LOG.info("%s", msg)
                print(msg, flush=True)
                self.emit(Event(slot or 0, "notice", msg))
        finally:
            with self.lock:
                self.pending.discard(conn)
                if slot is not None:
                    LOG.info("Player %s disconnected", slot)
                    self.emit(Event(slot, "disconnected"))
                    self.clients.pop(slot, None)

    def stop(self):
        self.stop_event.set()
        LOG.info("Receiver stopped")
        for listener in (self.listener, self.discovery_socket):
            if listener:
                listener.close()
        with self.lock:
            connections = list(self.pending) + list(self.clients.values())
        for conn in connections:
            try:
                conn.shutdown(socket.SHUT_RDWR)
            except OSError:
                pass
            conn.close()
        for thread in self.threads:
            thread.join(timeout=.5)
