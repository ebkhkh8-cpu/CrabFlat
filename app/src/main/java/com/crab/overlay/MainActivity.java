package com.crab.overlay;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private TextView status;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        float d = getResources().getDisplayMetrics().density;
        int pad = (int) (24 * d);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad * 2, pad, pad);
        root.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView title = new TextView(this);
        title.setText("Крабик на экране");
        title.setTextSize(26);
        root.addView(title);

        TextView info = new TextView(this);
        info.setText("Перетащи краба пальцем.\nДолгое нажатие на краба: закрепить или открепить.\nНад крабом показываются FPS, CPS, заряд, температура и RAM.\nЗакрепить и остановить можно и из шторки уведомлений.\nРежим сна: краб идёт в угол, ложится в кровать и спит. Долгое нажатие на спящего краба будит его.");
        info.setTextSize(15);
        info.setPadding(0, pad / 2, 0, pad / 2);
        root.addView(info);

        status = new TextView(this);
        status.setTextSize(15);
        root.addView(status);

        Button perm = new Button(this);
        perm.setText("1. Разрешить поверх других окон");
        perm.setOnClickListener(v -> startActivity(new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()))));
        root.addView(perm);

        Button start = new Button(this);
        start.setText("2. Запустить краба");
        start.setOnClickListener(v -> startCrab());
        root.addView(start);

        Button stop = new Button(this);
        stop.setText("Остановить краба");
        stop.setOnClickListener(v -> stopService(new Intent(this, CrabService.class)));
        root.addView(stop);

        Button sleep = new Button(this);
        sleep.setText("Режим сна (вкл/выкл)");
        sleep.setOnClickListener(v -> sendAction(CrabService.ACTION_TOGGLE_SLEEP));
        root.addView(sleep);

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        status.setText(Settings.canDrawOverlays(this)
                ? "Разрешение: есть"
                : "Разрешение: нет, нажми кнопку 1");
    }

    private void sendAction(String action) {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Сначала дай разрешение (кнопка 1)", Toast.LENGTH_LONG).show();
            return;
        }
        Intent i = new Intent(this, CrabService.class).setAction(action);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
        else startService(i);
    }

    private void startCrab() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Сначала дай разрешение (кнопка 1)", Toast.LENGTH_LONG).show();
            return;
        }
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
        Intent i = new Intent(this, CrabService.class);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
        else startService(i);
    }
}
