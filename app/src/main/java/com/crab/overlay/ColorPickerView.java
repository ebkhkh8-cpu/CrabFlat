package com.crab.overlay;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.view.MotionEvent;
import android.view.View;

public class ColorPickerView extends View {
    public interface Listener {
        void onColor(int color);
    }

    private float hue = 20f, sat = 0.65f, val = 0.85f;
    private Listener listener;
    private boolean barMode;
    private final float d;
    private final Paint wheel = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint over = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mark = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF barRect = new RectF();
    private float cx, cy, r;

    public ColorPickerView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        mark.setStyle(Paint.Style.STROKE);
        mark.setStrokeWidth(3 * d);
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void setColor(int color) {
        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        hue = hsv[0];
        sat = hsv[1];
        val = hsv[2];
        invalidate();
    }

    public int getColor() {
        return Color.HSVToColor(new float[]{hue, sat, val});
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        float barArea = 44 * d;
        r = Math.min(w, h - barArea) / 2f - 8 * d;
        cx = w / 2f;
        cy = r + 8 * d;
        int[] cols = new int[7];
        for (int i = 0; i < 7; i++) cols[i] = Color.HSVToColor(new float[]{i * 60f, 1f, 1f});
        wheel.setShader(new SweepGradient(cx, cy, cols, null));
        over.setShader(new RadialGradient(cx, cy, r, 0xFFFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        barRect.set(16 * d, cy + r + 18 * d, w - 16 * d, cy + r + 38 * d);
    }

    @Override
    protected void onDraw(Canvas c) {
        c.drawCircle(cx, cy, r, wheel);
        c.drawCircle(cx, cy, r, over);
        dim.setColor(Color.BLACK);
        dim.setAlpha((int) ((1f - val) * 255));
        c.drawCircle(cx, cy, r, dim);

        double a = Math.toRadians(hue);
        float mx = cx + (float) Math.cos(a) * sat * r;
        float my = cy + (float) Math.sin(a) * sat * r;
        mark.setColor(Color.WHITE);
        c.drawCircle(mx, my, 9 * d, mark);
        mark.setColor(0x88000000);
        c.drawCircle(mx, my, 11 * d, mark);

        int full = Color.HSVToColor(new float[]{hue, sat, 1f});
        bar.setShader(new LinearGradient(barRect.left, 0, barRect.right, 0,
                Color.BLACK, full, Shader.TileMode.CLAMP));
        c.drawRoundRect(barRect, 6 * d, 6 * d, bar);
        float tx = barRect.left + val * barRect.width();
        mark.setColor(Color.WHITE);
        c.drawLine(tx, barRect.top - 4 * d, tx, barRect.bottom + 4 * d, mark);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int act = e.getActionMasked();
        if (act == MotionEvent.ACTION_DOWN) {
            barMode = e.getY() > cy + r + 8 * d;
            getParent().requestDisallowInterceptTouchEvent(true);
        }
        if (act == MotionEvent.ACTION_DOWN || act == MotionEvent.ACTION_MOVE) {
            if (barMode) {
                val = Math.max(0f, Math.min(1f, (e.getX() - barRect.left) / barRect.width()));
            } else {
                float dx = e.getX() - cx, dy = e.getY() - cy;
                sat = Math.min(1f, (float) Math.hypot(dx, dy) / r);
                hue = (float) ((Math.toDegrees(Math.atan2(dy, dx)) + 360) % 360);
            }
            invalidate();
            if (listener != null) listener.onColor(getColor());
        }
        return true;
    }
}
