package com.crab.overlay;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Calendar;

/** Новогодняя версия: адвент-календарь, награды, снег. */
final class Xmas {
    static final String[] ACC4_NAMES = {"Шапка эльфа", "Рога оленя", "Ледяная корона", "Варежки",
            "Тёплые наушники", "Леденец", "Гирлянда", "Подарок", "Звезда на макушке", "Морковный нос",
            "Снежинки вокруг", "Новогодние носочки"};
    static final int[] ACC4_FLAGS = {CrabLook.ELF, CrabLook.ANTLERS, CrabLook.ICECROWN, CrabLook.MITTENS,
            CrabLook.EARMUFFS, CrabLook.CANDY, CrabLook.GARLAND, CrabLook.GIFT, CrabLook.STAR,
            CrabLook.CARROT, CrabLook.FLAKES, CrabLook.XSOCKS};
    /** Награда по дням: cN = N печенек, aN = аксессуар N, oN = костюм N. */
    static final String[] DAY = {"c20", "a1", "o14", "c20", "a2", "a4", "c30", "o15", "a3", "c30",
            "a5", "o16", "a6", "c40", "a7", "o17", "c40", "a8", "a10", "c50", "o18", "a9", "a11",
            "c50", "a12", "o19", "c60", "c60", "c80", "c100", "c200"};

    static boolean snow = true;
    static View snowView;
    private static long serverTime, fetchedAt;
    private static boolean online;

    private Xmas() {
    }

    // ---------- владение предметами
    static boolean ownsAcc(SharedPreferences sp, int flag) {
        return (sp.getInt("xm_acc4", 0) & flag) != 0;
    }

    static boolean ownsOutfit(SharedPreferences sp, int idx) {
        return idx < 14 || (sp.getInt("xm_outf", 0) & (1 << (idx - 14))) != 0;
    }

