package com.crab.overlay;

import android.content.SharedPreferences;

public class CrabLook {
    public static final int EARS = 1;
    public static final int GLASSES = 2;
    public static final int SUNGLASSES = 4;
    public static final int PIRATE = 8;
    public static final int STOCKINGS = 16;
    public static final int BOWTIE = 32;
    public static final int CROWN = 64;
    public static final int HEADPHONES = 128;
    public static final int TOPHAT = 256;
    public static final int WIZARD = 512;
    public static final int SANTA = 1024;
    public static final int SCARF = 2048;
    public static final int MUSTACHE = 4096;
    // developer-only
    public static final int MILITARY = 8192;
    public static final int HALO = 16384;
    public static final int HORNS = 32768;
    public static final int MONOCLE = 65536;
    public static final int CAPE = 131072;

    public static final int DEV_MASK = MILITARY | HALO | HORNS | MONOCLE | CAPE;
    public static final int DEFAULT_COLOR = 0xFFD97757;

    public int color = DEFAULT_COLOR;
    public int acc = 0;
    public int flag = 0;      // 0 none, 1 CZ, 2 UA, 3 RU, 4 KZ
    public boolean rgb = false;

    public boolean has(int f) {
        return (acc & f) != 0;
    }

    public void load(SharedPreferences sp) {
        color = sp.getInt("look_color", DEFAULT_COLOR) | 0xFF000000;
        acc = sp.getInt("look_acc", 0);
        flag = sp.getInt("look_flag", 0);
        rgb = sp.getBoolean("look_rgb", false);
    }

    public void save(SharedPreferences sp) {
        sp.edit().putInt("look_color", color).putInt("look_acc", acc)
                .putInt("look_flag", flag).putBoolean("look_rgb", rgb).apply();
    }
}
