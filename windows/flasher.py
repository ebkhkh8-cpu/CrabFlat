"""CrabFlat M5 Flasher: прошивает M5StickC Plus 2 одной кнопкой."""
import contextlib
import os
import queue
import re
import sys
import threading
import tkinter as tk
from tkinter import ttk

import esptool
import serial.tools.list_ports as list_ports


def resource(name):
    base = getattr(sys, "_MEIPASS", os.path.dirname(os.path.abspath(__file__)))
    return os.path.join(base, name)


FIRMWARE = resource("crabflat_m5.bin")
BG, FG, ACC = "#1a1412", "#ffffff", "#d97757"


class Sink:
    def __init__(self, q):
        self.q = q

    def write(self, s):
        if s:
            self.q.put(s)
        return len(s)

    def flush(self):
        pass

    def isatty(self):
        return False


class App(tk.Tk):
    def __init__(self):
        super().__init__()
        self.title("CrabFlat for M5StickC Plus 2")
        self.configure(bg=BG)
        self.geometry("560x520")
        self.q = queue.Queue()
        self.busy = False
        tk.Label(self, text="🦀 CrabFlat", font=("Segoe UI", 26, "bold"), bg=BG, fg=ACC).pack(pady=(14, 0))
        tk.Label(self, text="Клод, наряды и мини-игры для M5StickC Plus 2", bg=BG, fg=FG,
                 font=("Segoe UI", 11)).pack()
        row = tk.Frame(self, bg=BG)
        row.pack(pady=14)
        tk.Label(row, text="Порт:", bg=BG, fg=FG, font=("Segoe UI", 11)).pack(side="left", padx=6)
        self.port = ttk.Combobox(row, width=38, state="readonly")
        self.port.pack(side="left")
        tk.Button(row, text="↻", command=self.refresh, bg="#53433e", fg=FG, relief="flat",
                  font=("Segoe UI", 11, "bold"), width=3).pack(side="left", padx=6)
        self.btn = tk.Button(self, text="FLASH M5", command=self.flash, bg=ACC, fg=FG, relief="flat",
                             font=("Segoe UI", 20, "bold"), padx=30, pady=10, activebackground="#f09a7c")
        self.btn.pack(pady=6)
        self.bar = ttk.Progressbar(self, length=480, maximum=100)
        self.bar.pack(pady=8)
        self.log = tk.Text(self, height=12, width=68, bg="#0e0a09", fg="#cfcfcf", relief="flat",
                           font=("Consolas", 9))
        self.log.pack(padx=14, pady=4)
        self.say("Подключи M5 кабелем, выбери порт и нажми FLASH M5.\n"
                 "Если порта нет: поставь драйвер CH9102 (M5Stack) и подключи заново.\n")
        self.refresh()
        self.after(100, self.pump)

    def say(self, s):
        self.log.insert("end", s)
        self.log.see("end")

    def refresh(self):
        ports = ["%s: %s" % (p.device, p.description) for p in list_ports.comports()]
        self.port["values"] = ports
        if ports:
            self.port.current(0)
        else:
            self.port.set("")

    def pump(self):
        try:
            while True:
                s = self.q.get_nowait()
                m = re.findall(r"\((\d+) ?%\)", s)
                if m:
                    self.bar["value"] = int(m[-1])
                if s.strip() == "__done__":
                    self.busy = False
                    self.btn.config(state="normal")
                else:
                    self.say(s.replace("\r", "\n") if "%" not in s else "")
                    if "%" in s and s.rstrip().endswith(")"):
                        pass
        except queue.Empty:
            pass
        self.after(100, self.pump)

    def flash(self):
        if self.busy:
            return
        sel = self.port.get()
        if not sel:
            self.say("Порт не выбран. Подключи M5 и нажми ↻\n")
            return
        if not os.path.exists(FIRMWARE):
            self.say("Файл прошивки не найден: %s\n" % FIRMWARE)
            return
        self.busy = True
        self.btn.config(state="disabled")
        self.bar["value"] = 0
        self.log.delete("1.0", "end")
        threading.Thread(target=self.run, args=(sel.split(":")[0],), daemon=True).start()

    def run(self, port):
        sink = Sink(self.q)
        try:
            with contextlib.redirect_stdout(sink), contextlib.redirect_stderr(sink):
                esptool.main(["--chip", "esp32", "--port", port, "--baud", "460800",
                              "write_flash", "-z", "--flash_mode", "dio", "--flash_size", "8MB",
                              "0x0", FIRMWARE])
            self.q.put("\n✅ Готово! M5 перезагрузится, и появится Клод.\n")
        except SystemExit as e:
            if e.code not in (0, None):
                self.q.put("\n❌ Ошибка прошивки. Проверь кабель и порт, попробуй ещё раз.\n")
            else:
                self.q.put("\n✅ Готово! M5 перезагрузится, и появится Клод.\n")
        except Exception as e:  # noqa
            self.q.put("\n❌ Ошибка: %s\n" % e)
        self.q.put("__done__")


if __name__ == "__main__":
    App().mainloop()
