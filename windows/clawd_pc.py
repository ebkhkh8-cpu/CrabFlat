"""CrabFlat для ПК: Клод ходит по рабочему столу поверх окон."""
import json, math, os, random, time, tkinter as tk

SAVE = os.path.join(os.environ.get("APPDATA", os.path.expanduser("~")), "CrabFlat", "save.json")
TR = "#010101"
BODY, DARK, WHITE, RED, YEL = "#d97757", "#141414", "#ffffff", "#dc2828", "#ffd600"
OUT = [("Без наряда", None), ("Чёрный костюм", "#212121"), ("Синий костюм", "#1a2a5e"),
       ("Серый костюм", "#6b7078"), ("Смокинг", "#0d0d0d"), ("Пижама голубая", "#7ec8f2"),
       ("Пижама розовая", "#f8a5c2"), ("Худи", "#5e8c61"), ("Герой", "#1565c0"), ("Доктор", "#f5f5f5")]
ACC = ["Корона", "Очки", "Цилиндр", "Пропеллер", "Наушники", "Цветок", "Бабочка", "Нимб"]
C = 9  # размер клетки


def load():
    try:
        with open(SAVE, encoding="utf-8") as f:
            return json.load(f)
    except Exception:
        return {"outfit": 0, "acc": [], "cookies": 3, "pets": 0}


def save(d):
    try:
        os.makedirs(os.path.dirname(SAVE), exist_ok=True)
        with open(SAVE, "w", encoding="utf-8") as f:
            json.dump(d, f)
    except Exception:
        pass


