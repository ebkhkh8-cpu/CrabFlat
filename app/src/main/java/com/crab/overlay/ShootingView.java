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

/** Тир с Клодом: стреляем по бегающему крабику. */
public class ShootingView extends View {
    private final CrabPainter painter = new CrabPainter();
    private final CrabLook look;
    private final SharedPreferences sp;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random rnd = new Random();
    private final ArrayList<float[]> holes = new ArrayList<>();
    private final float d;
    private float cx = -1, cy, tx, ty;
    private boolean running, over;
    private int hits, shots, best;
    private long start, last, hitUntil, overAt;
    private static final long TIME = 30000;

    public ShootingView(Context c, CrabLook look, SharedPreferences sp) {
        super(c);
        this.look = look;
        this.sp = sp;
        d = c.getResources().getDisplayMetrics().density;
        best = sp.getInt("shoot_best", 0);
    }

    private float cell() {
        return Math.max(2.2f, 5.5f - hits * 0.12f) * d;
    }

    private void newTarget() {
        float cell = cell();
        float w = getWidth(), h = getHeight();
        tx = 8 * cell + rnd.nextFloat() * (w - 16 * cell);
        ty = 90 * d + rnd.nextFloat() * Math.max(10, h - 150 * d);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() != MotionEvent.ACTION_DOWN) return true;
        long now = SystemClock.uptimeMillis();
        if (!running) {
            if (over && now - overAt < 600) return true;
            running = true;
            over = false;
            hits = 0;
            shots = 0;
            holes.clear();
            start = now;
            cx = getWidth() / 2f;
            cy = getHeight() / 2f;
            newTarget();
            return true;
        }
        shots++;
        float cell = cell();
        boolean hit = Math.abs(e.getX() - cx) < 7.5f * cell && e.getY() > cy - 2 * cell && e.getY() < cy + 6 * cell;
        if (hit) {
            hits++;
            hitUntil = now + 350;
            newTarget();
        } else {
            holes.add(new float[]{e.getX(), e.getY()});
            if (holes.size() > 25) holes.remove(0);
        }
        return true;
    }

    @Override
    protected void onDraw(Canvas c) {
        long now = SystemClock.uptimeMillis();
        float dt = last == 0 ? 0 : Math.min(0.04f, (now - last) / 1000f);
        last = now;
        int w = getWidth(), h = getHeight();
        p.setColor(0xFF263238);
        c.drawRect(0, 0, w, h, p);
        p.setColor(0xFF37474F);
        for (int i = 1; i < 6; i++) c.drawRect(0, h * i / 6f - 1, w, h * i / 6f + 1, p);
        long left = TIME - (now - start);
        if (running && left <= 0) {
            running = false;
            over = true;
            overAt = now;
            if (hits > best) {
                best = hits;
                sp.edit().putInt("shoot_best", best).apply();
            }
        }
        float cell = cell();
        if (running && cx >= 0) {
            float speed = (150 + hits * 14) * d;
            float dx = tx - cx, dy = ty - cy, dist = (float) Math.hypot(dx, dy);
            if (dist < 6 * d) newTarget();
            else {
                cx += dx / dist * speed * dt;
                cy += dy / dist * speed * dt;
            }
        }
        if (cx < 0) {
            cx = w / 2f;
            cy = h / 2f;
        }
        boolean ouch = now < hitUntil;
        painter.draw(c, cx - 7.5f * cell, cy - 3 * cell, cell, look, running, (int) (now / 120 % 2), 0f,
                ouch ? CrabPainter.EYES_CHEVRON : CrabPainter.EYES_OPEN, true);
        if (ouch) {
            p.setColor(0x88FF1744);
            c.drawCircle(cx, cy, 8 * cell, p);
        }
        p.setColor(0xFF111111);
        for (float[] hole : holes) c.drawCircle(hole[0], hole[1], 3 * d, p);
        p.setColor(0xFFFFFFFF);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(22 * d);
        String top = running ? "🎯 " + hits + "   ⏱ " + (left / 1000 + 1) + " с" : "Тир с Клодом";
        c.drawText(top, w / 2f, 44 * d, p);
        p.setTextSize(14 * d);
        if (!running) {
            if (over) {
                int acc = shots == 0 ? 0 : hits * 100 / shots;
                c.drawText("Попаданий: " + hits + ", меткость " + acc + "%. Рекорд: " + best, w / 2f, h / 2f - 10 * d, p);
            }
            c.drawText("Тапни, чтобы начать. Стреляй по Клоду, он убегает!", w / 2f, h / 2f + 20 * d, p);
        }
        postInvalidateOnAnimation();
    }
}
