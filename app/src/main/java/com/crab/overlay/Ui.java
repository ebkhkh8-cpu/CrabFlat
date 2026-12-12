package com.crab.overlay;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;

/** Два стиля интерфейса: Material 3 и Liquid Glass. */
final class Ui {
    static final int MATERIAL = 0;
    static final int GLASS = 1;
    static int accent = 0xFFD97757;
    private static int background = 0, corners = 100;
    static final String[] BACKGROUNDS = {"Как в стиле", "Океан", "Закат", "Лес", "Ночь", "Сакура", "Новый год 🎄"};

    static void load(SharedPreferences sp) {
        accent = sp.getInt("ui_accent", 0xFFD97757);
        background = sp.getInt("ui_bg", 0);
        corners = sp.getInt("ui_corners", 100);
    }

    private Ui() {
    }

    static int style(SharedPreferences sp) {
        return sp.getInt("ui_style", MATERIAL);
    }

    static int dp(Context c, float v) {
        return (int) (v * c.getResources().getDisplayMetrics().density);
    }

    static GradientDrawable round(int color, float radiusPx) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radiusPx);
        return g;
    }

    static int[] backColors(int style) {
        int[][] set = {null, {0xFF04293A, 0xFF065A82, 0xFF1C7293}, {0xFF2D1B4E, 0xFF9B3D5A, 0xFFB8622E},
                {0xFF0B2B1D, 0xFF1F5C3A, 0xFF3E6B2F}, {0xFF000000, 0xFF0A0A1F, 0xFF16163A},
                {0xFF4A1C40, 0xFF8E3B6B, 0xFFC06C84}, {0xFF0B1F3A, 0xFF1B3A66, 0xFF7B1E2B}};
        if (background > 0 && background < set.length) return set[background];
        return style == GLASS ? new int[]{0xFF0B2239, 0xFF3B2B6E, 0xFF8E3F66, 0xFF1B4B5A}
                : new int[]{0xFF1A1412, 0xFF1A1412};
    }

    static Drawable background(int style) {
        return new GradientDrawable(GradientDrawable.Orientation.TL_BR, backColors(style));
    }

    static void button(Button b, int style, boolean active) {
        Context c = b.getContext();
        GradientDrawable g;
        if (style == GLASS) {
            g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, active
                    ? new int[]{(accent & 0xFFFFFF) | 0xEE000000, (accent & 0xFFFFFF) | 0x99000000}
                    : new int[]{0x4DFFFFFF, 0x1AFFFFFF});
            g.setCornerRadius(dp(c, Math.min(corners, 22)));
            g.setStroke(dp(c, 1), 0x80FFFFFF);
        } else {
            g = round(active ? accent : 0xFF53433E, dp(c, corners));
        }
        RippleDrawable r = new RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), g, null);
        b.setBackground(new InsetDrawable(r, dp(c, 3)));
        b.setTextColor(0xFFFFFFFF);
        b.setStateListAnimator(null);
        b.setOnTouchListener((v, e) -> {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                v.animate().scaleX(0.94f).scaleY(0.94f).setDuration(90).start();
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                v.animate().scaleX(1f).scaleY(1f).setDuration(220)
                        .setInterpolator(new OvershootInterpolator(3f)).start();
            }
            return false;
        });
        b.setMinHeight(dp(c, 50));
        b.setMinimumHeight(dp(c, 50));
        b.setPadding(dp(c, 12), dp(c, 8), dp(c, 12), dp(c, 8));
    }

    static void applyAll(View v, int style) {
        if (v instanceof Button) {
            button((Button) v, style, false);
        } else if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) applyAll(g.getChildAt(i), style);
        }
    }
}