class Clawd:
    def __init__(self):
        self.d = load()
        r = self.r = tk.Tk()
        r.overrideredirect(True)
        r.attributes("-topmost", True)
        try:
            r.attributes("-transparentcolor", TR)
        except tk.TclError:
            pass
        self.w, self.h = 17 * C + 40, 12 * C + 40
        self.cv = tk.Canvas(r, width=self.w, height=self.h, bg=TR, highlightthickness=0)
        self.cv.pack()
        self.sw, self.sh = r.winfo_screenwidth(), r.winfo_screenheight()
        self.x = random.randint(50, self.sw - 300)
        self.y = self.sh - self.h - 48
        self.tx, self.dir, self.happy, self.heart, self.drag = self.x, 1, 0, 0, None
        self.ph = 0
        self.mt = self.mtime()
        self.cv.bind("<ButtonPress-1>", self.down)
        self.cv.bind("<B1-Motion>", self.move)
        self.cv.bind("<ButtonRelease-1>", self.up)
        self.cv.bind("<Double-Button-1>", self.feed)
        self.cv.bind("<Button-3>", self.menu)
        self.build_menu()
        self.tick()
        r.mainloop()

    def build_menu(self):
        m = self.m = tk.Menu(self.r, tearoff=0)
        sm = tk.Menu(m, tearoff=0)
        self.ov = tk.IntVar(value=self.d["outfit"])
        for i, (n, _) in enumerate(OUT):
            sm.add_radiobutton(label=n, variable=self.ov, value=i, command=self.setout)
        m.add_cascade(label="Наряд", menu=sm)
        am = tk.Menu(m, tearoff=0)
        self.av = []
        for i, n in enumerate(ACC):
            v = tk.BooleanVar(value=i in self.d["acc"])
            self.av.append(v)
            am.add_checkbutton(label=n, variable=v, command=self.setacc)
        m.add_cascade(label="Аксессуары", menu=am)
        m.add_command(label="Покормить печенькой", command=self.feed)
        m.add_separator()
        m.add_command(label="Выход", command=self.r.destroy)

    def setout(self):
        self.d["outfit"] = self.ov.get()
        save(self.d)

    def setacc(self):
        self.d["acc"] = [i for i, v in enumerate(self.av) if v.get()]
        save(self.d)

    def menu(self, e):
        self.m.tk_popup(e.x_root, e.y_root)

    def feed(self, e=None):
        if self.d["cookies"] > 0:
            self.d["cookies"] -= 1
            self.happy = time.time() + 2
            self.heart = time.time() + 1.2
            save(self.d)

    def down(self, e):
        self.drag = (e.x, e.y, e.x_root, e.y_root, False)

    def move(self, e):
        if not self.drag:
            return
        ex, ey, rx, ry, moved = self.drag
        if abs(e.x_root - rx) + abs(e.y_root - ry) > 4:
            self.drag = (ex, ey, rx, ry, True)
            self.x, self.y = e.x_root - ex, e.y_root - ey
            self.tx = self.x

    def up(self, e):
        if self.drag and not self.drag[4]:
            self.d["pets"] += 1
            if self.d["pets"] % 5 == 0:
                self.d["cookies"] += 1
            self.happy = time.time() + 1.5
            self.heart = time.time() + 1.2
            save(self.d)
        elif self.drag:
            self.y = self.sh - self.h - 48  # падает обратно вниз
        self.drag = None

    def rect(self, ox, oy, bob, x, y, w, h, col):
        self.cv.create_rectangle(ox + x * C, oy + (y + bob) * C, ox + (x + w) * C, oy + (y + bob + h) * C,
                                 fill=col, outline=col)

    def crab(self, ox, oy, bob, walk, ph, happy, blink):
        cv, R = self.cv, lambda *a: self.rect(ox, oy, bob, *a)
        o = self.d["outfit"]
        oc = OUT[o][1]
        dressed = oc is not None
        acc = self.d["acc"]
        for i, lx in enumerate((3, 5, 9, 11)):
            ln = 2 - (0.7 if walk and (i + ph) % 2 else 0)
            self.rect(ox, oy, 0, lx, 5, 1, ln, ("#37474f" if o == 9 else oc) if dressed else BODY)
            if dressed:
                self.rect(ox, oy, 0, lx, 5 + ln - 0.4, 1, 0.4, DARK)
        R(2, 0, 11, 6, BODY)
        R(0.2, 2, 1.8, 2, oc or BODY)
        R(13, 2.5 if walk else 2, 1.8, 2, oc or BODY)
        if dressed:
            R(2, 2, 11, 4, oc)
        if happy:
            for x in (4.5, 10.5):
                px, py = ox + x * C, oy + (2.4 + bob) * C
                cv.create_line(px - C / 2, py + C / 2, px, py - C / 2, px + C / 2, py + C / 2, fill=DARK, width=3)
        elif blink:
            R(4, 2.6, 1, 0.3, DARK); R(10, 2.6, 1, 0.3, DARK)
        else:
            R(4, 1.6, 1, 1.8, DARK); R(10, 1.6, 1, 1.8, DARK)

        def tri(a, b, c, d, e, f, col):
            cv.create_polygon(ox + a * C, oy + (b + bob) * C, ox + c * C, oy + (d + bob) * C,
                              ox + e * C, oy + (f + bob) * C, fill=col, outline=col)
        if 1 <= o <= 4:
            tri(5.6, 4, 9.4, 4, 7.5, 6, WHITE)
            if o == 4:
                tri(6.2, 4.2, 6.2, 5.2, 7.5, 4.7, RED); tri(8.8, 4.2, 8.8, 5.2, 7.5, 4.7, RED)
            else:
                R(7.1, 4.2, 0.8, 1.5, RED)
        elif o in (5, 6):
            for i in range(6):
                R(3 + i * 1.8, 4.6 + (i % 2) * 0.7, 0.5, 0.5, WHITE)
        elif o == 7:
            R(5, 5, 5, 1, "#3c5a3e")
        elif o == 8:
            R(6.5, 4.4, 2, 1.2, YEL); R(2, 5.5, 11, 0.4, RED)
        elif o == 9:
            R(10, 4.9, 1.4, 0.4, RED); R(10.5, 4.4, 0.4, 1.4, RED)
        if 0 in acc:
            R(4, -1.6, 7, 1.6, YEL)
            for i in range(3): R(4 + i * 3, -2.4, 1, 0.9, YEL)
        if 1 in acc: R(3, 1.5, 9, 2, "#0a0a0a")
        if 2 in acc:
            R(3, -0.5, 9, 0.6, "#141414"); R(4.5, -3.4, 6, 3, "#141414"); R(4.5, -1.2, 6, 0.6, RED)
        if 3 in acc:
            R(4, -1.2, 7, 1.2, "#1e88e5")
            ln = (2 + abs(math.sin(time.time() * 12)) * 2) * C / 2
            hx, hy = ox + 7.5 * C, oy + (-1.6 + bob) * C
            cv.create_rectangle(hx - ln * 2, hy - 3, hx + ln * 2, hy + 1, fill=RED, outline=RED)
        if 4 in acc:
            R(1.5, 0.5, 1.2, 2.5, "#263238"); R(12.3, 0.5, 1.2, 2.5, "#263238"); R(2, -0.8, 11, 0.5, "#37474f")
        if 5 in acc:
            R(10.8, -1.2, 1.4, 1.4, "#ec407a"); R(11.2, -0.8, 0.6, 0.6, YEL)
        if 6 in acc:
            tri(6, 4, 6, 5.2, 7.5, 4.6, RED); tri(9, 4, 9, 5.2, 7.5, 4.6, RED)
        if 7 in acc:
            cv.create_oval(ox + 4.5 * C, oy + (-3.2 + bob) * C, ox + 10.5 * C, oy + (-2.2 + bob) * C, outline=YEL, width=3)

    def mtime(self):
        try:
            return os.path.getmtime(SAVE)
        except OSError:
            return 0

    def tick(self):
        now = time.time()
        if int(now * 25) % 50 == 0 and self.mtime() != self.mt:
            self.mt = self.mtime()
            n = load()
            self.d["outfit"], self.d["acc"] = n.get("outfit", 0), n.get("acc", [])
        walk = False
        if not self.drag and now > self.happy:
            if abs(self.tx - self.x) < 3:
                if random.random() < 0.01:
                    self.tx = random.randint(20, self.sw - self.w - 20)
            else:
                self.dir = 1 if self.tx > self.x else -1
                self.x += self.dir * 2
                walk = True
        gy = self.sh - self.h - 48
        if not self.drag and self.y < gy:
            self.y = min(gy, self.y + 14)
        self.cv.delete("all")
        bob = (-0.3 if int(now * 8) % 2 else 0) if walk else math.sin(now * 2.5) * 0.12
        self.crab(20, 28, bob, walk, int(now * 8) % 2, now < self.happy, (now % 4) < 0.13)
        if now < self.heart:
            k = (self.heart - now) / 1.2
            self.cv.create_text(self.w - 30, 30 + k * 30, text="♥", fill="#ff4d6d", font=("Segoe UI", 20, "bold"))
        self.cv.create_text(self.w - 8, self.h - 8, text="🍪%d" % self.d["cookies"], fill=YEL, anchor="se",
                            font=("Segoe UI", 9, "bold"))
        self.r.geometry("%dx%d+%d+%d" % (self.w, self.h, self.x, self.y))
        self.r.after(40, self.tick)


if __name__ == "__main__":
    Clawd()
