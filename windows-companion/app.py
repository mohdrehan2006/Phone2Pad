"""Phone2Pad desktop dashboard. Requires Python 3.10+ with Tk; no packages for diagnostics."""
import argparse
import csv
import json
import queue
import time
import tkinter as tk
from tkinter import filedialog, messagebox, ttk
from dataclasses import dataclass, field
from pathlib import Path
from protocol import PORT, TIMEOUT, State
from receiver import Receiver
from network import Adapter, allowed_host, local_adapters
from pairing_qr import pairing_matrix
from outputs import Profile, KeyboardMouse, VirtualXbox, emergency_pressed

BG = "#0e1421"
PANEL = "#172235"
FG = "#e3edf9"
MUTED = "#9baec4"
ACCENT = "#3aaef1"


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
        root.title("Phone2Pad • Windows companion")
        root.geometry("900x650")
        root.minsize(760, 600)
        root.configure(bg=BG)
        self.receiver = None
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
        self.samples = []
        self.status = tk.StringVar(value="USB mode • receiver stopped" if usb else "Receiver stopped")
        self.network_note = tk.StringVar(value="USB relay: keep phone connected" if usb else "Waiting for connection")
        self.qr_window = None
        self.adapters = [Adapter("127.0.0.1", "USB / ADB reverse")] if usb else local_adapters()
        self.host = tk.StringVar(value=self.adapters[0].address if self.adapters else "")
        self.adapter_note = tk.StringVar()
        self.connection_stats = tk.StringVar(value="Receiver stopped")
        self.host.trace_add("write", lambda *_: self.update_adapter_note())
        self.update_adapter_note()
        self.port = tk.StringVar(value=str(PORT))
        self.slot = tk.StringVar(value="1")
        self.mode = tk.StringVar(value="Diagnostics only")
        self.profile_name = tk.StringVar(value=self.profile.name)
        self.output_state = tk.StringVar(value="Output disabled")
        self.devices = tk.StringVar(value="0 / 4 connected")
        self.detail = tk.StringVar(value="Select a connected player to see input.")
        self.pressed = tk.StringVar(value="—")
        self.stats = tk.StringVar(value="Packets: 0  •  Sequence gaps: 0")
        self.style()
        self.build()
        self.root.protocol("WM_DELETE_WINDOW", self.close)
        self.root.after(16, self.tick)

    def style(self):
        style = ttk.Style()
        style.theme_use("clam")
        style.configure(".", background=BG, foreground=FG, fieldbackground=PANEL,
                        font=("Segoe UI", 10), bordercolor="#344965")
        style.configure("TFrame", background=BG)
        style.configure("Card.TFrame", background=PANEL)
        style.configure("TLabel", background=BG, foreground=FG)
        style.configure("Card.TLabel", background=PANEL, foreground=FG)
        style.configure("Muted.TLabel", background=BG, foreground=MUTED)
        style.configure("Title.TLabel", background=BG, foreground=FG, font=("Segoe UI Semibold", 21))
        style.configure("Section.TLabel", background=PANEL, foreground=ACCENT, font=("Segoe UI Semibold", 11))
        style.configure("TButton", background="#284361", foreground=FG, padding=5)
        style.map("TButton", background=[("active", "#32628c"),("disabled", "#233043")])
        style.configure("TCombobox", fieldbackground=PANEL, foreground=FG, arrowcolor=FG)
        style.map("TCombobox", fieldbackground=[("readonly", PANEL)], foreground=[("readonly", FG)])
        style.configure("Treeview", background=PANEL, fieldbackground=PANEL, foreground=FG, rowheight=23)
        style.map("Treeview", background=[("selected", "#2b5a80")])

    def card(self, parent, title):
        box = ttk.Frame(parent, style="Card.TFrame", padding=10)
        ttk.Label(box, text=title, style="Section.TLabel").pack(anchor="w", pady=(0,5))
        return box

    def build(self):
        wrapper = ttk.Frame(self.root, padding=10)
        wrapper.pack(fill="both", expand=True)
        top = ttk.Frame(wrapper)
        top.pack(fill="x")
        ttk.Label(top, text="Phone2Pad", style="Title.TLabel").pack(side="left")
        ttk.Label(top, textvariable=self.status, style="Muted.TLabel").pack(side="right")
        ttk.Label(wrapper, text="Connect a phone, inspect controller input, then enable PC output.",
                  style="Muted.TLabel").pack(anchor="w", pady=(0,5))
        pairing = self.card(wrapper, "Pairing & connection")
        pairing.pack(fill="x", pady=(0,5))
        row = ttk.Frame(pairing, style="Card.TFrame")
        row.pack(fill="x")
        ttk.Label(row, text="Bind IP", style="Card.TLabel").pack(side="left")
        self.host_box = ttk.Combobox(row, textvariable=self.host, values=[a.address for a in self.adapters], width=17)
        self.host_box.pack(side="left", padx=8)
        if self.usb:
            self.host_box.configure(state="disabled")
        ttk.Label(row, text="Port", style="Card.TLabel").pack(side="left")
        self.port_entry = ttk.Entry(row, textvariable=self.port, width=8)
        self.port_entry.pack(side="left", padx=8)
        if self.usb:
            self.port_entry.configure(state="disabled")
        self.start_button = ttk.Button(row, text="Start receiver", command=self.toggle_server)
        self.start_button.pack(side="left", padx=(8,0))
        self.refresh_button = ttk.Button(row, text="Refresh IPs", command=self.refresh_adapters,
                                         state="disabled" if self.usb else "normal")
        self.refresh_button.pack(side="left", padx=5)
        ttk.Label(row, textvariable=self.devices, style="Card.TLabel").pack(side="right")
        ttk.Label(pairing, textvariable=self.adapter_note, style="Card.TLabel", wraplength=700).pack(anchor="w", pady=(4,0))
        ttk.Label(pairing, textvariable=self.connection_stats, style="Card.TLabel", wraplength=700).pack(anchor="w", pady=(2,0))
        qr_row = ttk.Frame(pairing, style="Card.TFrame")
        qr_row.pack(fill="x", pady=(8,0))
        self.qr_button = ttk.Button(qr_row, text="Show pairing QR", command=self.show_qr, state="disabled")
        self.qr_button.pack(side="left", padx=(0,8))
        ttk.Label(qr_row, text="Scan this QR in the phone app to pair.", style="Card.TLabel").pack(side="left")

        profiles = ttk.Frame(wrapper)
        profiles.pack(fill="x", pady=(0,5))
        ttk.Label(profiles, textvariable=self.profile_name, style="Muted.TLabel").pack(side="left", padx=(0,10))
        ttk.Button(profiles, text="Edit mapping", command=self.edit_profile).pack(side="left",padx=2)
        ttk.Button(profiles, text="Import profile", command=self.import_profile).pack(side="left",padx=2)
        ttk.Button(profiles, text="Export profile", command=self.export_profile).pack(side="left",padx=2)
        ttk.Button(profiles, text="Export CSV", command=self.export_samples).pack(side="right")
        ttk.Label(wrapper, textvariable=self.network_note, style="Muted.TLabel").pack(anchor="w",pady=(0,5))
        content = ttk.Frame(wrapper)
        content.pack(fill="both", expand=True)
        left = self.card(content, "Player slots")
        left.pack(side="left", fill="both", padx=(0,12))
        self.tree = ttk.Treeview(left, columns=("slot", "state"), show="headings", height=4, selectmode="browse")
        self.tree.heading("slot", text="Player")
        self.tree.heading("state", text="Connection")
        self.tree.column("slot", width=65, anchor="center", stretch=False)
        self.tree.column("state", width=155)
        self.tree.pack(fill="x")
        for n in range(1,5):
            self.tree.insert("", "end", iid=str(n), values=(n, "Offline"))
        self.tree.selection_set("1")
        self.tree.bind("<<TreeviewSelect>>", self.select_slot)
        ttk.Label(left, text="Output", style="Section.TLabel").pack(anchor="w", pady=(10,4))
        mode = ttk.Combobox(left, textvariable=self.mode, values=("Diagnostics only","Keyboard + mouse","Virtual Xbox (optional)"), state="readonly", width=23)
        mode.pack(fill="x")
        mode.bind("<<ComboboxSelected>>", lambda _: self.disarm())
        self.arm_button = ttk.Button(left, text="Enable output", command=self.toggle_arm)
        self.arm_button.pack(fill="x", pady=6)
        ttk.Label(left, textvariable=self.output_state, style="Card.TLabel", wraplength=220).pack(anchor="w")
        ttk.Label(left, text="F12 stops all output.", style="Card.TLabel").pack(anchor="w", pady=(4,4))
        right = self.card(content, "Live controller diagnostics")
        right.pack(side="left", fill="both", expand=True)
        ttk.Label(right, textvariable=self.detail, style="Card.TLabel").pack(anchor="w")
        self.canvas = tk.Canvas(right, height=160, bg=PANEL, highlightthickness=0)
        self.canvas.pack(fill="x", pady=6)
        ttk.Label(right, text="Pressed controls", style="Section.TLabel").pack(anchor="w")
        ttk.Label(right, textvariable=self.pressed, style="Card.TLabel", wraplength=450).pack(anchor="w", pady=6)
        ttk.Label(right, textvariable=self.stats, style="Card.TLabel", wraplength=450).pack(anchor="w", pady=6)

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
        if self.qr_window is not None:
            self.qr_window.destroy()
            self.qr_window = None

    def show_qr(self):
        if not self.receiver:
            messagebox.showinfo("Start receiver", "Start the receiver before pairing.")
            return
        if self.qr_window is not None:
            self.qr_window.lift()
            return
        window = tk.Toplevel(self.root)
        self.qr_window = window
        window.protocol("WM_DELETE_WINDOW", self.close_qr)
        window.title("Pair your phone")
        window.configure(bg=BG)
        window.resizable(False,False)
        ttk.Label(window,text="Open Phone2Pad → Connect to PC → Scan QR",padding=12).pack()
        ttk.Label(window, text=f"{'USB relay' if self.usb else 'LAN'} • {self.receiver.host}:{self.receiver.port}",
                  padding=4).pack()
        matrix=pairing_matrix(self.pairing_details())
        cell=8
        canvas=tk.Canvas(window,width=(33+8)*cell,height=(33+8)*cell,bg="white",highlightthickness=0)
        canvas.pack(padx=16,pady=(0,10))
        for y,row in enumerate(matrix):
            for x,black in enumerate(row):
                if black:
                    x0=(x+4)*cell; y0=(y+4)*cell
                    canvas.create_rectangle(x0,y0,x0+cell,y0+cell,fill="black",outline="")
        ttk.Label(window,text="Keep this code private. It expires when you restart the receiver.",padding=8).pack()
        ttk.Button(window,text="Close",command=self.close_qr).pack(pady=(0,12))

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
        self.status.set("Listening on " + host + ":" + str(receiver.port))
        self.network_note.set("USB: scan the QR with the cable attached." if self.usb else "Scan QR on the same trusted Wi-Fi. If unreachable, check private firewall access or use USB relay.")
        self.qr_button.configure(state="normal")
        self.host_box.configure(state="disabled")
        self.port_entry.configure(state="disabled")
        self.refresh_button.configure(state="disabled")
        self.start_button.configure(text="Stop receiver")
        self.samples.clear()

    def stop_server(self):
        self.disarm()
        if self.receiver:
            self.receiver.stop()
            self.receiver = None
        self.players.clear()
        self.devices.set("0 / 4 connected")
        self.close_qr()
        self.qr_button.configure(state="disabled")
        self.status.set("Receiver stopped")
        self.host_box.configure(state="disabled" if self.usb else "normal")
        self.port_entry.configure(state="disabled" if self.usb else "normal")
        self.start_button.configure(text="Start receiver")
        self.refresh_button.configure(state="disabled" if self.usb else "normal")
        self.connection_stats.set("Receiver stopped")
        for n in range(1,5):
            self.tree.item(str(n), values=(n, "Offline"))

    def select_slot(self, _):
        selection = self.tree.selection()
        if selection and self.slot.get() != selection[0]:
            self.disarm()
            self.slot.set(selection[0])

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
            self.tree.item(str(slot), values=(slot, event.value))
            self.network_note.set(f"Player {slot} authenticated successfully")
        elif event.kind == "disconnected":
            if self.armed_slot == slot:
                self.disarm()
            self.players.pop(slot, None)
            self.tree.item(str(slot), values=(slot, "Offline"))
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
                hint = ("Waiting for TCP: check cable/ADB" if self.usb else
                        "No TCP yet: check selected IP, same Wi-Fi, isolation/firewall") if not counters["tcp"] else (
                        "TCP reached PC; no successful pairing yet" if not counters["paired"] else
                        "Authenticated sessions received")
                self.connection_stats.set(
                    f"TCP: {counters['tcp']}  •  Paired: {counters['paired']}  •  Pairing errors: {counters['rejected']}  •  Busy: {counters['busy']}\n{hint}")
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
        self.devices.set(f"{len(self.players)} / 4 connected")
        self.render()
        self.root.after(16, self.tick)

    def render(self):
        player = self.players.get(int(self.slot.get()))
        active = player and player.last and time.monotonic()-player.last <= TIMEOUT
        s = player.state if active else State()
        self.detail.set(f"{s.controller} • Player {self.slot.get()}" if active else "Waiting for live input")
        self.pressed.set(", ".join(sorted(s.buttons)) if s.buttons else "—")
        self.stats.set(f"Packets: {player.packets}   •   Sequence gaps: {player.gaps}\nLast inter-arrival: {player.interval_ms:.1f} ms   •   Max: {player.max_interval_ms:.1f} ms" if player else "Packets: 0   •   Sequence gaps: 0")
        c = self.canvas
        c.delete("all")
        width = max(300, c.winfo_width())
        for x, y, label, vx, vy in [(width*.25,57,"LEFT",s.lx,s.ly), (width*.75,57,"RIGHT",s.rx,s.ry)]:
            r = 38
            c.create_oval(x-r,y-r,x+r,y+r,outline="#55738c",width=2)
            c.create_line(x-r,y,x+r,y,fill="#34495d")
            c.create_line(x,y-r,x,y+r,fill="#34495d")
            px, py = x+vx*r,y-vy*r
            c.create_oval(px-7,py-7,px+7,py+7,fill=ACCENT,outline="")
            c.create_text(x, y+r+12, text=f"{label} {vx:+.2f}, {vy:+.2f}", fill=MUTED)
        for x,label,value in [(width*.08,"LT",s.lt),(width*.55,"RT",s.rt)]:
            w = width*.36
            c.create_rectangle(x,128,x+w,140,fill="#283b4e",outline="")
            c.create_rectangle(x,128,x+w*value,140,fill=ACCENT,outline="")
            c.create_text(x,118,text=f"{label} {value:.2f}",fill=FG,anchor="w")
        c.create_text(width/2,151,text=f"Tilt  {s.tilt_x:+.2f}  {s.tilt_y:+.2f}",fill=MUTED)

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
    parser.add_argument("--usb", action="store_true", help="Default to local ADB reverse relay")
    parser.add_argument("--pair", action="store_true", help="Start receiver and display local pairing QR")
    args = parser.parse_args()
    root = tk.Tk()
    dashboard = Dashboard(root,usb=args.usb)
    if args.pair:
        def pair():
            dashboard.toggle_server()
            if dashboard.receiver:
                dashboard.show_qr()
        root.after(200, pair)
    root.mainloop()
