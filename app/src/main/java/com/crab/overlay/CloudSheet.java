package com.crab.overlay;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Нижняя шторка в стиле окна подключения наушников на iPhone. */
final class CloudSheet {
    private CloudSheet() {
    }

    static View build(Context c, Runnable yes, Runnable no) {
        FrameLayout holder = new FrameLayout(c);
        holder.setPadding(Ui.dp(c, 10), Ui.dp(c, 10), Ui.dp(c, 10), Ui.dp(c, 14));

        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(Ui.dp(c, 22), Ui.dp(c, 22), Ui.dp(c, 22), Ui.dp(c, 18));
        card.setBackground(Ui.round(0xFFFFFFFF, Ui.dp(c, 36)));

        TextView title = new TextView(c);
        title.setText("На телефоне менее 10%!\nВключить КлаудСбережение?");
        title.setTextSize(20);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(0xFF111111);
        title.setGravity(Gravity.CENTER);
        card.addView(title);

        // new CrabLook() = самый начальный краб, без аксессуаров
        card.addView(new CrabPreviewView(c, new CrabLook()), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(c, 170)));

        boolean[] done = {false};
        card.addView(pill(c, "Да", 0xFF007AFF, 0xFFFFFFFF, v -> close(holder, done, yes)));
        card.addView(pill(c, "Нет", 0xFFE5E5EA, 0xFF333333, v -> close(holder, done, no)));

        holder.addView(card);
        holder.setTranslationY(Ui.dp(c, 500));
        holder.post(() -> holder.animate().translationY(0).setDuration(380).start());
        return holder;
    }

    private static void close(View v, boolean[] done, Runnable after) {
        if (done[0]) return;
        done[0] = true;
        v.animate().translationY(v.getHeight()).setDuration(260).withEndAction(after).start();
    }

    private static TextView pill(Context c, String text, int bg, int fg, View.OnClickListener l) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(18);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(fg);
        t.setGravity(Gravity.CENTER);
        GradientDrawable g = Ui.round(bg, Ui.dp(c, 18));
        t.setBackground(g);
        t.setOnClickListener(l);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(c, 54));
        p.topMargin = Ui.dp(c, 8);
        t.setLayoutParams(p);
        return t;
    }
}
