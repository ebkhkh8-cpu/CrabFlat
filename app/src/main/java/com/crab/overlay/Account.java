package com.crab.overlay;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.text.InputType;
import android.util.Base64;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import org.json.JSONObject;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Map;

import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Локальный аккаунт без сервера. Код аккаунта = все данные (имя, Клод, друзья, счётчики),
 * зашифрованные паролем.
 */
final class Account {
    private static final String PREFIX = "CLAWDACC:";
    static boolean unlocked;

    private Account() {
    }

    private static byte[] derive(String pw, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(pw.toCharArray(), salt, 20000, 256);
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).getEncoded();
    }

    private static String b64(byte[] b) {
        return Base64.encodeToString(b, Base64.NO_WRAP);
    }

    private static byte[] random(int n) {
        byte[] b = new byte[n];
        new SecureRandom().nextBytes(b);
        return b;
    }

    private static boolean hasPassword(SharedPreferences sp) {
        return sp.contains("pw_hash");
    }

    private static void setPassword(SharedPreferences sp, String pw) {
        try {
            byte[] salt = random(16);
            sp.edit().putString("pw_salt", b64(salt)).putString("pw_hash", b64(derive(pw, salt))).apply();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean matches(SharedPreferences sp, String pw) {
        try {
            byte[] salt = Base64.decode(sp.getString("pw_salt", ""), Base64.NO_WRAP);
            byte[] hash = Base64.decode(sp.getString("pw_hash", ""), Base64.NO_WRAP);
            return MessageDigest.isEqual(hash, derive(pw, salt));
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean exported(String k) {
        return k.startsWith("look_") || k.startsWith("tm_") || k.equals("friends")
                || k.equals("user_name") || k.equals("pets") || k.equals("cookies")
                || k.equals("game_best") || k.startsWith("ui_") || k.startsWith("crab_")
                || k.equals("chess_brain");
    }

    private static String export(SharedPreferences sp, String pw) throws Exception {
        JSONObject o = new JSONObject();
        for (Map.Entry<String, ?> e : sp.getAll().entrySet()) {
            if (exported(e.getKey())) o.put(e.getKey(), e.getValue());
        }
        byte[] salt = random(16), iv = random(12);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(derive(pw, salt), "AES"), new GCMParameterSpec(128, iv));
        byte[] data = c.doFinal(o.toString().getBytes("UTF-8"));
        byte[] all = Arrays.copyOf(salt, 28 + data.length);
        System.arraycopy(iv, 0, all, 16, 12);
        System.arraycopy(data, 0, all, 28, data.length);
        return PREFIX + b64(all);
    }

    private static boolean restore(SharedPreferences sp, String text, String pw) {
        try {
            int i = text.indexOf(PREFIX);
            if (i < 0) return false;
            String code = text.substring(i + PREFIX.length()).trim().split("\\s+")[0];
            byte[] all = Base64.decode(code, Base64.NO_WRAP);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE,
                    new SecretKeySpec(derive(pw, Arrays.copyOf(all, 16)), "AES"),
                    new GCMParameterSpec(128, all, 16, 12));
            JSONObject o = new JSONObject(new String(c.doFinal(all, 28, all.length - 28), "UTF-8"));
            SharedPreferences.Editor ed = sp.edit();
            java.util.Iterator<String> keys = o.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                if (!exported(k)) continue;
                if (o.get(k) instanceof Boolean) {
                    ed.putBoolean(k, o.getBoolean(k));
                } else if (k.equals("user_name") || k.equals("friends") || k.equals("look_name")
                        || k.equals("chess_brain")) {
                    ed.putString(k, o.getString(k));
                } else if (k.equals("tm_t")) {
                    ed.putLong(k, o.getLong(k));
                } else if (k.startsWith("tm_")) {
                    ed.putFloat(k, (float) o.getDouble(k));
                } else {
                    ed.putInt(k, o.getInt(k));
                }
            }
            ed.apply();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static EditText field(Context c, String hint, boolean secret) {
        EditText et = new EditText(c);
        et.setHint(hint);
        et.setSingleLine(true);
        if (secret) et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        return et;
    }

    private interface Check {
        boolean ok();
    }

    /** Окно, которое закрывается только если check вернул true. */
    private static void dialog(Activity a, String title, String ok, String other, Runnable onOther,
                               Check check, EditText... fields) {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(Ui.dp(a, 20), 0, Ui.dp(a, 20), 0);
        for (EditText f : fields) l.addView(f);
        AlertDialog d = new AlertDialog.Builder(a)
                .setTitle(title)
                .setView(l)
                .setCancelable(false)
                .setPositiveButton(ok, null)
                .setNegativeButton(other, (x, w) -> onOther.run())
                .create();
        d.show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (check.ok()) d.dismiss();
        });
    }

    private static void finishLogin(Runnable done) {
        unlocked = true;
        done.run();
    }

    /** Вход при запуске: пароль, либо создание аккаунта. */
    static void gate(Activity a, SharedPreferences sp, Runnable done) {
        if (hasPassword(sp)) {
            EditText pw = field(a, "Пароль", true);
            dialog(a, "Привет, " + sp.getString("user_name", "") + "! Введи пароль", "Войти",
                    "Забыл пароль", () -> forgot(a, sp, done), () -> {
                        if (!matches(sp, pw.getText().toString())) {
                            pw.setError("Неверный пароль");
                            return false;
                        }
                        finishLogin(done);
                        return true;
                    }, pw);
        } else if (sp.getString("user_name", "").isEmpty()) {
            EditText name = field(a, "Твоё имя", false);
            dialog(a, "Как тебя зовут?", "Дальше", "Выйти", a::finish, () -> {
                String n = name.getText().toString().trim();
                if (n.isEmpty()) {
                    name.setError("Введи имя");
                    return false;
                }
                sp.edit().putString("user_name", n.length() > 24 ? n.substring(0, 24) : n).apply();
                askOld(a, sp, done);
                return true;
            }, name);
        } else {
            askOld(a, sp, done);
        }
    }

    private static void askOld(Activity a, SharedPreferences sp, Runnable done) {
        new AlertDialog.Builder(a)
                .setTitle("У тебя раньше был аккаунт?")
                .setCancelable(false)
                .setPositiveButton("Да, есть код", (d, w) -> askRestore(a, sp, done))
                .setNegativeButton("Нет, я новый", (d, w) -> createPassword(a, sp, () -> finishLogin(done)))
                .show();
    }

    private static void askRestore(Activity a, SharedPreferences sp, Runnable done) {
        EditText code = field(a, "Код старого аккаунта", false);
        EditText pw = field(a, "Пароль старого аккаунта", true);
        dialog(a, "Вернуть друзей и Клода", "Восстановить", "Назад", () -> askOld(a, sp, done), () -> {
            String p = pw.getText().toString();
            if (!restore(sp, code.getText().toString(), p)) {
                pw.setError("Неверный код или пароль");
                return false;
            }
            setPassword(sp, p);
            finishLogin(done);
            return true;
        }, code, pw);
    }

    private static void createPassword(Activity a, SharedPreferences sp, Runnable done) {
        EditText one = field(a, "Новый пароль (от 4 символов)", true);
        EditText two = field(a, "Повтори пароль", true);
        dialog(a, "Придумай пароль", "Сохранить", "Выйти", a::finish, () -> {
            String p = one.getText().toString();
            if (p.length() < 4) {
                one.setError("Минимум 4 символа");
                return false;
            }
            if (!p.equals(two.getText().toString())) {
                two.setError("Пароли не совпадают");
                return false;
            }
            setPassword(sp, p);
            done.run();
            return true;
        }, one, two);
    }

    private static void forgot(Activity a, SharedPreferences sp, Runnable done) {
        new AlertDialog.Builder(a)
                .setTitle("Сбросить аккаунт?")
                .setMessage("Восстановить пароль нельзя. Сброс удалит имя, Клода, друзей и прогресс на этом телефоне.")
                .setCancelable(false)
                .setPositiveButton("Сбросить", (d, w) -> {
                    sp.edit().clear().apply();
                    a.recreate();
                })
                .setNegativeButton("Назад", (d, w) -> gate(a, sp, done))
                .show();
    }

    static void copyCode(Activity a, SharedPreferences sp) {
        EditText pw = field(a, "Твой пароль", true);
        dialog(a, "Код аккаунта", "Скопировать", "Отмена", () -> { }, () -> {
            String p = pw.getText().toString();
            if (!matches(sp, p)) {
                pw.setError("Неверный пароль");
                return false;
            }
            try {
                ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("clawd-account", export(sp, p)));
                Toast.makeText(a, "Код скопирован. Сохрани его в заметках или «Избранном».",
                        Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(a, "Не получилось создать код", Toast.LENGTH_SHORT).show();
            }
            return true;
        }, pw);
    }

    static void changePassword(Activity a, SharedPreferences sp) {
        EditText old = field(a, "Старый пароль", true);
        dialog(a, "Смена пароля", "Дальше", "Отмена", () -> { }, () -> {
            if (!matches(sp, old.getText().toString())) {
                old.setError("Неверный пароль");
                return false;
            }
            createPassword2(a, sp);
            return true;
        }, old);
    }

    private static void createPassword2(Activity a, SharedPreferences sp) {
        EditText one = field(a, "Новый пароль (от 4 символов)", true);
        dialog(a, "Новый пароль", "Сохранить", "Отмена", () -> { }, () -> {
            if (one.getText().length() < 4) {
                one.setError("Минимум 4 символа");
                return false;
            }
            setPassword(sp, one.getText().toString());
            return true;
        }, one);
    }
}
