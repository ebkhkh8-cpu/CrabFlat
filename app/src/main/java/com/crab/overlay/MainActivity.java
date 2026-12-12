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
import android.view.animation.DecelerateInterpolator;
import android.content.Intent;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.function.IntConsumer;

public class MainActivity extends Activity {
    private static final String CODE = "ClawdBinnary98";
    private static final String[] ACC_NAMES = {
            "Кошачьи ушки", "Очки", "Тёмные очки", "Шляпа пирата", "Корона", "Наушники",
            "Чулки", "Бабочка", "Цилиндр", "Шляпа мага", "Шапка Деда Мороза", "Шарф", "Усы",
            "Кепка", "Цветок", "Повязка на глаз", "Румянец", "Галстук",
            "Бантик", "Борода", "Колпак повара"};
    private static final int[] ACC_FLAGS = {
            CrabLook.EARS, CrabLook.GLASSES, CrabLook.SUNGLASSES, CrabLook.PIRATE,
            CrabLook.CROWN, CrabLook.HEADPHONES, CrabLook.STOCKINGS, CrabLook.BOWTIE,
            CrabLook.TOPHAT, CrabLook.WIZARD, CrabLook.SANTA, CrabLook.SCARF, CrabLook.MUSTACHE,
            CrabLook.CAP, CrabLook.FLOWER, CrabLook.EYEPATCH, CrabLook.BLUSH, CrabLook.TIE,
            CrabLook.BOW, CrabLook.BEARD, CrabLook.CHEF};
    private static final String[] DEV_NAMES = {
            "Шапка военного", "Нимб", "Рожки", "Монокль", "Плащ",
            "Шлем космонавта", "Бандана ниндзя", "Крылья", "Лазерные глаза", "Золотая цепь"};
    private static final int[] DEV_FLAGS = {
            CrabLook.MILITARY, CrabLook.HALO, CrabLook.HORNS, CrabLook.MONOCLE, CrabLook.CAPE,
            CrabLook.ASTRO, CrabLook.NINJA, CrabLook.WINGS, CrabLook.LASER, CrabLook.CHAIN};
    private static final String[] FLAG_NAMES = {
            "Чехия", "Украина", "Россия", "Казахстан", "Без флага"};
    private static final int HEAD = CrabLook.HEAD_MASK;
    private static final int EYEWEAR = CrabLook.GLASSES | CrabLook.SUNGLASSES | CrabLook.MONOCLE
            | CrabLook.EYEPATCH;

    private final CrabLook look = new CrabLook();
    private final CrabLook homeLook = new CrabLook();
    private final ArrayList<CrabLook> friendLooks = new ArrayList<>();
    private final ArrayList<String> friendCodes = new ArrayList<>();
    private TextView nameLabel;
    private Button removeFriend;
    private int shownIdx = -1;
    private final Button[] accButtons = new Button[ACC_NAMES.length];
    private final Button[] devButtons = new Button[DEV_NAMES.length];
    private final Button[] flagButtons = new Button[FLAG_NAMES.length];
    private IslandBar island;
    private View rootView, gameMenu, cookiePage, chessPage;
    private ChessView chessView;
    private Button screenFriend;
    private final Button[] outfitButtons = new Button[CrabLook.OUTFITS.length];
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
    private final View[] pages = new View[6];
    private SharedPreferences sp;
    private TextView status, devStatus;
    private Button rgbButton, devOffButton;
    private CrabPreviewView homeCrab, roomCrab;
    private ColorPickerView picker;
    private TamaView tamaView;
    private GameView gameView;
    private View devBox;
    private int taps;

