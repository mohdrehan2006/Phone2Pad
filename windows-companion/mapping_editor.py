"""Visual profile editor. The JSON file format remains backward compatible."""
import tkinter as tk
from tkinter import ttk, messagebox
from pathlib import Path
from outputs import Profile, KEYS, XBOX_NAMES

BG = '#101216'
PANEL = '#191c23'
FG = '#f1f3f7'
MUTED = '#a0a9b8'
ACCENT = '#a99bff'

# Stable control IDs match the Android protocol; labels are only for display.
CONTROL_ROWS = (
    ('DPAD_UP', 'D-pad Up', 'D-pad Up'), ('DPAD_DOWN', 'D-pad Down', 'D-pad Down'),
    ('DPAD_LEFT', 'D-pad Left', 'D-pad Left'), ('DPAD_RIGHT', 'D-pad Right', 'D-pad Right'),
    ('LEFT_SHOULDER', 'LB', 'L1'), ('RIGHT_SHOULDER', 'RB', 'R1'),
    ('L3', 'Left stick click', 'L3'), ('R3', 'Right stick click', 'R3'),
    ('FACE_TOP', 'Y', 'Triangle'), ('FACE_RIGHT', 'B', 'Circle'),
    ('FACE_BOTTOM', 'A', 'Cross'), ('FACE_LEFT', 'X', 'Square'),
    ('MENU', 'Menu / Start', 'Options / Start'), ('VIEW', 'View / Back', 'View / Select'),
    ('GUIDE', 'Guide', 'PS button'), ('SHARE', 'Share', 'Share'),
    ('KEYBOARD', 'Keyboard', 'Keyboard'), ('SETTINGS', 'Settings', 'Settings'),
)
VIRTUAL_LABELS = {control: xbox for control, xbox, _ in CONTROL_ROWS if control in XBOX_NAMES}
KEY_LABELS = {'LMB': 'Left mouse', 'RMB': 'Right mouse', 'ESC': 'Escape', 'CTRL': 'Ctrl',
              'SHIFT': 'Shift', 'SPACE': 'Space', 'ENTER': 'Enter', 'TAB': 'Tab',
              'UP': '↑', 'DOWN': '↓', 'LEFT': '←', 'RIGHT': '→'}


def key_label(value):
    return 'Unassigned' if value is None else KEY_LABELS.get(value, value)


def key_from_event(event):
    name = event.keysym.upper()
    name = {'ESCAPE':'ESC', 'RETURN':'ENTER', 'CONTROL_L':'CTRL', 'CONTROL_R':'CTRL',
            'SHIFT_L':'SHIFT', 'SHIFT_R':'SHIFT', 'KP_ENTER':'ENTER'}.get(name, name)
    return name if name in KEYS and name not in ('LMB','RMB') else None


def apply_mapping(profile, layout, control, target):
    """Change only a single binding; validation still applies at Save."""
    if layout == 'triggers':
        if control not in (0, 1) or (target is not None and target not in KEYS):
            raise ValueError('Invalid trigger mapping')
        profile.trigger_keys[control] = target
        return
    mapping = {'xbox':profile.buttons, 'playstation':profile.playstation_buttons,
               'virtual':profile.virtual_buttons}.get(layout)
    valid = XBOX_NAMES if layout == 'virtual' else KEYS
    if mapping is None or control not in {row[0] for row in CONTROL_ROWS} or (target is not None and target not in valid):
        raise ValueError('Invalid mapping')
    if layout == 'virtual' and control not in XBOX_NAMES:
        raise ValueError('Unsupported virtual control')
    mapping[control] = target


