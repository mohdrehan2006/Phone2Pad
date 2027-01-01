import json
import queue
import socket
import time
import unittest
from contextlib import ExitStack
from types import SimpleNamespace
from unittest.mock import Mock, patch
from app import Dashboard, allowed_host
from network import parse_adapters, local_adapters
from usb_relay import UsbRelay, relay_mapping, authorized_usb_available
from protocol import State, ProtocolError, encode, decode, parse_state
from receiver import Event, Receiver
from pairing_qr import pairing_matrix,encode_data,gf_mul
from outputs import Profile, KeyboardMouse, VirtualXbox, keyboard_keys, keyboard_event, XBOX_NAMES
from mapping_editor import apply_mapping, key_from_event

TOKEN = "0123456789abcdef0123456789abcdef"
SESSION = "11"*16


def packet(seq=0):
    return dict(type="state", v=1, session=SESSION, seq=seq, controller="XBOX",
                buttons=["FACE_BOTTOM","DPAD_UP"], lx=.5, ly=-.2, rx=0., ry=0., lt=.2, rt=.8)


class ProtocolTests(unittest.TestCase):
    def test_roundtrip(self):
        obj = packet()
        n,s = parse_state(decode(encode(obj,TOKEN),TOKEN), SESSION, -1)
        self.assertEqual(n, 0)
        self.assertEqual(s.buttons, frozenset(("FACE_BOTTOM","DPAD_UP")))
        self.assertEqual(s.rt, .8)

    def test_wrong_secret(self):
        with self.assertRaises(ProtocolError):
            decode(encode(packet(),TOKEN),"0"*32)

    def test_tampering(self):
        data = json.loads(encode(packet(),TOKEN))
        data["body"] = data["body"].replace("FACE_BOTTOM", "FACE_TOP")
        with self.assertRaises(ProtocolError):
            decode(json.dumps(data).encode()+b"\n",TOKEN)

    def test_replay(self):
        with self.assertRaises(ProtocolError):
            parse_state(packet(1),SESSION,1)

    def test_session(self):
        with self.assertRaises(ProtocolError):
            parse_state(packet(),"wrong",-1)

    def test_invalid_axis(self):
        for value in (2,float("nan"),True,"0",float("inf"),10**400):
            with self.subTest(value=value):
                with self.assertRaises(ProtocolError):
                    parse_state(dict(packet(),lx=value),SESSION,-1)

    def test_version_must_be_integer(self):
        for version in (True, 1.0, "1"):
            with self.subTest(version=version), self.assertRaises(ProtocolError):
                parse_state(dict(packet(), v=version), SESSION, -1)

    def test_invalid_button(self):
        for buttons in (["NOPE"],["FACE_BOTTOM","FACE_BOTTOM"],["DPAD_UP","DPAD_DOWN"],[5]):
            with self.subTest(buttons=buttons):
                with self.assertRaises(ProtocolError):
                    parse_state(dict(packet(),buttons=buttons),SESSION,-1)

    def test_bounds(self):
        for data in (b"a"*4097+b"\n", b"{}",b"[]\n"):
            with self.assertRaises(ProtocolError):
                decode(data,TOKEN)


class QrTests(unittest.TestCase):
    def test_pairing_matrix_and_ecc(self):
        text = "P2P1|192.168.1.8|45820|" + TOKEN
        words = encode_data(text)
        self.assertEqual(len(words),100)
        self.assertEqual(len(pairing_matrix(text)),33)
        root=1
        for _ in range(20):
            total=0
            for word in words:
                total=gf_mul(total,root)^word
            self.assertEqual(total,0)
            root=gf_mul(root,2)
        with self.assertRaises(ValueError):
            pairing_matrix("x"*79)


