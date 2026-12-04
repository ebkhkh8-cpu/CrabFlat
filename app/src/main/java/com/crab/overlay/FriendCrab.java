package com.crab.overlay;

import android.content.Context;
import android.graphics.PixelFormat;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.WindowManager;

import java.util.Random;

/** Клод друга в отдельном окне поверх экрана: гуляет сам, его можно перетаскивать. */
final class FriendCrab {
    private final Context c;
    private final WindowManager wm;
    private final CrabView view;
    private final WindowManager.LayoutParams lp;
    private final Random rnd = new Random();
    private final float d;
    private final int w, h;
    private float px, py, tx, ty, downX, downY, startX, startY;
    private boolean walking, dragging;
    private long pauseUntil;

    FriendCrab(Context c, WindowManager wm, CrabLook look, int type) {
        this.c = c;
        this.wm = wm;
        d = c.getResources().getDisplayMetrics().density;
        w = (int) (CrabView.W_DP * d);
        h = (int) (CrabView.H_DP * d);
        view = new CrabView(c);
        view.look.copyFrom(look);
        view.line1 = look.name;
        lp = new WindowManager.LayoutParams(w, h, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        px = Math.max(0, dm.widthPixels - w);
        py = dm.heightPixels / 2f;
        lp.x = (int) px;
        lp.y = (int) py;
        view.setOnTouchListener((v, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                dragging = true;
                walking = false;
                downX = e.getRawX();
                downY = e.getRawY();
                startX = px;
                startY = py;
            } else if (e.getActionMasked() == MotionEvent.ACTION_MOVE) {
                px = startX + e.getRawX() - downX;
                py = startY + e.getRawY() - downY;
                apply();
            } else {
                dragging = false;
                pauseUntil = android.os.SystemClock.uptimeMillis() + 1500;
            }
            return true;
        });
        wm.addView(view, lp);
    }

    private void apply() {
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        px = Math.max(0, Math.min(dm.widthPixels - w, px));
        py = Math.max(0, Math.min(dm.heightPixels - h, py));
        lp.x = (int) px;
        lp.y = (int) py;
        try {
            wm.updateViewLayout(view, lp);
        } catch (Exception ignored) {
        }
    }

    void step(float dt, long now, boolean saving) {
        if (saving) {
            walking = false;
        } else if (!dragging) {
            if (!walking && now >= pauseUntil) {
                tx = px + (rnd.nextFloat() - 0.5f) * 600 * d;
                ty = py + (rnd.nextFloat() - 0.5f) * 400 * d;
                DisplayMetrics dm = c.getResources().getDisplayMetrics();
                tx = Math.max(0, Math.min(dm.widthPixels - w, tx));
                ty = Math.max(0, Math.min(dm.heightPixels - h, ty));
                walking = true;
            }
            if (walking) {
                float dx = tx - px, dy = ty - py, dist = (float) Math.hypot(dx, dy), s = 60 * d * dt;
                if (dist <= Math.max(s, 1.5f)) {
                    walking = false;
                    pauseUntil = now + 1000 + rnd.nextInt(2500);
                } else {
                    px += dx / dist * s;
                    py += dy / dist * s;
                    apply();
                }
            }
        }
        view.walking = walking;
        view.invalidate();
    }

    void remove() {
        try {
            wm.removeView(view);
        } catch (Exception ignored) {
        }
    }
}
