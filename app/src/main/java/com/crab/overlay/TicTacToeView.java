package com.crab.overlay;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;

import java.util.Random;

public class TicTacToeView extends View {
    private final int[] b = new int[9];
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random rnd = new Random();
    private final float d;
    private boolean claudeTurn;
    private int wins, losses, draws;

    public TicTacToeView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
    }

    private boolean over() {
        return GameLogic.winner(b) != 0 || GameLogic.full(b);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() != MotionEvent.ACTION_DOWN || claudeTurn) return true;
        if (over()) {
            java.util.Arrays.fill(b, 0);
            invalidate();
            return true;
        }
        float s = Math.min(getWidth(), getHeight() - 90 * d) * 0.9f / 3f, ox = (getWidth() - 3 * s) / 2f, oy = 20 * d;
        int x = (int) Math.floor((e.getX() - ox) / s), y = (int) Math.floor((e.getY() - oy) / s);
        if (x < 0 || y < 0 || x > 2 || y > 2 || b[y * 3 + x] != 0) return true;
        b[y * 3 + x] = 1;
        if (!over()) {
            claudeTurn = true;
            postDelayed(() -> {
                int m = GameLogic.tttMove(b, rnd, 20);
                if (m >= 0) b[m] = 2;
                claudeTurn = false;
                tally();
                invalidate();
            }, 400);
        }
        tally();
        invalidate();
        return true;
    }

    private boolean counted;

    private void tally() {
        if (!over()) {
            counted = false;
            return;
        }
        if (counted) return;
        counted = true;
        int w = GameLogic.winner(b);
        if (w == 1) wins++;
        else if (w == 2) losses++;
        else draws++;
    }

    @Override
    protected void onDraw(Canvas c) {
        float s = Math.min(getWidth(), getHeight() - 90 * d) * 0.9f / 3f, ox = (getWidth() - 3 * s) / 2f, oy = 20 * d;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4 * d);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(0xFF90A4AE);
        for (int i = 1; i < 3; i++) {
            c.drawLine(ox + i * s, oy + 8 * d, ox + i * s, oy + 3 * s - 8 * d, p);
            c.drawLine(ox + 8 * d, oy + i * s, ox + 3 * s - 8 * d, oy + i * s, p);
        }
        for (int i = 0; i < 9; i++) {
            float cx = ox + (i % 3 + 0.5f) * s, cy = oy + (i / 3 + 0.5f) * s, r = s * 0.3f;
            if (b[i] == 1) {
                p.setColor(0xFF64B5F6);
                c.drawLine(cx - r, cy - r, cx + r, cy + r, p);
                c.drawLine(cx + r, cy - r, cx - r, cy + r, p);
            } else if (b[i] == 2) {
                p.setColor(0xFFD97757);
                c.drawCircle(cx, cy, r, p);
            }
        }
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFFFFFFF);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(17 * d);
        int w = GameLogic.winner(b);
        String t = w == 1 ? "Ты победил! Тапни для новой игры" : w == 2 ? "Клод победил! Тапни для новой игры"
                : GameLogic.full(b) ? "Ничья. Тапни для новой игры" : claudeTurn ? "Клод думает…" : "Твой ход (крестики)";
        c.drawText(t, getWidth() / 2f, oy + 3 * s + 34 * d, p);
        p.setTextSize(13 * d);
        c.drawText("Победы " + wins + "  •  Поражения " + losses + "  •  Ничьи " + draws, getWidth() / 2f, oy + 3 * s + 58 * d, p);
    }
}
