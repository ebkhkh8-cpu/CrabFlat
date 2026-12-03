package com.crab.overlay;

import android.graphics.Canvas;
import android.graphics.Paint;

public final class Sprites {
    private static final Paint P = new Paint(Paint.ANTI_ALIAS_FLAG);

    private Sprites() {
    }

    public static void cookie(Canvas c, float x, float y, float r) {
        P.setStyle(Paint.Style.FILL);
        P.setColor(0xFFC68642);
        c.drawCircle(x, y, r, P);
        P.setColor(0xFF4E342E);
        c.drawCircle(x - 0.4f * r, y - 0.3f * r, 0.15f * r, P);
        c.drawCircle(x + 0.3f * r, y - 0.4f * r, 0.15f * r, P);
        c.drawCircle(x + 0.1f * r, y + 0.3f * r, 0.15f * r, P);
        c.drawCircle(x - 0.4f * r, y + 0.35f * r, 0.15f * r, P);
    }

    public static void bomb(Canvas c, float x, float y, float r) {
        P.setStyle(Paint.Style.FILL);
        P.setColor(0xFF212121);
        c.drawCircle(x, y, r, P);
        P.setColor(0x55FFFFFF);
        c.drawCircle(x - 0.35f * r, y - 0.35f * r, 0.25f * r, P);
        P.setStyle(Paint.Style.STROKE);
        P.setStrokeWidth(0.2f * r);
        P.setColor(0xFF8D6E63);
        c.drawLine(x + 0.5f * r, y - 0.8f * r, x + 0.9f * r, y - 1.3f * r, P);
        P.setStyle(Paint.Style.FILL);
        P.setColor(0xFFFFA000);
        c.drawCircle(x + 0.95f * r, y - 1.35f * r, 0.28f * r, P);
    }
}
