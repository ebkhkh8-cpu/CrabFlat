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

    boolean walking;
    String line1 = "";
    String line2 = "";

    private final float d;
    private final Paint body = new Paint();
    private final Paint eye = new Paint();
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outline = new Paint(Paint.ANTI_ALIAS_FLAG);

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
    }

    private void rect(Canvas c, Paint p, float ox, float oy, float cell,
                      float col, float row, float cw, float ch) {
        c.drawRect(ox + col * cell, oy + row * cell,
                ox + (col + cw) * cell, oy + (row + ch) * cell, p);
    }

    @Override
    protected void onDraw(Canvas c) {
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
}
