package com.crab.overlay;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;

public class CrabPreviewView extends View {
    private final CrabPainter painter = new CrabPainter();
    private final CrabLook look;
    private final Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
    boolean walking;

    public CrabPreviewView(Context c, CrabLook look) {
        super(c);
        this.look = look;
        shadow.setColor(0x33000000);
    }

    @Override
    protected void onDraw(Canvas c) {
        long t = SystemClock.uptimeMillis();
        float cell = Math.min(getWidth() / 16f, getHeight() / 13f);
        float ox = (getWidth() - 15 * cell) / 2f;
        float oy = (getHeight() - 12 * cell) / 2f + 3 * cell;

        int phase = walking ? (int) ((t / 130) % 2) : 0;
        float bob = walking ? (phase == 0 ? 0f : -0.3f) : (float) (Math.sin(t / 500.0) * 0.12);
        boolean blink = (t % 4000) < 130;

        c.drawOval(ox + 2 * cell, oy + 8.4f * cell, ox + 13 * cell, oy + 9.4f * cell, shadow);
        painter.draw(c, ox, oy, cell, look, walking, phase, bob,
                blink ? CrabPainter.EYES_BLINK : CrabPainter.EYES_OPEN, true);
        postInvalidateOnAnimation();
    }
}
