package com.crab.overlay;

import android.app.ActivityManager;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.graphics.drawable.Icon;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Choreographer;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;

import java.util.ArrayDeque;
import java.util.Calendar;
import java.util.Random;

public class CrabService extends Service implements Choreographer.FrameCallback {
    static final String ACTION_TOGGLE_PIN = "com.crab.overlay.TOGGLE_PIN";
    static final String ACTION_TOGGLE_SLEEP = "com.crab.overlay.TOGGLE_SLEEP";
    static final String ACTION_COMMAND = "com.crab.overlay.COMMAND";
    static final String ACTION_STOP = "com.crab.overlay.STOP";
    static final String CHANNEL = "crab";
    static final int NOTIF_ID = 1;

    private WindowManager wm;
    private CrabView crab;
    private WindowManager.LayoutParams lp;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random rnd = new Random();
    private final ArrayDeque<Long> clicks = new ArrayDeque<>();

    private float d;
    private int w, h, slop;
    private float px, py, tx, ty;
    private boolean walking, pinned, dragging, moved, attached, sleepMode, sleeping;
    private int sw, sh;
    private boolean showL1 = true, showL2 = true;
    private String customLbl = "";
    private long readingUntil, nextReadingAt;
    private long pauseUntil;
    private float downX, downY, startPx, startPy;
    private long lastNanos, fpsStart, lastStats;
    private int frames, fps;
    private String stats2 = "";
    private boolean saving;
    private long lastTap;
    private int tapCount;
    private float speed = 1f;
    private View sheet;
    private FriendCrab friend;
    private String friendCode = "";
    private final Runnable slowFrame = () -> doFrame(System.nanoTime());

    private final Runnable longPress = new Runnable() {
        @Override
        public void run() {
            dragging = false;
            if (sleepMode) setSleep(false);
            else setPinned(!pinned);
            crab.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        d = getResources().getDisplayMetrics().density;
        w = (int) (CrabView.W_DP * d);
        h = (int) (CrabView.H_DP * d);
        sw = (int) (CrabView.SLEEP_W_DP * d);
        sh = (int) (CrabView.SLEEP_H_DP * d);
        slop = ViewConfiguration.get(this).getScaledTouchSlop();

        createChannel();
        Notification n = buildNotification();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIF_ID, n);
        }

        if (!Settings.canDrawOverlays(this)) {
            stopSelf();
            return;
        }

        SharedPreferences sp = getSharedPreferences("crab", MODE_PRIVATE);
        px = sp.getFloat("x", 100 * d);
        py = sp.getFloat("y", 200 * d);
        pinned = sp.getBoolean("pinned", false);
        clampPos();

        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        crab = new CrabView(this);
        crab.look.load(sp);

