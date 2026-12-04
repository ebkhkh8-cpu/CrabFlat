package com.crab.overlay;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

import java.util.Random;

/** Сапёр: бомбы расставляет Клод (после первого касания, чтобы оно было безопасным). */
public class MineView extends View {
    private static final int N = 9, MINES = 10;
    private final boolean[] mine = new boolean[N * N], open = new boolean[N * N], flag = new boolean[N * N];
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final CrabPainter painter = new CrabPainter();
    private final CrabLook claude = new CrabLook();
    private final Random rnd = new Random();
    private final SharedPreferences sp;
    private final float d;
    private boolean placed, dead, won;
    boolean flagMode;
    private long downAt;

    public MineView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        sp = c.getSharedPreferences("crab", Context.MODE_PRIVATE);
    }

    void again() {
        for (int i = 0; i < N * N; i++) mine[i] = open[i] = flag[i] = false;
        placed = dead = won = false;
        invalidate();
    }

    private void place(int safe) {
        int n = 0;
        while (n < MINES) {
            int i = rnd.nextInt(N * N);
            if (mine[i] || (Math.abs(i % N - safe % N) <= 1 && Math.abs(i / N - safe / N) <= 1)) continue;
            mine[i] = true;
            n++;
        }
        placed = true;
    }

    private int near(int c) {
        int n = 0;
        for (int i = 0; i < N * N; i++) {
            if (i != c && mine[i] && Math.abs(i % N - c % N) <= 1 && Math.abs(i / N - c / N) <= 1) n++;
        }
        return n;
    }

    private void reveal(int c) {
        if (open[c] || flag[c]) return;
        open[c] = true;
        if (mine[c]) {
            dead = true;
            return;
        }
        if (near(c) == 0) {
            for (int i = 0; i < N * N; i++) {
                if (Math.abs(i % N - c % N) <= 1 && Math.abs(i / N - c / N) <= 1) reveal(i);
            }
        }
    }

    private float size() {
        return Math.min(getWidth() / (float) N, (getHeight() - 110 * d) / N);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) downAt = SystemClock.uptimeMillis();
        if (e.getActionMasked() != MotionEvent.ACTION_UP || dead || won) return true;
        float s = size(), ox = (getWidth() - N * s) / 2f;
        int x = (int) Math.floor((e.getX() - ox) / s), y = (int) Math.floor(e.getY() / s);
        if (x < 0 || y < 0 || x >= N || y >= N) return true;
        int c = y * N + x;
        if (flagMode || SystemClock.uptimeMillis() - downAt > 400) {
            if (!open[c]) flag[c] = !flag[c];
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        } else {
            if (!placed) place(c);
            reveal(c);
            int safe = 0;
            for (int i = 0; i < N * N; i++) if (open[i] && !mine[i]) safe++;
            won = !dead && safe == N * N - MINES;
        }
        invalidate();
        return true;
    }

    @Override
    protected void onDraw(Canvas c) {
        float s = size(), ox = (getWidth() - N * s) / 2f;
        boolean cheat = sp.getBoolean("unlock_dev", false) && sp.getBoolean("dev_mines", false);
        p.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < N * N; i++) {
            float l = ox + (i % N) * s, t = (i / N) * s;
            p.setColor(open[i] ? (mine[i] ? 0xFFC62828 : 0xFFEFE6DD) : 0xFF8D6E63);
            c.drawRoundRect(l + 2, t + 2, l + s - 2, t + s - 2, s * 0.18f, s * 0.18f, p);
            if (mine[i] && (dead || cheat)) {
                Sprites.bomb(c, l + s / 2, t + s / 2, s * 0.25f);
            } else if (flag[i]) {
                p.setTextSize(s * 0.55f);
                c.drawText("🚩", l + s / 2, t + s * 0.7f, p);
            } else if (open[i] && near(i) > 0) {
                p.setColor(near(i) == 1 ? 0xFF1565C0 : near(i) == 2 ? 0xFF2E7D32 : 0xFFC62828);
                p.setTextSize(s * 0.6f);
                c.drawText(String.valueOf(near(i)), l + s / 2, t + s * 0.72f, p);
            }
        }
        claude.load(sp);
        float cell = 3.6f * d;
        painter.draw(c, getWidth() / 2f - 7.5f * cell, N * s + 40 * d, cell, claude, false, 0, 0f,
                dead ? CrabPainter.EYES_CHEVRON : CrabPainter.EYES_OPEN, true);
        p.setColor(0xFFFFFFFF);
        p.setTextSize(14 * d);
        String text = dead ? "Бум! Claude тебя перехитрил" : won ? "Ты разминировал всё!"
                : placed ? "Мин: " + MINES + "  •  долгое нажатие ставит флаг"
                : "Claude спрятал бомбы. Открой клетку";
        c.drawText(text, getWidth() / 2f, N * s + 18 * d, p);
    }
}
