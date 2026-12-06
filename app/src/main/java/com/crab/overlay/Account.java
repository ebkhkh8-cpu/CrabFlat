package com.crab.overlay;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
import android.util.Base64;
import android.widget.EditText;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Map;

import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Аккаунт без пароля. Данные лежат в скрытом зашифрованном файле глубоко в общей памяти:
 * после переустановки он находится сам. Ключ зашит в приложение, это маскировка, а не защита.
 */
final class Account {
    private static final String PREFIX = "CLAWDACC:";
    private static final String PW = "clawd.vault.7f3a.k9";
    static boolean unlocked;
    private static AlertDialog waiting;
    private static Runnable afterAccess;

    private Account() {
    }

    private static File file() {
        return new File(Environment.getExternalStorageDirectory(),
                "Documents/.thumbcache/.d4/.sys/.cfg/.x9/libmedia_idx.bak");
    }

    static boolean hasAccess(Context c) {
        if (Build.VERSION.SDK_INT >= 30) return Environment.isExternalStorageManager();
        return c.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED;
    }

    static void requestAccess(Activity a) {
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                a.startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:" + a.getPackageName())));
            } catch (Exception e) {
                a.startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
            }
        } else {
            a.requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE}, 2);
        }
    }

    private static byte[] derive(String pw, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(pw.toCharArray(), salt, 20000, 256);
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).getEncoded();
    }

    private static byte[] random(int n) {
        byte[] b = new byte[n];
        new SecureRandom().nextBytes(b);
        return b;
    }

    private static boolean exported(String k) {
        return k.startsWith("look_") || k.startsWith("tm_") || k.equals("friends")
                || k.equals("user_name") || k.equals("pets") || k.equals("cookies")
                || k.equals("game_best") || k.startsWith("ui_") || k.startsWith("crab_")
                || k.equals("chess_brain") || k.startsWith("clk_") || k.equals("snake_best")
                || k.equals("g2048_best") || k.equals("flap_best");
    }

    private static String export(SharedPreferences sp) throws Exception {
        JSONObject o = new JSONObject();
        for (Map.Entry<String, ?> e : sp.getAll().entrySet()) {
            if (exported(e.getKey())) o.put(e.getKey(), e.getValue());
        }
        byte[] salt = random(16), iv = random(12);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(derive(PW, salt), "AES"), new GCMParameterSpec(128, iv));
        byte[] data = c.doFinal(o.toString().getBytes("UTF-8"));
        byte[] all = Arrays.copyOf(salt, 28 + data.length);
        System.arraycopy(iv, 0, all, 16, 12);
        System.arraycopy(data, 0, all, 28, data.length);
        return PREFIX + Base64.encodeToString(all, Base64.NO_WRAP);
    }

    private static boolean restore(SharedPreferences sp, String text) {
        try {
            int i = text.indexOf(PREFIX);
            if (i < 0) return false;
            byte[] all = Base64.decode(text.substring(i + PREFIX.length()).trim().split("\\s+")[0], Base64.NO_WRAP);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(derive(PW, Arrays.copyOf(all, 16)), "AES"),
                    new GCMParameterSpec(128, all, 16, 12));
            JSONObject o = new JSONObject(new String(c.doFinal(all, 28, all.length - 28), "UTF-8"));
            SharedPreferences.Editor ed = sp.edit();
            java.util.Iterator<String> keys = o.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                if (!exported(k)) continue;
                Object v = o.get(k);
                if (v instanceof Boolean) ed.putBoolean(k, (Boolean) v);
                else if (v instanceof String) ed.putString(k, (String) v);
                else if (k.equals("clk_score")) ed.putLong(k, o.getLong(k));
                else if (k.equals("tm_t")) ed.putLong(k, o.getLong(k));
                else if (k.startsWith("tm_")) ed.putFloat(k, (float) o.getDouble(k));
                else ed.putInt(k, o.getInt(k));
            }
            ed.apply();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** Сохраняет аккаунт в скрытый файл (в фоне). */
    static void save(Context c, SharedPreferences sp) {
        if (!hasAccess(c) || sp.getString("user_name", "").isEmpty()) return;
        new Thread(() -> {
            try {
                String blob = export(sp);
                File f = file();
                f.getParentFile().mkdirs();
                new File(f.getParentFile().getParentFile(), ".nomedia").createNewFile();
                try (FileOutputStream out = new FileOutputStream(f)) {
                    out.write(blob.getBytes("UTF-8"));
                }
            } catch (Exception ignored) {
            }
        }).start();
    }

    private static String readFile() {
        try {
            File f = file();
            if (!f.exists() || f.length() > 4_000_000) return null;
            byte[] b = new byte[(int) f.length()];
            try (FileInputStream in = new FileInputStream(f)) {
                int n = 0;
                while (n < b.length) {
                    int r = in.read(b, n, b.length - n);
                    if (r < 0) break;
                    n += r;
                }
            }
            return new String(b, "UTF-8");
        } catch (Exception e) {
            return null;
        }
    }

    /** Первый запуск: доступ к файлам, поиск файла, иначе имя. */
    static void gate(Activity a, SharedPreferences sp, Runnable done) {
        if (hasAccess(a)) {
            step(a, sp, done);
            return;
        }
        afterAccess = () -> step(a, sp, done);
        waiting = new AlertDialog.Builder(a)
                .setTitle("Доступ к файлам")
                .setMessage("Клоду нужен доступ ко всем файлам, чтобы найти твой старый аккаунт "
                        + "после переустановки и сохранять новый в скрытый файл.")
                .setCancelable(false)
                .setPositiveButton("Дать доступ", null)
                .setNegativeButton("Пропустить", (d, w) -> {
                    afterAccess = null;
                    waiting = null;
                    askName(a, sp, done);
                })
                .create();
        waiting.show();
        waiting.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> requestAccess(a));
    }

    /** Вызывается из onResume: доступ могли выдать в настройках. */
    static void onResume(Activity a) {
        if (waiting != null && afterAccess != null && hasAccess(a)) {
            Runnable r = afterAccess;
            afterAccess = null;
            waiting.dismiss();
            waiting = null;
            r.run();
        }
    }

    private static void step(Activity a, SharedPreferences sp, Runnable done) {
        String text = readFile();
        if (text != null && restore(sp, text) && !sp.getString("user_name", "").isEmpty()) {
            unlocked = true;
            Toast.makeText(a, "Старый аккаунт найден и восстановлен", Toast.LENGTH_LONG).show();
            done.run();
        } else {
            askName(a, sp, done);
        }
    }

    private static void askName(Activity a, SharedPreferences sp, Runnable done) {
        EditText et = new EditText(a);
        et.setSingleLine(true);
        et.setHint("Твоё имя");
        AlertDialog d = new AlertDialog.Builder(a)
                .setTitle("Как тебя зовут?")
                .setView(et)
                .setCancelable(false)
                .setPositiveButton("Дальше", null)
                .create();
        d.show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String n = et.getText().toString().trim();
            if (n.isEmpty()) {
                et.setError("Введи имя");
                return;
            }
            sp.edit().putString("user_name", n.length() > 24 ? n.substring(0, 24) : n).apply();
            unlocked = true;
            save(a, sp);
            d.dismiss();
            done.run();
        });
    }
}
