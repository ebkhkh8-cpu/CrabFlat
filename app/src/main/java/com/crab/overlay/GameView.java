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

public class GameView extends View {
    private final CrabPainter painter = new CrabPainter();
    private final CrabLook look;
    private final SharedPreferences sp;
    private final Random rnd = new Random();
    private final ArrayList<float[]> items = new ArrayList<>();
    private final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;
    private float crabX = -1, lastX;
    private boolean running, over;
    private int score, lives, best;
    private long last;
    private float spawnIn;

    public GameView(Context c, CrabLook look, SharedPreferences sp) {
        super(c);
        this.look = look;
        this.sp = sp;
        d = c.getResources().getDisplayMetrics().density;
        best = sp.getInt("game_best", 0);
    }

    public void pause() {
        running = false;
        over = false;
    }

    private void start() {
        items.clear();
        score = 0;
        lives = 3;
        running = true;
        over = false;
        spawnIn = 0.5f;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN && !running) start();
        crabX = Math.max(0, Math.min(getWidth(), e.getX()));
        return true;
    }

    @Override
    protected void onDraw(Canvas c) {
        long now = SystemClock.uptimeMillis();
        float dt = last == 0 ? 0f : Math.min(0.05f, (now - last) / 1000f);
        last = now;
        int w = getWidth(), h = getHeight();
        if (crabX < 0) crabX = w / 2f;

        float cell = 5.5f * d;
        float groundY = h - 30 * d;
        float oy = groundY - 8 * cell;
        float r = 14 * d;

        pt.setStyle(Paint.Style.FILL);
        pt.setColor(0xFF8EC9F0);
        c.drawRect(0, 0, w, h, pt);
        pt.setColor(0xFF6D4C41);
        c.drawRect(0, groundY, w, h, pt);
        pt.setColor(0xFF7CB342);
        c.drawRect(0, groundY, w, groundY + 6 * d, pt);

        if (running) {
            float speed = 150 * d + score * 4 * d;
            spawnIn -= dt;
            if (spawnIn <= 0) {
                float type = rnd.nextFloat() < Math.min(0.45f, 0.28f + score * 0.004f) ? 1f : 0f;
                items.add(new float[]{r + rnd.nextFloat() * (w - 2 * r), -r, type});
                spawnIn = Math.max(0.3f, 0.9f - score * 0.012f);
            }
            for (int i = items.size() - 1; i >= 0; i--) {
                float[] it = items.get(i);
                it[1] += speed * dt;
                boolean hit = it[1] + r > oy && it[1] - r < oy + 6 * cell
                        && Math.abs(it[0] - crabX) < 6.5f * cell;
                if (hit) {
                    items.remove(i);
                    if (it[2] == 0f) {
                        score++;
                    } else {
                        if (!(sp.getBoolean("unlock_dev", false) && sp.getBoolean("dev_god", false))) lives--;
                        if (lives <= 0) {
                            running = false;
                            over = true;
                            if (score > best) {
                                best = score;
                                sp.edit().putInt("game_best", best).apply();
                            }
                        }
                    }
                } else if (it[1] > groundY + r) {
                    items.remove(i);
                }
            }
        }

        for (float[] it : items) {
            if (it[2] == 0f) Sprites.cookie(c, it[0], it[1], r);
            else Sprites.bomb(c, it[0], it[1], r * 0.9f);
        }

        boolean moving = Math.abs(crabX - lastX) > 1f;
        lastX = crabX;
        painter.draw(c, crabX - 7.5f * cell, oy, cell, look, moving,
                (int) ((now / 130) % 2), 0f, CrabPainter.EYES_OPEN, true);

        pt.setColor(0xFF102030);
        pt.setTextAlign(Paint.Align.LEFT);
        pt.setTextSize(15 * d);
        c.drawText("Очки: " + score + "   Жизни: " + lives + "   Рекорд: " + best, 12 * d, 24 * d, pt);

        if (!running) {
            pt.setTextAlign(Paint.Align.CENTER);
            pt.setTextSize(22 * d);
            c.drawText(over ? "Игра окончена" : "Ловим печеньки!", w / 2f, h / 2f - 20 * d, pt);
            pt.setTextSize(15 * d);
            c.drawText("Ловь печеньки, уворачивайся от бомб", w / 2f, h / 2f + 6 * d, pt);
            c.drawText("Тапни, чтобы начать", w / 2f, h / 2f + 28 * d, pt);
        }
        postInvalidateOnAnimation();
    }
}
