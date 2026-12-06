package com.crab.overlay;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Окошко для команды Клоду. */
public class CommandActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setFinishOnTouchOutside(true);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        int p = (int) (16 * getResources().getDisplayMetrics().density);
        l.setPadding(p, p, p, p);
        TextView t = new TextView(this);
        t.setText("Что сказать Клоду?");
        t.setTextSize(18);
        l.addView(t);
        EditText et = new EditText(this);
        et.setSingleLine(true);
        et.setHint("нарисуй что-то / открой ютуб / играй в гд");
        et.setImeOptions(EditorInfo.IME_ACTION_SEND);
        l.addView(et);
        Button ok = new Button(this);
        ok.setText("Отправить");
        l.addView(ok);
        Runnable send = () -> {
            String text = et.getText().toString().trim();
            if (!text.isEmpty()) {
                Intent i = new Intent(this, CrabService.class).setAction(CrabService.ACTION_COMMAND)
                        .putExtra("text", text);
                if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
                else startService(i);
            }
            finish();
        };
        ok.setOnClickListener(v -> send.run());
        et.setOnEditorActionListener((v, a, e) -> {
            send.run();
            return true;
        });
        setContentView(l);
    }
}
