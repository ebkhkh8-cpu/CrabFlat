package com.crab.overlay;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.function.IntConsumer;

public class MainActivity extends Activity {
    private static final String CODE = "ClawdBinnary98";
    private static final int ON = 0xFFD97757;
    private static final int OFF = 0xFF3A3A3A;

    private static final String[] ACC_NAMES = {
            "Кошачьи ушки", "Очки", "Тёмные очки", "Шляпа пирата", "Корона", "Наушники",
            "Чулки", "Бабочка", "Цилиндр", "Шляпа мага", "Шапка Деда Мороза", "Шарф", "Усы"};
    private static final int[] ACC_FLAGS = {
            CrabLook.EARS, CrabLook.GLASSES, CrabLook.SUNGLASSES, CrabLook.PIRATE,
            CrabLook.CROWN, CrabLook.HEADPHONES, CrabLook.STOCKINGS, CrabLook.BOWTIE,
            CrabLook.TOPHAT, CrabLook.WIZARD, CrabLook.SANTA, CrabLook.SCARF, CrabLook.MUSTACHE};
    private static final String[] DEV_NAMES = {
            "Шапка военного", "Нимб", "Рожки", "Монокль", "Плащ"};
    private static final int[] DEV_FLAGS = {
            CrabLook.MILITARY, CrabLook.HALO, CrabLook.HORNS, CrabLook.MONOCLE, CrabLook.CAPE};
    private static final String[] FLAG_NAMES = {
            "Чехия", "Украина", "Россия", "Казахстан", "Без флага"};
    private static final int HEAD = CrabLook.EARS | CrabLook.PIRATE | CrabLook.CROWN
            | CrabLook.HEADPHONES | CrabLook.TOPHAT | CrabLook.WIZARD | CrabLook.SANTA
            | CrabLook.MILITARY | CrabLook.HALO | CrabLook.HORNS;
    private static final int EYEWEAR = CrabLook.GLASSES | CrabLook.SUNGLASSES | CrabLook.MONOCLE;

    private final CrabLook look = new CrabLook();
    private final Button[] accButtons = new Button[ACC_NAMES.length];
    private final Button[] devButtons = new Button[DEV_NAMES.length];
    private final Button[] flagButtons = new Button[FLAG_NAMES.length];
    private final Button[] tabs = new Button[4];
    private final View[] pages = new View[5];
    private SharedPreferences sp;
    private TextView status, devStatus;
    private Button rgbButton, devOffButton;
    private CrabPreviewView homeCrab, roomCrab;
    private ColorPickerView picker;
    private TamaView tamaView;
    private GameView gameView;
    private View tamaLocked, tamaOpen, gamesLocked, gamesOpen, devBox;
    private int taps;

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private Button button(String text, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setOnClickListener(l);
        return b;
    }

    private boolean dev() {
        return sp.getBoolean("unlock_dev", false);
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        sp = getSharedPreferences("crab", MODE_PRIVATE);
        look.load(sp);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        FrameLayout content = new FrameLayout(this);
        pages[0] = buildHome();
        pages[1] = buildRoom();
        pages[2] = buildTama();
        pages[3] = buildGames();
        pages[4] = buildSettings();
        for (View v : pages) content.addView(v);
        root.addView(content, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout bar = new LinearLayout(this);
        String[] tn = {"Главная", "Комната Clawd", "Режим Тамагочи", "Мини-игры"};
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            Button tb = button(tn[i], v -> setTab(idx));
            tb.setTextSize(11);
            tabs[i] = tb;
            bar.addView(tb, new LinearLayout.LayoutParams(0, dp(56), 1f));
        }
        root.addView(bar);

        setContentView(root);
        refreshDev();
        refresh();
        setTab(0);
    }