class AdapterTests(unittest.TestCase):
    def test_prefer_physical_gateway_wifi_and_exclude_public_loopback(self):
        rows = [
            dict(address="10.1.0.2", name="Hyper-V virtual", physical=True, gateway=True),
            dict(address="192.168.10.3", name="Ethernet", physical=True, gateway=True),
            dict(address="192.168.1.3", name="Wi-Fi", physical=True, gateway=True),
            dict(address="169.254.5.7", name="Ethernet 2", physical=True, gateway=False),
            dict(address="127.0.0.1", name="Loopback"),
            dict(address="8.8.8.8", name="Public"),
            dict(address="invalid", name="Invalid"),
            dict(address="172.16.0.3", name="USB hotspot", physical=True, gateway=False),
        ]
        self.assertEqual([a.address for a in parse_adapters(json.dumps(rows))],
                         ["192.168.1.3", "192.168.10.3", "172.16.0.3", "10.1.0.2", "169.254.5.7"])

    def test_single_row_and_duplicates(self):
        row = dict(address="192.168.1.2", name="Wi-Fi", physical=True, gateway=True)
        self.assertEqual(parse_adapters(json.dumps(row))[0].name, "Wi-Fi")
        self.assertEqual(len(parse_adapters(json.dumps([row, row]))), 1)
        self.assertEqual(parse_adapters("null"), [])

    @patch("network.sys.platform", "linux")
    @patch("network.socket.getaddrinfo", return_value=[
        (None, None, None, None, ("127.0.0.1", 0)),
        (None, None, None, None, ("8.8.8.8", 0))])
    def test_hostname_fallback_never_selects_loopback(self, _):
        self.assertEqual(local_adapters(), [])

    @patch("network.sys.platform", "win32")
    @patch("network.subprocess.run", return_value=SimpleNamespace(stdout="[]"))
    @patch("network.socket.getaddrinfo")
    def test_empty_windows_inventory_is_authoritative(self, fallback, _):
        self.assertEqual(local_adapters(), [])
        fallback.assert_not_called()


class UsbRelayTests(unittest.TestCase):
    @staticmethod
    def result(stdout="", returncode=0):
        return SimpleNamespace(stdout=stdout, returncode=returncode)

    def test_auto_mode_prefers_authorized_wired_phone_only(self):
        runner=Mock(return_value=self.result("device\n"))
        self.assertTrue(authorized_usb_available(runner))
        self.assertEqual(runner.call_args.args[0][-2:],["-d","get-state"])
        runner.return_value=self.result("unauthorized",1)
        self.assertFalse(authorized_usb_available(runner))
        runner.return_value=self.result("offline")
        self.assertFalse(authorized_usb_available(runner))
        runner.side_effect=OSError("adb not installed")
        self.assertFalse(authorized_usb_available(runner))

    def test_exact_mapping_parser(self):
        self.assertEqual(relay_mapping("UsbFfs tcp:45820 tcp:45820\n"), "tcp:45820")
        self.assertEqual(relay_mapping("UsbFfs tcp:45820 tcp:1234"), "tcp:1234")
        self.assertIsNone(relay_mapping("UsbFfs tcp:45821 tcp:45820"))

    def test_adopts_existing_exact_relay_and_removes_only_that_mapping(self):
        runner=Mock(side_effect=[self.result("mock-phone"), self.result("UsbFfs tcp:45820 tcp:45820"),
                                 self.result("UsbFfs tcp:45820 tcp:45820"), self.result()])
        relay=UsbRelay(runner=runner)
        relay.check_once()
        self.assertTrue(relay.ready)
        self.assertEqual(runner.call_count,2)
        relay.cleanup()
        self.assertEqual(runner.call_args.args[0][-3:], ["reverse","--remove","tcp:45820"])

    def test_recreates_mapping_after_disconnect_same_phone(self):
        runner=Mock(side_effect=[self.result("mock-phone"), self.result(""), self.result(),
                                 self.result("",1),
                                 self.result("mock-phone"), self.result(""), self.result()])
        relay=UsbRelay(runner=runner)
        relay.check_once()
        self.assertTrue(relay.ready)
        relay.check_once()
        self.assertFalse(relay.ready)
        relay.check_once()
        self.assertTrue(relay.ready)
        self.assertEqual(runner.call_args.args[0][-4:], ["reverse","--no-rebind","tcp:45820","tcp:45820"])

    def test_never_overwrites_conflicting_mapping(self):
        runner=Mock(side_effect=[self.result("mock-phone"), self.result("UsbFfs tcp:45820 tcp:9999")])
        relay=UsbRelay(runner=runner)
        relay.check_once()
        self.assertFalse(relay.ready)
        relay.cleanup()
        self.assertEqual(runner.call_count,2)

    def test_different_phone_requires_restart(self):
        runner=Mock(side_effect=[self.result("mock-phone"), self.result("UsbFfs tcp:45820 tcp:45820"),
                                 self.result("other-phone")])
        relay=UsbRelay(runner=runner)
        relay.check_once()
        relay.check_once()
        self.assertFalse(relay.ready)
        self.assertIn("Different phone",relay.message)
        self.assertEqual(runner.call_count,3)


