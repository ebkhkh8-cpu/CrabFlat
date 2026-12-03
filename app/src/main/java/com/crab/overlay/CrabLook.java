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

    public static final int DEFAULT_COLOR = 0xFFD97757;

    public int color = DEFAULT_COLOR;
    public int acc = 0;

    public boolean has(int flag) {
        return (acc & flag) != 0;
    }

    public void load(SharedPreferences sp) {
        color = sp.getInt("look_color", DEFAULT_COLOR) | 0xFF000000;
        acc = sp.getInt("look_acc", 0);
    }

    public void save(SharedPreferences sp) {
        sp.edit().putInt("look_color", color).putInt("look_acc", acc).apply();
    }
}
