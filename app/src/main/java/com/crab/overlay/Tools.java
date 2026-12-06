package com.crab.overlay;

import android.Manifest;
import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.widget.Toast;

/** Общее состояние: автокликер и игра-кликер не могут работать одновременно. */
final class Tools {
    static final int NONE = 0, AUTO = 1, CLICKER = 2;
    static volatile int state = NONE;
    static final String CH = "tools";
    static final int N_AUTO = 20, N_CLICKER = 21;

    private Tools() {
    }

    static void channel(Context c) {
        if (Build.VERSION.SDK_INT >= 26) {
            c.getSystemService(NotificationManager.class).createNotificationChannel(
                    new NotificationChannel(CH, "Утилиты", NotificationManager.IMPORTANCE_LOW));
        }
    }

    static void askNotif(Context c) {
        if (c instanceof Activity && Build.VERSION.SDK_INT >= 33
                && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            ((Activity) c).requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    private static Notification.Builder builder(Context c) {
        return Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CH) : new Notification.Builder(c);
    }

    static boolean startClicker(Context c) {
        if (state == AUTO) {
            Toast.makeText(c, "Сначала выключи автокликер", Toast.LENGTH_LONG).show();
            return false;
        }
        if (state != CLICKER) {
            state = CLICKER;
            askNotif(c);
            channel(c);
            PendingIntent open = PendingIntent.getActivity(c, 5, new Intent(c, MainActivity.class),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            c.getSystemService(NotificationManager.class).notify(N_CLICKER, builder(c)
                    .setSmallIcon(R.drawable.ic_crab).setContentTitle("Кликер запущен")
                    .setContentText("Игра «Кликер Клод» открыта").setContentIntent(open)
                    .setOngoing(true).build());
        }
        return true;
    }

    static void stopClicker(Context c) {
        if (state == CLICKER) {
            state = NONE;
            c.getSystemService(NotificationManager.class).cancel(N_CLICKER);
        }
    }

    static Notification auto(Context c, boolean running) {
        channel(c);
        PendingIntent stop = PendingIntent.getService(c, 6,
                new Intent(c, AutoClickService.class).setAction(AutoClickService.ACTION_STOP),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return builder(c).setSmallIcon(R.drawable.ic_crab).setContentTitle("Автокликер запущен")
                .setContentText(running ? "Кликаю…" : "Расставь точки и нажми ▶")
                .setOngoing(true)
                .addAction(new Notification.Action.Builder(
                        android.graphics.drawable.Icon.createWithResource(c, R.drawable.ic_crab),
                        "Выключить", stop).build())
                .build();
    }
}
