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

public class FlappyView extends View {
    private final CrabPainter painter = new CrabPainter();
    private final CrabLook look;
    private final SharedPreferences sp;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random rnd = new Random();
    private final ArrayList<float[]> pipes = new ArrayList<>();
    private final float d;
    private float y, vy;
    private boolean running, dead;
    private int score, best;
    private long last;

    public FlappyView(Context c, CrabLook look, SharedPreferences sp) {
        super(c);
        this.look = look;
        this.sp = sp;
        d = c.getResources().getDisplayMetrics().density;
        best = sp.getInt("flap_best", 0);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() != MotionEvent.ACTION_DOWN) return true;
        if (!running) {
            if (dead && SystemClock.uptimeMillis() - last < 500) return true;
            pipes.clear();
            y = getHeight() / 2f;
            vy = 0;
            score = 0;
            running = true;
            dead = false;
        }
        vy = -470 * d;
        return true;
    }

    @Override
    protected void onDraw(Canvas c) {
        long now = SystemClock.uptimeMillis();
        float dt = last == 0 ? 0 : Math.min(0.04f, (now - last) / 1000f);
        last = now;
        int w = getWidth(), h = getHeight();
        float cx = w * 0.25f, gap = 200 * d, pw = 56 * d;
        if (running) {
            vy += 1500 * d * dt;
            y += vy * dt;
            if (pipes.isEmpty() || pipes.get(pipes.size() - 1)[0] < w - 230 * d) {
                pipes.add(new float[]{w + pw, 90 * d + gap / 2 + rnd.nextFloat() * (h - 180 * d - gap), 0});
            }
            for (int i = pipes.size() - 1; i >= 0; i--) {
                float[] pp = pipes.get(i);
                pp[0] -= 170 * d * dt;
                if (pp[2] == 0 && pp[0] + pw < cx) {
                    pp[2] = 1;
                    score++;
                }
                if (pp[0] < -pw - 10) pipes.remove(i);
                else if (cx + 26 * d > pp[0] && cx - 26 * d < pp[0] + pw
                        && (y - 16 * d < pp[1] - gap / 2 || y + 16 * d > pp[1] + gap / 2)) {
                    dead = true;
                }
            }
            if (y > h - 20 * d || y < 0) dead = true;
            if (dead) {
                running = false;
                if (score > best) {
                    best = score;
                    sp.edit().putInt("flap_best", best).apply();
                }
            }
        }
        p.setColor(0xFF7EC8F2);
        c.drawRect(0, 0, w, h, p);
        p.setColor(0xFF43A047);
        for (float[] pp : pipes) {
            c.drawRect(pp[0], 0, pp[0] + pw, pp[1] - gap / 2, p);
            c.drawRect(pp[0], pp[1] + gap / 2, pp[0] + pw, h, p);
        }
        float cell = 4.5f * d;
        painter.draw(c, cx - 7.5f * cell, (running || dead ? y : h / 2f) - 3 * cell, cell, look, running && vy < 0,
                (int) (now / 100 % 2), 0f, dead ? CrabPainter.EYES_CHEVRON : CrabPainter.EYES_OPEN, true);
        p.setColor(0xFFFFFFFF);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(30 * d);
        c.drawText(String.valueOf(score), w / 2f, 60 * d, p);
        p.setTextSize(14 * d);
        if (!running) c.drawText((dead ? "Врезался! " : "") + "Тапни, чтобы лететь. Рекорд: " + best, w / 2f, h / 2f + 80 * d, p);
        postInvalidateOnAnimation();
    }
}
