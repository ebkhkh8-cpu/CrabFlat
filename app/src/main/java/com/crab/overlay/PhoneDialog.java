package com.crab.overlay;

import android.app.Activity;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/** Игровой телефон Клода. Настоящий телефон пользователя не читается. */
final class PhoneDialog {
    private static final String[] APPS = {"💬 Чаты", "📝 Заметки", "🖼 Галерея", "🎵 Музыка", "📊 Здоровье"};
    private static final String[] SONGS = {"Крабовый джаз", "Боком по пляжу", "Печенька в ночи",
            "Клешни вверх", "Волны lo-fi"};

    private PhoneDialog() {
    }

    static void show(Activity a, SharedPreferences sp, CrabLook mine, List<CrabLook> friends) {
        Dialog dlg = new Dialog(a);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout phone = new LinearLayout(a);
        phone.setOrientation(LinearLayout.VERTICAL);
        phone.setPadding(Ui.dp(a, 16), Ui.dp(a, 14), Ui.dp(a, 16), Ui.dp(a, 16));
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF1D1B4B, 0xFF7A3E6D, 0xFFD97757});
        bg.setCornerRadius(Ui.dp(a, 38));
        bg.setStroke(Ui.dp(a, 6), 0xFF050505);
        phone.setBackground(bg);

        TextView bar = text(a, new SimpleDateFormat("HH:mm", Locale.US).format(new Date())
                + "      ⬤ Телефон: " + mine.name, 14);
        bar.setGravity(Gravity.CENTER);
        phone.addView(bar);

        TextView screen = text(a, "Выбери приложение", 16);
        screen.setBackground(Ui.round(0x66000000, Ui.dp(a, 18)));
        screen.setPadding(Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14), Ui.dp(a, 14));
        ScrollView sv = new ScrollView(a);
        sv.addView(screen);
        LinearLayout.LayoutParams sp1 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(a, 230));
        sp1.setMargins(0, Ui.dp(a, 10), 0, Ui.dp(a, 10));
        phone.addView(sv, sp1);

        LinearLayout row = null;
        for (int i = 0; i <= APPS.length; i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(a);
                phone.addView(row);
            }
            final int idx = i;
            Button b = new Button(a);
            b.setAllCaps(false);
            b.setText(i < APPS.length ? APPS[i] : "✕ Закрыть");
            Ui.button(b, Ui.GLASS, false);
            b.setOnClickListener(v -> {
                if (idx == APPS.length) {
                    dlg.dismiss();
                    return;
                }
                screen.setAlpha(0f);
                screen.setText(content(idx, sp, mine, friends));
                screen.animate().alpha(1f).setDuration(280).start();
            });
            row.addView(b, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        }
        dlg.setContentView(phone);
        dlg.getWindow().setBackgroundDrawable(new ColorDrawable(0));
        dlg.show();
        dlg.getWindow().setLayout((int) (a.getResources().getDisplayMetrics().widthPixels * 0.9f),
                android.view.WindowManager.LayoutParams.WRAP_CONTENT);
    }

    private static TextView text(Activity a, String s, int size) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(0xFFFFFFFF);
        return t;
    }

    private static String content(int app, SharedPreferences sp, CrabLook mine, List<CrabLook> friends) {
        String user = sp.getString("user_name", "друг");
        int cookies = sp.getInt("cookies", 0), pets = sp.getInt("pets", 0);
        if (app == 0) {
            StringBuilder s = new StringBuilder(user + ": как дела?\n" + mine.name + ": "
                    + (pets > 0 ? "отлично, меня гладили!" : "жду, когда погладят…"));
            for (CrabLook f : friends) s.append("\n\n").append(f.name).append(": пойдём гулять по экрану?");
            if (friends.isEmpty()) s.append("\n\nДрузей пока нет. Добавь по коду!");
            return s.toString();
        }
        if (app == 1) {
            return "• Съедено печенек: " + cookies + "\n• Не забыть попросить ещё\n• "
                    + user + " — мой человек\n• Выучить шахматы";
        }
        if (app == 2) {
            return "Фото:\n\n🍪 «Моя печенька»\n🌅 «Закат на панели уведомлений»\n🤳 «Селфи в костюме: "
                    + CrabLook.OUTFITS[mine.outfit] + "»\n👥 Друзей в альбоме: " + friends.size();
        }
        if (app == 3) return "Сейчас играет:\n\n♫ " + SONGS[new Random().nextInt(SONGS.length)];
        return "Сытость: " + (int) sp.getFloat("tm_0", 80) + "%\nРадость: " + (int) sp.getFloat("tm_1", 80)
                + "%\nЭнергия: " + (int) sp.getFloat("tm_2", 80) + "%\nЧистота: "
                + (int) sp.getFloat("tm_3", 80) + "%\n\nПоглажен: " + pets
                + "\nРекорд в игре: " + sp.getInt("game_best", 0);
    }
}