class MappingEditor:
    def __init__(self, parent, profile, on_apply):
        self.parent = parent
        self.profile = Profile.from_json(profile.to_json())
        self.on_apply = on_apply
        self.window = tk.Toplevel(parent)
        self.window.title('Phone2Pad | Controller mappings')
        self.window.geometry('880x680')
        self.window.minsize(690, 580)
        self.window.configure(bg=BG)
        self.window.transient(parent)
        self.window.protocol('WM_DELETE_WINDOW', self.close)
        self.picker = None
        self.name = tk.StringVar(value=self.profile.name)
        self.preset_files = {}
        for path in sorted(Path(__file__).with_name('profiles').glob('*.json')):
            try:
                preset = Profile.from_json(path.read_text(encoding='utf-8-sig'))
                self.preset_files[preset.name] = path
            except (OSError, TypeError, ValueError):
                continue
        self.build()
        self.window.grab_set()
        self.window.focus_force()

    def build(self):
        for child in self.window.winfo_children():
            child.destroy()
        self.name.set(self.profile.name)
        wrap = ttk.Frame(self.window, padding=(20,16))
        wrap.pack(fill='both', expand=True)
        top = ttk.Frame(wrap)
        top.pack(fill='x', pady=(0,12))
        ttk.Label(top, text='Controller mappings', font=('Segoe UI Semibold',20)).pack(anchor='w')
        ttk.Label(top, text='Choose a controller tab, then click any binding to change it.', style='Muted.TLabel').pack(anchor='w', pady=(4,0))
        options = ttk.Frame(wrap)
        options.pack(fill='x', pady=(0,12))
        ttk.Label(options, text='Profile').pack(side='left', padx=(0,8))
        ttk.Entry(options, textvariable=self.name, width=25).pack(side='left', fill='x', expand=True)
        if self.preset_files:
            preset = tk.StringVar(value='Choose preset')
            choice = ttk.Combobox(options, textvariable=preset, values=tuple(self.preset_files), state='readonly', width=25)
            choice.pack(side='left', padx=(12,5))
            ttk.Button(options, text='Load preset', command=lambda: self.load_preset(preset.get())).pack(side='left')
        ttk.Button(options, text='Reset defaults', command=self.reset).pack(side='left', padx=(6,0))
        self.tabs = ttk.Notebook(wrap)
        self.tabs.pack(fill='both', expand=True)
        self.mapping_tab('PlayStation', 'playstation')
        self.mapping_tab('Xbox', 'xbox')
        self.mapping_tab('Virtual Xbox', 'virtual')
        self.settings_tab()
        footer = ttk.Frame(wrap)
        footer.pack(fill='x', pady=(12,0))
        ttk.Label(footer, text='Output stays disabled until you enable it again.', style='Muted.TLabel').pack(side='left')
        ttk.Button(footer, text='Cancel', command=self.close).pack(side='right')
        ttk.Button(footer, text='Apply mapping', style='Primary.TButton', command=self.save).pack(side='right', padx=8)

    def mapping_tab(self, title, layout):
        page = ttk.Frame(self.tabs, padding=14, style='Card.TFrame')
        self.tabs.add(page, text=title)
        for col in (0, 1): page.columnconfigure(col, weight=1, uniform='bindings')
        rows = [r for r in CONTROL_ROWS if layout != 'virtual' or r[0] in XBOX_NAMES]
        split = (len(rows)+1)//2
        mapping = {'xbox': self.profile.buttons, 'playstation': self.profile.playstation_buttons,
                   'virtual':self.profile.virtual_buttons}[layout]
        for index, (control, xbox, ps) in enumerate(rows):
            col, row = divmod(index, split)
            label = ps if layout == 'playstation' else xbox
            line = ttk.Frame(page, style='Card.TFrame', padding=(7,3))
            line.grid(row=row,column=col,sticky='ew',padx=6,pady=2)
            line.columnconfigure(0,weight=1)
            ttk.Label(line,text=label,style='Card.TLabel',font=('Segoe UI Semibold',10)).grid(row=0,column=0,sticky='w')
            current = mapping.get(control)
            var = tk.StringVar(value=VIRTUAL_LABELS.get(current,'Unassigned') if layout == 'virtual' else key_label(current))
            def bind(control=control, var=var, label=label):
                self.choose_binding(layout, control, label, var)
            ttk.Button(line,textvariable=var,width=17,command=bind).grid(row=0,column=1,sticky='e',padx=(5,0))

    def settings_tab(self):
        page=ttk.Frame(self.tabs,padding=16,style='Card.TFrame')
        self.tabs.add(page,text='Sticks & triggers')
        for text,idx in [('L2 / LT',0),('R2 / RT',1)]:
            row=ttk.Frame(page,style='Card.TFrame'); row.pack(fill='x',pady=5)
            ttk.Label(row,text=text,style='Card.TLabel').pack(side='left')
            var=tk.StringVar(value=key_label(self.profile.trigger_keys[idx]))
            ttk.Button(row,textvariable=var,width=22,command=lambda idx=idx,var=var,text=text:self.choose_binding('triggers',idx,text,var)).pack(side='right')
        self.flags={}
        for attr,label in [('left_stick','Left stick → WASD'),('right_stick','Right stick → mouse'),('motion_mouse','Tilt → mouse')]:
            var=tk.BooleanVar(value=getattr(self.profile,attr));self.flags[attr]=var
            ttk.Checkbutton(page,text=label,variable=var).pack(anchor='w',pady=8)
        self.speed=tk.DoubleVar(value=self.profile.mouse_speed)
        self.threshold=tk.DoubleVar(value=self.profile.threshold)
        for label,var,low,high,fmt in [('Mouse speed',self.speed,30,2500,lambda v:f'{v:.0f} px/s'),
                                      ('Analog activation threshold',self.threshold,.1,.95,lambda v:f'{v:.2f}')]:
            line=ttk.Frame(page,style='Card.TFrame');line.pack(fill='x',pady=(13,2))
            ttk.Label(line,text=label,style='Card.TLabel').pack(side='left')
            value=tk.StringVar(value=fmt(var.get()))
            ttk.Label(line,textvariable=value,style='CardMuted.TLabel').pack(side='right')
            ttk.Scale(page,from_=low,to=high,variable=var,command=lambda v,value=value,fmt=fmt:value.set(fmt(float(v)))).pack(fill='x')

    def choose_binding(self, layout, control, label, var):
        if self.picker is not None and self.picker.winfo_exists(): return
        picker=self.picker=tk.Toplevel(self.window)
        picker.title(f'Map {label}')
        picker.configure(bg=BG);picker.transient(self.window);picker.resizable(False,False)
        def close_picker():
            picker.destroy();self.picker=None;self.window.grab_set();self.window.focus_set()
        picker.protocol('WM_DELETE_WINDOW',close_picker)
        frame=ttk.Frame(picker,padding=18);frame.pack(fill='both',expand=True)
        ttk.Label(frame,text=f'Map {label}',font=('Segoe UI Semibold',16)).pack(anchor='w')
        ttk.Label(frame,text='Choose a controller button.' if layout=='virtual' else 'Click a key below, or press it on your keyboard.',style='Muted.TLabel').pack(anchor='w',pady=(5,12))
        def choose(target):
            apply_mapping(self.profile,layout,control,target)
            var.set(VIRTUAL_LABELS.get(target,'Unassigned') if layout=='virtual' else key_label(target))
            close_picker()
        grid=ttk.Frame(frame);grid.pack(fill='x')
        choices=list(VIRTUAL_LABELS.items()) if layout=='virtual' else [(key,key_label(key)) for key in KEYS]
        columns=4 if layout=='virtual' else 7
        for i,(key,text) in enumerate(choices):
            ttk.Button(grid,text=text,width=11 if layout=='virtual' else 9,command=lambda key=key:choose(key)).grid(row=i//columns,column=i%columns,padx=2,pady=2,sticky='ew')
        actions=ttk.Frame(frame);actions.pack(fill='x',pady=(12,0))
        ttk.Button(actions,text='Unassigned',command=lambda:choose(None)).pack(side='left')
        ttk.Button(actions,text='Cancel',command=close_picker).pack(side='right')
        if layout!='virtual':
            def capture(event):
                target=key_from_event(event)
                if target is not None: choose(target)
                return 'break'
            picker.bind('<KeyPress>',capture)
        picker.grab_set();picker.focus_force()

    def reset(self):
        self.profile=Profile();self.build()

    def load_preset(self,name):
        if name in self.preset_files:
            try:
                self.profile=Profile.from_json(self.preset_files[name].read_text(encoding='utf-8-sig'));self.build()
            except (OSError,TypeError,ValueError) as exc:
                messagebox.showerror('Preset unavailable',str(exc),parent=self.window)

    def save(self):
        try:
            self.profile.name=self.name.get().strip()
            for attr,var in self.flags.items():setattr(self.profile,attr,var.get())
            self.profile.mouse_speed=round(self.speed.get())
            self.profile.threshold=round(self.threshold.get(),2)
            valid=Profile.from_json(self.profile.to_json())
            self.on_apply(valid)
            self.close()
        except (TypeError,ValueError) as exc:
            messagebox.showerror('Invalid profile',str(exc),parent=self.window)

    def close(self):
        if self.picker is not None and self.picker.winfo_exists(): self.picker.destroy()
        self.window.destroy()
