package com.crab.overlay;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.View;

public class CrabView extends View {
    public static final int W_DP = 160;
    public static final int H_DP = 116;
    public static final int SLEEP_W_DP = 230;
    public static final int SLEEP_H_DP = 124;

    boolean walking;
    boolean sleeping;
    long sleepStart;
    int alarmHour = -1;
    int alarmMinute;
    String line1 = "";
    String line2 = "";

    private final float d;
    private final Paint body = new Paint();
    private final Paint eye = new Paint();
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outline = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pf = new Paint();
    private final Paint ps = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint zp = new Paint(Paint.ANTI_ALIAS_FLAG);

    public CrabView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        body.setColor(0xFFD97757);
        eye.setColor(0xFF1A1A1A);
        fill.setColor(Color.WHITE);
        fill.setTextSize(10 * d);
        fill.setTextAlign(Paint.Align.CENTER);
        fill.setTypeface(Typeface.DEFAULT_BOLD);
        outline.set(fill);
        outline.setStyle(Paint.Style.STROKE);
        outline.setStrokeWidth(3 * d);
        outline.setStrokeJoin(Paint.Join.ROUND);
        outline.setColor(0xCC000000);
        ps.setStyle(Paint.Style.STROKE);
        ps.setStrokeCap(Paint.Cap.ROUND);
        zp.setTypeface(Typeface.DEFAULT_BOLD);
    }

    private void rect(Canvas c, Paint p, float ox, float oy, float cell,
                      float col, float row, float cw, float ch) {
        c.drawRect(ox + col * cell, oy + row * cell,
                ox + (col + cw) * cell, oy + (row + ch) * cell, p);
    }

    private void box(Canvas c, int color, float l, float t, float r, float b) {
        pf.setColor(color);
        c.drawRect(l * d, t * d, r * d, b * d, pf);
    }

    @Override
    protected void onDraw(Canvas c) {
        if (sleeping) {
            drawSleep(c);
            return;
        }
        long t = SystemClock.uptimeMillis();
        float cell = 8 * d;
        float ox = (getWidth() - 15 * cell) / 2f;
        float oy = 44 * d;

        int phase = walking ? (int) ((t / 130) % 2) : 0;
        float bob = walking ? (phase == 0 ? 0f : -0.3f) : (float) (Math.sin(t / 500.0) * 0.1);

        float cx = getWidth() / 2f;
        c.drawText(line1, cx, 14 * d, outline);
        c.drawText(line1, cx, 14 * d, fill);
        c.drawText(line2, cx, 28 * d, outline);
        c.drawText(line2, cx, 28 * d, fill);

        rect(c, body, ox, oy, cell, 2, bob, 11, 6);

        float armL = walking && phase == 0 ? -0.6f : 0f;
        float armR = walking && phase == 1 ? -0.6f : 0f;
        rect(c, body, ox, oy, cell, 0, 2 + bob + armL, 2, 2);
        rect(c, body, ox, oy, cell, 13, 2 + bob + armR, 2, 2);

        int[] legs = {3, 5, 9, 11};
        for (int col : legs) {
            int group = (col == 3 || col == 9) ? 0 : 1;
            boolean lifted = walking && group == phase;
            rect(c, body, ox, oy, cell, col, 5, 1, lifted ? 2 : 3);
        }

        boolean blink = (t % 4000) < 130;
        float eh = blink ? 0.5f : 2f;
        float ey = blink ? 3.2f : 2f;
        rect(c, eye, ox, oy, cell, 4, ey + bob, 1, eh);
        rect(c, eye, ox, oy, cell, 10, ey + bob, 1, eh);
    }

    private void drawSleep(Canvas c) {
        long t = SystemClock.uptimeMillis();
        float pr = Math.max(0f, Math.min(1f, (t - sleepStart) / 700f));
        float e = 1 - (1 - pr) * (1 - pr);

        if (alarmHour >= 0) drawNightstand(c);

        box(c, 0xFF8B5A2B, 10, 54, 18, 114);
        box(c, 0xFF6F4720, 18, 100, 158, 112);
        box(c, 0xFFE8E2D6, 18, 84, 158, 100);
        box(c, 0xFFF7F7F7, 22, 72, 70, 86);

        float cell = 6 * d;
        float ox = 30 * d;
        float oy = (50 - (1 - e) * 45) * d;
        rect(c, body, ox, oy, cell, 2, 0, 11, 6);
        rect(c, body, ox, oy, cell, 0, 2, 2, 2);
        rect(c, body, ox, oy, cell, 13, 2, 2, 2);
        if (pr < 1f) {
            rect(c, eye, ox, oy, cell, 4, 2, 1, 2);
            rect(c, eye, ox, oy, cell, 10, 2, 1, 2);
        } else {
            rect(c, eye, ox, oy, cell, 3, 1, 1, 1);
            rect(c, eye, ox, oy, cell, 4, 2, 1, 1);
            rect(c, eye, ox, oy, cell, 3, 3, 1, 1);
            rect(c, eye, ox, oy, cell, 11, 1, 1, 1);
            rect(c, eye, ox, oy, cell, 10, 2, 1, 1);
            rect(c, eye, ox, oy, cell, 11, 3, 1, 1);
        }

        box(c, 0xFF5B7DB1, 22, 74, 160, 102);
        box(c, 0xFF7C9BD1, 22, 74, 160, 79);
        box(c, 0xFF8B5A2B, 158, 74, 166, 114);

        if (pr >= 1f) {
            for (int i = 0; i < 3; i++) {
                float ph = ((t % 2400) / 2400f + i / 3f) % 1f;
                float x = (92 + ph * 30 + i * 3) * d;
                float y = (46 - ph * 38) * d;
                zp.setColor(0xFF3B82F6);
                zp.setAlpha((int) (255 * (1 - ph)));
                zp.setTextSize((8 + ph * 9) * d);
                c.drawText("z", x, y, zp);
            }
        }
    }

    private void drawNightstand(Canvas c) {
        box(c, 0xFF8B5A2B, 176, 96, 224, 102);
        box(c, 0xFF6F4720, 180, 102, 184, 114);
        box(c, 0xFF6F4720, 216, 102, 220, 114);

        float cx = 200 * d, cy = 80 * d, rad = 14 * d;
        pf.setColor(0xFFD9534F);
        c.drawCircle(190 * d, 66 * d, 4 * d, pf);
        c.drawCircle(210 * d, 66 * d, 4 * d, pf);
        pf.setColor(Color.WHITE);
        c.drawCircle(cx, cy, rad, pf);
        ps.setColor(0xFF333333);
        ps.setStrokeWidth(2 * d);
        c.drawCircle(cx, cy, rad, ps);

        ps.setStrokeWidth(1 * d);
        for (int k = 0; k < 12; k++) {
            double a = Math.toRadians(k * 30);
            float r1 = rad - 2 * d;
            float r2 = r1 - ((k % 3 == 0) ? 3 : 1.5f) * d;
            c.drawLine(cx + (float) Math.sin(a) * r1, cy - (float) Math.cos(a) * r1,
                    cx + (float) Math.sin(a) * r2, cy - (float) Math.cos(a) * r2, ps);
        }

        double ha = Math.toRadians(((alarmHour % 12) + alarmMinute / 60f) * 30);
        double ma = Math.toRadians(alarmMinute * 6);
        ps.setStrokeWidth(2 * d);
        c.drawLine(cx, cy, cx + (float) Math.sin(ha) * 7 * d, cy - (float) Math.cos(ha) * 7 * d, ps);
        ps.setStrokeWidth(1.5f * d);
        c.drawLine(cx, cy, cx + (float) Math.sin(ma) * 10 * d, cy - (float) Math.cos(ma) * 10 * d, ps);

        String s = (alarmHour < 10 ? "0" : "") + alarmHour + ":" + (alarmMinute < 10 ? "0" : "") + alarmMinute;
        c.drawText(s, cx, 56 * d, outline);
        c.drawText(s, cx, 56 * d, fill);
    }
}
