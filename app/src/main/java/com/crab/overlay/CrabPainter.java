package com.crab.overlay;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

public class CrabPainter {
    public static final int EYES_OPEN = 0;
    public static final int EYES_BLINK = 1;
    public static final int EYES_CHEVRON = 2;

    private final Paint body = new Paint();
    private final Paint dark = new Paint();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();

    private Canvas cv;
    private float ox, oy, cell;
    private int curColor;

    public CrabPainter() {
        dark.setColor(0xFF1A1A1A);
        st.setStyle(Paint.Style.STROKE);
        st.setStrokeCap(Paint.Cap.ROUND);
        st.setStrokeJoin(Paint.Join.ROUND);
    }

    private float X(float col) {
        return ox + col * cell;
    }

    private float Y(float row) {
        return oy + row * cell;
    }

    private void rc(Paint pt, float col, float row, float w, float h) {
        cv.drawRect(X(col), Y(row), X(col + w), Y(row + h), pt);
    }

    private void rr(Paint pt, float l, float t, float r, float b, float rad) {
        rect.set(X(l), Y(t), X(r), Y(b));
        cv.drawRoundRect(rect, rad * cell, rad * cell, pt);
    }

    private void poly(Paint pt, float... xy) {
        path.reset();
        path.moveTo(X(xy[0]), Y(xy[1]));
        for (int i = 2; i < xy.length; i += 2) path.lineTo(X(xy[i]), Y(xy[i + 1]));
        path.close();
        cv.drawPath(path, pt);
    }

    public void draw(Canvas c, float ox, float oy, float cell, CrabLook look,
                     boolean walking, int phase, float bob, int eyes, boolean legs) {
        this.cv = c;
        this.ox = ox;
        this.oy = oy;
        this.cell = cell;
        this.curColor = look.color;
        body.setColor(look.color);

        if (legs) {
            int[] cols = {3, 5, 9, 11};
            for (int col : cols) {
                int group = (col == 3 || col == 9) ? 0 : 1;
                boolean lifted = walking && group == phase;
                float h = lifted ? 2 : 3;
                rc(body, col, 5, 1, h);
                if (look.has(CrabLook.STOCKINGS)) stockings(col, 6, 5 + h);
            }
        }

        float armL = walking && phase == 0 ? -0.6f : 0f;
        float armR = walking && phase == 1 ? -0.6f : 0f;
        rc(body, 2, bob, 11, 6);
        rc(body, 0, 2 + bob + armL, 2, 2);
        rc(body, 13, 2 + bob + armR, 2, 2);

        if (eyes == EYES_OPEN) {
            rc(dark, 4, 2 + bob, 1, 2);
            rc(dark, 10, 2 + bob, 1, 2);
        } else if (eyes == EYES_BLINK) {
            rc(dark, 4, 3.2f + bob, 1, 0.5f);
            rc(dark, 10, 3.2f + bob, 1, 0.5f);
        } else {
            chevrons(bob);
        }

        if (look.has(CrabLook.SUNGLASSES)) sunglasses(bob);
        if (look.has(CrabLook.GLASSES)) glasses(bob);
        if (look.has(CrabLook.BOWTIE)) bowtie(bob);
        if (look.has(CrabLook.EARS)) ears(bob);
        if (look.has(CrabLook.PIRATE)) pirate(bob);
        if (look.has(CrabLook.CROWN)) crown(bob);
        if (look.has(CrabLook.HEADPHONES)) headphones(bob);
    }

    private void chevrons(float bob) {
        st.setColor(0xFF1A1A1A);
        st.setStrokeWidth(cell * 0.55f);
        path.reset();
        path.moveTo(X(3.7f), Y(1.8f + bob));
        path.lineTo(X(4.9f), Y(3.0f + bob));
        path.lineTo(X(3.7f), Y(4.2f + bob));
        cv.drawPath(path, st);
        path.reset();
        path.moveTo(X(11.3f), Y(1.8f + bob));
        path.lineTo(X(10.1f), Y(3.0f + bob));
        path.lineTo(X(11.3f), Y(4.2f + bob));
        cv.drawPath(path, st);
    }

    private void stockings(float col, float top, float bottom) {
        float y = top;
        int i = 0;
        while (y < bottom - 0.001f) {
            float y2 = Math.min(bottom, y + 0.5f);
            p.setColor(i % 2 == 0 ? 0xFFF5F5F5 : 0xFFE91E63);
            rc(p, col, y, 1, y2 - y);
            y = y2;
            i++;
        }
    }

