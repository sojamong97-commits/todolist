package com.simpletodo.app;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

/** 할 일 타이머(스톱워치). 잰 시간은 그 할 일의 기록에 더해진다. */
public class TimerActivity extends Activity {
    private String key;
    private boolean itemDone;
    private boolean running;
    private long startedAt;
    private long accumulated;   // ms
    private boolean saved;

    private TextView clock;
    private TextView startBtn;
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            showTime();
            if (running) clock.postDelayed(this, 250);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        key = getIntent().getStringExtra("key");
        String title = getIntent().getStringExtra("title");
        int color = getIntent().getIntExtra("color", Ui.BLACK);
        itemDone = getIntent().getBooleanExtra("done", false);
        if (key == null) {
            finish();
            return;
        }

        LinearLayout root = Ui.screen(this);
        root.addView(Ui.topBar(this, "타이머", null, null));

        LinearLayout body = Ui.vbox(this);
        body.setGravity(Gravity.CENTER_HORIZONTAL);
        body.setPadding(dp(24), dp(24), dp(24), dp(24));

        TextView t = Ui.text(this, title == null ? "" : title, 20, true, color);
        t.setGravity(Gravity.CENTER);
        body.addView(t, Ui.lp(Ui.MATCH, Ui.WRAP));

        int spent = 0;
        Store.Extra e = Store.get(this).extras.get(key);
        if (e != null) spent = e.spent;
        TextView total = Ui.text(this, spent > 0 ? "지금까지 " + ItemSheet.duration(spent) : "아직 기록이 없어요", 13, false, Ui.GRAY);
        total.setGravity(Gravity.CENTER);
        body.addView(total, Ui.topMargin(this, Ui.MATCH, Ui.WRAP, 6));

        clock = Ui.text(this, "00:00", 64, true, Ui.BLACK);
        clock.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        clock.setGravity(Gravity.CENTER);
        body.addView(clock, Ui.topMargin(this, Ui.MATCH, Ui.WRAP, 64));

        startBtn = Ui.pill(this, "시작", true);
        startBtn.setTextSize(17);
        startBtn.setOnClickListener(v -> toggleRun());
        body.addView(startBtn, Ui.topMargin(this, dp(200), dp(56), 48));

        TextView save = Ui.pill(this, "기록하고 닫기", false);
        save.setTextSize(15);
        save.setOnClickListener(v -> saveAndFinish(false));
        body.addView(save, Ui.topMargin(this, dp(200), dp(48), 14));

        if (!itemDone) {
            TextView doneBtn = Ui.pill(this, "기록하고 완료 체크", false);
            doneBtn.setTextSize(15);
            doneBtn.setTextColor(color);
            doneBtn.setOnClickListener(v -> saveAndFinish(true));
            body.addView(doneBtn, Ui.topMargin(this, dp(200), dp(48), 10));
        }

        root.addView(body, new LinearLayout.LayoutParams(Ui.MATCH, 0, 1f));
        setContentView(root);
        showTime();
    }

    private int dp(float v) {
        return Ui.dp(this, v);
    }

    private long elapsed() {
        return accumulated + (running ? SystemClock.elapsedRealtime() - startedAt : 0);
    }

    private void showTime() {
        long s = elapsed() / 1000;
        long h = s / 3600, m = (s % 3600) / 60, sec = s % 60;
        clock.setText(h > 0
                ? String.format(Locale.US, "%d:%02d:%02d", h, m, sec)
                : String.format(Locale.US, "%02d:%02d", m, sec));
    }

    private void toggleRun() {
        if (running) {
            accumulated = elapsed();
            running = false;
            startBtn.setText("계속");
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            startedAt = SystemClock.elapsedRealtime();
            running = true;
            startBtn.setText("일시정지");
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            clock.post(tick);
        }
        showTime();
    }

    private void record() {
        if (saved) return;
        saved = true;
        int sec = (int) (elapsed() / 1000);
        running = false;
        if (sec > 0) Store.get(this).addSpent(key, sec);
    }

    private void saveAndFinish(boolean check) {
        int sec = (int) (elapsed() / 1000);
        record();
        if (check && !itemDone) Store.get(this).toggle(key);
        if (sec > 0) Toast.makeText(this, ItemSheet.duration(sec) + " 기록했어요", Toast.LENGTH_SHORT).show();
        finish();
    }

    @Override
    public void onBackPressed() {
        saveAndFinish(false);
    }

    @Override
    protected void onDestroy() {
        if (key != null) record();
        super.onDestroy();
    }
}
