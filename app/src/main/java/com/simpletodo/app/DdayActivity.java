package com.simpletodo.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 디데이 관리 */
public class DdayActivity extends Activity {
    private Store store;
    private LinearLayout body;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = Store.get(this);
        LinearLayout root = Ui.screen(this);
        root.addView(Ui.topBar(this, "디데이 관리", null, null));
        ScrollView sv = new ScrollView(this);
        body = Ui.vbox(this);
        int p = Ui.dp(this, 20);
        body.setPadding(p, Ui.dp(this, 8), p, p);
        sv.addView(body, new ScrollView.LayoutParams(Ui.MATCH, Ui.WRAP));
        root.addView(sv, new LinearLayout.LayoutParams(Ui.MATCH, 0, 1f));
        setContentView(root);
        render();
    }

    private void render() {
        body.removeAllViews();
        if (store.ddays.isEmpty()) {
            TextView t = Ui.text(this, "디데이를 추가하면 중요한 날까지 남은 날을 셀 수 있습니다.\n오늘 이후 가장 가까운 디데이가 홈에서 보여집니다.", 13, false, Ui.GRAY);
            t.setGravity(Gravity.CENTER);
            t.setLineSpacing(0, 1.3f);
            body.addView(t, Ui.topMargin(this, Ui.MATCH, Ui.WRAP, 160));
            LinearLayout center = Ui.hbox(this);
            center.setGravity(Gravity.CENTER);
            center.addView(addButton(), Ui.lp(Ui.WRAP, Ui.dp(this, 44)));
            body.addView(center, Ui.topMargin(this, Ui.MATCH, Ui.WRAP, 18));
            return;
        }
        LocalDate today = LocalDate.now();
        List<Store.Dday> sorted = new ArrayList<>(store.ddays);
        Collections.sort(sorted, (a, b) -> a.date.compareTo(b.date));
        for (Store.Dday d : sorted) {
            LinearLayout card = Ui.hbox(this);
            card.setBackground(Ui.shape(Ui.LIGHT, Ui.dp(this, 20), 0, 0));
            card.setPadding(Ui.dp(this, 18), Ui.dp(this, 14), Ui.dp(this, 18), Ui.dp(this, 14));
            LinearLayout texts = Ui.vbox(this);
            texts.addView(Ui.text(this, d.title, 16, true, Ui.BLACK));
            String dateText;
            String ddText;
            try {
                LocalDate dt = LocalDate.parse(d.date);
                dateText = Fmt.dotted(dt) + " " + Fmt.weekdayShort(dt);
                ddText = Fmt.dday(dt, today);
            } catch (Exception e) {
                dateText = d.date;
                ddText = "";
            }
            texts.addView(Ui.text(this, dateText, 12, false, Ui.GRAY), Ui.topMargin(this, Ui.WRAP, Ui.WRAP, 2));
            card.addView(texts, Ui.weight(1));
            card.addView(Ui.text(this, ddText, 20, true, Ui.BLACK));
            card.setOnClickListener(v -> options(d));
            Ui.ripple(card);
            LinearLayout.LayoutParams l = Ui.lp(Ui.MATCH, Ui.WRAP);
            l.bottomMargin = Ui.dp(this, 10);
            body.addView(card, l);
        }
        LinearLayout center = Ui.hbox(this);
        center.setGravity(Gravity.CENTER);
        center.addView(addButton(), Ui.lp(Ui.WRAP, Ui.dp(this, 44)));
        body.addView(center, Ui.topMargin(this, Ui.MATCH, Ui.WRAP, 8));
    }

    private TextView addButton() {
        TextView b = Ui.pill(this, "+ 디데이 추가하기", false);
        b.setOnClickListener(v -> edit(null));
        return b;
    }

    private void options(Store.Dday d) {
        new AlertDialog.Builder(this)
                .setTitle(d.title)
                .setItems(new String[]{"수정", "삭제"}, (dlg, w) -> {
                    if (w == 0) {
                        edit(d);
                    } else {
                        store.ddays.remove(d);
                        store.save();
                        render();
                    }
                })
                .show();
    }

    private void edit(Store.Dday existing) {
        EditText et = Ui.input(this, "디데이 이름 (예: 토익 시험)", 16);
        et.setSingleLine(true);
        if (existing != null) {
            et.setText(existing.title);
            et.setSelection(existing.title.length());
        }
        FrameLayout wrap = new FrameLayout(this);
        wrap.setPadding(Ui.dp(this, 22), Ui.dp(this, 8), Ui.dp(this, 22), 0);
        wrap.addView(et);
        new AlertDialog.Builder(this)
                .setTitle(existing == null ? "디데이 추가" : "디데이 수정")
                .setView(wrap)
                .setPositiveButton("날짜 고르기", (dlg, w) -> {
                    String s = et.getText().toString().trim();
                    if (s.isEmpty()) return;
                    pickDate(existing, s);
                })
                .setNegativeButton("취소", null)
                .show();
    }

    private void pickDate(Store.Dday existing, String title) {
        LocalDate base = LocalDate.now().plusDays(7);
        if (existing != null) {
            try {
                base = LocalDate.parse(existing.date);
            } catch (Exception ignored) {
            }
        }
        new DatePickerDialog(this, (picker, y, m, day) -> {
            Store.Dday d = existing;
            if (d == null) {
                d = new Store.Dday();
                d.id = store.newId();
                store.ddays.add(d);
            }
            d.title = title;
            d.date = LocalDate.of(y, m + 1, day).toString();
            store.save();
            render();
        }, base.getYear(), base.getMonthValue() - 1, base.getDayOfMonth()).show();
    }
}