    private View buildHome() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(20), dp(8), dp(20), dp(8));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.END);
        top.addView(button("⚙ Настройки", v -> openSettings()));
        l.addView(top);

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
        row.addView(button("2. Вкл", v -> startCrab()),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(button("Выкл", v -> stopService(new Intent(this, CrabService.class))),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        l.addView(row);

        l.addView(button("Режим сна (вкл/выкл)", v -> sendAction(CrabService.ACTION_TOGGLE_SLEEP)));
        return l;
    }

    private View buildSettings() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(20), dp(12), dp(20), dp(12));

        l.addView(button("← Назад", v -> setTab(0)));

        TextView title = new TextView(this);
        title.setText("Настройки");
        title.setTextSize(24);
        title.setPadding(0, dp(12), 0, dp(12));
        l.addView(title);

        String ver = "1.0";
        try {
            ver = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception ignored) {
        }
        TextView version = new TextView(this);
        version.setText("Версия приложения: " + ver);
        version.setTextSize(18);
        version.setPadding(0, dp(12), 0, dp(12));
        version.setOnClickListener(v -> {
            taps++;
            if (taps >= 10) {
                taps = 0;
                if (dev()) {
                    Toast.makeText(this, "Режим разработчика уже включён", Toast.LENGTH_SHORT).show();
                } else {
                    askCode();
                }
            }
        });
        l.addView(version);

        devStatus = new TextView(this);
        devStatus.setTextSize(15);
        l.addView(devStatus);

        devOffButton = button("Выключить режим разработчика", v -> {
            sp.edit().putBoolean("unlock_dev", false).apply();
            look.acc &= ~CrabLook.DEV_MASK;
            look.rgb = false;
            look.flag = 0;
            if (gameView != null) gameView.pause();
            refreshDev();
            refresh();
        });
        l.addView(devOffButton);
        return l;
    }

    private void askCode() {
        final EditText et = new EditText(this);
        et.setSingleLine(true);
        new AlertDialog.Builder(this)
                .setMessage("Введите код:")
                .setView(et)
                .setPositiveButton("OK", (dd, w) -> {
                    if (CODE.equals(et.getText().toString().trim())) {
                        sp.edit().putBoolean("unlock_dev", true).apply();
                        refreshDev();
                        Toast.makeText(this, "Режим разработчика включён", Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(this, "Неверный код", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private TextView soon() {
        TextView t = new TextView(this);
        t.setText("Coming soon...");
        t.setTextSize(28);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private View buildTama() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        tamaLocked = soon();
        root.addView(tamaLocked, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout open = new LinearLayout(this);
        open.setOrientation(LinearLayout.VERTICAL);
        open.setPadding(dp(12), dp(12), dp(12), dp(8));
        TextView beta = new TextView(this);
        beta.setText("Тамагочи (бета)");
        beta.setTextSize(20);
        open.addView(beta);
        tamaView = new TamaView(this, look, sp);
        open.addView(tamaView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout row = new LinearLayout(this);
        String[] names = {"Печенька", "Играть", "Спать", "Помыть"};
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            Button bt = button(names[i], v -> {
                if (idx == 0) tamaView.feed();
                else if (idx == 1) tamaView.play();
                else if (idx == 2) tamaView.sleep();
                else tamaView.wash();
            });
            bt.setTextSize(11);
            row.addView(bt, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        }
        open.addView(row);
        tamaOpen = open;
        root.addView(open, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        return root;
    }

    private View buildGames() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        gamesLocked = soon();
        root.addView(gamesLocked, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        gameView = new GameView(this, look, sp);
        gamesOpen = gameView;
        root.addView(gameView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        return root;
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

        l.addView(label("Цвет"));
        picker = new ColorPickerView(this);
        picker.setColor(look.color);
        picker.setListener(col -> {
            look.color = col;
            look.rgb = false;
            look.flag = 0;
            refresh();
        });
        l.addView(picker, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(300)));
        l.addView(button("Сбросить цвет", v -> {
            look.color = CrabLook.DEFAULT_COLOR;
            look.rgb = false;
            look.flag = 0;
            picker.setColor(look.color);
            refresh();
        }));

        l.addView(label("Аксессуары"));
        addGrid(l, ACC_NAMES, accButtons, i -> toggleAcc(ACC_FLAGS[i]));
        l.addView(button("Снять всё", v -> {
            look.acc = 0;
            refresh();
        }));

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(label("Режим разработчика"));
        addGrid(box, DEV_NAMES, devButtons, i -> toggleAcc(DEV_FLAGS[i]));
        rgbButton = button("RGB краб (радуга)", v -> {
            look.rgb = !look.rgb;
            if (look.rgb) look.flag = 0;
            refresh();
        });
        box.addView(rgbButton);
        box.addView(label("Цвета флагов"));
        addGrid(box, FLAG_NAMES, flagButtons, i -> {
            look.flag = (i == 4) ? 0 : i + 1;
            if (look.flag != 0) look.rgb = false;
            refresh();
        });
        devBox = box;
        l.addView(box);
        return sv;
    }

    private TextView label(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(18);
        t.setPadding(0, dp(12), 0, dp(4));
        return t;
    }

    private void addGrid(LinearLayout parent, String[] names, Button[] store, IntConsumer click) {
        LinearLayout row = null;
        for (int i = 0; i < names.length; i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(this);
                parent.addView(row);
            }
            final int idx = i;
            Button bt = button(names[i], v -> click.accept(idx));
            bt.setTextColor(0xFFFFFFFF);
            bt.setTextSize(12);
            store[i] = bt;
            row.addView(bt, new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        }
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
            accButtons[i].setBackgroundColor(look.has(ACC_FLAGS[i]) ? ON : OFF);
        }
        for (int i = 0; i < devButtons.length; i++) {
            devButtons[i].setBackgroundColor(look.has(DEV_FLAGS[i]) ? ON : OFF);
        }
        for (int i = 0; i < flagButtons.length; i++) {
            int id = (i == 4) ? 0 : i + 1;
            flagButtons[i].setBackgroundColor(look.flag == id && !look.rgb ? ON : OFF);
        }
        rgbButton.setTextColor(0xFFFFFFFF);
        rgbButton.setBackgroundColor(look.rgb ? ON : OFF);
        if (roomCrab != null) roomCrab.invalidate();
        if (homeCrab != null) homeCrab.invalidate();
    }

    private void refreshDev() {
        boolean on = dev();
        tamaLocked.setVisibility(on ? View.GONE : View.VISIBLE);
        tamaOpen.setVisibility(on ? View.VISIBLE : View.GONE);
        gamesLocked.setVisibility(on ? View.GONE : View.VISIBLE);
        gamesOpen.setVisibility(on ? View.VISIBLE : View.GONE);
        devBox.setVisibility(on ? View.VISIBLE : View.GONE);
        devOffButton.setVisibility(on ? View.VISIBLE : View.GONE);
        devStatus.setText(on ? "Режим разработчика: включён" : "Режим разработчика: выключен");
        if (on) tamaView.reload();
    }

    private void openSettings() {
        gameView.pause();
        for (int i = 0; i < pages.length; i++) {
            pages[i].setVisibility(i == 4 ? View.VISIBLE : View.GONE);
        }
        for (Button t : tabs) {
            t.setBackgroundColor(OFF);
            t.setTextColor(0xFFFFFFFF);
        }
    }

    private void setTab(int i) {
        gameView.pause();
        for (int k = 0; k < pages.length; k++) {
            pages[k].setVisibility(k == i ? View.VISIBLE : View.GONE);
        }
        for (int k = 0; k < 4; k++) {
            tabs[k].setBackgroundColor(k == i ? ON : OFF);
            tabs[k].setTextColor(0xFFFFFFFF);
        }
        if (i == 2 && dev()) tamaView.reload();
    }

    @Override
    protected void onPause() {
        super.onPause();
        gameView.pause();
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
