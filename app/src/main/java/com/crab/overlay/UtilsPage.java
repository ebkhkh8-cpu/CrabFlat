package com.crab.overlay;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.net.Uri;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Random;

/** Раздел «Утилиты». */
final class UtilsPage {
    private static boolean torchOn;
    private static long swStart, swBase;
    private static boolean swRun;

    private UtilsPage() {
    }

    private static TextView head(Activity a, String s) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextSize(18);
        t.setPadding(Ui.dp(a, 14), Ui.dp(a, 8), Ui.dp(a, 14), Ui.dp(a, 8));
        t.setBackground(Ui.round(0x26FFFFFF, Ui.dp(a, 16)));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, Ui.dp(a, 16), 0, Ui.dp(a, 6));
        t.setLayoutParams(p);
        return t;
    }

    private static TextView text(Activity a, String s) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextSize(15);
        return t;
    }

    private static Button btn(Activity a, String s, View.OnClickListener l) {
        Button b = new Button(a);
        b.setAllCaps(false);
        b.setText(s);
        b.setOnClickListener(l);
        return b;
    }

    private static LinearLayout row(Activity a, View... v) {
        LinearLayout r = new LinearLayout(a);
        for (View x : v) r.addView(x, new LinearLayout.LayoutParams(0, -2, 1f));
        return r;
    }

    private static void toast(Activity a, String s) {
        Toast.makeText(a, s, Toast.LENGTH_SHORT).show();
    }

    static View build(Activity a, SharedPreferences sp) {
        ScrollView sv = new ScrollView(a);
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(Ui.dp(a, 20), Ui.dp(a, 12), Ui.dp(a, 20), Ui.dp(a, 12));
        sv.addView(l);

        TextView title = text(a, "🧰 Утилиты");
        title.setTextSize(24);
        l.addView(title);

        // ---- автокликер
        l.addView(head(a, "👆 Автокликер"));
        TextView status = text(a, "");
        l.addView(status);
        final String[] mn = {"Одна точка", "По очереди", "Синхронно"};
        final Button[] modes = new Button[3];
        for (int i = 0; i < 3; i++) {
            final int m = i;
            modes[i] = btn(a, mn[i], v -> {
                sp.edit().putInt("ac_mode", m).apply();
                toast(a, "Режим применится при следующем запуске");
            });
        }
        l.addView(row(a, modes));
        final TextView count = text(a, "");
        count.setGravity(Gravity.CENTER);
        l.addView(row(a, btn(a, "−", v -> sp.edit().putInt("ac_count", Math.max(2, sp.getInt("ac_count", 3) - 1)).apply()),
                count, btn(a, "+", v -> sp.edit().putInt("ac_count", Math.min(10, sp.getInt("ac_count", 3) + 1)).apply())));
        final int[] iv = {100, 300, 500, 1000, 2000};
        final String[] ivn = {"0.1с", "0.3с", "0.5с", "1с", "2с"};
        final Button[] ivb = new Button[5];
        for (int i = 0; i < 5; i++) {
            final int val = iv[i];
            ivb[i] = btn(a, ivn[i], v -> sp.edit().putInt("ac_interval", val).apply());
            ivb[i].setTextSize(12);
        }
        l.addView(row(a, ivb));
        l.addView(btn(a, "▶ Запустить автокликер", v -> {
            if (Tools.state == Tools.CLICKER) {
                toast(a, "Сначала выйди из игры «Кликер Клод»");
                return;
            }
            if (!Settings.canDrawOverlays(a)) {
                toast(a, "Дай разрешение «поверх других окон»");
                a.startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + a.getPackageName())));
                return;
            }
            if (DrawService.instance == null) {
                toast(a, "Включи «Помощник Клода»");
                a.startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
                return;
            }
            Tools.askNotif(a);
            Intent i = new Intent(a, AutoClickService.class).setAction(AutoClickService.ACTION_START);
            if (Build.VERSION.SDK_INT >= 26) a.startForegroundService(i);
            else a.startService(i);
        }));
        l.addView(btn(a, "■ Выключить автокликер", v -> a.stopService(new Intent(a, AutoClickService.class))));
        TextView hint = text(a, "После запуска перетащи цифры на нужные места и нажми ▶ Старт внизу. "
                + "Синхронно: все точки сразу. По очереди: 1, 2, 3… Одна точка: только первая.");
        hint.setTextSize(13);
        l.addView(hint);

        Runnable refresh = () -> {
            int m = sp.getInt("ac_mode", 0), v = sp.getInt("ac_interval", 500);
            for (int i = 0; i < 3; i++) modes[i].setText((m == i ? "✓ " : "") + mn[i]);
            for (int i = 0; i < 5; i++) ivb[i].setText((v == iv[i] ? "✓ " : "") + ivn[i]);
            count.setText("Точек: " + sp.getInt("ac_count", 3));
            status.setText(Tools.state == Tools.AUTO ? "● Автокликер запущен"
                    : Tools.state == Tools.CLICKER ? "● Сейчас запущен кликер (автокликер недоступен)"
                    : "○ Автокликер выключен");
        };
        Runnable[] loop = new Runnable[1];
        loop[0] = () -> {
            refresh.run();
            if (sv.isAttachedToWindow()) sv.postDelayed(loop[0], 700);
        };
        sv.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
                loop[0].run();
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
            }
        });

        // ---- погода
        l.addView(head(a, "🌤 Погода"));
        EditText city = new EditText(a);
        city.setSingleLine(true);
        city.setHint("Город");
        city.setText(sp.getString("util_city", "Прага"));
        l.addView(city);
        TextView wres = text(a, "");
        l.addView(btn(a, "Показать погоду", v -> {
            String c = city.getText().toString().trim();
            if (c.isEmpty()) return;
            sp.edit().putString("util_city", c).apply();
            wres.setText("Загружаю…");
            new Thread(() -> {
                String r;
                try {
                    r = Weather.fetch(c);
                } catch (Exception e) {
                    r = "Не получилось загрузить. Проверь интернет.";
                }
                final String out = r;
                a.runOnUiThread(() -> wres.setText(out));
            }).start();
        }));
        l.addView(wres);

        // ---- фонарик
        l.addView(head(a, "🔦 Фонарик"));
        l.addView(btn(a, "Вкл / выкл", v -> {
            try {
                CameraManager cm = (CameraManager) a.getSystemService(Activity.CAMERA_SERVICE);
                for (String id : cm.getCameraIdList()) {
                    CameraCharacteristics cc = cm.getCameraCharacteristics(id);
                    if (Boolean.TRUE.equals(cc.get(CameraCharacteristics.FLASH_INFO_AVAILABLE))) {
                        torchOn = !torchOn;
                        cm.setTorchMode(id, torchOn);
                        return;
                    }
                }
                toast(a, "Вспышки нет");
            } catch (Exception e) {
                toast(a, "Не получилось включить");
            }
        }));

        // ---- секундомер
        l.addView(head(a, "⏱ Секундомер"));
        TextView sw = text(a, "00:00.0");
        sw.setTextSize(32);
        sw.setGravity(Gravity.CENTER);
        l.addView(sw);
        Runnable[] tick = new Runnable[1];
        tick[0] = () -> {
            long ms = swBase + (swRun ? SystemClock.uptimeMillis() - swStart : 0);
            sw.setText(String.format(java.util.Locale.US, "%02d:%02d.%d", ms / 60000, ms / 1000 % 60, ms / 100 % 10));
            if (swRun && sw.isAttachedToWindow()) sw.postDelayed(tick[0], 80);
        };
        l.addView(row(a, btn(a, "Старт / стоп", v -> {
            if (swRun) {
                swBase += SystemClock.uptimeMillis() - swStart;
                swRun = false;
            } else {
                swStart = SystemClock.uptimeMillis();
                swRun = true;
            }
            tick[0].run();
        }), btn(a, "Сброс", v -> {
            swRun = false;
            swBase = 0;
            tick[0].run();
        })));

        // ---- заметки
        l.addView(head(a, "📝 Заметки"));
        EditText notes = new EditText(a);
        notes.setMinLines(4);
        notes.setGravity(Gravity.TOP);
        notes.setHint("Пиши сюда");
        notes.setText(sp.getString("util_notes", ""));
        notes.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int x, int y, int z) {
            }

            @Override
            public void onTextChanged(CharSequence s, int x, int y, int z) {
            }

            @Override
            public void afterTextChanged(Editable e) {
                sp.edit().putString("util_notes", e.toString()).apply();
            }
        });
        l.addView(notes);

        // ---- случайное
        l.addView(head(a, "🎲 Случайное"));
        TextView rnd = text(a, "—");
        rnd.setTextSize(26);
        rnd.setGravity(Gravity.CENTER);
        Random r = new Random();
        l.addView(row(a, btn(a, "🪙 Монетка", v -> rnd.setText(r.nextBoolean() ? "Орёл" : "Решка")),
                btn(a, "🎲 Кубик", v -> rnd.setText(String.valueOf(1 + r.nextInt(6)))),
                btn(a, "Да / нет", v -> rnd.setText(r.nextBoolean() ? "Да" : "Нет"))));
        l.addView(rnd);
        return sv;
    }
}
