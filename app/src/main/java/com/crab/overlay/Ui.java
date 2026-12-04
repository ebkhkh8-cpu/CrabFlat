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
    static final int ACCENT = 0xFFD97757;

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

    static Drawable background(int style) {
        if (style == GLASS) {
            return new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    new int[]{0xFF0B2239, 0xFF3B2B6E, 0xFF8E3F66, 0xFF1B4B5A});
        }
        return round(0xFF1A1412, 0);
    }

    static void button(Button b, int style, boolean active) {
        Context c = b.getContext();
        GradientDrawable g;
        if (style == GLASS) {
            g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, active
                    ? new int[]{0xDDF09A7C, 0x99D97757}
                    : new int[]{0x4DFFFFFF, 0x1AFFFFFF});
            g.setCornerRadius(dp(c, 22));
            g.setStroke(dp(c, 1), 0x80FFFFFF);
        } else {
            g = round(active ? ACCENT : 0xFF53433E, dp(c, 100));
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
