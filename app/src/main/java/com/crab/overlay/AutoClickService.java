package com.crab.overlay;

import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;

/** Автокликер: точки на экране и кнопка ▶. Касания делает «Помощник Клода». */
public class AutoClickService extends Service {
    static final String ACTION_START = "com.crab.overlay.AC_START";
    static final String ACTION_STOP = "com.crab.overlay.AC_STOP";
    private final Handler h = new Handler(Looper.getMainLooper());
    private final ArrayList<TextView> marks = new ArrayList<>();
    private final ArrayList<WindowManager.LayoutParams> marksLp = new ArrayList<>();
    private WindowManager wm;
    private SharedPreferences sp;
    private LinearLayout panel;
    private TextView play;
    private boolean running, ok;
    private int seq;
    private int type;

    @Override
    public void onCreate() {
        super.onCreate();
        sp = getSharedPreferences("crab", MODE_PRIVATE);
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(Tools.N_AUTO, Tools.auto(this, false), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(Tools.N_AUTO, Tools.auto(this, false));
        }
        if (!Settings.canDrawOverlays(this) || Tools.state == Tools.CLICKER) {
            stopSelf();
            return;
        }
        ok = true;
        Tools.state = Tools.AUTO;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        buildPanel();
    }

    @Override
    public int onStartCommand(Intent i, int flags, int id) {
        if (!ok) return START_NOT_STICKY;
        if (i != null && ACTION_STOP.equals(i.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        rebuildMarks();
        return START_NOT_STICKY;
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private void buildPanel() {
        panel = new LinearLayout(this);
        panel.setBackground(Ui.round(0xE6000000, dp(30)));
        panel.setPadding(dp(8), dp(4), dp(8), dp(4));
        play = new TextView(this);
        play.setText("▶ Старт");
        play.setTextColor(0xFFFFFFFF);
        play.setTextSize(16);
        play.setPadding(dp(14), dp(10), dp(14), dp(10));
        play.setOnClickListener(v -> toggle());
        TextView close = new TextView(this);
        close.setText("✕");
        close.setTextColor(0xFFFF8A80);
        close.setTextSize(18);
        close.setPadding(dp(14), dp(10), dp(14), dp(10));
        close.setOnClickListener(v -> stopSelf());
        panel.addView(play);
        panel.addView(close);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        lp.y = dp(120);
        wm.addView(panel, lp);
    }

    private void clearMarks() {
        for (View v : marks) {
            try {
                wm.removeView(v);
            } catch (Exception ignored) {
            }
        }
        marks.clear();
        marksLp.clear();
    }

    private void rebuildMarks() {
        stopRun();
        clearMarks();
        int n = sp.getInt("ac_mode", 0) == 0 ? 1 : Math.max(1, Math.min(10, sp.getInt("ac_count", 3)));
        for (int i = 0; i < n; i++) {
            final int idx = i;
            TextView t = new TextView(this);
            t.setText(String.valueOf(i + 1));
            t.setTextColor(0xFFFFFFFF);
            t.setTextSize(16);
            t.setGravity(Gravity.CENTER);
            t.setBackground(Ui.round(0xCCD97757, dp(24)));
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(dp(48), dp(48), type,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                            | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.TOP | Gravity.START;
            lp.x = sp.getInt("ac_x" + i, dp(80) + i * dp(56));
            lp.y = sp.getInt("ac_y" + i, dp(260));
            final float[] down = new float[4];
            t.setOnTouchListener((v, e) -> {
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    down[0] = e.getRawX();
                    down[1] = e.getRawY();
                    down[2] = lp.x;
                    down[3] = lp.y;
                } else if (e.getActionMasked() == MotionEvent.ACTION_MOVE) {
                    lp.x = (int) (down[2] + e.getRawX() - down[0]);
                    lp.y = (int) (down[3] + e.getRawY() - down[1]);
                    try {
                        wm.updateViewLayout(v, lp);
                    } catch (Exception ignored) {
                    }
                } else if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                    sp.edit().putInt("ac_x" + idx, lp.x).putInt("ac_y" + idx, lp.y).apply();
                }
                return true;
            });
            wm.addView(t, lp);
            marks.add(t);
            marksLp.add(lp);
        }
    }

    private void setTouchable(boolean on) {
        for (int i = 0; i < marks.size(); i++) {
            WindowManager.LayoutParams lp = marksLp.get(i);
            if (on) lp.flags &= ~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
            else lp.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
            try {
                wm.updateViewLayout(marks.get(i), lp);
            } catch (Exception ignored) {
            }
            marks.get(i).setAlpha(on ? 1f : 0.35f);
        }
    }

    private void toggle() {
        if (running) {
            stopRun();
            return;
        }
        if (DrawService.instance == null) {
            Toast.makeText(this, "Включи «Помощник Клода» в спецвозможностях", Toast.LENGTH_LONG).show();
            return;
        }
        running = true;
        seq = 0;
        play.setText("■ Стоп");
        setTouchable(false);
        notifyState();
        h.postDelayed(this::fire, 400);
    }

    private void stopRun() {
        running = false;
        h.removeCallbacksAndMessages(null);
        if (play != null) play.setText("▶ Старт");
        setTouchable(true);
        notifyState();
    }

    private void notifyState() {
        getSystemService(NotificationManager.class).notify(Tools.N_AUTO, Tools.auto(this, running));
    }

    private float[] center(int i) {
        int[] loc = new int[2];
        marks.get(i).getLocationOnScreen(loc);
        return new float[]{loc[0] + marks.get(i).getWidth() / 2f, loc[1] + marks.get(i).getHeight() / 2f};
    }

    private void fire() {
        DrawService d = DrawService.instance;
        if (!running || marks.isEmpty()) return;
        if (d == null) {
            stopRun();
            return;
        }
        ArrayList<float[]> pts = new ArrayList<>();
        int mode = sp.getInt("ac_mode", 0);
        if (mode == 2) {
            for (int i = 0; i < marks.size(); i++) pts.add(center(i));
        } else if (mode == 1) {
            pts.add(center(seq++ % marks.size()));
        } else {
            pts.add(center(0));
        }
        final int gap = Math.max(50, sp.getInt("ac_interval", 500));
        d.tap(pts, () -> {
            if (running) h.postDelayed(this::fire, gap);
        });
    }

    @Override
    public void onDestroy() {
        h.removeCallbacksAndMessages(null);
        clearMarks();
        if (panel != null) {
            try {
                wm.removeView(panel);
            } catch (Exception ignored) {
            }
        }
        if (ok && Tools.state == Tools.AUTO) Tools.state = Tools.NONE;
        stopForeground(true);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent i) {
        return null;
    }
}
