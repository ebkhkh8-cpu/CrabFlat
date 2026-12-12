package com.crab.overlay;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;

import java.util.Random;

/** Падающий снег поверх экрана. Касания проходят насквозь. */
public class SnowView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] x = new float[70], y = new float[70], s = new float[70], v = new float[70];
    private final float d;
    private long last;

    public SnowView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        Random r = new Random();
        for (int i = 0; i < x.length; i++) {
            x[i] = r.nextFloat();
            y[i] = r.nextFloat();
            s[i] = 1.5f + r.nextFloat() * 3f;
            v[i] = 0.04f + r.nextFloat() * 0.09f;
        }
        setClickable(false);
        Xmas.snowView = this;
    }

    @Override
    protected void onDraw(Canvas c) {
        if (!Xmas.snow) return;
        long now = SystemClock.uptimeMillis();
        float dt = last == 0 ? 0 : Math.min(0.05f, (now - last) / 1000f);
        last = now;
        int w = getWidth(), h = getHeight();
        p.setColor(0xCCFFFFFF);
        for (int i = 0; i < x.length; i++) {
            y[i] += v[i] * dt * 3f;
            x[i] += (float) Math.sin(now / 900.0 + i) * 0.02f * dt;
            if (y[i] > 1.02f) {
                y[i] = -0.02f;
            }
            c.drawCircle(x[i] * w, y[i] * h, s[i] * d, p);
        }
        postInvalidateOnAnimation();
    }

    @Override
    protected void onVisibilityChanged(View changed, int vis) {
        super.onVisibilityChanged(changed, vis);
        last = 0;
        invalidate();
    }
}