    private void glasses(float bob) {
        p.setColor(0x4496D4FF);
        rr(p, 3, 1.7f + bob, 6, 4.3f + bob, 0.4f);
        rr(p, 9, 1.7f + bob, 12, 4.3f + bob, 0.4f);
        st.setColor(0xFF222222);
        st.setStrokeWidth(cell * 0.28f);
        rr(st, 3, 1.7f + bob, 6, 4.3f + bob, 0.4f);
        rr(st, 9, 1.7f + bob, 12, 4.3f + bob, 0.4f);
        cv.drawLine(X(6), Y(2.6f + bob), X(9), Y(2.6f + bob), st);
    }

    private void sunglasses(float bob) {
        p.setColor(0xFF111111);
        rr(p, 3, 1.8f + bob, 6, 4.0f + bob, 0.4f);
        rr(p, 9, 1.8f + bob, 12, 4.0f + bob, 0.4f);
        rc(p, 6, 2.0f + bob, 3, 0.7f);
        p.setColor(0x55FFFFFF);
        rc(p, 3.4f, 2.1f + bob, 0.6f, 0.5f);
        rc(p, 9.4f, 2.1f + bob, 0.6f, 0.5f);
    }

    private void bowtie(float bob) {
        p.setColor(0xFFD32F2F);
        poly(p, 7.5f, 5.0f + bob, 6.0f, 4.2f + bob, 6.0f, 5.8f + bob);
        poly(p, 7.5f, 5.0f + bob, 9.0f, 4.2f + bob, 9.0f, 5.8f + bob);
        p.setColor(0xFF9E1B1B);
        rc(p, 7.1f, 4.7f + bob, 0.8f, 0.6f);
    }

    private void ears(float bob) {
        p.setColor(curColor);
        poly(p, 2, bob + 0.1f, 2, bob - 2.3f, 4.5f, bob + 0.1f);
        poly(p, 13, bob + 0.1f, 13, bob - 2.3f, 10.5f, bob + 0.1f);
        p.setColor(0xFFF4A6B8);
        poly(p, 2.45f, bob, 2.45f, bob - 1.3f, 3.6f, bob);
        poly(p, 12.55f, bob, 12.55f, bob - 1.3f, 11.4f, bob);
    }

    private void pirate(float bob) {
        p.setColor(0xFF1F1F1F);
        poly(p, 3.2f, bob + 0.1f, 4.2f, bob - 2.4f, 10.8f, bob - 2.4f, 11.8f, bob + 0.1f);
        poly(p, 0.8f, bob - 0.6f, 2.4f, bob - 0.1f, 12.6f, bob - 0.1f, 14.2f, bob - 0.6f,
                13.6f, bob + 0.5f, 1.4f, bob + 0.5f);
        p.setColor(0xFFFFB300);
        rc(p, 3.5f, bob - 0.5f, 8, 0.3f);
        p.setColor(0xFFFFFFFF);
        cv.drawCircle(X(7.5f), Y(bob - 1.5f), cell * 0.6f, p);
        rc(p, 7.2f, bob - 1.0f, 0.6f, 0.35f);
        p.setColor(0xFF1F1F1F);
        cv.drawCircle(X(7.25f), Y(bob - 1.55f), cell * 0.12f, p);
        cv.drawCircle(X(7.75f), Y(bob - 1.55f), cell * 0.12f, p);
    }

    private void crown(float bob) {
        p.setColor(0xFFFFC107);
        poly(p, 4, bob - 0.6f, 4, bob - 2.2f, 5.6f, bob - 1.2f, 7.5f, bob - 2.7f,
                9.4f, bob - 1.2f, 11, bob - 2.2f, 11, bob - 0.6f);
        rc(p, 4, bob - 0.7f, 7, 0.9f);
        p.setColor(0xFFFFA000);
        rc(p, 4, bob - 0.1f, 7, 0.3f);
        p.setColor(0xFFE53935);
        cv.drawCircle(X(7.5f), Y(bob - 0.3f), cell * 0.22f, p);
    }

    private void headphones(float bob) {
        st.setColor(0xFF333333);
        st.setStrokeWidth(cell * 0.55f);
        rect.set(X(2.4f), Y(bob - 2.6f), X(12.6f), Y(bob + 2.6f));
        cv.drawArc(rect, 180, 180, false, st);
        p.setColor(0xFF212121);
        rr(p, 1.6f, bob + 0.2f, 2.9f, bob + 2.4f, 0.3f);
        rr(p, 12.1f, bob + 0.2f, 13.4f, bob + 2.4f, 0.3f);
        p.setColor(0xFFE53935);
        rc(p, 1.9f, bob + 0.7f, 0.6f, 1.2f);
        rc(p, 12.5f, bob + 0.7f, 0.6f, 1.2f);
    }
}
