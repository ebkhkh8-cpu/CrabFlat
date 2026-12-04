package com.crab.overlay;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.Random;

public class ChessView extends View {
    private static final String[] GLYPH = {"", "♟", "♞", "♝", "♜", "♛", "♚"};
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;
    private final Random rnd = new Random();
    private Chess game = new Chess();
    private ArrayList<int[]> legal = game.moves();
    private int selected = -1;
    private int[] last;
    private boolean thinking;
    boolean vsCrab = true;

    public ChessView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        p.setTextAlign(Paint.Align.CENTER);
    }

    void restart(boolean againstCrab) {
        vsCrab = againstCrab;
        game = new Chess();
        legal = game.moves();
        selected = -1;
        last = null;
        thinking = false;
        invalidate();
    }

    private void play(int[] m) {
        game.move(m);
        legal = game.moves();
        last = m;
        selected = -1;
        invalidate();
    }

    private void crabTurn() {
        thinking = true;
        final Chess started = game;
        final Chess copy = new Chess(game);
        new Thread(() -> {
            int[] m = copy.best(rnd);
            postDelayed(() -> {
                if (game != started) return;   // партию уже начали заново
                thinking = false;
                if (m != null) play(m);
            }, 400);
        }).start();
    }

    private float size() {
        return Math.min(getWidth(), getHeight() - 44 * d) / 8f;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() != MotionEvent.ACTION_DOWN) return true;
        if (thinking || legal.isEmpty()) return true;
        float s = size(), ox = (getWidth() - 8 * s) / 2f;
        int x = (int) Math.floor((e.getX() - ox) / s), y = (int) Math.floor(e.getY() / s);
        if (x < 0 || y < 0 || x > 7 || y > 7) return true;
        int sq = y * 8 + x;
        for (int[] m : legal) {
            if (m[0] == selected && m[1] == sq) {
                play(m);
                if (vsCrab && !legal.isEmpty()) crabTurn();
                return true;
            }
        }
        selected = game.b[sq] * game.side > 0 ? sq : -1;
        invalidate();
        return true;
    }

    @Override
    protected void onDraw(Canvas c) {
        float s = size(), ox = (getWidth() - 8 * s) / 2f;
        for (int i = 0; i < 64; i++) {
            float l = ox + (i % 8) * s, t = (i / 8) * s;
            boolean mark = i == selected || (last != null && (i == last[0] || i == last[1]));
            p.setColor(mark ? 0xFFD97757 : ((i % 8 + i / 8) % 2 == 0 ? 0xFFF0D9B5 : 0xFFB58863));
            c.drawRect(l, t, l + s, t + s, p);
            int v = game.b[i];
            if (v != 0) {
                String g = GLYPH[Math.abs(v)] + "︎";
                p.setTextSize(s * 0.78f);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2 * d);
                p.setColor(v > 0 ? 0xFF222222 : 0xFFDDDDDD);
                c.drawText(g, l + s / 2, t + s * 0.78f, p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(v > 0 ? 0xFFFFFFFF : 0xFF111111);
                c.drawText(g, l + s / 2, t + s * 0.78f, p);
            }
        }
        p.setColor(0x8832A852);
        for (int[] m : legal) {
            if (m[0] == selected) c.drawCircle(ox + (m[1] % 8 + 0.5f) * s, (m[1] / 8 + 0.5f) * s, s * 0.16f, p);
        }
        String text;
        if (legal.isEmpty()) {
            text = !game.inCheck(game.side) ? "Пат. Ничья"
                    : "Мат! Победили " + (game.side == 1 ? "чёрные" : "белые");
        } else if (thinking) {
            text = "Клод думает…";
        } else {
            text = "Ход " + (game.side == 1 ? "белых" : "чёрных") + (game.inCheck(game.side) ? " — шах!" : "");
        }
        p.setColor(0xFFFFFFFF);
        p.setTextSize(17 * d);
        c.drawText(text, getWidth() / 2f, 8 * s + 28 * d, p);
    }
}
