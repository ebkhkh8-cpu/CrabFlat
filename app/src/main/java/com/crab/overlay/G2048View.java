package com.crab.overlay;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Random;

public class G2048View extends View {
    private int[] b = new int[16];
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random rnd = new Random();
    private final SharedPreferences sp;
    private final float d;
    private int score, best;
    private float downX, downY;

    public G2048View(Context c, SharedPreferences sp) {
        super(c);
        this.sp = sp;
        d = c.getResources().getDisplayMetrics().density;
        best = sp.getInt("g2048_best", 0);
        reset();
    }

    private void reset() {
        b = new int[16];
        score = 0;
        spawn();
        spawn();
    }

    private void spawn() {
        ArrayList<Integer> free = new ArrayList<>();
        for (int i = 0; i < 16; i++) if (b[i] == 0) free.add(i);
        if (!free.isEmpty()) b[free.get(rnd.nextInt(free.size()))] = rnd.nextInt(10) == 0 ? 4 : 2;
    }

    private boolean stuck() {
        for (int dir = 0; dir < 4; dir++) if (!Arrays.equals(b, GameLogic.move(b, dir, new int[1]))) return false;
        return true;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            downX = e.getX();
            downY = e.getY();
        } else if (e.getActionMasked() == MotionEvent.ACTION_UP) {
            float mx = e.getX() - downX, my = e.getY() - downY;
            if (stuck()) {
                reset();
            } else if (Math.max(Math.abs(mx), Math.abs(my)) > 30 * d) {
                int dir = Math.abs(mx) > Math.abs(my) ? (mx > 0 ? 1 : 0) : (my > 0 ? 3 : 2);
                int[] g = new int[1];
                int[] n = GameLogic.move(b, dir, g);
                if (!Arrays.equals(n, b)) {
                    b = n;
                    score += g[0];
                    if (score > best) {
                        best = score;
                        sp.edit().putInt("g2048_best", best).apply();
                    }
                    spawn();
                }
            }
            invalidate();
        }
        return true;
    }

    private int color(int v) {
        int[] cs = {0xFF3A4654, 0xFFEEE4DA, 0xFFEDE0C8, 0xFFF2B179, 0xFFF59563, 0xFFF67C5F, 0xFFF65E3B,
                0xFFEDCF72, 0xFFEDCC61, 0xFFEDC850, 0xFFEDC53F, 0xFFEDC22E};
        int k = v == 0 ? 0 : Math.min(cs.length - 1, Integer.numberOfTrailingZeros(v));
        return cs[k];
    }

    @Override
    protected void onDraw(Canvas c) {
        float s = Math.min(getWidth(), getHeight() - 110 * d) * 0.94f / 4f, ox = (getWidth() - 4 * s) / 2f, oy = 70 * d;
        p.setColor(0xFF263238);
        c.drawRect(0, 0, getWidth(), getHeight(), p);
        p.setColor(0xFFFFFFFF);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(18 * d);
        c.drawText("Очки: " + score + "   Рекорд: " + best, getWidth() / 2f, 40 * d, p);
        for (int i = 0; i < 16; i++) {
            float l = ox + (i % 4) * s, t = oy + (i / 4) * s;
            p.setColor(color(b[i]));
            c.drawRoundRect(l + 4 * d, t + 4 * d, l + s - 4 * d, t + s - 4 * d, 10 * d, 10 * d, p);
            if (b[i] != 0) {
                p.setColor(b[i] <= 4 ? 0xFF4A4036 : 0xFFFFFFFF);
                p.setTextSize(s * (b[i] < 100 ? 0.42f : b[i] < 1000 ? 0.34f : 0.27f));
                c.drawText(String.valueOf(b[i]), l + s / 2, t + s * 0.62f, p);
            }
        }
        p.setColor(0xFFB0BEC5);
        p.setTextSize(14 * d);
        c.drawText(stuck() ? "Ходов нет. Тапни для новой игры" : "Свайпай, чтобы сдвигать плитки", getWidth() / 2f, oy + 4 * s + 30 * d, p);
    }
}
