package com.crab.overlay;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.Random;

public class SnakeView extends View {
    private static final int COLS = 16;
    private final ArrayList<int[]> snake = new ArrayList<>();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random rnd = new Random();
    private final CrabLook look;
    private final SharedPreferences sp;
    private final float d;
    private int rows = 20, dx = 1, dy = 0, ndx = 1, ndy = 0, fx, fy, score, best;
    private boolean running, dead;
    private long lastStep;
    private float downX, downY;

    public SnakeView(Context c, CrabLook look, SharedPreferences sp) {
        super(c);
        this.look = look;
        this.sp = sp;
        d = c.getResources().getDisplayMetrics().density;
        best = sp.getInt("snake_best", 0);
    }

    private float cell() {
        return getWidth() / (float) COLS;
    }

    private void start() {
        rows = Math.max(8, (int) ((getHeight() - 50 * d) / cell()));
        snake.clear();
        snake.add(new int[]{4, rows / 2});
        snake.add(new int[]{3, rows / 2});
        snake.add(new int[]{2, rows / 2});
        dx = ndx = 1;
        dy = ndy = 0;
        score = 0;
        running = true;
        dead = false;
        food();
    }

    private void food() {
        while (true) {
            fx = rnd.nextInt(COLS);
            fy = rnd.nextInt(rows);
            boolean on = false;
            for (int[] s : snake) if (s[0] == fx && s[1] == fy) on = true;
            if (!on) return;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            downX = e.getX();
            downY = e.getY();
            if (!running) start();
        } else if (e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_MOVE) {
            float mx = e.getX() - downX, my = e.getY() - downY;
            if (Math.max(Math.abs(mx), Math.abs(my)) > 30 * d) {
                if (Math.abs(mx) > Math.abs(my)) {
                    if (dx == 0) {
                        ndx = mx > 0 ? 1 : -1;
                        ndy = 0;
                    }
                } else if (dy == 0) {
                    ndy = my > 0 ? 1 : -1;
                    ndx = 0;
                }
                downX = e.getX();
                downY = e.getY();
            }
        }
        return true;
    }

    @Override
    protected void onDraw(Canvas c) {
        long now = SystemClock.uptimeMillis();
        float s = cell(), oy = 44 * d;
        if (running && now - lastStep > Math.max(70, 190 - score * 4)) {
            lastStep = now;
            dx = ndx;
            dy = ndy;
            int[] h = snake.get(0), n = {h[0] + dx, h[1] + dy};
            boolean hit = n[0] < 0 || n[1] < 0 || n[0] >= COLS || n[1] >= rows;
            for (int[] b : snake) if (b[0] == n[0] && b[1] == n[1]) hit = true;
            if (hit) {
                running = false;
                dead = true;
                if (score > best) {
                    best = score;
                    sp.edit().putInt("snake_best", best).apply();
                }
            } else {
                snake.add(0, n);
                if (n[0] == fx && n[1] == fy) {
                    score++;
                    food();
                } else {
                    snake.remove(snake.size() - 1);
                }
            }
        }
        p.setColor(0xFF15301F);
        c.drawRect(0, 0, getWidth(), getHeight(), p);
        p.setColor(0xFF1E4A2E);
        c.drawRect(0, oy, getWidth(), oy + rows * s, p);
        for (int i = snake.size() - 1; i >= 0; i--) {
            int[] b = snake.get(i);
            p.setColor(i == 0 ? look.color : (look.color & 0xFFFFFF) | 0xCC000000);
            c.drawRoundRect(b[0] * s + 1, oy + b[1] * s + 1, (b[0] + 1) * s - 1, oy + (b[1] + 1) * s - 1, s * 0.3f, s * 0.3f, p);
        }
        if (snake.size() > 0) {
            int[] h = snake.get(0);
            p.setColor(0xFF111111);
            c.drawCircle(h[0] * s + s * 0.3f, oy + h[1] * s + s * 0.4f, s * 0.08f, p);
            c.drawCircle(h[0] * s + s * 0.7f, oy + h[1] * s + s * 0.4f, s * 0.08f, p);
        }
        if (running || dead) Sprites.cookie(c, (fx + 0.5f) * s, oy + (fy + 0.5f) * s, s * 0.4f);
        p.setColor(0xFFFFFFFF);
        p.setTextAlign(Paint.Align.LEFT);
        p.setTextSize(16 * d);
        c.drawText("Очки: " + score + "   Рекорд: " + best, 10 * d, 28 * d, p);
        if (!running) {
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(20 * d);
            c.drawText(dead ? "Змейка врезалась. Тапни" : "Свайпай, чтобы поворачивать. Тапни", getWidth() / 2f, getHeight() / 2f, p);
        }
        postInvalidateOnAnimation();
    }
}