class DashboardTests(unittest.TestCase):
    def test_qr_uses_active_receiver_and_no_public_host(self):
        for value in ("192.168.1.8", "10.1.0.1", "172.16.0.1", "169.254.1.1", "127.0.0.1"):
            self.assertTrue(allowed_host(value), value)
        for value in ("8.8.8.8", "172.32.1.1", "0.0.0.0", "127.0.0.2", "::1", "localhost"):
            self.assertFalse(allowed_host(value), value)
        dashboard = SimpleNamespace(receiver=SimpleNamespace(host="127.0.0.1", port=45820, token=TOKEN))
        self.assertEqual(Dashboard.pairing_details(dashboard), "P2P1|127.0.0.1|45820|" + TOKEN)
        dashboard.receiver = None
        with self.assertRaises(RuntimeError):
            Dashboard.pairing_details(dashboard)

    def test_active_receiver_prevents_transport_switch(self):
        dashboard=SimpleNamespace(receiver=object(),usb=False,disarm=Mock())
        self.assertFalse(Dashboard.select_transport(dashboard,True))
        self.assertFalse(dashboard.usb)
        dashboard.disarm.assert_not_called()

    def test_expired_watchdog_disarms_before_queued_state(self):
        dashboard = SimpleNamespace(armed_slot=1, players={1: SimpleNamespace(last=1.)}, disarm=Mock())
        Dashboard.check_output_timeout(dashboard, 2.)
        dashboard.disarm.assert_called_once_with()

    def test_stale_state_disarms_only_affected_output(self):
        dashboard = SimpleNamespace(armed_slot=2, disarm=Mock(), network_note=Mock())
        Dashboard.handle_event(dashboard, Event(1, "stale", "pause"))
        dashboard.disarm.assert_not_called()
        Dashboard.handle_event(dashboard, Event(2, "stale", "pause"))
        dashboard.disarm.assert_called_once_with()

    def test_disconnect_releases_held_key_and_reconnect_keeps_output_disarmed(self):
        injector = FakeInjector()
        backend = KeyboardMouse(Profile(), injector)
        dashboard = SimpleNamespace(
            players={}, samples=[], armed_slot=None, backend=None,
            refresh_slots=Mock(), network_note=Mock(), arm_button=Mock(), output_state=Mock(),
        )
        dashboard.disarm = lambda: Dashboard.disarm(dashboard)

        Dashboard.handle_event(dashboard, Event(1, "connected", "127.0.0.1"))
        dashboard.armed_slot = 1
        dashboard.backend = backend
        held = State(buttons=frozenset({"FACE_BOTTOM"}))
        Dashboard.handle_event(dashboard, Event(1, "state", (held, time.monotonic(), 0, 0)))
        self.assertEqual(injector.events, [("SPACE", True)])

        Dashboard.handle_event(dashboard, Event(1, "disconnected"))
        self.assertNotIn(1, dashboard.players)
        self.assertEqual(backend.held, set())
        self.assertEqual(injector.events, [("SPACE", True), ("SPACE", False)])

        Dashboard.handle_event(dashboard, Event(1, "connected", "127.0.0.1"))
        self.assertEqual(dashboard.players[1].state, State())
        Dashboard.handle_event(dashboard, Event(1, "state", (held, time.monotonic(), 0, 0)))
        self.assertEqual(dashboard.players[1].state, held)
        self.assertIsNone(dashboard.armed_slot)
        self.assertIsNone(dashboard.backend)
        self.assertEqual(injector.events, [("SPACE", True), ("SPACE", False)])


class FakeInjector:
    def __init__(self):
        self.events=[]
    def key(self,name,down):
        self.events.append((name,down))
    def move(self,dx,dy):
        self.events.append((dx,dy))


