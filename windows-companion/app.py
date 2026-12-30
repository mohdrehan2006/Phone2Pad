"""Phone2Pad desktop dashboard. Requires Python 3.10+ with Tk; no packages for diagnostics."""
import argparse
import csv
import json
import logging
from logging.handlers import RotatingFileHandler
import queue
import time
import tkinter as tk
from tkinter import filedialog, messagebox, ttk
from dataclasses import dataclass, field
from pathlib import Path
from protocol import PORT, TIMEOUT, State
from receiver import Receiver
from network import Adapter, allowed_host, local_adapters
from usb_relay import UsbRelay, authorized_usb_available
from pairing_qr import pairing_matrix
from outputs import Profile, KeyboardMouse, VirtualXbox, emergency_pressed

BG = "#101216"
PANEL = "#191c23"
SURFACE = "#222630"
BORDER = "#303642"
FG = "#f1f3f7"
MUTED = "#a0a9b8"
ACCENT = "#a99bff"
GREEN = "#64d9aa"
AMBER = "#efbd73"
LOG = logging.getLogger("phone2pad")


@dataclass
class Player:
    address: str = ""
    state: State = field(default_factory=State)
    last: float = 0.
    packets: int = 0
    gaps: int = 0
    interval_ms: float = 0.
    max_interval_ms: float = 0.

    def update(self, state, stamp, gaps):
        if self.last:
            self.interval_ms = (stamp-self.last)*1000
            self.max_interval_ms = max(self.interval_ms, self.max_interval_ms)
        self.state, self.last = state, stamp
        self.packets += 1
        self.gaps += gaps


