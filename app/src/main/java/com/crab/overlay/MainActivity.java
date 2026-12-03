package com.crab.overlay;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.IntentFilter;
import android.graphics.drawable.ColorDrawable;
import android.view.Window;
import android.view.WindowManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputFilter;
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
    private IslandBar island;
    private int uiStyle;
    private TextView greeting, petInfo;
    private Button cloudButton, materialButton, glassButton;
    private Dialog sheetDialog;
    private final BroadcastReceiver battery = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            if (CloudSave.check(MainActivity.this, i)) showCloudSheet();
            refreshCloud();
        }
    };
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
        uiStyle = Ui.style(sp);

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

        island = new IslandBar(this, uiStyle, this::setTab);
        root.addView(island);

        root.setBackground(Ui.background(uiStyle));
        getWindow().setStatusBarColor(uiStyle == Ui.GLASS ? 0xFF0B2239 : 0xFF1A1412);
        getWindow().setNavigationBarColor(uiStyle == Ui.GLASS ? 0xFF1B4B5A : 0xFF1A1412);
        setContentView(root);
        Ui.applyAll(content, uiStyle);
        refreshStyleButtons();
        refreshDev();
        refresh();
        if (getIntent().getBooleanExtra("settings", false)) {
            getIntent().removeExtra("settings");
            openSettings();
        } else {
            setTab(0);
        }
        if (userName().isEmpty()) askName();
    }

    private String userName() {
        return sp.getString("user_name", "");
    }

    private void askName() {
        final EditText et = new EditText(this);
        et.setSingleLine(true);
        et.setHint("Твоё имя");
        et.setText(userName());
        et.setFilters(new InputFilter[]{new InputFilter.LengthFilter(24)});
        boolean first = userName().isEmpty();
        AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle(first ? "Привет! Как тебя зовут?" : "Новое имя")
                .setView(et)
                .setCancelable(!first)
                .setPositiveButton("Готово", null)
                .create();
        dlg.show();
        dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String n = et.getText().toString().trim();
            if (n.isEmpty()) {
                et.setError("Введи имя");
                return;
            }
            sp.edit().putString("user_name", n).apply();
            refreshTexts();
            dlg.dismiss();
        });
    }

    private void refreshTexts() {
        String n = userName();
        greeting.setText(n.isEmpty() ? "Привет!" : "Привет, " + n + "!");
        petInfo.setText("Погладь краба пальцем  •  ❤ " + sp.getInt("pets", 0)
                + "  •  🍪 " + sp.getInt("cookies", 0));
    }

    private void count(String key) {
        sp.edit().putInt(key, sp.getInt(key, 0) + 1).apply();
        refreshTexts();
    }

    private void setStyle(int style) {
        if (style == uiStyle) return;
        sp.edit().putInt("ui_style", style).apply();
        getIntent().putExtra("settings", true);
        recreate();
    }

    private void refreshStyleButtons() {
        Ui.button(materialButton, uiStyle, uiStyle == Ui.MATERIAL);
        Ui.button(glassButton, uiStyle, uiStyle == Ui.GLASS);
    }

    private void refreshCloud() {
        boolean on = CloudSave.isOn(sp);
        cloudButton.setVisibility(on ? View.VISIBLE : View.GONE);
        WindowManager.LayoutParams a = getWindow().getAttributes();
        float target = on ? 0.2f : WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
        if (a.screenBrightness != target) {
            a.screenBrightness = target;
            getWindow().setAttributes(a);
        }
    }

    private void showCloudSheet() {
        if (sheetDialog != null) return;
        Dialog dlg = new Dialog(this);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dlg.setCancelable(false);
        dlg.setContentView(CloudSheet.build(this, () -> {
            closeSheet();
            CloudSave.enable(this);
            refreshCloud();
        }, this::closeSheet));
        Window win = dlg.getWindow();
        win.setBackgroundDrawable(new ColorDrawable(0));
        win.setGravity(Gravity.BOTTOM);
        dlg.show();
        win.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
        sheetDialog = dlg;
    }

    private void closeSheet() {
        if (sheetDialog != null && sheetDialog.isShowing()) sheetDialog.dismiss();
        sheetDialog = null;
    }

    @Override
    protected void onDestroy() {
        closeSheet();
        super.onDestroy();
    }

    private View buildHome() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(20), dp(8), dp(20), dp(8));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.END);
        top.addView(button("⚙ Настройки", v -> openSettings()));
        l.addView(top);

        greeting = new TextView(this);
        greeting.setTextSize(24);
        l.addView(greeting);

        cloudButton = button("☁ КлаудСбережение включено — выключить", v -> {
            CloudSave.disable(this);
            refreshCloud();
        });
        l.addView(cloudButton);

        homeCrab = new CrabPreviewView(this, look);
        homeCrab.walking = true;
        l.addView(homeCrab, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        homeCrab.enablePetting(() -> count("pets"));
        petInfo = new TextView(this);
        petInfo.setGravity(Gravity.CENTER);
        l.addView(petInfo);
        refreshTexts();
        l.addView(button("🍪 Покормить печенькой", v -> {
            if (homeCrab.feed()) count("cookies");
        }));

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

        l.addView(label("Стиль интерфейса"));
        LinearLayout styles = new LinearLayout(this);
        materialButton = button("Material 3", v -> setStyle(Ui.MATERIAL));
        glassButton = button("Liquid Glass", v -> setStyle(Ui.GLASS));
        styles.addView(materialButton, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        styles.addView(glassButton, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        l.addView(styles);
        l.addView(button("Изменить имя", v -> askName()));
        l.addView(button("Проверить окно КлаудСбережения", v -> showCloudSheet()));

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
        ScrollView sv = new ScrollView(this);
        sv.addView(l);
        return sv;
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
        roomCrab.enablePetting(() -> count("pets"));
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
            Ui.button(accButtons[i], uiStyle, look.has(ACC_FLAGS[i]));
        }
        for (int i = 0; i < devButtons.length; i++) {
            Ui.button(devButtons[i], uiStyle, look.has(DEV_FLAGS[i]));
        }
        for (int i = 0; i < flagButtons.length; i++) {
            int id = (i == 4) ? 0 : i + 1;
            Ui.button(flagButtons[i], uiStyle, look.flag == id && !look.rgb);
        }
        Ui.button(rgbButton, uiStyle, look.rgb);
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
        island.select(-1);
    }

    private void setTab(int i) {
        gameView.pause();
        for (int k = 0; k < pages.length; k++) {
            pages[k].setVisibility(k == i ? View.VISIBLE : View.GONE);
        }
        island.select(i);
        if (i == 2 && dev()) tamaView.reload();
    }

    @Override
    protected void onPause() {
        super.onPause();
        gameView.pause();
        unregisterReceiver(battery);
    }

    @Override
    protected void onResume() {
        super.onResume();
        registerReceiver(battery, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        refreshCloud();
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