    private static final String[] ACC2_NAMES = {"Кепка с пропеллером", "Ковбойская шляпа",
            "Спортивная повязка", "Медицинская маска", "Очки-сердечки", "Серёжки", "Медаль",
            "Рюкзак", "Воздушный шарик"};
    private static final int[] ACC2_FLAGS = {CrabLook.PROP, CrabLook.COWBOY, CrabLook.SWEATBAND,
            CrabLook.MEDMASK, CrabLook.HEARTGLASS, CrabLook.EARRINGS, CrabLook.MEDAL,
            CrabLook.BACKPACK, CrabLook.BALLOON};
    private static final String[] DEV2_NAMES = {"Реактивный ранец", "Алмазная корона",
            "Световой меч", "Огненная аура", "Радужный нимб"};
    private static final int[] DEV2_FLAGS = {CrabLook.JETPACK, CrabLook.DIAMOND, CrabLook.SABER,
            CrabLook.FIRE, CrabLook.RAINBOW};
    private final Button[] acc2Buttons = new Button[ACC2_NAMES.length];
    private final Button[] dev2Buttons = new Button[DEV2_NAMES.length];
    private static final String[] TOGGLES = {"dev_god", "dev_mines", "dev_ships", "dev_turbo"};
    private static final String[] TOGGLE_NAMES = {"Бессмертие в печеньках", "Видеть мины",
            "Видеть корабли", "Турбо-краб на экране"};
    private final Button[] toggleButtons = new Button[TOGGLES.length];
    private static final String[] ACC3_NAMES = {"Фуражка капитана", "Шапка-бини", "Берет", "3D-очки",
            "Клыки", "Звёздочки над головой", "Гарнитура", "Жемчуг", "Зонтик"};
    private static final int[] ACC3_FLAGS = {CrabLook.SAILOR, CrabLook.BEANIE, CrabLook.BERET,
            CrabLook.GLASSES3D, CrabLook.FANGS, CrabLook.DIZZY, CrabLook.HEADSET, CrabLook.PEARLS,
            CrabLook.UMBRELLA};
    private static final String[] DEV3_NAMES = {"Крылья дракона", "Галактика", "Молния", "Глаза робота"};
    private static final int[] DEV3_FLAGS = {CrabLook.D_DRAGON, CrabLook.D_GALAXY, CrabLook.D_LIGHTNING,
            CrabLook.D_ROBOT};
    private final Button[] acc3Buttons = new Button[ACC3_NAMES.length];
    private final Button[] acc4Buttons = new Button[Xmas.ACC4_NAMES.length];
    private final Button[] dev3Buttons = new Button[DEV3_NAMES.length];
    private MineView mineView;
    private View clickerPage;
    private final java.util.ArrayList<View> extra = new java.util.ArrayList<>();
    private Button sleepButton;
    private SeaView seaView;
    private View minePage, seaPage, chessMenu;

    @Override
    protected void attachBaseContext(Context c) {
        android.content.res.Configuration cf =
                new android.content.res.Configuration(c.getResources().getConfiguration());
        cf.fontScale *= c.getSharedPreferences("crab", MODE_PRIVATE).getInt("ui_font", 100) / 100f;
        super.attachBaseContext(c.createConfigurationContext(cf));
    }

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
        loadFriends();
        uiStyle = Ui.style(sp);
        Ui.load(sp);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        FrameLayout content = new FrameLayout(this);
        pages[0] = buildHome();
        pages[1] = buildRoom();
        pages[2] = buildTama();
        pages[3] = buildGames();
        pages[4] = UtilsPage.build(this, sp);
        pages[5] = buildSettings();
        for (View v : pages) content.addView(v);
        Xmas.snow = sp.getBoolean("snow", true);
        content.addView(new SnowView(this));
        root.addView(content, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        island = new IslandBar(this, uiStyle, this::setTab);
        root.addView(island);

        root.setBackground(Ui.background(uiStyle));
        int[] back = Ui.backColors(uiStyle);
        getWindow().setStatusBarColor(back[0]);
        getWindow().setNavigationBarColor(back[back.length - 1]);
        setContentView(root);
        rootView = root;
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
        login();
        openPhoneIfAsked();
    }

    private String userName() {
        return sp.getString("user_name", "");
    }

