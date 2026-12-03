package com.crab.overlay;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

public class CrabPreviewView extends View {
    private final CrabPainter painter = new CrabPainter();
    private final CrabLook look;
    private final Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint heart = new Paint(Paint.ANTI_ALIAS_FLAG);
    boolean walking;
    private Runnable onPet;
    private long petUntil, cookieStart = -10000;
    private float lastX, lastY, stroked;

    public CrabPreviewView(Context c, CrabLook look) {
        super(c);
        this.look = look;
        shadow.setColor(0x33000000);
        heart.setTextAlign(Paint.Align.CENTER);
    }

    /** Разрешает гладить краба пальцем. */
    void enablePetting(Runnable onPet) {
        this.onPet = onPet;
    }

    /** false, если краб ещё не доел прошлую печеньку. */
    boolean feed() {
        long t = SystemClock.uptimeMillis();
        if (t - cookieStart < 1800) return false;
        cookieStart = t;
        invalidate();
        return true;
    }

    private float cell() {
        return Math.min(getWidth() / 16f, getHeight() / 13f);
    }

    private boolean onCrab(float x, float y) {
        float cell = cell();
        float ox = (getWidth() - 15 * cell) / 2f;
        float oy = (getHeight() - 12 * cell) / 2f + 3 * cell;
        return x > ox - cell && x < ox + 16 * cell && y > oy - 2 * cell && y < oy + 10 * cell;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (onPet == null) return false;
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) {
            if (!onCrab(e.getX(), e.getY())) return false;
            getParent().requestDisallowInterceptTouchEvent(true);
            lastX = e.getX();
            lastY = e.getY();
            stroked = 0;
        } else if (a == MotionEvent.ACTION_MOVE && onCrab(e.getX(), e.getY())) {
            stroked += (float) Math.hypot(e.getX() - lastX, e.getY() - lastY);
            lastX = e.getX();
            lastY = e.getY();
            if (stroked > cell() * 12) {
                stroked = 0;
                petUntil = SystemClock.uptimeMillis() + 1500;
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                onPet.run();
            }
        }
        return true;
    }

    @Override
    protected void onDraw(Canvas c) {
        long t = SystemClock.uptimeMillis();
        boolean saving = CloudSave.isOn(getContext().getSharedPreferences("crab", Context.MODE_PRIVATE));
        float cell = cell();
        float ox = (getWidth() - 15 * cell) / 2f;
        float oy = (getHeight() - 12 * cell) / 2f + 3 * cell;

        long eat = t - cookieStart;
        boolean petted = t < petUntil;
        boolean happy = petted || (eat > 900 && eat < 2300);
        boolean walk = walking && !saving && !happy;
        int phase = walk ? (int) ((t / 130) % 2) : 0;
        float bob = walk ? (phase == 0 ? 0f : -0.3f) : (float) (Math.sin(t / 500.0) * 0.12);
        if (eat > 900 && eat < 1800) bob = -(float) Math.abs(Math.sin(eat / 90.0)) * 0.5f;
        boolean blink = (t % 4000) < 130;

        c.drawOval(ox + 2 * cell, oy + 8.4f * cell, ox + 13 * cell, oy + 9.4f * cell, shadow);
        painter.draw(c, ox, oy, cell, look, walk, phase, bob,
                happy ? CrabPainter.EYES_CHEVRON
                        : blink ? CrabPainter.EYES_BLINK : CrabPainter.EYES_OPEN, true);

        if (eat < 900) {
            Sprites.cookie(c, ox + 7.5f * cell, oy + (-5f + eat / 900f * 9.5f) * cell, cell * 1.2f);
        } else if (eat < 1600) {
            Sprites.cookie(c, ox + 7.5f * cell, oy + 4.7f * cell, cell * 1.2f * (1600 - eat) / 700f);
        }
        if (happy) {
            heart.setTextSize(cell * 1.6f);
            for (int i = 0; i < 3; i++) {
                float ph = ((t % 1200) / 1200f + i / 3f) % 1f;
                heart.setColor(0xFFFF4D6D);
                heart.setAlpha((int) (255 * (1 - ph)));
                c.drawText("❤", ox + (3 + i * 4.5f) * cell, oy - ph * 3 * cell, heart);
            }
        }
        if (saving && !happy && eat > 2300) postInvalidateDelayed(500);
        else postInvalidateOnAnimation();
    }
}
