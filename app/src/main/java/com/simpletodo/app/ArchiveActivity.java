package com.simpletodo.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.time.LocalDate;

/** 보관함: 날짜 없이 모아 둔 할 일 */
public class ArchiveActivity extends Activity {
    private Store store;
    private LinearLayout body;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = Store.get(this);
        LinearLayout root = Ui.screen(this);
        root.addView(Ui.topBar(this, "보관함", null, null));
        ScrollView sv = new ScrollView(this);
        body = Ui.vbox(this);
        body.setPadding(dp(20), dp(4), dp(20), dp(24));
        sv.addView(body, new ScrollView.LayoutParams(Ui.MATCH, Ui.WRAP));
        root.addView(sv, new LinearLayout.LayoutParams(Ui.MATCH, 0, 1f));
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private int dp(float v) {
        return Ui.dp(this, v);
    }

    private void render() {
        body.removeAllViews();
        if (store.archived().isEmpty()) {
            TextView t = Ui.text(this, "보관함이 비어 있어요.\n할 일을 누르고 '보관함으로 이동'을 고르면 날짜 없이 여기에 모여요.", 13, false, Ui.GRAY);
            t.setGravity(Gravity.CENTER);
            t.setLineSpacing(0, 1.3f);
            body.addView(t, Ui.topMargin(this, Ui.MATCH, Ui.WRAP, 160));
            return;
        }
        body.addView(Ui.text(this, "할 일을 누르면 원하는 날로 다시 옮길 수 있어요.", 13, false, Ui.GRAY), Ui.lp(Ui.MATCH, Ui.WRAP));
        for (Store.Category c : store.categories) {
            boolean header = false;
            for (Store.Todo t : store.archived()) {
                if (t.catId != c.id) continue;
                if (!header) {
                    header = true;
                    TextView h = Ui.text(this, c.name, 14, true, c.color);
                    body.addView(h, Ui.topMargin(this, Ui.WRAP, Ui.WRAP, 18));
                }
                LinearLayout row = Ui.hbox(this);
                row.setMinimumHeight(dp(48));
                View dot = new View(this);
                dot.setBackground(Ui.shape(FillBox.EMPTY, dp(6), 0, 0));
                row.addView(dot, Ui.lp(dp(20), dp(20)));
                TextView title = Ui.text(this, t.title, 15, false, Ui.BLACK);
                title.setPadding(dp(12), 0, 0, 0);
                row.addView(title, Ui.weight(1));
                row.setOnClickListener(v -> options(t));
                Ui.ripple(row);
                body.addView(row, Ui.lp(Ui.MATCH, Ui.WRAP));
            }
        }
    }

    private void options(Store.Todo t) {
        String[] opts = {"오늘 하기", "다른 날 하기", "삭제"};
        new AlertDialog.Builder(this)
                .setTitle(t.title)
                .setItems(opts, (d, w) -> {
                    if (w == 0) {
                        moveTo(t, LocalDate.now());
                    } else if (w == 1) {
                        LocalDate b = LocalDate.now();
                        new DatePickerDialog(this, (p, y, m, day) -> moveTo(t, LocalDate.of(y, m + 1, day)),
                                b.getYear(), b.getMonthValue() - 1, b.getDayOfMonth()).show();
                    } else {
                        store.deleteTodo(t.id);
                        render();
                    }
                })
                .show();
    }

    private void moveTo(Store.Todo t, LocalDate d) {
        t.date = d.toString();
        t.done = false;
        store.save();
        Toast.makeText(this, Fmt.monthDay(d) + "로 옮겼어요", Toast.LENGTH_SHORT).show();
        render();
    }
}