    private void askName() {
        final EditText et = new EditText(this);
        et.setSingleLine(true);
        et.setText(userName());
        et.setFilters(new InputFilter[]{new InputFilter.LengthFilter(24)});
        new AlertDialog.Builder(this)
                .setTitle("Новое имя")
                .setView(et)
                .setPositiveButton("Готово", (dd, w) -> {
                    String n = et.getText().toString().trim();
                    if (!n.isEmpty()) sp.edit().putString("user_name", n).apply();
                    refreshTexts();
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void login() {
        if (Account.unlocked) return;
        if (!userName().isEmpty()) {
            Account.unlocked = true;
            return;
        }
        rootView.setVisibility(View.INVISIBLE);
        Account.gate(this, sp, () -> {
            // после восстановления аккаунта данные могли измениться
            recreate();
        });
    }

    private void openPhoneIfAsked() {
        if (Account.unlocked && getIntent().getBooleanExtra("phone", false)) {
            getIntent().removeExtra("phone");
            PhoneDialog.show(this, sp, look, friendLooks);
        }
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        openPhoneIfAsked();
    }

    private void toggleFriendOnScreen() {
        if (shownIdx < 0) return;
        String code = friendCodes.get(shownIdx);
        if (code.equals(sp.getString("overlay_friend", ""))) {
            sp.edit().putString("overlay_friend", "").apply();
        } else if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Сначала дай разрешение (кнопка 1)", Toast.LENGTH_LONG).show();
        } else {
            sp.edit().putString("overlay_friend", code).apply();
            startCrab();
        }
        updateHome();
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


    // ---------- друзья ----------
    private static final int[] SWATCH = {0xFFE53935, 0xFFFB8C00, 0xFFFDD835, 0xFF43A047,
            0xFF1E88E5, 0xFF8E24AA, 0xFFEC407A, 0xFFFFFFFF, 0xFF212121};

    private void loadFriends() {
        String s = sp.getString("friends", "");
        for (String line : s.split("\n")) {
            CrabLook l = CrabLook.decode(line.trim());
            if (l != null) {
                friendCodes.add(line.trim());
                friendLooks.add(l);
            }
        }
    }

    private void saveFriends() {
        StringBuilder sb = new StringBuilder();
        for (String c : friendCodes) sb.append(c).append('\n');
        sp.edit().putString("friends", sb.toString()).apply();
    }

    private void updateHome() {
        if (nameLabel == null || homeCrab == null) return;
        if (shownIdx < 0 || shownIdx >= friendLooks.size()) {
            shownIdx = -1;
            homeLook.copyFrom(look);
            nameLabel.setText("Твой Клод: " + look.name);
            removeFriend.setVisibility(View.GONE);
            screenFriend.setVisibility(View.GONE);
        } else {
            homeLook.copyFrom(friendLooks.get(shownIdx));
            nameLabel.setText("Друг: " + homeLook.name + "  (" + (shownIdx + 1) + "/" + friendLooks.size() + ")");
            removeFriend.setVisibility(View.VISIBLE);
            screenFriend.setVisibility(View.VISIBLE);
            screenFriend.setText(friendCodes.get(shownIdx).equals(sp.getString("overlay_friend", ""))
                    ? "Убрать друга с экрана" : "Выпустить друга на экран");
        }
        homeCrab.invalidate();
    }

    private void cycle(int dir) {
        int n = friendLooks.size();
        if (n == 0) {
            Toast.makeText(this, "Друзей пока нет. Добавь по коду.", Toast.LENGTH_SHORT).show();
            return;
        }
        int total = n + 1;
        int cur = ((shownIdx + 1) + dir + total) % total;
        shownIdx = cur - 1;
        updateHome();
    }

    private static String extractCode(String text) {
        int i = text.indexOf("CLAWD1:");
        if (i < 0) return null;
        int e = i;
        while (e < text.length() && !Character.isWhitespace(text.charAt(e))) e++;
        return text.substring(i, e);
    }

    private void offerFriend(String code) {
        final CrabLook l = CrabLook.decode(code);
        if (l == null) {
            Toast.makeText(this, "Код не распознан", Toast.LENGTH_SHORT).show();
            return;
        }
        if (friendCodes.contains(code)) {
            Toast.makeText(this, "Этот друг уже добавлен", Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Добавить друга")
                .setMessage("Добавить Клода «" + l.name + "»?")
                .setPositiveButton("Добавить", (dd, w) -> {
                    friendCodes.add(code);
                    friendLooks.add(l);
                    saveFriends();
                    shownIdx = friendLooks.size() - 1;
                    updateHome();
                    setTab(0);
                })
                .setNegativeButton("Нет", null)
                .show();
    }

    private void askFriendCode() {
        final EditText et = new EditText(this);
        et.setHint("Вставь сообщение с кодом");
        new AlertDialog.Builder(this)
                .setTitle("Добавить друга")
                .setView(et)
                .setPositiveButton("OK", (dd, w) -> {
                    String code = extractCode(et.getText().toString());
                    if (code == null) {
                        Toast.makeText(this, "Код не найден", Toast.LENGTH_SHORT).show();
                    } else {
                        offerFriend(code);
                    }
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private String shareText() {
        return "Мой Клод «" + look.name + "»! Скопируй это сообщение целиком и открой приложение "
                + "Крабик: появится окно «Добавить друга».\n" + look.encode();
    }

    private void shareCrab() {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, shareText());
        startActivity(Intent.createChooser(i, "Поделиться Клодом"));
    }

    private void copyCrab() {
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("clawd", shareText()));
            sp.edit().putString("last_code", look.encode()).apply();
            Toast.makeText(this, "Скопировано. Отправь другу.", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (!hasFocus || !Account.unlocked) return;
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm == null || !cm.hasPrimaryClip()) return;
            ClipData cd = cm.getPrimaryClip();
            if (cd == null || cd.getItemCount() == 0) return;
            CharSequence cs = cd.getItemAt(0).coerceToText(this);
            if (cs == null) return;
            String code = extractCode(cs.toString());
            if (code == null || code.equals(sp.getString("last_code", ""))
                    || code.equals(look.encode())) return;
            sp.edit().putString("last_code", code).apply();
            offerFriend(code);
        } catch (Exception ignored) {
        }
    }

    private LinearLayout swatchRow(IntConsumer pick) {
        LinearLayout row = new LinearLayout(this);
        TextView auto = new TextView(this);
        auto.setText("Авто");
        auto.setTextSize(11);
        auto.setGravity(Gravity.CENTER);
        auto.setTextColor(0xFFFFFFFF);
        auto.setBackgroundColor(0xFF555555);
        auto.setOnClickListener(v -> pick.accept(0));
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(0, dp(36), 1.6f);
        ap.setMargins(dp(2), dp(2), dp(2), dp(2));
        row.addView(auto, ap);
        for (int c : SWATCH) {
            View sw = new View(this);
            sw.setBackgroundColor(c);
            sw.setOnClickListener(v -> pick.accept(c));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(36), 1f);
            p.setMargins(dp(2), dp(2), dp(2), dp(2));
            row.addView(sw, p);
        }
        return row;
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

        homeCrab = new CrabPreviewView(this, homeLook);
        homeCrab.walking = true;
        LinearLayout mid = new LinearLayout(this);
        mid.setGravity(Gravity.CENTER_VERTICAL);
        Button arrowL = button("<", v -> cycle(-1));
        Button arrowR = button(">", v -> cycle(1));
        mid.addView(arrowL, new LinearLayout.LayoutParams(dp(56), dp(56)));
        mid.addView(homeCrab, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        mid.addView(arrowR, new LinearLayout.LayoutParams(dp(56), dp(56)));
        l.addView(mid, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(260)));

        nameLabel = new TextView(this);
        nameLabel.setGravity(Gravity.CENTER);
        nameLabel.setTextSize(16);
        l.addView(nameLabel);
        LinearLayout fr = new LinearLayout(this);
        fr.addView(button("Добавить друга", v -> askFriendCode()),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        removeFriend = button("Удалить друга", v -> {
            if (shownIdx >= 0) {
                if (friendCodes.get(shownIdx).equals(sp.getString("overlay_friend", ""))) {
                    sp.edit().putString("overlay_friend", "").apply();
                }
                friendLooks.remove(shownIdx);
                friendCodes.remove(shownIdx);
                saveFriends();
                shownIdx = -1;
                updateHome();
            }
        });
        fr.addView(removeFriend, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        l.addView(fr);
        screenFriend = button("Выпустить друга на экран", v -> toggleFriendOnScreen());
        l.addView(screenFriend);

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

        sleepButton = button("Режим сна (вкл/выкл)", v -> sendAction(CrabService.ACTION_TOGGLE_SLEEP));
        l.addView(sleepButton);
        applyHomeVisibility();
        ScrollView sv = new ScrollView(this);
        sv.addView(l);
        return sv;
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
        buildEditor(l);
        l.addView(label("Аккаунт и помощник"));
        l.addView(button("Сохранить аккаунт в скрытый файл", v -> {
            Account.save(this, sp);
            toast(Account.hasAccess(this) ? "Сохранено" : "Нет доступа к файлам");
        }));
        l.addView(button("Дать доступ ко всем файлам", v -> Account.requestAccess(this)));
        l.addView(button("Включить «Помощник Клода» (рисование)",
                v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))));
        TextView hint = new TextView(this);
        hint.setText("Тапни по Клоду на экране 3 раза и напиши команду: «открой ютуб», "
                + "«нарисуй краба», «спи», «время».");
        l.addView(hint);

        l.addView(label("Надписи над Клодом"));
        CheckBox cb1 = new CheckBox(this);
        cb1.setText("Показывать FPS и CPS");
        cb1.setChecked(sp.getBoolean("lbl_l1", true));
        cb1.setOnCheckedChangeListener((cv, on) -> sp.edit().putBoolean("lbl_l1", on).apply());
        l.addView(cb1);
        CheckBox cb2 = new CheckBox(this);
        cb2.setText("Показывать батарею и RAM");
        cb2.setChecked(sp.getBoolean("lbl_l2", true));
        cb2.setOnCheckedChangeListener((cv, on) -> sp.edit().putBoolean("lbl_l2", on).apply());
        l.addView(cb2);
        EditText custom = new EditText(this);
        custom.setHint("Свой текст вместо FPS и CPS");
        custom.setSingleLine(true);
        custom.setText(sp.getString("lbl_custom", ""));
        custom.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable e) {
                sp.edit().putString("lbl_custom", e.toString()).apply();
            }
        });
        l.addView(custom);
        l.addView(button("Проверить окно КлаудСбережения", v -> showCloudSheet()));

        devStatus = new TextView(this);
        devStatus.setTextSize(15);
        l.addView(devStatus);

        devOffButton = button("Выключить режим разработчика", v -> {
            sp.edit().putBoolean("unlock_dev", false).apply();
            look.acc &= ~CrabLook.DEV_MASK;
            look.acc2 &= ~CrabLook.DEV2_MASK;
            look.acc3 &= ~CrabLook.DEV3_MASK;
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

    private void buildEditor(LinearLayout l) {
        l.addView(label("🎨 Редактор интерфейса"));
        l.addView(button("🎄 Новогодний интерфейс", v -> {
            sp.edit().putInt("ui_bg", 6).putInt("ui_accent", 0xFFD32F2F).putBoolean("snow", true).apply();
            reopenSettings();
        }));
        l.addView(button(sp.getBoolean("snow", true) ? "❄ Снег: включён (нажми, чтобы выключить)"
                : "❄ Снег: выключен (нажми, чтобы включить)", v -> {
            boolean on = !sp.getBoolean("snow", true);
            sp.edit().putBoolean("snow", on).apply();
            Xmas.snow = on;
            if (Xmas.snowView != null) Xmas.snowView.invalidate();
            reopenSettings();
        }));
        l.addView(button("Обычный интерфейс (убрать новогодний)", v -> {
            sp.edit().putInt("ui_bg", 0).putInt("ui_accent", 0xFFD97757).apply();
            reopenSettings();
        }));
        caption(l, "Цвет акцента");
        l.addView(swatchRow(c -> setUi("ui_accent", c == 0 ? 0xFFD97757 : c)));
        caption(l, "Фон");
        choice(l, "ui_bg", 0, Ui.BACKGROUNDS, new int[]{0, 1, 2, 3, 4, 5, 6});
        caption(l, "Форма кнопок");
        choice(l, "ui_corners", 100, new String[]{"Круглые", "Мягкие", "Строгие"}, new int[]{100, 16, 4});
        caption(l, "Размер текста");
        choice(l, "ui_font", 100, new String[]{"Мелкий", "Обычный", "Крупный"}, new int[]{85, 100, 118});
        caption(l, "Размер краба на экране");
        choice(l, "crab_scale", 100, new String[]{"Маленький", "Обычный", "Большой"}, new int[]{65, 100, 145});
        caption(l, "Скорость краба на экране");
        choice(l, "crab_speed", 100, new String[]{"Медленный", "Обычный", "Быстрый"}, new int[]{50, 100, 200});
        caption(l, "Что показывать на главной");
        String[] keys = {"ui_greet", "ui_counter", "ui_sleep"};
        String[] names = {"Приветствие", "Счётчики печенек", "Кнопку режима сна"};
        for (int i = 0; i < keys.length; i++) {
            final String key = keys[i];
            CheckBox cb = new CheckBox(this);
            cb.setText(names[i]);
            cb.setChecked(sp.getBoolean(key, true));
            cb.setOnCheckedChangeListener((v, on) -> {
                sp.edit().putBoolean(key, on).apply();
                applyHomeVisibility();
            });
            l.addView(cb);
        }
        l.addView(button("Сбросить оформление", v -> {
            sp.edit().remove("ui_accent").remove("ui_bg").remove("ui_corners").remove("ui_font")
                    .remove("crab_scale").remove("crab_speed").remove("ui_greet")
                    .remove("ui_counter").remove("ui_sleep").apply();
            reopenSettings();
        }));
    }

    private void caption(LinearLayout l, String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setPadding(0, dp(8), 0, dp(2));
        l.addView(t);
    }

    private void choice(LinearLayout l, String key, int def, String[] names, int[] values) {
        LinearLayout row = null;
        for (int i = 0; i < names.length; i++) {
            if (i % 3 == 0) {
                row = new LinearLayout(this);
                l.addView(row);
            }
            final int value = values[i];
            boolean on = sp.getInt(key, def) == value;
            Button b = button((on ? "✓ " : "") + names[i], v -> setUi(key, value));
            b.setTextSize(12);
            row.addView(b, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        }
    }

    private void setUi(String key, int value) {
        sp.edit().putInt(key, value).apply();
        reopenSettings();
    }

    private void reopenSettings() {
        getIntent().putExtra("settings", true);
        recreate();
    }

    private void applyHomeVisibility() {
        if (sleepButton == null) return;
        greeting.setVisibility(sp.getBoolean("ui_greet", true) ? View.VISIBLE : View.GONE);
        petInfo.setVisibility(sp.getBoolean("ui_counter", true) ? View.VISIBLE : View.GONE);
        sleepButton.setVisibility(sp.getBoolean("ui_sleep", true) ? View.VISIBLE : View.GONE);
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

    private View buildTama() {
        LinearLayout open = new LinearLayout(this);
        open.setOrientation(LinearLayout.VERTICAL);
        open.setPadding(dp(12), dp(12), dp(12), dp(8));
        TextView beta = new TextView(this);
        beta.setText("🥚 Тамагочи");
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
        return open;
    }

    private View buildGames() {
        FrameLayout root = new FrameLayout(this);

        LinearLayout menu = new LinearLayout(this);
        menu.setOrientation(LinearLayout.VERTICAL);
        menu.setPadding(dp(30), dp(20), dp(30), dp(20));
        TextView t = label("🎮 Во что играем?");
        t.setGravity(Gravity.CENTER);
        menu.addView(t);
        menu.addView(button("🍪 Ловить печеньки", v -> showGame(cookiePage)));
        menu.addView(button("👆 Кликер Клод", v -> {
            if (Tools.startClicker(this)) showGame(clickerPage);
        }));
        menu.addView(button("♟ Шахматы", v -> showGame(chessMenu)));
        menu.addView(button("💣 Сапёр с Claude", v -> {
            mineView.again();
            showGame(minePage);
        }));
        menu.addView(button("🚢 Морской бой с Claude", v -> {
            seaView.again();
            showGame(seaPage);
        }));
        final View[] more = new View[7];
        String[] names = {"⭕ Крестики-нолики с Claude", "🐍 Змейка", "🔢 2048", "🃏 Память", "🐤 Flappy Клод",
                "🎯 Тир с Клодом", "🎄 Адвент-календарь"};
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            menu.addView(button(names[i], v -> showGame(more[idx])));
        }
        ScrollView msv = new ScrollView(this);
        msv.addView(menu);
        gameMenu = msv;

        gameView = new GameView(this, look, sp);
        cookiePage = gamePage(gameView);
        clickerPage = gamePage(new ClickerView(this, look, sp));
        chessView = new ChessView(this);
        LinearLayout cp = gamePage(chessView);
        LinearLayout cr = new LinearLayout(this);
        cr.addView(button("Заново", v -> chessView.again()),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        cr.addView(button("Сдаться", v -> chessView.resign()),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        cp.addView(cr);
        chessPage = cp;
        chessMenu = buildChessMenu();

        mineView = new MineView(this);
        LinearLayout mp = gamePage(mineView);
        mp.addView(button("Заново", v -> mineView.again()));
        final Button[] fm = new Button[1];
        fm[0] = button("🚩 Режим флага: выкл", v -> {
            mineView.flagMode = !mineView.flagMode;
            fm[0].setText("🚩 Режим флага: " + (mineView.flagMode ? "вкл" : "выкл"));
        });
        mp.addView(fm[0]);
        minePage = mp;

        seaView = new SeaView(this);
        LinearLayout sp2 = gamePage(seaView);
        sp2.addView(button("Заново (новая расстановка)", v -> seaView.again()));
        seaPage = sp2;

        more[0] = gamePage(new TicTacToeView(this));
        more[1] = gamePage(new SnakeView(this, look, sp));
        more[2] = gamePage(new G2048View(this, sp));
        more[3] = gamePage(new MemoryView(this));
        more[4] = gamePage(new FlappyView(this, look, sp));
        more[5] = gamePage(new ShootingView(this, look, sp));
        more[6] = gamePage(Xmas.buildAdvent(this, sp, this::refresh));
        for (View v : more) extra.add(v);

        for (View v : new View[]{gameMenu, cookiePage, clickerPage, chessMenu, chessPage, minePage, seaPage}) {
            root.addView(v);
        }
        for (View v : more) root.addView(v);
        showGame(gameMenu);
        return root;
    }

    private View buildChessMenu() {
        ScrollView sv = new ScrollView(this);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(16), dp(8), dp(16), dp(8));
        l.addView(button("← К выбору игры", v -> showGame(gameMenu)));
        l.addView(label("♟ Выбери соперника"));
        CrabLook small = new CrabLook();
        small.acc2 = CrabLook.PROP;
        CrabLook big = new CrabLook();
        big.acc = CrabLook.CROWN;
        big.color = 0xFFB5482F;
        chessCard(l, "Лёгкий", "Малыш с пропеллером", small, 90, ChessView.EASY);
        chessCard(l, "Средний", "Обычный Клод", new CrabLook(), 120, ChessView.MEDIUM);
        chessCard(l, "Claude учится", "Запоминает все партии и учится на них", new CrabLook(), 120, ChessView.LEARN);
        chessCard(l, "Сложный", "Большой Клод", big, 180, ChessView.HARD);
        l.addView(button("👥 Вдвоём на одном телефоне", v -> {
            chessView.restart(ChessView.TWO);
            showGame(chessPage);
        }));
        sv.addView(l);
        return sv;
    }

    private void chessCard(LinearLayout parent, String title, String sub, CrabLook who, int size, int mode) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(10), dp(8), dp(10), dp(10));
        card.setBackground(Ui.round(0x30FFFFFF, dp(24)));
        card.addView(new CrabPreviewView(this, who), new LinearLayout.LayoutParams(dp(size * 5 / 4), dp(size)));
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(20);
        t.setGravity(Gravity.CENTER);
        card.addView(t);
        TextView u = new TextView(this);
        u.setText(sub);
        u.setGravity(Gravity.CENTER);
        card.addView(u);
        card.setOnClickListener(v -> {
            chessView.restart(mode);
            showGame(chessPage);
        });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, dp(6), 0, dp(6));
        parent.addView(card, p);
    }

    private LinearLayout gamePage(View game) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(8), dp(4), dp(8), dp(4));
        l.addView(button("← К выбору игры", v -> {
            gameView.pause();
            showGame(game instanceof ChessView ? chessMenu : gameMenu);
        }));
        l.addView(game, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        return l;
    }

    private void showGame(View page) {
        for (View v : new View[]{gameMenu, cookiePage, clickerPage, chessMenu, chessPage, minePage, seaPage}) {
            if (v != null) v.setVisibility(v == page ? View.VISIBLE : View.GONE);
        }
        for (View v : extra) v.setVisibility(v == page ? View.VISIBLE : View.GONE);
        if (page != clickerPage) Tools.stopClicker(this);
        fadeIn(page);
    }

    private void fadeIn(View v) {
        v.setAlpha(0f);
        v.setTranslationY(dp(24));
        v.animate().alpha(1f).translationY(0).setDuration(320)
                .setInterpolator(new DecelerateInterpolator()).start();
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

        l.addView(button("📱 Заглянуть в телефон Клода",
                v -> PhoneDialog.show(this, sp, look, friendLooks)));

        EditText nm = new EditText(this);
        nm.setHint("Имя твоего Клода");
        nm.setSingleLine(true);
        nm.setText(look.name);
        nm.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable e) {
                String t = e.toString().trim();
                look.name = t.isEmpty() ? "Clawd" : (t.length() > 20 ? t.substring(0, 20) : t);
                look.save(sp);
                updateHome();
            }
        });
        l.addView(nm);
        LinearLayout shr = new LinearLayout(this);
        shr.addView(button("Поделиться Клодом", v -> shareCrab()),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        shr.addView(button("Скопировать", v -> copyCrab()),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        l.addView(shr);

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

        l.addView(label("Цвет шарфа"));
        l.addView(swatchRow(c -> {
            look.scarfColor = c;
            refresh();
        }));
        l.addView(label("Цвет носков (чулок)"));
        l.addView(swatchRow(c -> {
            look.sockColor = c;
            refresh();
        }));
        l.addView(label("Цвет шапок"));
        l.addView(swatchRow(c -> {
            look.hatColor = c;
            refresh();
        }));

        l.addView(label("🧵 Цвет галстука и бабочки"));
        l.addView(swatchRow(c -> {
            look.tieColor = c;
            refresh();
        }));

        l.addView(label("👔 Костюмы и пижамы"));
        addGrid(l, CrabLook.OUTFITS, outfitButtons, i -> {
            if (!Xmas.ownsOutfit(sp, i)) {
                toast("Этот костюм откроется в адвент-календаре 🎄 (Игры → Адвент)");
                return;
            }
            look.outfit = i;
            refresh();
        });

        l.addView(label("🎩 Аксессуары"));
        addGrid(l, ACC_NAMES, accButtons, i -> toggleAcc(ACC_FLAGS[i]));
        addGrid(l, ACC2_NAMES, acc2Buttons, i -> toggleAcc2(ACC2_FLAGS[i]));
        addGrid(l, ACC3_NAMES, acc3Buttons, i -> toggleAcc3(ACC3_FLAGS[i]));
        l.addView(label("🎄 Новогодние (из адвент-календаря)"));
        addGrid(l, Xmas.ACC4_NAMES, acc4Buttons, i -> toggleAcc4(Xmas.ACC4_FLAGS[i]));
        l.addView(button("Снять всё", v -> {
            look.acc = 0;
            look.acc2 = 0;
            look.acc3 = 0;
            look.acc4 = 0;
            look.outfit = 0;
            refresh();
        }));

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(label("Режим разработчика"));
        addGrid(box, DEV_NAMES, devButtons, i -> toggleAcc(DEV_FLAGS[i]));
        addGrid(box, DEV2_NAMES, dev2Buttons, i -> toggleAcc2(DEV2_FLAGS[i]));
        addGrid(box, DEV3_NAMES, dev3Buttons, i -> toggleAcc3(DEV3_FLAGS[i]));

        box.addView(label("🛠 Инструменты разработчика"));
        addGrid(box, TOGGLE_NAMES, toggleButtons, i -> {
            sp.edit().putBoolean(TOGGLES[i], !sp.getBoolean(TOGGLES[i], false)).apply();
            refresh();
        });
        box.addView(button("+100 печенек и поглаживаний", v -> {
            sp.edit().putInt("cookies", sp.getInt("cookies", 0) + 100)
                    .putInt("pets", sp.getInt("pets", 0) + 100).apply();
            refreshTexts();
        }));
        box.addView(button("Тамагочи: всё на 100%", v -> {
            SharedPreferences.Editor e = sp.edit().putLong("tm_t", System.currentTimeMillis());
            for (int i = 0; i < 4; i++) e.putFloat("tm_" + i, 100f);
            e.apply();
            tamaView.reload();
            toast("Готово");
        }));
        box.addView(button("Случайный образ", v -> {
            java.util.Random r = new java.util.Random();
            look.acc = ACC_FLAGS[r.nextInt(ACC_FLAGS.length)] | ACC_FLAGS[r.nextInt(ACC_FLAGS.length)];
            look.acc2 = r.nextBoolean() ? ACC2_FLAGS[2 + r.nextInt(ACC2_FLAGS.length - 2)] : 0;
            look.outfit = r.nextInt(CrabLook.OUTFITS.length);
            look.color = 0xFF000000 | r.nextInt(0xFFFFFF);
            look.flag = 0;
            picker.setColor(look.color);
            refresh();
        }));
        box.addView(button("Память шахматного Claude", v -> toast("Сыграно партий: "
                + Brain.load(sp.getString("chess_brain", "")).games)));
        box.addView(button("Стереть память шахматного Claude", v -> {
            sp.edit().remove("chess_brain").remove("chess_pending").apply();
            toast("Claude всё забыл");
        }));
        box.addView(button("Сбросить рекорд печенек", v -> {
            sp.edit().remove("game_best").apply();
            toast("Рекорд сброшен после перезапуска приложения");
        }));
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
        t.setPadding(dp(14), dp(8), dp(14), dp(8));
        t.setBackground(Ui.round(0x26FFFFFF, dp(16)));
        LinearLayout.LayoutParams lpm = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lpm.setMargins(0, dp(14), 0, dp(6));
        t.setLayoutParams(lpm);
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

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    private void toggleAcc4(int flag) {
        if (!Xmas.ownsAcc(sp, flag)) {
            toast("Это откроется в адвент-календаре 🎄 (Игры → Адвент)");
            return;
        }
        if ((look.acc4 & flag) == 0) {
            if ((flag & CrabLook.HEAD4) != 0) {
                look.acc &= ~HEAD;
                look.acc2 &= ~CrabLook.HEAD2;
                look.acc3 &= ~CrabLook.HEAD3;
                look.acc4 &= ~CrabLook.HEAD4;
            }
            look.acc4 |= flag;
        } else {
            look.acc4 &= ~flag;
        }
        refresh();
    }

    private void toggleAcc3(int flag) {
        if ((look.acc3 & flag) == 0) {
            if ((flag & CrabLook.HEAD3) != 0) {
                look.acc &= ~HEAD;
                look.acc2 &= ~CrabLook.HEAD2;
                look.acc3 &= ~CrabLook.HEAD3;
            }
            look.acc3 |= flag;
        } else {
            look.acc3 &= ~flag;
        }
        refresh();
    }

    private void toggleAcc2(int flag) {
        if ((look.acc2 & flag) == 0) {
            if ((flag & CrabLook.HEAD2) != 0) {
                look.acc &= ~HEAD;
                look.acc2 &= ~CrabLook.HEAD2;
                look.acc3 &= ~CrabLook.HEAD3;
            }
            look.acc2 |= flag;
        } else {
            look.acc2 &= ~flag;
        }
        refresh();
    }

    private void toggleAcc(int flag) {
        if ((look.acc & flag) == 0 && (flag & HEAD) != 0) {
            look.acc2 &= ~CrabLook.HEAD2;
            look.acc3 &= ~CrabLook.HEAD3;
        }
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
        for (int i = 0; i < acc3Buttons.length; i++) {
            Ui.button(acc3Buttons[i], uiStyle, look.has3(ACC3_FLAGS[i]));
        }
        for (int i = 0; i < acc4Buttons.length; i++) {
            acc4Buttons[i].setText(Xmas.ownsAcc(sp, Xmas.ACC4_FLAGS[i]) ? Xmas.ACC4_NAMES[i] : "🔒 ???");
            Ui.button(acc4Buttons[i], uiStyle, look.has4(Xmas.ACC4_FLAGS[i]));
        }
        for (int i = 0; i < dev3Buttons.length; i++) {
            Ui.button(dev3Buttons[i], uiStyle, look.has3(DEV3_FLAGS[i]));
        }
        for (int i = 0; i < acc2Buttons.length; i++) {
            Ui.button(acc2Buttons[i], uiStyle, look.has2(ACC2_FLAGS[i]));
        }
        for (int i = 0; i < dev2Buttons.length; i++) {
            Ui.button(dev2Buttons[i], uiStyle, look.has2(DEV2_FLAGS[i]));
        }
        for (int i = 0; i < toggleButtons.length; i++) {
            Ui.button(toggleButtons[i], uiStyle, sp.getBoolean(TOGGLES[i], false));
        }
        for (int i = 0; i < outfitButtons.length; i++) {
            outfitButtons[i].setText(Xmas.ownsOutfit(sp, i) ? CrabLook.OUTFITS[i] : "🔒 ???");
            Ui.button(outfitButtons[i], uiStyle, look.outfit == i);
        }
        if (roomCrab != null) roomCrab.invalidate();
        updateHome();
    }

    private void refreshDev() {
        boolean on = dev();
        devBox.setVisibility(on ? View.VISIBLE : View.GONE);
        devOffButton.setVisibility(on ? View.VISIBLE : View.GONE);
        devStatus.setText(on ? "Режим разработчика: включён" : "Режим разработчика: выключен");
    }

    private void openSettings() {
        gameView.pause();
        Tools.stopClicker(this);
        for (int i = 0; i < pages.length; i++) {
            pages[i].setVisibility(i == 5 ? View.VISIBLE : View.GONE);
        }
        island.select(-1);
        fadeIn(pages[5]);
    }

    private void setTab(int i) {
        gameView.pause();
        if (i != 3) Tools.stopClicker(this);
        for (int k = 0; k < pages.length; k++) {
            pages[k].setVisibility(k == i ? View.VISIBLE : View.GONE);
        }
        island.select(i);
        fadeIn(pages[i]);
        if (i == 2) tamaView.reload();
    }

    @Override
    protected void onPause() {
        super.onPause();
        gameView.pause();
        Tools.stopClicker(this);
        Account.save(this, sp);
        unregisterReceiver(battery);
    }

    @Override
    protected void onResume() {
        super.onResume();
        registerReceiver(battery, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        Account.onResume(this);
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
