package com.crab.overlay;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

public class ClickerView extends View {
    private final CrabPainter painter = new CrabPainter();
    private final CrabLook look;
    private final SharedPreferences sp;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;
    private long score;
    private int power, autoLevel;
    private double acc;
    private long last, pressAt, saveAt, floatAt;
    private float fx, fy;
    private String floatText = "";

    public ClickerView(Context c, CrabLook look, SharedPreferences sp) {
        super(c);
        this.look = look;
        this.sp = sp;
        d = c.getResources().getDisplayMetrics().density;
        score = sp.getLong("clk_score", 0);
        power = sp.getInt("clk_power", 0);
        autoLevel = sp.getInt("clk_auto", 0);
    }

    private long powerCost() {
        return (long) (15 * Math.pow(1.55, power));
    }

    private long autoCost() {
        return (long) (60 * Math.pow(1.6, autoLevel));
    }

    private void save() {
        sp.edit().putLong("clk_score", score).putInt("clk_power", power).putInt("clk_auto", autoLevel).apply();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int a = e.getActionMasked();
        if (a != MotionEvent.ACTION_DOWN && a != MotionEvent.ACTION_POINTER_DOWN) return true;
        float x = e.getX(e.getActionIndex()), y = e.getY(e.getActionIndex());
        float h = getHeight();
        if (y >= h - 170 * d && y < h - 95 * d) {
            if (score >= powerCost()) {
                score -= powerCost();
                power++;
                save();
            }
        } else if (y >= h - 85 * d) {
            if (score >= autoCost()) {
                score -= autoCost();
                autoLevel++;
                save();
            }
        } else {
            long add = 1 + power;
            score += add;
            pressAt = SystemClock.uptimeMillis();
            fx = x;
            fy = y;
            floatAt = pressAt;
            floatText = "+" + add;
        }
        invalidate();
        return true;
    }

    @Override
    protected void onDraw(Canvas c) {
        long now = SystemClock.uptimeMillis();
        float dt = last == 0 ? 0 : Math.min(0.1f, (now - last) / 1000f);
        last = now;
        acc += autoLevel * 2 * dt;
        if (acc >= 1) {
            score += (long) acc;
            acc -= (long) acc;
        }
        if (now - saveAt > 2000) {
            saveAt = now;
            save();
        }
        int w = getWidth(), h = getHeight();
        p.setColor(0xFF1B2A3A);
        c.drawRect(0, 0, w, h, p);
        p.setTextAlign(Paint.Align.CENTER);
        p.setColor(0xFFFFFFFF);
        p.setTextSize(34 * d);
        c.drawText(String.valueOf(score), w / 2f, 48 * d, p);
        p.setTextSize(13 * d);
        c.drawText("за клик: " + (1 + power) + "   в секунду: " + autoLevel * 2, w / 2f, 70 * d, p);

        boolean pressed = now - pressAt < 120;
        float cell = Math.min(w / 17f, (h - 330 * d) / 11f) * (pressed ? 1.1f : 1f);
        painter.draw(c, w / 2f - 7.5f * cell, h * 0.36f - 3 * cell, cell, look, false, 0,
                pressed ? -0.4f : 0f, pressed ? CrabPainter.EYES_CHEVRON : CrabPainter.EYES_OPEN, true);
        if (now - floatAt < 600) {
            p.setColor(0xFFFFD54F);
            p.setAlpha((int) (255 * (1 - (now - floatAt) / 600f)));
            p.setTextSize(22 * d);
            c.drawText(floatText, fx, fy - (now - floatAt) / 8f * d / 3f, p);
            p.setAlpha(255);
        }
        card(c, h - 170 * d, "Сильный клик +1", "цена " + powerCost(), score >= powerCost());
        card(c, h - 85 * d, "Авто-клик +2/сек", "цена " + autoCost(), score >= autoCost());
        postInvalidateOnAnimation();
    }

    private void card(Canvas c, float top, String t, String sub, boolean can) {
        p.setColor(can ? 0xFFD97757 : 0xFF3A4654);
        c.drawRoundRect(12 * d, top, getWidth() - 12 * d, top + 75 * d, 18 * d, 18 * d, p);
        p.setColor(0xFFFFFFFF);
        p.setTextSize(17 * d);
        c.drawText(t, getWidth() / 2f, top + 32 * d, p);
        p.setTextSize(13 * d);
        c.drawText(sub, getWidth() / 2f, top + 54 * d, p);
    }
}
