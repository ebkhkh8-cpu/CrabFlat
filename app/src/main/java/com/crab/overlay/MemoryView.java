package com.crab.overlay;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import java.util.Collections;
import java.util.ArrayList;

public class MemoryView extends View {
    private static final String[] FACES = {"🦀", "🍪", "🎩", "👑", "🕶", "🎧", "🧣", "⭐"};
    private final int[] card = new int[16];
    private final boolean[] open = new boolean[16], done = new boolean[16];
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;
    private int first = -1, second = -1, moves;
    private long closeAt;

    public MemoryView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        reset();
    }

    private void reset() {
        ArrayList<Integer> l = new ArrayList<>();
        for (int i = 0; i < 16; i++) l.add(i / 2);
        Collections.shuffle(l);
        for (int i = 0; i < 16; i++) {
            card[i] = l.get(i);
            open[i] = done[i] = false;
        }
        first = second = -1;
        moves = 0;
    }

    private boolean won() {
        for (boolean v : done) if (!v) return false;
        return true;
    }

    private float size() {
        return Math.min(getWidth() / 4f, (getHeight() - 90 * d) / 4f);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() != MotionEvent.ACTION_DOWN) return true;
        if (won()) {
            reset();
            invalidate();
            return true;
        }
        if (second >= 0) return true;
        float s = size(), ox = (getWidth() - 4 * s) / 2f, oy = 50 * d;
        int x = (int) Math.floor((e.getX() - ox) / s), y = (int) Math.floor((e.getY() - oy) / s);
        if (x < 0 || y < 0 || x > 3 || y > 3) return true;
        int i = y * 4 + x;
        if (open[i] || done[i]) return true;
        open[i] = true;
        if (first < 0) {
            first = i;
        } else {
            second = i;
            moves++;
            if (card[first] == card[second]) {
                done[first] = done[second] = true;
                first = second = -1;
            } else {
                closeAt = SystemClock.uptimeMillis() + 800;
            }
        }
        invalidate();
        return true;
    }

    @Override
    protected void onDraw(Canvas c) {
        if (second >= 0 && SystemClock.uptimeMillis() > closeAt) {
            open[first] = open[second] = false;
            first = second = -1;
        }
        float s = size(), ox = (getWidth() - 4 * s) / 2f, oy = 50 * d;
        p.setColor(0xFF2A2140);
        c.drawRect(0, 0, getWidth(), getHeight(), p);
        p.setTextAlign(Paint.Align.CENTER);
        p.setColor(0xFFFFFFFF);
        p.setTextSize(18 * d);
        c.drawText(won() ? "Победа за " + moves + " ходов! Тапни" : "Ходов: " + moves, getWidth() / 2f, 32 * d, p);
        for (int i = 0; i < 16; i++) {
            float l = ox + (i % 4) * s, t = oy + (i / 4) * s;
            boolean shown = open[i] || done[i];
            p.setColor(done[i] ? 0xFF2E7D32 : shown ? 0xFFEFE6DD : 0xFFD97757);
            c.drawRoundRect(l + 4 * d, t + 4 * d, l + s - 4 * d, t + s - 4 * d, 14 * d, 14 * d, p);
            p.setColor(0xFF000000);
            p.setTextSize(s * 0.5f);
            c.drawText(shown ? FACES[card[i]] : "?", l + s / 2, t + s * 0.66f, p);
        }
        if (second >= 0) postInvalidateOnAnimation();
    }
}
