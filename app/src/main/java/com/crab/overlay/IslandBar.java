package com.crab.overlay;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.transition.ChangeBounds;
import android.transition.TransitionManager;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.function.IntConsumer;

/** Нижняя панель в виде Dynamic Island: чёрная "таблетка", активная вкладка расширяется. */
class IslandBar extends FrameLayout {
    private static final String[] ICONS = {"🏠", "🦀", "🥚", "🎮", "🧰"};
    private static final String[] NAMES = {"Главная", "Комната", "Тамагочи", "Игры", "Утилиты"};

    private final LinearLayout island;
    private final TextView[] items = new TextView[5];

    IslandBar(Context c, int style, IntConsumer click) {
        super(c);
        setPadding(Ui.dp(c, 14), Ui.dp(c, 6), Ui.dp(c, 14), Ui.dp(c, 12));
        island = new LinearLayout(c);
        island.setPadding(Ui.dp(c, 6), Ui.dp(c, 6), Ui.dp(c, 6), Ui.dp(c, 6));
        GradientDrawable bg = Ui.round(style == Ui.GLASS ? 0xD9000000 : 0xFF000000, Ui.dp(c, 40));
        bg.setStroke(Ui.dp(c, 1), style == Ui.GLASS ? 0x80FFFFFF : 0x26FFFFFF);
        island.setBackground(bg);
        island.setElevation(Ui.dp(c, 10));
        for (int i = 0; i < 5; i++) {
            final int idx = i;
            TextView t = new TextView(c);
            t.setGravity(Gravity.CENTER);
            t.setSingleLine(true);
            t.setTextColor(0xFFFFFFFF);
            t.setContentDescription(NAMES[i]);
            t.setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                click.accept(idx);
            });
            items[i] = t;
            island.addView(t, new LinearLayout.LayoutParams(0, Ui.dp(c, 52), 1f));
        }
        addView(island, new FrameLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
    }

    /** index = -1: ничего не выбрано. */
    void select(int index) {
        if (isLaidOut()) {
            ChangeBounds cb = new ChangeBounds();
            cb.setDuration(350);
            cb.setInterpolator(new OvershootInterpolator(1.1f));
            TransitionManager.beginDelayedTransition(island, cb);
        }
        for (int i = 0; i < 5; i++) {
            boolean on = i == index;
            TextView t = items[i];
            t.setText(on ? ICONS[i] + "  " + NAMES[i] : ICONS[i]);
            t.setTextSize(on ? 14 : 22);
            t.setBackground(on ? Ui.round(Ui.accent, Ui.dp(getContext(), 30)) : null);
            LinearLayout.LayoutParams p = (LinearLayout.LayoutParams) t.getLayoutParams();
            p.weight = on ? 2.6f : 1f;
            t.setLayoutParams(p);
        }
    }
}
