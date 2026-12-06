"""CrabFlat Hub для ПК: настройки Клода, игры, утилиты."""
import ctypes, json, os, random, subprocess, sys, threading, time, tkinter as tk
import urllib.parse, urllib.request
from tkinter import ttk, messagebox

import clawd_pc
from clawd_pc import OUT, ACC, load, save, SAVE

BG, CARD, FG, AC = "#1a1412", "#2a211e", "#ffffff", "#d97757"
F = "Segoe UI"


class Hub(tk.Tk):
    def __init__(self):
        super().__init__()
        self.title("CrabFlat Hub")
        self.geometry("720x620")
        self.configure(bg=BG)
        self.d = load()
        self.d.setdefault("name", "")
        self.d.setdefault("notes", "")
        self.d.setdefault("clicks", 0)
        self.d.setdefault("power", 0)
        self.proc = None
        st = ttk.Style(self)
        st.theme_use("clam")
        st.configure("TNotebook", background=BG, borderwidth=0)
        st.configure("TNotebook.Tab", background=CARD, foreground=FG, padding=(16, 8), font=(F, 11))
        st.map("TNotebook.Tab", background=[("selected", AC)])
        st.configure("TFrame", background=BG)
        nb = ttk.Notebook(self)
        nb.pack(fill="both", expand=True, padx=8, pady=8)
        for title, cls in (("🦀 Клод", ClawdTab), ("🎮 Игры", GamesTab), ("🧰 Утилиты", ToolsTab)):
            fr = cls(nb, self)
            nb.add(fr, text=title)
        if not self.d["name"]:
            self.after(300, self.ask_name)
        self.protocol("WM_DELETE_WINDOW", self.close)

    def ask_name(self):
        w = tk.Toplevel(self)
        w.title("Привет!")
        w.configure(bg=BG)
        w.geometry("320x150")
        w.grab_set()
        tk.Label(w, text="Как тебя зовут?", bg=BG, fg=FG, font=(F, 13)).pack(pady=10)
        e = tk.Entry(w, font=(F, 13))
        e.pack()

        def ok():
            self.d["name"] = e.get().strip() or "Друг"
            self.flush()
            w.destroy()
        btn(w, "Готово", ok).pack(pady=12)

    def flush(self):
        n = load()
        n.update({k: self.d[k] for k in ("name", "notes", "clicks", "power")})
        save(n)

    def toggle_clawd(self):
        if self.proc and self.proc.poll() is None:
            self.proc.terminate()
            self.proc = None
            return False
        if getattr(sys, "frozen", False):
            cmd = [sys.executable, "--clawd"]
        else:
            cmd = [sys.executable, os.path.abspath(clawd_pc.__file__)]
        self.proc = subprocess.Popen(cmd)
        return True

    def close(self):
        if self.proc and self.proc.poll() is None:
            self.proc.terminate()
        self.flush()
        self.destroy()


def btn(p, t, c, w=None):
    return tk.Button(p, text=t, command=c, bg=AC, fg=FG, relief="flat", font=(F, 11, "bold"),
                     padx=12, pady=6, activebackground="#f09a7c", width=w)


def lab(p, t, size=11, col=FG):
    return tk.Label(p, text=t, bg=BG, fg=col, font=(F, size))