class MappingTests(unittest.TestCase):
    def test_visual_mapping_separate_layouts_and_triggers(self):
        p=Profile()
        apply_mapping(p,"playstation","FACE_TOP","I")
        apply_mapping(p,"xbox","FACE_TOP","Y")
        apply_mapping(p,"triggers",1,"T")
        apply_mapping(p,"virtual","FACE_RIGHT","FACE_BOTTOM")
        self.assertEqual(keyboard_keys(State(controller="PLAYSTATION",buttons=frozenset({"FACE_TOP"}),rt=1),p),{"I","T"})
        self.assertEqual(keyboard_keys(State(controller="XBOX",buttons=frozenset({"FACE_TOP"})),p),{"Y"})
        self.assertEqual(p.virtual_buttons["FACE_RIGHT"],"FACE_BOTTOM")
        apply_mapping(p,"xbox","FACE_TOP",None)
        self.assertEqual(keyboard_keys(State(buttons=frozenset({"FACE_TOP"})),p),set())
        self.assertEqual(Profile.from_json(p.to_json()),p)
        with self.assertRaises(ValueError): apply_mapping(p,"xbox","FACE_TOP","INVALID")

    def test_friendly_key_capture(self):
        from types import SimpleNamespace
        for key,expected in [("w","W"),("Return","ENTER"),("Escape","ESC"),("Left","LEFT"),("F12",None)]:
            self.assertEqual(key_from_event(SimpleNamespace(keysym=key)),expected)

    def test_physical_key_events(self):
        down=keyboard_event("W",True,0x11).data.ki
        self.assertEqual((down.wVk,down.wScan,down.dwFlags),(0,0x11,0x08))
        up=keyboard_event("W",False,0x11).data.ki
        self.assertEqual((up.wVk,up.wScan,up.dwFlags),(0,0x11,0x0A))
        ext=keyboard_event("LEFT",False,0xE04B).data.ki
        self.assertEqual((ext.wVk,ext.wScan,ext.dwFlags),(0,0x4B,0x0B))
        fallback=keyboard_event("W",True,0).data.ki
        self.assertEqual((fallback.wVk,fallback.wScan,fallback.dwFlags),(ord("W"),0,0))

    def test_mapping_and_release(self):
        fake=FakeInjector()
        output=KeyboardMouse(Profile(),fake)
        state=State(buttons=frozenset({"FACE_BOTTOM"}),lx=.9,rt=1)
        output.update(state)
        self.assertEqual(output.held,{"D","SPACE","LMB"})
        output.update(state)
        self.assertEqual(len(fake.events),3)
        output.release()
        self.assertEqual(output.held,set())
        self.assertEqual(len(fake.events),6)

    def test_multiple_sources_same_key(self):
        profile=Profile()
        state=State(buttons=frozenset({"VIEW","SHARE"}))
        self.assertEqual(keyboard_keys(state,profile),{"TAB"})

    def test_profile_json(self):
        profile=Profile()
        self.assertEqual(Profile.from_json(profile.to_json()),profile)
        raw=json.loads(profile.to_json()); raw["buttons"]["FACE_BOTTOM"]="BOGUS"
        with self.assertRaises(ValueError):
            Profile.from_json(json.dumps(raw))

    def test_virtual_adapter_without_driver(self):
        class Pad:
            def __init__(self): self.report={}
            def reset(self): self.report={}
            def press_button(self,button): self.report["button"]=button
            def left_joystick_float(self,**values): self.report["left"]=values
            def right_joystick_float(self,**values): self.report["right"]=values
            def left_trigger_float(self,**values): self.report["lt"]=values
            def right_trigger_float(self,**values): self.report["rt"]=values
            def update(self): pass
        class Module: pass
        Module.XUSB_BUTTON=type("Enum",(),{name:name for name in XBOX_NAMES.values()})
        pad=Pad()
        output=VirtualXbox(Profile(), Module,pad)
        output.update(State(buttons=frozenset({"FACE_BOTTOM"}),lx=.7,rt=.9))
        self.assertEqual(pad.report["button"],"XUSB_GAMEPAD_A")
        self.assertEqual(pad.report["left"]["x_value_float"],.7)
        output.release()
        self.assertEqual(pad.report,{})


