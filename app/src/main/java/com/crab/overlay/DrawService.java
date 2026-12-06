package com.crab.overlay;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.List;

/** Помощник: нажимает «новый холст» и рисует пальцем по готовым рисункам. */
public class DrawService extends AccessibilityService {
    static DrawService instance;
    private static final String[] NEW_TEXTS = {"Новый холст", "Создать холст", "Новый", "New Canvas",
            "Create New Canvas", "Create", "New"};
    private final Handler handler = new Handler(Looper.getMainLooper());
    private List<float[]> queue;
    private int next;

    @Override
    protected void onServiceConnected() {
        instance = this;
    }

    @Override
    public boolean onUnbind(android.content.Intent i) {
        instance = null;
        return super.onUnbind(i);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
    }

    @Override
    public void onInterrupt() {
    }

    /** Одновременные касания в точках (до 10). */
    void tap(List<float[]> pts, Runnable done) {
        GestureDescription.Builder b = new GestureDescription.Builder();
        int n = Math.min(pts.size(), GestureDescription.getMaxStrokeCount());
        for (int i = 0; i < n; i++) {
            Path p = new Path();
            p.moveTo(pts.get(i)[0], pts.get(i)[1]);
            b.addStroke(new GestureDescription.StrokeDescription(p, 0, 40));
        }
        GestureResultCallback cb = new GestureResultCallback() {
            @Override
            public void onCompleted(GestureDescription d) {
                done.run();
            }

            @Override
            public void onCancelled(GestureDescription d) {
                done.run();
            }
        };
        if (!dispatchGesture(b.build(), cb, null)) handler.postDelayed(done, 200);
    }

    void drawShape(String key) {
        tryNewCanvas();
        handler.postDelayed(() -> {
            queue = Shapes.get(key);
            next = 0;
            nextStroke();
        }, 2500);
    }

    private void tryNewCanvas() {
        try {
            AccessibilityNodeInfo root = getRootInActiveWindow();
            if (root == null) return;
            for (String t : NEW_TEXTS) {
                List<AccessibilityNodeInfo> found = root.findAccessibilityNodeInfosByText(t);
                for (AccessibilityNodeInfo n : found) {
                    AccessibilityNodeInfo c = n;
                    while (c != null && !c.isClickable()) c = c.getParent();
                    if (c != null && c.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return;
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void nextStroke() {
        if (queue == null || next >= queue.size()) return;
        float[] s = queue.get(next++);
        DisplayMetrics dm = getResources().getDisplayMetrics();
        float size = dm.widthPixels * 0.78f;
        float left = (dm.widthPixels - size) / 2f, top = dm.heightPixels * 0.5f - size / 2f;
        Path p = new Path();
        p.moveTo(left + s[0] * size, top + s[1] * size);
        for (int i = 2; i < s.length; i += 2) p.lineTo(left + s[i] * size, top + s[i + 1] * size);
        long dur = Math.max(150, (s.length / 2) * 25L);
        GestureDescription g = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(p, 0, dur)).build();
        GestureResultCallback cb = new GestureResultCallback() {
            @Override
            public void onCompleted(GestureDescription d) {
                handler.postDelayed(DrawService.this::nextStroke, 80);
            }

            @Override
            public void onCancelled(GestureDescription d) {
                handler.postDelayed(DrawService.this::nextStroke, 80);
            }
        };
        if (!dispatchGesture(g, cb, null)) handler.postDelayed(this::nextStroke, 200);
    }
}