    // ---------- дата: сначала у Google, иначе с телефона
    static void fetchDate(Activity a, Runnable done) {
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL("https://www.google.com").openConnection();
                c.setRequestMethod("HEAD");
                c.setConnectTimeout(6000);
                c.setReadTimeout(6000);
                long d = c.getDate();
                c.disconnect();
                if (d > 0) {
                    serverTime = d;
                    fetchedAt = SystemClock.elapsedRealtime();
                    online = true;
                }
            } catch (Exception ignore) {
            }
            a.runOnUiThread(done);
        }, "xmas-date").start();
    }

    private static Calendar now() {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(online ? serverTime + (SystemClock.elapsedRealtime() - fetchedAt)
                : System.currentTimeMillis());
        return c;
    }

    /** Сколько дней календаря уже открыто (0 — ещё не декабрь, 31 — после 31 декабря). */
    static int today() {
        Calendar c = now();
        int m = c.get(Calendar.MONTH);
        if (m == Calendar.DECEMBER) return c.get(Calendar.DAY_OF_MONTH);
        if (m == Calendar.JANUARY) return 31;
        return 0;
    }

    private static String key() {
        Calendar c = now();
        int y = c.get(Calendar.YEAR) - (c.get(Calendar.MONTH) == Calendar.JANUARY ? 1 : 0);
        return "adv_" + y;
    }

    static String describe(String r) {
        int n = Integer.parseInt(r.substring(1));
        if (r.charAt(0) == 'c') return "🍪 " + n + " печенек";
        if (r.charAt(0) == 'a') return "🎀 " + ACC4_NAMES[n - 1];
        return "👕 " + CrabLook.OUTFITS[n];
    }

    private static void give(SharedPreferences sp, String r) {
        int n = Integer.parseInt(r.substring(1));
        SharedPreferences.Editor e = sp.edit();
        if (r.charAt(0) == 'c') e.putInt("cookies", sp.getInt("cookies", 0) + n);
        else if (r.charAt(0) == 'a') e.putInt("xm_acc4", sp.getInt("xm_acc4", 0) | ACC4_FLAGS[n - 1]);
        else e.putInt("xm_outf", sp.getInt("xm_outf", 0) | (1 << (n - 14)));
        e.apply();
    }

    // ---------- страница «Адвент-календарь»
    static View buildAdvent(Activity a, SharedPreferences sp, Runnable onChange) {
        ScrollView sv = new ScrollView(a);
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(a, 12);
        l.setPadding(pad, pad, pad, pad);
        sv.addView(l);
        TextView title = new TextView(a);
        title.setText("🎄 Адвент-календарь до Нового 2027 года");
        title.setTextSize(18);
        title.setTextColor(0xFFFFFFFF);
        l.addView(title);
        TextView status = new TextView(a);
        status.setTextColor(0xCCFFFFFF);
        status.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 6));
        l.addView(status);
        final Button snowBtn = new Button(a);
        l.addView(snowBtn);
        final Button all = new Button(a);
        all.setText("Забрать все доступные награды");
        l.addView(all);
        final Button[] days = new Button[31];
        LinearLayout row = null;
        for (int i = 0; i < 31; i++) {
            if (i % 4 == 0) {
                row = new LinearLayout(a);
                l.addView(row);
            }
            days[i] = new Button(a);
            days[i].setTextColor(0xFFFFFFFF);
            days[i].setTextSize(12);
            row.addView(days[i], new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        }
        final Runnable[] refresh = new Runnable[1];
        refresh[0] = () -> {
            int today = today();
            int got = sp.getInt(key(), 0);
            int style = Ui.style(sp);
            status.setText((online ? "Дата с серверов Google" : "Нет интернета, дата с телефона")
                    + (today == 0 ? ". Календарь откроется 1 декабря." : ". Открыто дней: " + today));
            snowBtn.setText("❄ Снег: " + (snow ? "вкл" : "выкл"));
            Ui.button(snowBtn, style, snow);
            Ui.button(all, style, false);
            for (int i = 0; i < 31; i++) {
                boolean claimed = (got & (1 << i)) != 0;
                boolean open = i + 1 <= today;
                days[i].setText((claimed ? "✓ " : open ? "🎁 " : "🔒 ") + (i + 1));
                Ui.button(days[i], style, open && !claimed);
            }
        };
        snowBtn.setOnClickListener(v -> {
            snow = !snow;
            sp.edit().putBoolean("snow", snow).apply();
            if (snowView != null) snowView.invalidate();
            refresh[0].run();
        });
        for (int i = 0; i < 31; i++) {
            final int d = i;
            days[i].setOnClickListener(v -> {
                int t = today();
                int got = sp.getInt(key(), 0);
                if (d + 1 > t) {
                    Toast.makeText(a, "Откроется " + (d + 1) + " декабря: " + describe(DAY[d]), Toast.LENGTH_SHORT).show();
                } else if ((got & (1 << d)) != 0) {
                    Toast.makeText(a, "Уже забрано: " + describe(DAY[d]), Toast.LENGTH_SHORT).show();
                } else {
                    give(sp, DAY[d]);
                    sp.edit().putInt(key(), got | (1 << d)).apply();
                    Toast.makeText(a, "Награда: " + describe(DAY[d]), Toast.LENGTH_LONG).show();
                    onChange.run();
                }
                refresh[0].run();
            });
        }
        all.setOnClickListener(v -> {
            int t = today();
            int got = sp.getInt(key(), 0);
            int n = 0;
            for (int d = 0; d < 31 && d < t; d++) {
                if ((got & (1 << d)) == 0) {
                    give(sp, DAY[d]);
                    got |= 1 << d;
                    n++;
                }
            }
            sp.edit().putInt(key(), got).apply();
            Toast.makeText(a, n == 0 ? "Нечего забирать" : "Забрано наград: " + n, Toast.LENGTH_SHORT).show();
            onChange.run();
            refresh[0].run();
        });
        refresh[0].run();
        fetchDate(a, refresh[0]);
        return sv;
    }
}
