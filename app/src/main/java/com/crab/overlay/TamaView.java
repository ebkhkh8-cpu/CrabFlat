package com.crab.overlay;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.View;

public class TamaView extends View {
    private static final String[] NAMES = {"Сытость", "Радость", "Энергия", "Чистота"};
    private static final String[] WANTS = {"есть", "играть", "спать", "мыться"};
    private static final float[] RATE = {10, 8, 5, 6};

    private final CrabPainter painter = new CrabPainter();
    private final CrabLook look;
    private final SharedPreferences sp;
    private final float d;
    private final float[] st = {80, 80, 80, 80};
    private final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rf = new RectF();
    private int action;
    private long actionStart;

    public TamaView(Context c, CrabLook look, SharedPreferences sp) {
        super(c);
        this.look = look;
        this.sp = sp;
        d = c.getResources().getDisplayMetrics().density;
        pt.setTypeface(Typeface.MONOSPACE);
    }

    public void reload() {
        long now = System.currentTimeMillis();
        long lastT = sp.getLong("tm_t", now);
        float hrs = Math.max(0f, (now - lastT) / 3600000f);
        for (int i = 0; i < 4; i++) {
            st[i] = Math.max(0f, Math.min(100f, sp.getFloat("tm_" + i, 80f) - RATE[i] * hrs));
        }
        save();
        invalidate();
    }

    private void save() {
        SharedPreferences.Editor e = sp.edit();
        for (int i = 0; i < 4; i++) e.putFloat("tm_" + i, st[i]);
        e.putLong("tm_t", System.currentTimeMillis());
        e.apply();
    }

    private void add(int i, float v) {
        st[i] = Math.max(0f, Math.min(100f, st[i] + v));
    }

    private void begin(int a) {
        action = a;
        actionStart = SystemClock.uptimeMillis();
        save();
    }

    public void feed() {
        add(0, 30);
        begin(1);
    }

    public void play() {
        add(1, 25);
        add(2, -10);
        add(0, -5);
        begin(2);
    }

    public void sleep() {
        add(2, 40);
        begin(3);
    }

    public void wash() {
        add(3, 40);
        begin(4);
    }

    @Override
    protected void onDraw(Canvas c) {
        long t = SystemClock.uptimeMillis();
        int w = getWidth(), h = getHeight();
        long el = t - actionStart;
        if (action != 0 && el > 2500) action = 0;

        pt.setStyle(Paint.Style.FILL);
        pt.setColor(0xFFE8A93A);
        rf.set(8 * d, 8 * d, w - 8 * d, h - 8 * d);
        c.drawRoundRect(rf, 28 * d, 28 * d, pt);
        pt.setColor(0xFFA8B98A);
        rf.set(24 * d, 24 * d, w - 24 * d, h - 24 * d);
        c.drawRoundRect(rf, 10 * d, 10 * d, pt);
        pt.setStyle(Paint.Style.STROKE);
        pt.setStrokeWidth(2 * d);
        pt.setColor(0xFF2B3A1F);
        c.drawRoundRect(rf, 10 * d, 10 * d, pt);
        pt.setStyle(Paint.Style.FILL);

        pt.setTextSize(10 * d);
        pt.setTextAlign(Paint.Align.LEFT);
        float barX = w - 34 * d - 10 * 10 * d;
        int low = 0;
        for (int i = 0; i < 4; i++) {
            float y = 24 * d + 18 * d + i * 18 * d;
            pt.setColor(0xFF2B3A1F);
            c.drawText(NAMES[i], 34 * d, y, pt);
            int fill = Math.round(st[i] / 10f);
            for (int k = 0; k < 10; k++) {
                pt.setColor(k < fill ? 0xFF2B3A1F : 0x30000000);
                c.drawRect(barX + k * 10 * d, y - 8 * d, barX + k * 10 * d + 8 * d, y, pt);
            }
            if (st[i] < st[low]) low = i;
        }

        float top = 24 * d + 4 * 18 * d + 8 * d;
        float cell = Math.min((w - 60 * d) / 17f, (h - top - 40 * d) / 12f);
        cell = Math.min(cell, 9 * d);
        float sway = (float) Math.sin(t / 1400.0) * (w * 0.12f);
        float ox = (w - 15 * cell) / 2f + sway;
        float oy = top + 3.5f * cell;
        boolean sleeping = action == 3;
        float bob = action == 2 ? -(float) Math.abs(Math.sin(el / 180.0)) : 0f;
        boolean sad = st[low] < 25f;
        int eyes = sleeping ? CrabPainter.EYES_CHEVRON
                : (sad || (t % 4000) < 130) ? CrabPainter.EYES_BLINK : CrabPainter.EYES_OPEN;
        painter.draw(c, ox, oy, cell, look, !sleeping, (int) ((t / 130) % 2), bob, eyes, true);

        float cx = ox + 7.5f * cell;
        if (action == 1 && el < 900) {
            Sprites.cookie(c, cx, oy + (-3f + el / 900f * 7.6f) * cell, cell);
        }
        if (sleeping) {
            pt.setColor(0xFF3B82F6);
            pt.setTextSize(cell * 2f);
            c.drawText("z", cx + 4 * cell, oy - cell * (1 + (el % 1200) / 600f), pt);
        }
        if (action == 4) {
            pt.setStyle(Paint.Style.STROKE);
            pt.setStrokeWidth(2 * d);
            pt.setColor(0xFFFFFFFF);
            for (int k = 0; k < 6; k++) {
                float bx = cx + (float) Math.sin(k * 1.7 + t / 300.0) * cell * 4f;
                float by = oy + cell * 6f - ((t / 8 + k * 37) % 100) / 100f * cell * 9f;
                c.drawCircle(bx, by, cell * 0.6f, pt);
            }
            pt.setStyle(Paint.Style.FILL);
        }

        pt.setColor(0xFF2B3A1F);
        pt.setTextSize(11 * d);
        pt.setTextAlign(Paint.Align.CENTER);
        c.drawText(sad ? "Хочет " + WANTS[low] : "Всё хорошо", w / 2f, h - 32 * d, pt);
        if (CloudSave.isOn(sp) && action == 0) postInvalidateDelayed(500);
        else postInvalidateOnAnimation();
    }
}