# ---------------- КЛОД
class ClawdTab(ttk.Frame):
    def __init__(self, p, hub):
        super().__init__(p)
        self.hub = hub
        d = hub.d
        lab(self, "Клод на рабочем столе", 16, AC).pack(pady=(14, 4))
        self.b = btn(self, "▶ Запустить Клода", self.tog, 22)
        self.b.pack(pady=6)
        lab(self, "Наряд").pack(pady=(14, 2))
        self.ov = tk.IntVar(value=d["outfit"])
        fr = tk.Frame(self, bg=BG)
        fr.pack()
        for i, (n, _) in enumerate(OUT):
            tk.Radiobutton(fr, text=n, variable=self.ov, value=i, command=self.apply, bg=BG, fg=FG,
                           selectcolor=CARD, activebackground=BG, activeforeground=FG,
                           font=(F, 10)).grid(row=i // 3, column=i % 3, sticky="w", padx=10)
        lab(self, "Аксессуары").pack(pady=(14, 2))
        fr = tk.Frame(self, bg=BG)
        fr.pack()
        self.av = []
        for i, n in enumerate(ACC):
            v = tk.BooleanVar(value=i in d["acc"])
            self.av.append(v)
            tk.Checkbutton(fr, text=n, variable=v, command=self.apply, bg=BG, fg=FG, selectcolor=CARD,
                           activebackground=BG, activeforeground=FG, font=(F, 10)).grid(row=i // 4, column=i % 4,
                                                                                         sticky="w", padx=10)
        lab(self, "Размер Клода и скорость — в следующем обновлении", 9, "#9a8a84").pack(pady=14)
        self.cnt = lab(self, "")
        self.cnt.pack()
        self.refresh()

    def refresh(self):
        self.cnt.config(text="Привет, %s! Печенек: %d" % (self.hub.d.get("name", ""), load().get("cookies", 0)))
        self.after(2000, self.refresh)

    def apply(self):
        n = load()
        n["outfit"] = self.ov.get()
        n["acc"] = [i for i, v in enumerate(self.av) if v.get()]
        self.hub.d.update(outfit=n["outfit"], acc=n["acc"])
        save({**n, **{k: self.hub.d[k] for k in ("name", "notes", "clicks", "power")}})

    def tog(self):
        on = self.hub.toggle_clawd()
        self.b.config(text="■ Остановить Клода" if on else "▶ Запустить Клода")


# ---------------- ИГРЫ
class GamesTab(ttk.Frame):
    def __init__(self, p, hub):
        super().__init__(p)
        self.hub = hub
        self.menu = tk.Frame(self, bg=BG)
        self.menu.pack(fill="x", pady=6)
        self.area = tk.Frame(self, bg=BG)
        self.area.pack(fill="both", expand=True)
        for n, c in (("Кликер", Clicker), ("Крестики-нолики", TTT), ("Змейка", Snake), ("2048", G2048),
                     ("Память", Memory)):
            btn(self.menu, n, lambda c=c: self.start(c)).pack(side="left", padx=4)
        self.cur = None
        self.start(Clicker)

    def start(self, cls):
        if self.cur:
            self.cur.stop()
            self.cur.destroy()
        self.cur = cls(self.area, self.hub)
        self.cur.pack(fill="both", expand=True)


class Game(tk.Frame):
    def __init__(self, p, hub):
        super().__init__(p, bg=BG)
        self.hub = hub

    def stop(self):
        pass


class Clicker(Game):
    def __init__(self, p, hub):
        super().__init__(p, hub)
        lab(self, "Кликай по Клоду!", 14, AC).pack(pady=8)
        self.cv = tk.Canvas(self, width=300, height=220, bg=BG, highlightthickness=0)
        self.cv.pack()
        self.cv.bind("<Button-1>", self.click)
        self.l = lab(self, "", 14)
        self.l.pack()
        self.ub = btn(self, "", self.up)
        self.ub.pack(pady=8)
        self.hit = 0
        self.draw()

    def cost(self):
        return int(15 * 1.5 ** self.hub.d["power"])

    def click(self, e):
        self.hub.d["clicks"] += 1 + self.hub.d["power"]
        self.hit = 3
        self.draw()

    def up(self):
        if self.hub.d["clicks"] >= self.cost():
            self.hub.d["clicks"] -= self.cost()
            self.hub.d["power"] += 1
            self.draw()

    def draw(self):
        c = self.cv
        c.delete("all")
        k = 9 if self.hit else 8
        c.create_rectangle(150 - 7 * k, 80, 150 + 7 * k, 80 + 6 * k, fill="#d97757", outline="")
        for x in (-4.5, 3.5):
            c.create_rectangle(150 + x * k, 80 + 1.6 * k, 150 + (x + 1) * k, 80 + 3.4 * k, fill="#141414", outline="")
        for x in (-4, -2, 2, 4):
            c.create_rectangle(150 + x * k, 80 + 6 * k, 150 + (x + 1) * k, 80 + 8 * k, fill="#d97757", outline="")
        if self.hit:
            self.hit -= 1
            self.after(60, self.draw)
        self.l.config(text="Клики: %d   (+%d за клик)" % (self.hub.d["clicks"], 1 + self.hub.d["power"]))
        self.ub.config(text="Улучшить за %d" % self.cost())


class TTT(Game):
    L = [(0, 1, 2), (3, 4, 5), (6, 7, 8), (0, 3, 6), (1, 4, 7), (2, 5, 8), (0, 4, 8), (2, 4, 6)]

    def __init__(self, p, hub):
        super().__init__(p, hub)
        self.msg = lab(self, "Ты — ✕, Клод — ◯", 13)
        self.msg.pack(pady=8)
        g = tk.Frame(self, bg=BG)
        g.pack()
        self.b = []
        for i in range(9):
            x = tk.Button(g, text="", width=4, height=1, font=(F, 28, "bold"), bg=CARD, fg=FG, relief="flat",
                          command=lambda i=i: self.me(i))
            x.grid(row=i // 3, column=i % 3, padx=3, pady=3)
            self.b.append(x)
        btn(self, "Заново", self.reset).pack(pady=10)
        self.reset()

    def reset(self):
        self.s = [""] * 9
        self.over = False
        for x in self.b:
            x.config(text="")
        self.msg.config(text="Ты — ✕, Клод — ◯")

    def win(self, s, p):
        return any(all(s[i] == p for i in l) for l in self.L)

    def put(self, i, p):
        self.s[i] = p
        self.b[i].config(text="✕" if p == "x" else "◯")

    def end(self):
        if self.win(self.s, "x"):
            self.msg.config(text="Ты победил!")
        elif self.win(self.s, "o"):
            self.msg.config(text="Клод победил 🦀")
        elif "" not in self.s:
            self.msg.config(text="Ничья")
        else:
            return False
        self.over = True
        return True

    def me(self, i):
        if self.over or self.s[i]:
            return
        self.put(i, "x")
        if self.end():
            return
        e = [j for j in range(9) if not self.s[j]]
        pick = None
        for p in ("o", "x"):
            for j in e:
                t = self.s[:]
                t[j] = p
                if self.win(t, p):
                    pick = j
                    break
            if pick is not None:
                break
        if pick is None:
            pick = 4 if 4 in e else random.choice(e)
        self.put(pick, "o")
        self.end()


class Snake(Game):
    N, Z = 20, 20

    def __init__(self, p, hub):
        super().__init__(p, hub)
        self.cv = tk.Canvas(self, width=self.N * self.Z, height=self.N * self.Z, bg="#0e0a09", highlightthickness=0)
        self.cv.pack(pady=10)
        self.l = lab(self, "Стрелки — управление. Пробел — заново")
        self.l.pack()
        self.cv.focus_set()
        self.winfo_toplevel().bind("<Key>", self.key)
        self.alive_flag = True
        self.reset()
        self.loop()

    def stop(self):
        self.alive_flag = False
        self.winfo_toplevel().unbind("<Key>")

    def reset(self):
        self.sn = [(10, 10), (9, 10), (8, 10)]
        self.dr = (1, 0)
        self.nd = self.dr
        self.dead = False
        self.food()

    def food(self):
        while True:
            self.f = (random.randrange(self.N), random.randrange(self.N))
            if self.f not in self.sn:
                return

    def key(self, e):
        m = {"Left": (-1, 0), "Right": (1, 0), "Up": (0, -1), "Down": (0, 1)}
        if e.keysym in m:
            d = m[e.keysym]
            if (d[0] + self.dr[0], d[1] + self.dr[1]) != (0, 0):
                self.nd = d
        elif e.keysym == "space":
            self.reset()

    def loop(self):
        if not self.alive_flag:
            return
        if not self.dead:
            self.dr = self.nd
            h = (self.sn[0][0] + self.dr[0], self.sn[0][1] + self.dr[1])
            if not (0 <= h[0] < self.N and 0 <= h[1] < self.N) or h in self.sn:
                self.dead = True
            else:
                self.sn.insert(0, h)
                if h == self.f:
                    self.food()
                else:
                    self.sn.pop()
        c, z = self.cv, self.Z
        c.delete("all")
        c.create_oval(self.f[0] * z + 3, self.f[1] * z + 3, self.f[0] * z + z - 3, self.f[1] * z + z - 3, fill="#a0642d")
        for i, (x, y) in enumerate(self.sn):
            c.create_rectangle(x * z + 1, y * z + 1, x * z + z - 1, y * z + z - 1,
                               fill="#f09a7c" if i == 0 else "#d97757", outline="")
        self.l.config(text=("Игра окончена! " if self.dead else "") + "Счёт: %d" % (len(self.sn) - 3))
        self.after(120, self.loop)


class G2048(Game):
    COL = {0: "#3a2f2b", 2: "#eee4da", 4: "#ede0c8", 8: "#f2b179", 16: "#f59563", 32: "#f67c5f", 64: "#f65e3b",
           128: "#edcf72", 256: "#edcc61", 512: "#edc850", 1024: "#edc53f", 2048: "#edc22e"}

    def __init__(self, p, hub):
        super().__init__(p, hub)
        self.l = lab(self, "", 13)
        self.l.pack(pady=6)
        self.cv = tk.Canvas(self, width=340, height=340, bg=CARD, highlightthickness=0)
        self.cv.pack()
        self.winfo_toplevel().bind("<Key>", self.key)
        btn(self, "Заново", self.reset).pack(pady=8)
        self.reset()

    def stop(self):
        self.winfo_toplevel().unbind("<Key>")

    def reset(self):
        self.g = [[0] * 4 for _ in range(4)]
        self.sc = 0
        self.add()
        self.add()
        self.draw()

    def add(self):
        e = [(r, c) for r in range(4) for c in range(4) if not self.g[r][c]]
        if e:
            r, c = random.choice(e)
            self.g[r][c] = 4 if random.random() < 0.1 else 2

    @staticmethod
    def slide(row):
        t = [x for x in row if x]
        o, sc, i = [], 0, 0
        while i < len(t):
            if i + 1 < len(t) and t[i] == t[i + 1]:
                o.append(t[i] * 2)
                sc += t[i] * 2
                i += 2
            else:
                o.append(t[i])
                i += 1
        return o + [0] * (4 - len(o)), sc

    def key(self, e):
        k = e.keysym
        if k not in ("Left", "Right", "Up", "Down"):
            return
        old = [r[:] for r in self.g]
        g = self.g
        if k in ("Up", "Down"):
            g = [list(x) for x in zip(*g)]
        if k in ("Right", "Down"):
            g = [r[::-1] for r in g]
        n = []
        for r in g:
            s, sc = self.slide(r)
            self.sc += sc
            n.append(s)
        if k in ("Right", "Down"):
            n = [r[::-1] for r in n]
        if k in ("Up", "Down"):
            n = [list(x) for x in zip(*n)]
        self.g = n
        if n != old:
            self.add()
        self.draw()

    def draw(self):
        c = self.cv
        c.delete("all")
        for r in range(4):
            for q in range(4):
                v = self.g[r][q]
                c.create_rectangle(q * 85 + 5, r * 85 + 5, q * 85 + 80, r * 85 + 80, fill=self.COL.get(v, "#3c3a32"), outline="")
                if v:
                    c.create_text(q * 85 + 42, r * 85 + 42, text=str(v), font=(F, 22, "bold"),
                                  fill="#776e65" if v < 8 else "white")
        self.l.config(text="Счёт: %d   (стрелки)" % self.sc)


class Memory(Game):
    def __init__(self, p, hub):
        super().__init__(p, hub)
        self.l = lab(self, "", 13)
        self.l.pack(pady=6)
        g = tk.Frame(self, bg=BG)
        g.pack()
        self.b = []
        for i in range(16):
            x = tk.Button(g, text="?", width=4, font=(F, 22), bg=CARD, fg=FG, relief="flat",
                          command=lambda i=i: self.tap(i))
            x.grid(row=i // 4, column=i % 4, padx=3, pady=3)
            self.b.append(x)
        btn(self, "Заново", self.reset).pack(pady=8)
        self.reset()

    def reset(self):
        s = list("🦀🍪👑🎩🎧🌸⭐🐟") * 2
        random.shuffle(s)
        self.s, self.up, self.done, self.moves, self.lock = s, [], set(), 0, False
        for x in self.b:
            x.config(text="?", state="normal")
        self.l.config(text="Найди все пары")

    def tap(self, i):
        if self.lock or i in self.up or i in self.done:
            return
        self.b[i].config(text=self.s[i])
        self.up.append(i)
        if len(self.up) == 2:
            self.moves += 1
            a, b = self.up
            if self.s[a] == self.s[b]:
                self.done |= {a, b}
                self.up = []
                if len(self.done) == 16:
                    self.l.config(text="Победа за %d ходов!" % self.moves)
            else:
                self.lock = True
                self.after(700, self.hide)

    def hide(self):
        for i in self.up:
            self.b[i].config(text="?")
        self.up, self.lock = [], False


# ---------------- УТИЛИТЫ
class ToolsTab(ttk.Frame):
    def __init__(self, p, hub):
        super().__init__(p)
        self.hub = hub
        lab(self, "Утилиты", 16, AC).pack(pady=8)
        # секундомер
        r = tk.Frame(self, bg=BG)
        r.pack(pady=4, fill="x", padx=20)
        self.sw = lab(r, "00:00.0", 18)
        self.sw.pack(side="left", padx=10)
        self.t0, self.run = 0, False
        btn(r, "Старт/Стоп", self.swt).pack(side="left", padx=4)
        btn(r, "Сброс", self.swr).pack(side="left")
        # случайное
        r = tk.Frame(self, bg=BG)
        r.pack(pady=8, fill="x", padx=20)
        self.rl = lab(r, "—", 14)
        self.rl.pack(side="left", padx=10)
        btn(r, "Число 1–100", lambda: self.rl.config(text=str(random.randint(1, 100)))).pack(side="left", padx=4)
        btn(r, "Монетка", lambda: self.rl.config(text=random.choice(["Орёл", "Решка"]))).pack(side="left", padx=4)
        btn(r, "Кубик", lambda: self.rl.config(text=str(random.randint(1, 6)))).pack(side="left", padx=4)
        # автокликер
        r = tk.Frame(self, bg=BG)
        r.pack(pady=8, fill="x", padx=20)
        lab(r, "Автокликер, интервал (мс):").pack(side="left")
        self.iv = tk.Entry(r, width=6, font=(F, 11))
        self.iv.insert(0, "200")
        self.iv.pack(side="left", padx=6)
        self.ab = btn(r, "Старт через 3 сек", self.auto)
        self.ab.pack(side="left")
        self.on = False
        # погода
        r = tk.Frame(self, bg=BG)
        r.pack(pady=8, fill="x", padx=20)
        lab(r, "Погода, город:").pack(side="left")
        self.city = tk.Entry(r, width=16, font=(F, 11))
        self.city.insert(0, "Praha")
        self.city.pack(side="left", padx=6)
        btn(r, "Узнать", self.weather).pack(side="left")
        self.wl = lab(self, "")
        self.wl.pack()
        # заметки
        lab(self, "Заметки (сохраняются сами)").pack(pady=(10, 2))
        self.nt = tk.Text(self, height=7, width=70, bg=CARD, fg=FG, insertbackground=FG, relief="flat",
                          font=(F, 11))
        self.nt.pack(padx=20)
        self.nt.insert("1.0", hub.d.get("notes", ""))
        self.nt.bind("<KeyRelease>", self.note)

    def note(self, e=None):
        self.hub.d["notes"] = self.nt.get("1.0", "end-1c")

    def swt(self):
        if self.run:
            self.run = False
        else:
            self.run, self.t0 = True, time.time() - getattr(self, "el", 0)
            self.tick()

    def swr(self):
        self.run, self.el = False, 0
        self.sw.config(text="00:00.0")

    def tick(self):
        if self.run:
            self.el = time.time() - self.t0
            self.sw.config(text="%02d:%04.1f" % (self.el // 60, self.el % 60))
            self.after(100, self.tick)

    def auto(self):
        if self.on:
            self.on = False
            self.ab.config(text="Старт через 3 сек")
            return
        if os.name != "nt":
            messagebox.showinfo("Автокликер", "Автокликер работает только в Windows")
            return
        try:
            iv = max(20, int(self.iv.get())) / 1000
        except ValueError:
            return
        self.on = True
        self.ab.config(text="Стоп (кликает в точке курсора)")
        threading.Thread(target=self.clicks, args=(iv,), daemon=True).start()

    def clicks(self, iv):
        time.sleep(3)
        u = ctypes.windll.user32
        while self.on:
            u.mouse_event(2, 0, 0, 0, 0)
            u.mouse_event(4, 0, 0, 0, 0)
            time.sleep(iv)

    def weather(self):
        def work():
            try:
                q = urllib.parse.quote(self.city.get())
                g = json.load(urllib.request.urlopen(
                    "https://geocoding-api.open-meteo.com/v1/search?count=1&name=" + q, timeout=8))["results"][0]
                w = json.load(urllib.request.urlopen(
                    "https://api.open-meteo.com/v1/forecast?current_weather=true&latitude=%s&longitude=%s"
                    % (g["latitude"], g["longitude"]), timeout=8))["current_weather"]
                t = "%s: %s°C, ветер %s км/ч" % (g["name"], w["temperature"], w["windspeed"])
            except Exception:
                t = "Не получилось узнать погоду"
            self.after(0, lambda: self.wl.config(text=t))
        threading.Thread(target=work, daemon=True).start()


if __name__ == "__main__":
    if "--clawd" in sys.argv:
        clawd_pc.Clawd()
    else:
        Hub().mainloop()
