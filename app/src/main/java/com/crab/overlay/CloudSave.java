package com.crab.overlay;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.BatteryManager;
import android.provider.Settings;

/** Логика КлаудСбережения. */
final class CloudSave {
    private CloudSave() {
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("crab", Context.MODE_PRIVATE);
    }

    static boolean isOn(SharedPreferences sp) {
        return sp.getBoolean("cloud", false);
    }

    private static boolean charging(Intent battery) {
        return battery != null && battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
    }

    /** true, если пора показать окно (один раз за каждую разрядку). */
    static boolean check(Context c, Intent battery) {
        if (battery == null) return false;
        int l = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int s = battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        if (l < 0 || s <= 0) return false;
        int level = l * 100 / s;
        boolean plugged = charging(battery);
        SharedPreferences sp = prefs(c);
        if ((plugged || level >= 15) && sp.getBoolean("low_asked", false)) {
            sp.edit().putBoolean("low_asked", false).apply();
        }
        if (isOn(sp)) {
            boolean wasPlugged = sp.getBoolean("cloud_plugged", false);
            if (plugged && !wasPlugged) disable(c);
            else if (!plugged && wasPlugged) sp.edit().putBoolean("cloud_plugged", false).apply();
            return false;
        }
        if (level < 10 && !plugged && !sp.getBoolean("low_asked", false)) {
            sp.edit().putBoolean("low_asked", true).apply();
            return true;
        }
        return false;
    }

    static void enable(Context c) {
        Intent b = c.getApplicationContext().registerReceiver(null,
                new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        prefs(c).edit().putBoolean("cloud", true).putBoolean("cloud_plugged", charging(b)).apply();
        // Системное энергосбережение приложение само включить не может, поэтому открываем настройки.
        try {
            c.startActivity(new Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception ignored) {
        }
    }

    static void disable(Context c) {
        prefs(c).edit().putBoolean("cloud", false).apply();
    }
}