        int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        lp = new WindowManager.LayoutParams(w, h, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = (int) px;
        lp.y = (int) py;

        crab.setOnTouchListener((v, ev) -> onTouch(ev));
        wm.addView(crab, lp);
        attached = true;

        pauseUntil = SystemClock.uptimeMillis() + 800;
        Choreographer.getInstance().postFrameCallback(this);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && intent.getAction() != null) {
            if (ACTION_STOP.equals(intent.getAction())) {
                stopForeground(true);
                stopSelf();
            } else if (ACTION_TOGGLE_PIN.equals(intent.getAction()) && attached) {
                if (!sleepMode) setPinned(!pinned);
            } else if (ACTION_TOGGLE_SLEEP.equals(intent.getAction()) && attached) {
                setSleep(!sleepMode);
            } else if (ACTION_COMMAND.equals(intent.getAction()) && attached) {
                Commands.run(this, handler, intent.getStringExtra("text"), new Commands.Host() {
                    @Override
                    public void say(String s) {
                        crab.bubble = s;
                        crab.bubbleUntil = SystemClock.uptimeMillis() + 3200;
                    }

                    @Override
                    public void toggleSleep() {
                        setSleep(!sleepMode);
                    }

                    @Override
                    public void togglePin() {
                        if (!sleepMode) setPinned(!pinned);
                    }

                    @Override
                    public void stop() {
                        stopForeground(true);
                        stopSelf();
                    }

                    @Override
                    public String stats() {
                        return stats2;
                    }
                });
            }
        }
        return START_STICKY;
    }

    private boolean onTouch(MotionEvent ev) {
        long now = SystemClock.uptimeMillis();
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_OUTSIDE:
                clicks.addLast(now);
                return true;
            case MotionEvent.ACTION_DOWN:
                clicks.addLast(now);
                downX = ev.getRawX();
                downY = ev.getRawY();
                startPx = px;
                startPy = py;
                moved = false;
                dragging = false;
                handler.postDelayed(longPress, 700);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!moved && Math.hypot(ev.getRawX() - downX, ev.getRawY() - downY) > slop) {
                    moved = true;
                    handler.removeCallbacks(longPress);
                    if (!pinned && !sleepMode) {
                        dragging = true;
                        walking = false;
                    }
                }
                if (dragging) {
                    px = startPx + (ev.getRawX() - downX);
                    py = startPy + (ev.getRawY() - downY);
                    clampPos();
                    applyPos();
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                handler.removeCallbacks(longPress);
                if (ev.getActionMasked() == MotionEvent.ACTION_UP && !moved
                        && now - ev.getDownTime() < 400) {
                    if (now - lastTap > 600) tapCount = 0;
                    tapCount++;
                    lastTap = now;
                    if (tapCount >= 3) {
                        tapCount = 0;
                        crab.bubble = "Слушаю";
                        crab.bubbleUntil = now + 2000;
                        try {
                            startActivity(new Intent(this, CommandActivity.class)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                        } catch (Exception ignored) {
                        }
                    }
                }
                // короткий тап, пока Клод читает: открыть его телефон
                if (ev.getActionMasked() == MotionEvent.ACTION_UP && !moved && crab.reading
                        && ev.getEventTime() - ev.getDownTime() < 500) {
                    try {
                        startActivity(new Intent(this, MainActivity.class).putExtra("phone", true)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                                        | Intent.FLAG_ACTIVITY_SINGLE_TOP));
                    } catch (Exception ignored) {
                    }
                }
                if (dragging) {
                    dragging = false;
                    pauseUntil = now + 1500;
                    savePrefs();
                }
                return true;
        }
        return false;
    }

    private void bedStep(float dt) {
        if (sleeping) return;
        DisplayMetrics dm = getResources().getDisplayMetrics();
        float gx = 0, gy = Math.max(0, dm.heightPixels - h);
        walking = true;
        float dx = gx - px, dy = gy - py;
        float dist = (float) Math.hypot(dx, dy);
        float step = 90 * d * dt;
        if (dist <= step) {
            enterBed(dm);
        } else {
            px += dx / dist * step;
            py += dy / dist * step;
            applyPos();
        }
    }

    private void enterBed(DisplayMetrics dm) {
        sleeping = true;
        walking = false;
        px = 0;
        py = Math.max(0, dm.heightPixels - sh);
        lp.width = sw;
        lp.height = sh;
        lp.x = (int) px;
        lp.y = (int) py;
        try {
            wm.updateViewLayout(crab, lp);
        } catch (Exception ignored) {
        }
        crab.sleeping = true;
        crab.sleepStart = SystemClock.uptimeMillis();
    }

    private void setSleep(boolean on) {
        if (on == sleepMode) return;
        sleepMode = on;
        handler.removeCallbacks(longPress);
        dragging = false;
        if (on) {
            sleeping = false;
            walking = true;
        } else {
            if (sleeping) {
                sleeping = false;
                crab.sleeping = false;
                DisplayMetrics dm = getResources().getDisplayMetrics();
                px = 0;
                py = Math.max(0, dm.heightPixels - h);
                lp.width = w;
                lp.height = h;
                lp.x = (int) px;
                lp.y = (int) py;
                try {
                    wm.updateViewLayout(crab, lp);
                } catch (Exception ignored) {
                }
            }
            walking = false;
            pauseUntil = SystemClock.uptimeMillis() + 1200;
        }
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null) nm.notify(NOTIF_ID, buildNotification());
    }

    private void readAlarm() {
        AlarmManager am = (AlarmManager) getSystemService(ALARM_SERVICE);
        AlarmManager.AlarmClockInfo ai = am.getNextAlarmClock();
        if (ai == null) {
            crab.alarmHour = -1;
            return;
        }
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(ai.getTriggerTime());
        crab.alarmHour = cal.get(Calendar.HOUR_OF_DAY);
        crab.alarmMinute = cal.get(Calendar.MINUTE);
    }

    private void setPinned(boolean p) {
        pinned = p;
        walking = false;
        pauseUntil = SystemClock.uptimeMillis() + 1000;
        savePrefs();
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null) nm.notify(NOTIF_ID, buildNotification());
    }

    private void savePrefs() {
        getSharedPreferences("crab", MODE_PRIVATE).edit()
                .putFloat("x", px).putFloat("y", py).putBoolean("pinned", pinned).apply();
    }

    private void clampPos() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        float maxX = Math.max(0, dm.widthPixels - w);
        float maxY = Math.max(0, dm.heightPixels - h);
        px = Math.max(0, Math.min(maxX, px));
        py = Math.max(0, Math.min(maxY, py));
    }

    private void applyPos() {
        int nx = (int) px, ny = (int) py;
        if (nx == lp.x && ny == lp.y) return;
        lp.x = nx;
        lp.y = ny;
        try {
            wm.updateViewLayout(crab, lp);
        } catch (Exception ignored) {
        }
    }

    private void move(float dt, long now) {
        if (!walking) {
            if (now >= pauseUntil) {
                DisplayMetrics dm = getResources().getDisplayMetrics();
                float maxX = Math.max(0, dm.widthPixels - w);
                float maxY = Math.max(0, dm.heightPixels - h);
                tx = Math.max(0, Math.min(maxX, px + (rnd.nextFloat() - 0.5f) * 600 * d));
                ty = Math.max(0, Math.min(maxY, py + (rnd.nextFloat() - 0.5f) * 400 * d));
                walking = true;
            }
            return;
        }
        float dx = tx - px, dy = ty - py;
        float dist = (float) Math.hypot(dx, dy);
        float step = 70 * d * dt * speed;
        if (dist <= step) {
            px = tx;
            py = ty;
            walking = false;
            pauseUntil = now + 1000 + rnd.nextInt(2500);
            savePrefs();
        } else {
            px += dx / dist * step;
            py += dy / dist * step;
        }
        applyPos();
    }

    @Override
    public void doFrame(long ns) {
        long now = SystemClock.uptimeMillis();
        frames++;
        if (fpsStart == 0) fpsStart = now;
        if (now - fpsStart >= 1000) {
            fps = (int) Math.round(frames * 1000.0 / (now - fpsStart));
            frames = 0;
            fpsStart = now;
        }
        float dt = lastNanos == 0 ? 0f : Math.min(0.1f, (ns - lastNanos) / 1e9f);
        lastNanos = ns;

        saving = CloudSave.isOn(getSharedPreferences("crab", MODE_PRIVATE));
        if (sleepMode) {
            // в режиме сбережения краб сразу ложится в кровать
            if (saving && !sleeping) enterBed(getResources().getDisplayMetrics());
            else bedStep(dt);
        } else if (saving) {
            walking = false;
        } else if (!pinned && !dragging && now >= readingUntil) {
            move(dt, now);
        }

        while (!clicks.isEmpty() && now - clicks.peekFirst() > 1000) clicks.pollFirst();
        if (now - lastStats > (saving ? 10000 : 1000)) {
            lastStats = now;
            stats2 = readStats();
            readAlarm();
            SharedPreferences lsp = getSharedPreferences("crab", MODE_PRIVATE);
            crab.look.load(lsp);
            showL1 = lsp.getBoolean("lbl_l1", true);
            showL2 = lsp.getBoolean("lbl_l2", true);
            customLbl = lsp.getString("lbl_custom", "");
            applyScale(lsp.getInt("crab_scale", 100));
            speed = lsp.getInt("crab_speed", 100) / 100f;
            if (lsp.getBoolean("unlock_dev", false) && lsp.getBoolean("dev_turbo", false)) speed *= 4;
            syncFriend(lsp.getString("overlay_friend", ""));
        }

        crab.walking = walking && !dragging && !sleeping && (sleepMode || !pinned);
        String fpsLine = (pinned ? "[FIX] " : "") + "FPS " + fps + "  CPS " + clicks.size();
        crab.line1 = saving ? "КлаудСбережение"
                : (!customLbl.isEmpty() ? customLbl : (showL1 ? fpsLine : ""));
        crab.line2 = showL2 ? stats2 : "";
        if (nextReadingAt == 0) nextReadingAt = now + 20000;
        if (!saving && !sleeping && !sleepMode && !dragging
                && now >= nextReadingAt && now >= readingUntil) {
            readingUntil = now + 4500;
            nextReadingAt = readingUntil + 15000 + rnd.nextInt(30000);
            walking = false;
            pauseUntil = readingUntil;
        }
        crab.reading = !saving && !sleeping && !sleepMode && now < readingUntil;
        crab.invalidate();
        if (friend != null) friend.step(dt, now, saving);

        // в режиме сбережения рисуем 2 раза в секунду вместо каждого кадра
        if (saving) handler.postDelayed(slowFrame, 500);
        else Choreographer.getInstance().postFrameCallback(this);
    }

    private void applyScale(int percent) {
        if (percent == crab.scale) return;
        crab.setScale(percent);
        float k = d * percent / 100f;
        w = (int) (CrabView.W_DP * k);
        h = (int) (CrabView.H_DP * k);
        sw = (int) (CrabView.SLEEP_W_DP * k);
        sh = (int) (CrabView.SLEEP_H_DP * k);
        lp.width = sleeping ? sw : w;
        lp.height = sleeping ? sh : h;
        walking = false;
        clampPos();
        try {
            wm.updateViewLayout(crab, lp);
        } catch (Exception ignored) {
        }
    }

    private void syncFriend(String code) {
        if (code.equals(friendCode)) return;
        friendCode = code;
        removeFriendCrab();
        CrabLook l = CrabLook.decode(code);
        if (l == null) return;
        try {
            friend = new FriendCrab(this, wm, l, lp.type);
        } catch (Exception ignored) {
        }
    }

    private void removeFriendCrab() {
        if (friend != null) friend.remove();
        friend = null;
    }

    private void showSheet() {
        if (sheet != null) return;
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT,
                lp.type, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.BOTTOM;
        sheet = CloudSheet.build(this, () -> {
            removeSheet();
            CloudSave.enable(this);
        }, this::removeSheet);
        try {
            wm.addView(sheet, p);
        } catch (Exception e) {
            sheet = null;
        }
    }

    private void removeSheet() {
        if (sheet == null) return;
        try {
            wm.removeView(sheet);
        } catch (Exception ignored) {
        }
        sheet = null;
    }

    private String readStats() {
        int level = -1;
        float temp = 0;
        Intent b = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (b != null) {
            int l = b.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int s = b.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            level = s > 0 ? l * 100 / s : l;
            temp = b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f;
        }
        if (CloudSave.check(this, b)) showSheet();
        ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        int ram = mi.totalMem > 0 ? (int) (100 - mi.availMem * 100 / mi.totalMem) : 0;
        return "BAT " + level + "% " + Math.round(temp) + "C  RAM " + ram + "%";
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "Крабик",
                    NotificationManager.IMPORTANCE_LOW);
            getSystemService(NotificationManager.class).createNotificationChannel(ch);
        }
    }

    private Notification buildNotification() {
        int fl = PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT;
        PendingIntent open = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class), fl);
        PendingIntent pin = PendingIntent.getService(this, 1,
                new Intent(this, CrabService.class).setAction(ACTION_TOGGLE_PIN), fl);
        PendingIntent stop = PendingIntent.getService(this, 2,
                new Intent(this, CrabService.class).setAction(ACTION_STOP), fl);
        Icon icon = Icon.createWithResource(this, R.drawable.ic_crab);

        Notification.Builder nb = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL)
                : new Notification.Builder(this);
        return nb.setSmallIcon(R.drawable.ic_crab)
                .setContentTitle("Крабик")
                .setContentText(sleepMode ? "Спит" : (pinned ? "Закреплён на месте" : "Гуляет по экрану"))
                .setContentIntent(open)
                .setOngoing(true)
                .addAction(new Notification.Action.Builder(icon,
                        pinned ? "Открепить" : "Закрепить", pin).build())
                .addAction(new Notification.Action.Builder(icon, "Стоп", stop).build())
                .build();
    }

    @Override
    public void onDestroy() {
        Choreographer.getInstance().removeFrameCallback(this);
        handler.removeCallbacks(longPress);
        handler.removeCallbacks(slowFrame);
        removeSheet();
        removeFriendCrab();
        if (attached) {
            try {
                wm.removeView(crab);
            } catch (Exception ignored) {
            }
            attached = false;
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
