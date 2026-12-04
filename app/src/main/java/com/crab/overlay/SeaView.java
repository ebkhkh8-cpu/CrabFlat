package com.crab.overlay;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;

import java.util.Random;

public class SeaView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random rnd = new Random();
    private final SharedPreferences sp;
    private final float d;
    private Sea mine, enemy;
    private boolean claudeTurn;
    private String msg;

    public SeaView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        sp = c.getSharedPreferences("crab", Context.MODE_PRIVATE);
        again();
    }

    void again() {
        mine = new Sea(rnd);
        enemy = new Sea(rnd);
        claudeTurn = false;
        msg = "Стреляй по верхнему полю";
        invalidate();
    }

    private float big() {
        return Math.min(getWidth() / 10f, (getHeight() - 40 * d) / 16.4f);
    }

    private void claude(final Sea started) {
        postDelayed(() -> {
            if (mine != started) return;
            int r = mine.aiShot(rnd);
            if (mine.lost()) {
                msg = "Claude победил!";
            } else if (r > 0) {
                msg = r == 2 ? "Claude потопил твой корабль" : "Claude попал";
                claude(started);
            } else {
                msg = "Claude промазал. Твой ход";
                claudeTurn = false;
            }
            invalidate();
        }, 600);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() != MotionEvent.ACTION_DOWN) return true;
        if (claudeTurn || enemy.lost() || mine.lost()) return true;
        float s = big(), ox = (getWidth() - 10 * s) / 2f;
        int x = (int) Math.floor((e.getX() - ox) / s), y = (int) Math.floor(e.getY() / s);
        if (x < 0 || y < 0 || x > 9 || y > 9) return true;
        int r = enemy.fire(y * 10 + x);
        if (r < 0) return true;
        if (enemy.lost()) {
            msg = "Ты победил!";
        } else if (r == 0) {
            msg = "Мимо. Стреляет Claude…";
            claudeTurn = true;
            claude(mine);
        } else {
            msg = r == 2 ? "Убил! Стреляй ещё" : "Ранил! Стреляй ещё";
        }
        invalidate();
        return true;
    }

    private void board(Canvas c, Sea sea, float ox, float oy, float s, boolean show) {
        for (int i = 0; i < 100; i++) {
            float l = ox + (i % 10) * s, t = oy + (i / 10) * s;
            int col = 0xFF1976D2;
            if (show && sea.ship[i] != 0) col = 0xFF90A4AE;
            if (sea.shot[i] && sea.ship[i] != 0) col = sea.sunk(i) ? 0xFF7F0000 : 0xFFFF7043;
            p.setColor(col);
            c.drawRoundRect(l + 1, t + 1, l + s - 1, t + s - 1, s * 0.15f, s * 0.15f, p);
            if (sea.shot[i] && sea.ship[i] == 0) {
                p.setColor(0xFFFFFFFF);
                c.drawCircle(l + s / 2, t + s / 2, s * 0.14f, p);
            }
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        float s = big(), m = s * 0.6f;
        boolean cheat = sp.getBoolean("unlock_dev", false) && sp.getBoolean("dev_ships", false);
        board(c, enemy, (getWidth() - 10 * s) / 2f, 0, s, cheat || mine.lost());
        p.setColor(0xFFFFFFFF);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(15 * d);
        c.drawText(msg, getWidth() / 2f, 10 * s + 24 * d, p);
        board(c, mine, (getWidth() - 10 * m) / 2f, 10 * s + 36 * d, m, true);
    }
}