class Dashboard:
    def __init__(self, root, usb=False):
        self.root = root
        self.usb = usb
        self.lan_host = ""
        self.lan_port = str(PORT)
        root.title("Phone2Pad • Windows companion")
        root.geometry("1180x810")
        root.minsize(1020, 745)
        root.configure(bg=BG)
        self.receiver = None
        self.relay = None
        self.qr_visible = False
        self.players = {}
        self.profile_path = Path(__file__).with_name("active-profile.json")
        self.profile = Profile()
        try:
            if self.profile_path.is_file():
                self.profile = Profile.from_json(self.profile_path.read_text(encoding="utf-8-sig"))
        except (OSError, ValueError, TypeError):
            pass
        self.backend = None
        self.armed_slot = None
        self.last_tick = time.monotonic()
        self.last_render = 0.0
        self.last_controller_draw = None
        self.samples = []
        self.status = tk.StringVar(value="USB mode • receiver stopped" if usb else "Receiver stopped")
        self.network_note = tk.StringVar(value="USB relay: keep phone connected" if usb else "Waiting for connection")
        self.adapters = [Adapter("127.0.0.1", "USB / ADB reverse")] if usb else local_adapters()
        self.host = tk.StringVar(value=self.adapters[0].address if self.adapters else "")
        self.adapter_note = tk.StringVar()
        self.connection_stats = tk.StringVar(value="TCP 0   Paired 0   Errors 0   Busy 0")
        self.relay_note = tk.StringVar(value="Connect an authorized USB-debugging phone. Wi-Fi is not required." if usb else "Select your phone's Wi-Fi network")
        self.transport_help = tk.StringVar(value="USB cable / no Wi-Fi" if usb else "Wi-Fi / local network")
        self.link_state = tk.StringVar(value="OFFLINE")
        self.packet_value = tk.StringVar(value="0")
        self.interval_value = tk.StringVar(value="--")
        self.gap_value = tk.StringVar(value="0")
        self.slot_buttons = {}
        self.host.trace_add("write", lambda *_: self.update_adapter_note())
        self.update_adapter_note()
        self.port = tk.StringVar(value=str(PORT))
        self.slot = tk.StringVar(value="1")
        self.mode = tk.StringVar(value="Diagnostics only")
        self.profile_name = tk.StringVar(value=self.profile.name)
        self.output_state = tk.StringVar(value="Output disabled")
        self.detail = tk.StringVar(value="Select a connected player to see input.")
        self.pressed = tk.StringVar(value="—")
        self.style()
        self.build()
        self.root.protocol("WM_DELETE_WINDOW", self.close)
        self.root.after(16, self.tick)

    def style(self):
        style = ttk.Style(self.root)
        style.theme_use("clam")
        style.configure(".", background=BG, foreground=FG, fieldbackground=SURFACE,
                        font=("Segoe UI", 10), borderwidth=0, bordercolor=BORDER)
        style.configure("TFrame", background=BG)
        style.configure("Card.TFrame", background=PANEL)
        style.configure("TLabel", background=BG, foreground=FG)
        style.configure("Card.TLabel", background=PANEL, foreground=FG)
        style.configure("CardMuted.TLabel", background=PANEL, foreground=MUTED, font=("Segoe UI", 9))
        style.configure("Muted.TLabel", background=BG, foreground=MUTED, font=("Segoe UI", 10))
        style.configure("Title.TLabel", background=BG, foreground=FG, font=("Segoe UI Semibold", 26))
        style.configure("Section.TLabel", background=PANEL, foreground=FG, font=("Segoe UI Semibold", 13))
        style.configure("Metric.TLabel", background=PANEL, foreground=FG, font=("Segoe UI Semibold", 21))
        style.configure("Badge.TLabel", background=SURFACE, foreground=MUTED,
                        padding=(12,7), font=("Segoe UI Semibold", 10))
        style.configure("Live.TLabel", background="#203a31", foreground=GREEN,
                        padding=(12,7), font=("Segoe UI Semibold", 10))
        style.configure("Waiting.TLabel", background="#3a3124", foreground=AMBER,
                        padding=(12,7), font=("Segoe UI Semibold", 10))
        style.configure("TButton", background=SURFACE, foreground=FG, padding=(9,7),
                        relief="flat", font=("Segoe UI Semibold", 10))
        style.map("TButton", background=[("pressed", "#343a49"), ("active", "#303647"), ("disabled", PANEL)],
                  foreground=[("disabled", "#606879")])
        style.configure("Primary.TButton", background=ACCENT, foreground="#171323", padding=(11,8))
        style.map("Primary.TButton", background=[("pressed", "#8c7ce6"), ("active", "#baafff"), ("disabled", SURFACE)],
                  foreground=[("disabled", MUTED)])
        style.configure("Selected.TButton", background="#383350", foreground=ACCENT, padding=(10,10))
        style.map("Selected.TButton", background=[("active", "#494265")])
        style.configure("Slot.TButton", background=SURFACE, foreground=MUTED, padding=(10,10))
        style.map("Slot.TButton", background=[("active", "#313645")])
        style.configure("TCombobox", padding=5, fieldbackground=SURFACE, foreground=FG, arrowcolor=MUTED)
        style.map("TCombobox", fieldbackground=[("readonly", SURFACE), ("disabled", PANEL)],
                  foreground=[("readonly", FG), ("disabled", MUTED)])
        style.configure("TEntry", padding=5, fieldbackground=SURFACE, foreground=FG)
        style.map("TEntry", fieldbackground=[("disabled", PANEL)], foreground=[("disabled", MUTED)])

    def card(self, parent, title=None, padding=16):
        box = ttk.Frame(parent, style="Card.TFrame", padding=padding)
        if title:
            ttk.Label(box, text=title, style="Section.TLabel").pack(anchor="w", pady=(0,9))
        return box

    def build(self):
        wrapper = ttk.Frame(self.root, padding=(20,14))
        wrapper.pack(fill="both", expand=True)
        wrapper.columnconfigure(0,weight=1)
        wrapper.rowconfigure(1,weight=1)
        top = ttk.Frame(wrapper)
        top.grid(row=0,column=0,sticky="ew",pady=(0,13))
        brand = ttk.Frame(top)
        brand.pack(side="left")
        ttk.Label(brand, text="Phone2Pad", style="Title.TLabel").pack(anchor="w")
        ttk.Label(brand, text="Windows companion", style="Muted.TLabel").pack(anchor="w")
        top_right = ttk.Frame(top)
        top_right.pack(side="right", anchor="e")
        self.status_badge = ttk.Label(top_right, textvariable=self.link_state, style="Badge.TLabel")
        self.status_badge.pack(anchor="e")
        ttk.Label(top_right, textvariable=self.status, style="Muted.TLabel").pack(anchor="e", pady=(4,0))

        body = ttk.Frame(wrapper)
        body.grid(row=1,column=0,sticky="nsew")
        body.columnconfigure(1, weight=1)
        body.rowconfigure(0, weight=1)

        pairing = self.card(body, "Connect a phone", padding=12)
        pairing.grid(row=0, column=0, sticky="ns", padx=(0,14))
        transport=ttk.Frame(pairing,style="Card.TFrame")
        transport.pack(fill="x",pady=(0,3))
        transport.columnconfigure(0,weight=1,uniform="transport")
        transport.columnconfigure(1,weight=1,uniform="transport")
        self.lan_button=ttk.Button(transport,text="Wi-Fi",command=lambda:self.select_transport(False))
        self.usb_button=ttk.Button(transport,text="USB cable",command=lambda:self.select_transport(True))
        self.lan_button.grid(row=0,column=0,sticky="ew",padx=(0,4))
        self.usb_button.grid(row=0,column=1,sticky="ew",padx=(4,0))
        ttk.Label(pairing,textvariable=self.transport_help,style="CardMuted.TLabel",
                  wraplength=278).pack(anchor="w")
        self.refresh_transport_buttons()
        form = ttk.Frame(pairing, style="Card.TFrame")
        form.pack(fill="x", pady=(5,0))
        ttk.Label(form, text="PC address", style="CardMuted.TLabel").grid(row=0,column=0,sticky="w")
        ttk.Label(form, text="Port", style="CardMuted.TLabel").grid(row=0,column=1,sticky="w",padx=(8,0))
        self.host_box = ttk.Combobox(form, textvariable=self.host,
                                     values=[a.address for a in self.adapters], width=17)
        self.host_box.grid(row=1,column=0,sticky="ew",pady=(3,0))
        self.port_entry = ttk.Entry(form, textvariable=self.port, width=7)
        self.port_entry.grid(row=1,column=1,sticky="w",padx=(8,0),pady=(3,0))
        if self.usb:
            self.host_box.configure(state="disabled")
            self.port_entry.configure(state="disabled")
        ttk.Label(pairing, textvariable=self.adapter_note, style="CardMuted.TLabel",
                  wraplength=278).pack(anchor="w",pady=(3,5))
        actions = ttk.Frame(pairing, style="Card.TFrame")
        actions.pack(fill="x")
        self.start_button = ttk.Button(actions,text="Start receiver",style="Primary.TButton",command=self.toggle_server)
        self.start_button.pack(side="left",fill="x",expand=True)
        self.refresh_button = ttk.Button(actions,text="Refresh IPs",command=self.refresh_adapters,
                                         state="disabled" if self.usb else "normal")
        self.refresh_button.pack(side="left",padx=(7,0))
        self.qr_canvas = tk.Canvas(pairing,width=246,height=246,bg=SURFACE,
                                   highlightthickness=1,highlightbackground=BORDER)
        self.qr_canvas.pack(pady=(8,5))
        self.qr_button = ttk.Button(pairing,text="Show QR",command=self.toggle_qr,state="disabled")
        self.qr_button.pack(fill="x")
        ttk.Label(pairing,text="In the phone app: Pair with PC > Scan QR",
                  style="CardMuted.TLabel",wraplength=278).pack(anchor="w",pady=(5,2))
        ttk.Label(pairing,textvariable=self.relay_note,style="Card.TLabel",wraplength=278).pack(anchor="w",pady=(3,5))
        ttk.Label(pairing,textvariable=self.connection_stats,style="CardMuted.TLabel",
                  wraplength=278).pack(anchor="w")
        self.close_qr()

        main = ttk.Frame(body)
        main.grid(row=0,column=1,sticky="nsew")
        main.columnconfigure(0,weight=1)
        main.rowconfigure(1,weight=1)
        slots = self.card(main,"Players",padding=(14,10))
        slots.grid(row=0,column=0,sticky="ew",pady=(0,10))
        slot_row = ttk.Frame(slots,style="Card.TFrame")
        slot_row.pack(fill="x")
        for n in range(1,5):
            slot_row.columnconfigure(n-1,weight=1,uniform="player")
            button=ttk.Button(slot_row,text=f"Player {n}   /   Offline",style="Slot.TButton",
                              command=lambda n=n:self.select_slot(n))
            button.grid(row=0,column=n-1,sticky="ew",padx=(0 if n==1 else 6,0))
            self.slot_buttons[n]=button
        self.refresh_slots()

        diagnostics = self.card(main,padding=(16,12))
        diagnostics.grid(row=1,column=0,sticky="nsew",pady=(0,10))
        diagnostics.columnconfigure(0,weight=1)
        diagnostics.rowconfigure(2,weight=1)
        heading=ttk.Frame(diagnostics,style="Card.TFrame")
        heading.grid(row=0,column=0,sticky="ew")
        ttk.Label(heading,text="Live controller",style="Section.TLabel").pack(side="left")
        ttk.Label(heading,textvariable=self.detail,style="CardMuted.TLabel").pack(side="right")
        metrics=ttk.Frame(diagnostics,style="Card.TFrame")
        metrics.grid(row=1,column=0,sticky="ew",pady=(8,3))
        for i,(label,var) in enumerate((("Packets",self.packet_value),("Input interval",self.interval_value),("Sequence gaps",self.gap_value))):
            metrics.columnconfigure(i,weight=1,uniform="metric")
            item=ttk.Frame(metrics,style="Card.TFrame")
            item.grid(row=0,column=i,sticky="w")
            ttk.Label(item,text=label,style="CardMuted.TLabel").pack(anchor="w")
            ttk.Label(item,textvariable=var,style="Metric.TLabel").pack(anchor="w")
        self.canvas=tk.Canvas(diagnostics,height=120,bg=PANEL,highlightthickness=0)
        self.canvas.grid(row=2,column=0,sticky="nsew",pady=(2,0))
        ttk.Label(diagnostics,text="Pressed controls",style="CardMuted.TLabel").grid(row=3,column=0,sticky="w",pady=(3,0))
        ttk.Label(diagnostics,textvariable=self.pressed,style="Card.TLabel",
                  wraplength=520).grid(row=4,column=0,sticky="w",pady=(1,0))

        output = self.card(main,"Output & mapping",padding=(14,10))
        output.grid(row=2,column=0,sticky="ew")
        row=ttk.Frame(output,style="Card.TFrame")
        row.pack(fill="x")
        mode=ttk.Combobox(row,textvariable=self.mode,values=("Diagnostics only","Keyboard + mouse","Virtual Xbox (optional)"),
                          state="readonly",width=23)
        mode.pack(side="left",fill="x",expand=True)
        mode.bind("<<ComboboxSelected>>",lambda _:self.disarm())
        self.arm_button=ttk.Button(row,text="Enable output",command=self.toggle_arm,style="Primary.TButton")
        self.arm_button.pack(side="left",padx=(8,0))
        ttk.Label(output,textvariable=self.output_state,style="CardMuted.TLabel").pack(anchor="w",pady=(5,5))
        profiles=ttk.Frame(output,style="Card.TFrame")
        profiles.pack(fill="x")
        ttk.Button(profiles,text="Edit mapping",command=self.edit_profile).pack(side="left")
        ttk.Button(profiles,text="Import",command=self.import_profile).pack(side="left",padx=5)
        ttk.Button(profiles,text="Export",command=self.export_profile).pack(side="left")
        ttk.Button(profiles,text="Export CSV",command=self.export_samples).pack(side="right")
        ttk.Label(output,textvariable=self.profile_name,style="CardMuted.TLabel").pack(anchor="w",pady=(4,0))

        footer=ttk.Frame(wrapper)
        footer.grid(row=2,column=0,sticky="ew",pady=(9,0))
        ttk.Label(footer,textvariable=self.network_note,style="Muted.TLabel",wraplength=830).pack(side="left",fill="x",expand=True)
        ttk.Label(footer,text="F12 stops output",style="Muted.TLabel").pack(side="right",padx=(10,0))

    def refresh_transport_buttons(self):
        locked = self.receiver is not None
        self.lan_button.configure(style="Selected.TButton" if not self.usb else "Slot.TButton",
                                  state="disabled" if locked else "normal")
        self.usb_button.configure(style="Selected.TButton" if self.usb else "Slot.TButton",
                                  state="disabled" if locked else "normal")
        mode = "USB / no Wi-Fi" if self.usb else "Wi-Fi / LAN"
        self.transport_help.set(mode + (" | Stop to switch" if locked else ""))

    def select_transport(self, usb):
        # Do not silently disconnect users or change QR while an active receiver exists.
        if self.receiver or self.usb == usb:
            return False
        self.disarm()
        if not self.usb:
            self.lan_host, self.lan_port = self.host.get(), self.port.get()
        self.usb = usb
        if usb:
            self.adapters = [Adapter("127.0.0.1","USB / ADB reverse")]
            self.host.set("127.0.0.1")
            self.port.set(str(PORT))
        else:
            self.adapters = local_adapters()
            addresses = [a.address for a in self.adapters]
            self.host.set(self.lan_host if self.lan_host in addresses else (addresses[0] if addresses else ""))
            self.port.set(self.lan_port)
        self.host_box.configure(values=[a.address for a in self.adapters],state="disabled" if usb else "normal")
        self.port_entry.configure(state="disabled" if usb else "normal")
        self.refresh_button.configure(state="disabled" if usb else "normal")
        self.status.set("USB receiver stopped" if usb else "Wi-Fi receiver stopped")
        self.relay_note.set("Connect an authorized USB-debugging phone. Wi-Fi is not required." if usb else "Connect phone and PC to the same trusted Wi-Fi.")
        self.network_note.set("USB uses ADB over the cable." if usb else "Wi-Fi uses the selected LAN address.")
        self.close_qr()
        self.update_adapter_note()
        self.refresh_transport_buttons()
        return True

    def update_adapter_note(self):
        address = self.host.get().strip()
        adapter = next((a for a in self.adapters if a.address == address), None)
        if adapter:
            note = adapter.name + " • " + adapter.address
            if not self.usb and address.startswith("169.254."):
                note += " • Link-local; check Wi-Fi or hotspot"
        elif address:
            note = "Manual IP • verify this address belongs to the PC's active LAN"
        else:
            note = "No LAN IPv4 found • connect Wi-Fi, then refresh, or use USB"
        self.adapter_note.set(note)

    def refresh_adapters(self):
        if self.receiver or self.usb:
            return
        self.adapters = local_adapters()
        addresses = [a.address for a in self.adapters]
        self.host_box.configure(values=addresses)
        if self.host.get() not in addresses:
            self.host.set(addresses[0] if addresses else "")
        self.update_adapter_note()

    def pairing_details(self):
        if not self.receiver:
            raise RuntimeError("Receiver is not running")
        return f"P2P1|{self.receiver.host}|{self.receiver.port}|{self.receiver.token}"

    def close_qr(self):
        self.qr_visible = False
        if hasattr(self, "qr_canvas"):
            canvas = self.qr_canvas
            canvas.configure(bg=SURFACE)
            canvas.delete("all")
            canvas.create_text(123,112,text="QR pairing",fill=FG,font=("Segoe UI Semibold",15))
            canvas.create_text(123,140,text="Start receiver to connect",fill=MUTED,font=("Segoe UI",10))
            self.qr_button.configure(text="Show QR")

    def show_qr(self):
        if not self.receiver:
            return
        canvas=self.qr_canvas
        canvas.configure(bg="white")
        canvas.delete("all")
        matrix=pairing_matrix(self.pairing_details())
        cell=6
        for y,row in enumerate(matrix):
            for x,black in enumerate(row):
                if black:
                    x0=(x+4)*cell; y0=(y+4)*cell
                    canvas.create_rectangle(x0,y0,x0+cell,y0+cell,fill="black",outline="")
        self.qr_visible=True
        self.qr_button.configure(text="Hide QR")

    def toggle_qr(self):
        self.close_qr() if self.qr_visible else self.show_qr()

    def toggle_server(self):
        if self.receiver:
            self.stop_server()
            return
        try:
            host = self.host.get().strip()
            if not allowed_host(host):
                raise ValueError("Choose a private IPv4 address assigned to this PC")
            if not self.usb and host == "127.0.0.1":
                raise ValueError("Loopback works only in USB relay mode. Select the PC's LAN IP.")
            port = int(self.port.get())
            if not 1024 <= port <= 65535:
                raise ValueError("Port must be 1024–65535")
            if self.usb and (host != "127.0.0.1" or port != PORT):
                raise ValueError("USB relay uses 127.0.0.1:45820")
            receiver = Receiver(host, port, discovery=False)
            receiver.start()
        except (OSError, ValueError) as exc:
            messagebox.showerror("Receiver could not start", str(exc))
            return
        self.receiver = receiver
        if self.usb:
            self.relay = UsbRelay()
            self.relay.start()
        self.status.set(("USB" if self.usb else "Wi-Fi") + "  |  " + host + ":" + str(receiver.port))
        self.refresh_transport_buttons()
        self.network_note.set("USB: scan the QR with the cable attached." if self.usb else "Scan QR on the same trusted Wi-Fi. If unreachable, check private firewall access or use USB relay.")
        self.qr_button.configure(state="normal")
        self.host_box.configure(state="disabled")
        self.port_entry.configure(state="disabled")
        self.refresh_button.configure(state="disabled")
        self.start_button.configure(text="Stop receiver")
        self.samples.clear()
        self.show_qr()

    def stop_server(self):
        self.disarm()
        if self.relay:
            self.relay.stop()
            self.relay = None
        if self.receiver:
            self.receiver.stop()
            self.receiver = None
        self.players.clear()
        self.close_qr()
        self.qr_button.configure(state="disabled")
        self.status.set("USB receiver stopped" if self.usb else "Wi-Fi receiver stopped")
        self.refresh_transport_buttons()
        self.host_box.configure(state="disabled" if self.usb else "normal")
        self.port_entry.configure(state="disabled" if self.usb else "normal")
        self.start_button.configure(text="Start receiver")
        self.refresh_button.configure(state="disabled" if self.usb else "normal")
        self.connection_stats.set("TCP 0   Paired 0   Errors 0   Busy 0")
        self.relay_note.set("Connect an authorized USB-debugging phone. Wi-Fi is not required." if self.usb else "Select your phone's Wi-Fi network")
        self.refresh_slots()

    def refresh_slots(self):
        for n, button in self.slot_buttons.items():
            player=self.players.get(n)
            selected=int(self.slot.get())==n
            label="Connected" if player else "Offline"
            button.configure(text=f"P{n}  /  {label}",style="Selected.TButton" if selected else "Slot.TButton")

    def select_slot(self, slot):
        if int(self.slot.get()) != slot:
            self.disarm()
            self.slot.set(str(slot))
            self.refresh_slots()

    def toggle_arm(self):
        if self.backend:
            self.disarm()
            return
        slot = int(self.slot.get())
        player = self.players.get(slot)
        if not player or not player.last or time.monotonic()-player.last > TIMEOUT:
            messagebox.showinfo("Not connected", "Connect a phone and wait for live input.")
            return
        s = player.state
        if s.buttons or any(abs(v) > .10 for v in (s.lx,s.ly,s.rx,s.ry,s.lt,s.rt,s.tilt_x,s.tilt_y)):
            messagebox.showinfo("Release controls", "Center sticks and release all buttons before enabling output.")
            return
        mode = self.mode.get()
        if mode == "Diagnostics only":
            messagebox.showinfo("Diagnostics mode", "Select an output backend first.")
            return
        try:
            self.backend = KeyboardMouse(self.profile) if mode == "Keyboard + mouse" else VirtualXbox(self.profile)
            self.armed_slot = slot
            self.arm_button.configure(text="Stop output")
            self.output_state.set("ARMED • Player " + str(slot))
        except Exception as exc:
            self.backend = None
            self.armed_slot = None
            messagebox.showerror("Output unavailable", str(exc) + "\nNo driver will be installed automatically.")

    def disarm(self):
        backend, self.backend = self.backend, None
        self.armed_slot = None
        if backend:
            try:
                backend.close()
            except Exception as exc:
                self.status.set("Output release error: " + str(exc))
        self.arm_button.configure(text="Enable output")
        self.output_state.set("Output disabled")

    def handle_event(self, event):
        slot = event.slot
        if event.kind == "notice":
            self.network_note.set(str(event.value))
        elif event.kind == "stale":
            if self.armed_slot == slot:
                self.disarm()
            self.network_note.set(str(event.value))
        elif event.kind == "connected":
            self.players[slot] = Player(address=str(event.value))
            self.refresh_slots()
            self.network_note.set(f"Player {slot} authenticated successfully")
        elif event.kind == "disconnected":
            if self.armed_slot == slot:
                self.disarm()
            self.players.pop(slot, None)
            self.refresh_slots()
        elif event.kind == "state" and slot in self.players:
            state, stamp, seq, gaps = event.value
            player = self.players[slot]
            player.update(state, stamp, gaps)
            if time.monotonic()-stamp <= TIMEOUT and self.armed_slot == slot and self.backend:
                try:
                    self.backend.update(state)
                except Exception as exc:
                    self.disarm()
                    self.status.set("Output error: " + str(exc))
            if player.packets % 5 == 0:
                self.samples.append((round(stamp,6), slot, seq, round(player.interval_ms,3), gaps))
                if len(self.samples) > 10000:
                    self.samples = self.samples[-7500:]

    def check_output_timeout(self, now):
        if self.armed_slot:
            player = self.players.get(self.armed_slot)
            if not player or now - player.last > TIMEOUT:
                self.disarm()

    def tick(self):
        now = time.monotonic()
        dt = min(.05, now - self.last_tick)
        self.last_tick = now
        if self.backend and emergency_pressed():
            self.disarm()
        # Never let queued fresh input hide an expired output watchdog.
        self.check_output_timeout(now)
        if self.receiver:
            if self.receiver.overflow.is_set():
                self.disarm()
                self.stop_server()
                self.status.set("Input queue overflow; receiver stopped for safety.")
            else:
                for _ in range(128):
                    try:
                        event = self.receiver.events.get_nowait()
                    except queue.Empty:
                        break
                    self.handle_event(event)
                counters = self.receiver.connection_stats()
                self.connection_stats.set(
                    f"TCP {counters['tcp']}   Paired {counters['paired']}   Errors {counters['rejected']}   Busy {counters['busy']}")
                if self.relay:
                    self.relay_note.set(self.relay.message)
                elif not counters["tcp"]:
                    self.relay_note.set("Waiting for phone on the same Wi-Fi.")
                elif not counters["paired"]:
                    self.relay_note.set("TCP reached PC. Scan the current QR.")
                else:
                    self.relay_note.set("LAN receiver ready.")
        if self.players:
            self.link_state.set(f"{len(self.players)} / 4 CONNECTED")
            self.status_badge.configure(style="Live.TLabel")
        elif self.receiver:
            self.link_state.set("WAITING FOR PHONE")
            self.status_badge.configure(style="Waiting.TLabel")
        else:
            self.link_state.set("OFFLINE")
            self.status_badge.configure(style="Badge.TLabel")
        if self.armed_slot:
            player = self.players.get(self.armed_slot)
            if not player or now-player.last > TIMEOUT:
                self.disarm()
            elif self.backend:
                try:
                    self.backend.tick(dt)
                except Exception as exc:
                    self.disarm()
                    self.status.set("Output error: " + str(exc))
        if now - self.last_render >= .033:
            self.render()
            self.last_render = now
        self.root.after(16, self.tick)

    def render(self):
        player=self.players.get(int(self.slot.get()))
        active=player and player.last and time.monotonic()-player.last<=TIMEOUT
        state=player.state if active else State()
        self.detail.set(f"{state.controller} / Player {self.slot.get()}" if active else "Awaiting live input")
        self.pressed.set(", ".join(sorted(state.buttons)) if state.buttons else "No buttons pressed")
        self.packet_value.set(str(player.packets) if player else "0")
        self.interval_value.set(f"{player.interval_ms:.1f} ms" if player and player.packets>1 else "--")
        self.gap_value.set(str(player.gaps) if player else "0")
        self.draw_controller(state)

    def draw_controller(self, state):
        c=self.canvas
        w,h=max(1,c.winfo_width()),max(1,c.winfo_height())
        draw_key=(state,w,h)
        if draw_key==self.last_controller_draw:
            return
        self.last_controller_draw=draw_key
        c.delete("all")
        scale=min(w/600,h/250)
        ox,oy=(w-600*scale)/2,(h-250*scale)/2
        def coords(*values):
            return tuple((ox if i%2==0 else oy)+v*scale for i,v in enumerate(values))
        def circle(x,y,r,fill,outline=BORDER):
            return c.create_oval(*coords(x-r,y-r,x+r,y+r),fill=fill,outline=outline,width=max(1,scale*1.5))
        def text(x,y,label,fill=FG,size=10):
            return c.create_text(*coords(x,y),text=label,fill=fill,
                                 font=("Segoe UI Semibold",max(7,int(size*scale))))
        def button(x,y,label,key,r=16):
            pressed=key in state.buttons
            circle(x,y,r,ACCENT if pressed else SURFACE,ACCENT if pressed else BORDER)
            text(x,y,label,"#171323" if pressed else MUTED,10)
        def meter(x,y,value,label):
            c.create_rectangle(*coords(x,y,x+156,y+9),fill=SURFACE,outline="")
            if value>0:
                c.create_rectangle(*coords(x,y,x+156*value,y+9),fill=ACCENT,outline="")
            text(x+78,y-12,f"{label}  {value:.2f}",MUTED,9)
        # Original controller schematic, not a replica of a console asset.
        c.create_polygon(*coords(112,42,218,38,382,38,488,42,537,104,557,189,
                                  531,226,494,212,428,156,172,156,106,212,69,226,
                                  43,189,63,104),smooth=True,splinesteps=24,
                         fill="#20242e",outline=BORDER,width=max(1,2*scale))
        meter(88,23,state.lt,"LT")
        meter(356,23,state.rt,"RT")
        for x,key,label in ((158,"LEFT_SHOULDER","LB"),(442,"RIGHT_SHOULDER","RB")):
            pressed=key in state.buttons
            c.create_rectangle(*coords(x-39,50,x+39,68),fill=ACCENT if pressed else SURFACE,outline=BORDER)
            text(x,59,label,"#171323" if pressed else MUTED,9)
        for x,y,label,key in ((144,79,"U","DPAD_UP"),(112,112,"L","DPAD_LEFT"),
                              (176,112,"R","DPAD_RIGHT"),(144,145,"D","DPAD_DOWN")):
            button(x,y,label,key,13)
        labels=("△","○","×","□") if state.controller=="PLAYSTATION" else ("Y","B","A","X")
        for (x,y,key),label in zip(((455,79,"FACE_TOP"),(487,112,"FACE_RIGHT"),
                                   (455,145,"FACE_BOTTOM"),(423,112,"FACE_LEFT")),labels):
            button(x,y,label,key,15)
        for x,y,vx,vy,key in ((227,142,state.lx,state.ly,"L3"),(373,142,state.rx,state.ry,"R3")):
            circle(x,y,31,"#171a20")
            c.create_line(*coords(x-26,y,x+26,y),fill=BORDER)
            c.create_line(*coords(x,y-26,x,y+26),fill=BORDER)
            circle(x+vx*21,y-vy*21,13,ACCENT if abs(vx)+abs(vy)>.05 or key in state.buttons else "#586173")
            text(x,190,f"{vx:+.2f} / {vy:+.2f}",MUTED,9)
        button(267,84,"-", "VIEW",12)
        button(333,84,"+", "MENU",12)
        button(300,113,"G","GUIDE",12)
        text(300,231,f"Tilt  {state.tilt_x:+.2f} / {state.tilt_y:+.2f}",MUTED,9)

    def persist_profile(self):
        try:
            self.profile_path.write_text(self.profile.to_json(),encoding="utf-8")
        except OSError as exc:
            self.status.set("Profile saved for session only: "+str(exc))

    def edit_profile(self):
        self.disarm()
        window = tk.Toplevel(self.root)
        window.title("Edit mapping profile")
        window.geometry("650x600")
        window.configure(bg=BG)
        ttk.Label(window, text="Edit JSON mapping; null disables a control. Save applies only valid profiles.",
                  wraplength=620).pack(padx=12,pady=10,anchor="w")
        editor = tk.Text(window, bg=PANEL, fg=FG, insertbackground=FG, wrap="none", font=("Consolas",11))
        editor.pack(fill="both",expand=True,padx=12)
        editor.insert("1.0", self.profile.to_json())
        def save():
            try:
                self.profile = Profile.from_json(editor.get("1.0","end-1c"))
                self.profile_name.set(self.profile.name)
                self.persist_profile()
                window.destroy()
            except (TypeError,ValueError) as exc:
                messagebox.showerror("Invalid profile",str(exc),parent=window)
        ttk.Button(window,text="Apply profile",command=save).pack(pady=10)

    def import_profile(self):
        path = filedialog.askopenfilename(filetypes=[("JSON profiles","*.json")])
        if path:
            try:
                self.disarm()
                with open(path,encoding="utf-8-sig") as source:
                    self.profile = Profile.from_json(source.read(32769))
                self.profile_name.set(self.profile.name)
                self.persist_profile()
            except (OSError,TypeError,ValueError) as exc:
                messagebox.showerror("Profile not imported", str(exc))

    def export_profile(self):
        path = filedialog.asksaveasfilename(defaultextension=".json",filetypes=[("JSON profiles","*.json")])
        if path:
            try:
                Path(path).write_text(self.profile.to_json(),encoding="utf-8")
            except OSError as exc:
                messagebox.showerror("Export failed",str(exc))

    def export_samples(self):
        path = filedialog.asksaveasfilename(defaultextension=".csv",filetypes=[("CSV diagnostics","*.csv")])
        if path:
            try:
                with open(path,"w",newline="",encoding="utf-8") as target:
                    writer=csv.writer(target)
                    writer.writerow(("receiver_monotonic_s","player","sequence","interarrival_ms","sequence_gaps"))
                    writer.writerows(self.samples)
            except OSError as exc:
                messagebox.showerror("Export failed",str(exc))

    def close(self):
        self.stop_server()
        self.root.destroy()


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    modes=parser.add_mutually_exclusive_group()
    modes.add_argument("--usb", action="store_true", help="Preselect USB cable / local ADB reverse")
    modes.add_argument("--auto", action="store_true", help="Prefer an authorized wired phone, otherwise Wi-Fi")
    parser.add_argument("--pair", action="store_true", help="Start receiver and display local pairing QR")
    args = parser.parse_args()
    try:
        handler=RotatingFileHandler(Path(__file__).with_name("companion.log"),maxBytes=262144,backupCount=1,encoding="utf-8")
        handler.setFormatter(logging.Formatter("%(asctime)s %(message)s"))
        LOG.addHandler(handler)
        LOG.setLevel(logging.INFO)
    except OSError:
        pass
    root = tk.Tk()
    dashboard = Dashboard(root,usb=args.usb or (args.auto and authorized_usb_available()))
    if args.pair:
        def pair():
            dashboard.toggle_server()
            if dashboard.receiver:
                dashboard.show_qr()
        root.after(200, pair)
    root.mainloop()
