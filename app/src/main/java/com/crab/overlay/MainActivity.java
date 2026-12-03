package com.crab.overlay;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final int ON = 0xFFD97757;
    private static final int OFF = 0xFF3A3A3A;

    private static final String[] ACC_NAMES = {
            "Кошачьи ушки", "Очки", "Тёмные очки", "Шляпа пирата",
            "Корона", "Наушники", "Чулки", "Бабочка"};
    private static final int[] ACC_FLAGS = {
            CrabLook.EARS, CrabLook.GLASSES, CrabLook.SUNGLASSES, CrabLook.PIRATE,
            CrabLook.CROWN, CrabLook.HEADPHONES, CrabLook.STOCKINGS, CrabLook.BOWTIE};
    private static final int HEAD = CrabLook.EARS | CrabLook.PIRATE | CrabLook.CROWN | CrabLook.HEADPHONES;
    private static final int EYEWEAR = CrabLook.GLASSES | CrabLook.SUNGLASSES;

    private final CrabLook look = new CrabLook();
    private final Button[] accButtons = new Button[ACC_NAMES.length];
    private final SeekBar[] bars = new SeekBar[3];
    private SharedPreferences sp;
    private TextView status;
    private View homeTab, roomTab;
    private Button tabHome, tabRoom;
    private CrabPreviewView homeCrab, roomCrab;

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private Button button(String text, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(l);
        return b;
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        sp = getSharedPreferences("crab", MODE_PRIVATE);
        look.load(sp);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        FrameLayout content = new FrameLayout(this);
        homeTab = buildHome();
        roomTab = buildRoom();
        content.addView(homeTab);
        content.addView(roomTab);
        root.addView(content, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        tabHome = button("Главная", v -> setTab(0));
        tabRoom = button("Комната Clawd", v -> setTab(1));
        bar.addView(tabHome, new LinearLayout.LayoutParams(0, dp(56), 1f));
        bar.addView(tabRoom, new LinearLayout.LayoutParams(0, dp(56), 1f));
        root.addView(bar);

        setContentView(root);
        setTab(0);
    }

    private View buildHome() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(20), dp(20), dp(20), dp(8));

        homeCrab = new CrabPreviewView(this, look);
        homeCrab.walking = true;
        l.addView(homeCrab, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        status = new TextView(this);
        status.setTextSize(15);
        l.addView(status);

        l.addView(button("1. Разрешить поверх других окон", v -> startActivity(new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName())))));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(button("2. Вкл", v -> startCrab()),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(button("Выкл", v -> stopService(new Intent(this, CrabService.class))),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        l.addView(row);

        l.addView(button("Режим сна (вкл/выкл)", v -> sendAction(CrabService.ACTION_TOGGLE_SLEEP)));

        TextView hint = new TextView(this);
        hint.setTextSize(13);
        hint.setText("Тащи краба пальцем. Долгое нажатие: закрепить, а спящего краба разбудить.");
        l.addView(hint);
        return l;
    }

    private View buildRoom() {
        ScrollView sv = new ScrollView(this);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(20), dp(12), dp(20), dp(12));
        sv.addView(l);

        roomCrab = new CrabPreviewView(this, look);
        l.addView(roomCrab, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(240)));

        TextView ct = new TextView(this);
        ct.setText("Цвет");
        ct.setTextSize(18);
        l.addView(ct);
        addSlider(l, "Красный", 0);
        addSlider(l, "Зелёный", 1);
        addSlider(l, "Синий", 2);
        l.addView(button("Сбросить цвет", v -> {
            look.color = CrabLook.DEFAULT_COLOR;
            syncBars();
            refresh();
        }));

        TextView at = new TextView(this);
        at.setText("Аксессуары");
        at.setTextSize(18);
        at.setPadding(0, dp(12), 0, 0);
        l.addView(at);

        LinearLayout row = null;
        for (int i = 0; i < ACC_NAMES.length; i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                l.addView(row);
            }
            final int flag = ACC_FLAGS[i];
            Button ab = button(ACC_NAMES[i], v -> toggleAcc(flag));
            ab.setTextColor(0xFFFFFFFF);
            accButtons[i] = ab;
            row.addView(ab, new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        }
        l.addView(button("Снять всё", v -> {
            look.acc = 0;
            refresh();
        }));
        refresh();
        return sv;
    }

    private void addSlider(LinearLayout parent, String label, int idx) {
        TextView t = new TextView(this);
        t.setText(label);
        parent.addView(t);
        final int shift = 16 - 8 * idx;
        SeekBar s = new SeekBar(this);
        s.setMax(255);
        s.setProgress((look.color >> shift) & 255);
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int p, boolean fromUser) {
                if (!fromUser) return;
                look.color = 0xFF000000 | (look.color & ~(0xFF << shift)) | (p << shift);
                refresh();
            }

            @Override
            public void onStartTrackingTouch(SeekBar sb) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar sb) {
            }
        });
        bars[idx] = s;
        parent.addView(s);
    }

    private void syncBars() {
        for (int i = 0; i < 3; i++) bars[i].setProgress((look.color >> (16 - 8 * i)) & 255);
    }

    private void toggleAcc(int flag) {
        if ((look.acc & flag) == 0) {
            int group = (flag & HEAD) != 0 ? HEAD : ((flag & EYEWEAR) != 0 ? EYEWEAR : 0);
            look.acc = (look.acc & ~group) | flag;
        } else {
            look.acc &= ~flag;
        }
        refresh();
    }

    private void refresh() {
        look.save(sp);
        for (int i = 0; i < accButtons.length; i++) {
            if (accButtons[i] != null) {
                accButtons[i].setBackgroundColor(look.has(ACC_FLAGS[i]) ? ON : OFF);
            }
        }
        if (roomCrab != null) roomCrab.invalidate();
        if (homeCrab != null) homeCrab.invalidate();
    }

    private void setTab(int i) {
        homeTab.setVisibility(i == 0 ? View.VISIBLE : View.GONE);
        roomTab.setVisibility(i == 1 ? View.VISIBLE : View.GONE);
        tabHome.setBackgroundColor(i == 0 ? ON : OFF);
        tabRoom.setBackgroundColor(i == 1 ? ON : OFF);
        tabHome.setTextColor(0xFFFFFFFF);
        tabRoom.setTextColor(0xFFFFFFFF);
    }

    @Override
    protected void onResume() {
        super.onResume();
        status.setText(Settings.canDrawOverlays(this)
                ? "Разрешение: есть"
                : "Разрешение: нет, нажми кнопку 1");
    }

    private void sendAction(String action) {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Сначала дай разрешение (кнопка 1)", Toast.LENGTH_LONG).show();
            return;
        }
        Intent i = new Intent(this, CrabService.class).setAction(action);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
        else startService(i);
    }

    private void startCrab() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Сначала дай разрешение (кнопка 1)", Toast.LENGTH_LONG).show();
            return;
        }
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
        Intent i = new Intent(this, CrabService.class);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
        else startService(i);
    }
}