class LoopbackTests(unittest.TestCase):
    def test_four_authenticated_slots_and_wrong_secret(self):
        server = Receiver("127.0.0.1", 0, TOKEN, discovery=False)
        server.start()
        try:
            with socket.create_connection(("127.0.0.1", server.port), 2) as wrong:
                wrong.settimeout(2)
                with wrong.makefile("rb") as reader:
                    session = json.loads(reader.readline())["nonce"]
                    wrong.sendall(encode(dict(type="hello", v=1, session=session, clientNonce="12"*16), "0"*32))
                    self.assertEqual(reader.readline(), b"")
            rejected = server.events.get(timeout=2)
            self.assertEqual(rejected.kind, "notice")
            self.assertEqual(rejected.slot, 0)
            with ExitStack() as stack:
                for slot in range(1, 5):
                    client = stack.enter_context(socket.create_connection(("127.0.0.1", server.port), 2))
                    client.settimeout(2)
                    reader = stack.enter_context(client.makefile("rb"))
                    session = json.loads(reader.readline())["nonce"]
                    client.sendall(encode(dict(type="hello", v=1, session=session, clientNonce="12"*16), TOKEN))
                    self.assertEqual(decode(reader.readline(), TOKEN)["slot"], slot)
                    self.assertEqual(server.events.get(timeout=2).kind, "connected")
                    client.sendall(encode(dict(packet(), session=session), TOKEN))
                    self.assertEqual(decode(reader.readline(), TOKEN)["seq"], 0)
                    event = server.events.get(timeout=2)
                    self.assertEqual((event.slot, event.kind), (slot, "state"))
                with socket.create_connection(("127.0.0.1", server.port), 2) as fifth:
                    fifth.settimeout(2)
                    with fifth.makefile("rb") as reader:
                        session = json.loads(reader.readline())["nonce"]
                        fifth.sendall(encode(dict(type="hello", v=1, session=session, clientNonce="34"*16), TOKEN))
                        response = decode(reader.readline(), TOKEN)
                        self.assertEqual(response, dict(type="reject", v=1, session=session,
                                                        clientNonce="34"*16, reason="slots_full"))
                    self.assertEqual(server.events.get(timeout=2).kind, "notice")
                    self.assertEqual(server.connection_stats(), {"tcp": 6, "paired": 4, "rejected": 1, "busy": 1})
                    self.assertEqual(len(server.clients), 4)
        finally:
            server.stop()

    def test_reconnect_uses_fresh_session_and_releases_slot(self):
        server = Receiver("127.0.0.1", 0, TOKEN, limit=1)
        server.start()
        sessions = []
        try:
            for _ in range(2):
                with socket.create_connection(("127.0.0.1", server.port), 2) as client:
                    client.settimeout(2)
                    with client.makefile("rb") as reader:
                        session = json.loads(reader.readline())["nonce"]
                        sessions.append(session)
                        client.sendall(encode(dict(type="hello", v=1, session=session, clientNonce="12"*16), TOKEN))
                        self.assertEqual(decode(reader.readline(), TOKEN)["slot"], 1)
                        self.assertEqual(server.events.get(timeout=2).kind, "connected")
                while server.events.get(timeout=2).kind != "disconnected":
                    pass
            self.assertNotEqual(sessions[0], sessions[1])
            self.assertEqual(server.connection_stats()["paired"], 2)
        finally:
            server.stop()

    def test_transient_pause_keeps_session_but_marks_stale(self):
        server=Receiver("127.0.0.1",0,TOKEN,discovery=False)
        server.start()
        try:
            with socket.create_connection(("127.0.0.1",server.port),2) as client:
                client.settimeout(3)
                with client.makefile("rb") as reader:
                    session=json.loads(reader.readline())["nonce"]
                    client.sendall(encode(dict(type="hello",v=1,session=session,clientNonce="12"*16),TOKEN))
                    decode(reader.readline(),TOKEN)
                    self.assertEqual(server.events.get(timeout=1).kind,"connected")
                    time.sleep(.90)
                    client.sendall(encode(dict(packet(),session=session),TOKEN))
                    self.assertEqual(decode(reader.readline(),TOKEN)["seq"],0)
                    self.assertEqual(server.events.get(timeout=1).kind,"stale")
                    self.assertEqual(server.events.get(timeout=1).kind,"state")
        finally:
            server.stop()

    def test_authenticated_stream_and_timeout(self):
        server=Receiver("127.0.0.1",0,TOKEN,discovery=False)
        try:
            server.start()
        except PermissionError as exc:
            self.skipTest("Sandbox blocks loopback sockets: "+str(exc))
        try:
            with socket.create_connection(("127.0.0.1",server.port),2) as client:
                client.settimeout(2)
                reader=client.makefile("rb")
                challenge=json.loads(reader.readline())
                session=challenge["nonce"]
                client_nonce="12"*16
                client.sendall(encode(dict(type="hello",v=1,session=session,clientNonce=client_nonce),TOKEN))
                welcome=decode(reader.readline(),TOKEN)
                self.assertEqual(welcome["clientNonce"],client_nonce)
                self.assertEqual(server.events.get(timeout=1).kind,"connected")
                client.sendall(encode(dict(packet(),session=session),TOKEN))
                self.assertEqual(decode(reader.readline(),TOKEN)["seq"],0)
                self.assertEqual(server.events.get(timeout=1).kind,"state")
                deadline = time.monotonic()+4
                while time.monotonic() < deadline:
                    event=server.events.get(timeout=4)
                    if event.kind=="disconnected":
                        break
                else:
                    self.fail("Transport did not disconnect")
                reader.close()
        finally:
            server.stop()


if __name__ == "__main__":
    unittest.main()
