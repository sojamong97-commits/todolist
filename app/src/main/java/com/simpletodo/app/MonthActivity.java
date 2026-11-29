package com.simpletodo.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.time.LocalDate;

/** 월간 보기: 날짜마다 달성률 칸 */
public class MonthActivity extends Activity {
    private Store store;
    private LocalDate month;
    private LocalDate selected;
    private LinearLayout body;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = Store.get(this);
        String d = getIntent().getStringExtra("date");
        selected = d != null ? LocalDate.parse(d) : LocalDate.now();
        month = selected.withDayOfMonth(1);

        LinearLayout root = Ui.screen(this);
        root.addView(Ui.topBar(this, "월간", "오늘", () -> pick(LocalDate.now())));
        ScrollView sv = new ScrollView(this);
        body = Ui.vbox(this);
        body.setPadding(dp(20), dp(4), dp(20), dp(32));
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

    private void pick(LocalDate d) {
        Intent r = new Intent();
        r.putExtra("date", d.toString());
        setResult(RESULT_OK, r);
        finish();
    }

    private void render() {
        body.removeAllViews();
        LocalDate today = LocalDate.now();

        // 제목 + 이전/다음 달
        LinearLayout head = Ui.hbox(this);
        head.addView(Ui.text(this, month.getYear() + "년 " + month.getMonthValue() + "월", 22, true, Ui.BLACK), Ui.weight(1));
        ImageView prev = Ui.circleIcon(this, R.drawable.ic_left, "이전 달");
        prev.setOnClickListener(v -> {
            month = month.minusMonths(1);
            render();
        });
        head.addView(prev, Ui.lp(dp(40), dp(40)));
        ImageView next = Ui.circleIcon(this, R.drawable.ic_right, "다음 달");
        next.setOnClickListener(v -> {
            month = month.plusMonths(1);
            render();
        });
        LinearLayout.LayoutParams nl = Ui.lp(dp(40), dp(40));
        nl.leftMargin = dp(6);
        head.addView(next, nl);
        body.addView(head, Ui.lp(Ui.MATCH, Ui.WRAP));

        // 이번 달 통계 (오늘까지)
        int days = month.lengthOfMonth();
        int doneSum = 0, totalSum = 0, perfect = 0;
        int[][] counts = new int[days + 1][];
        for (int i = 1; i <= days; i++) {
            LocalDate d = month.withDayOfMonth(i);
            counts[i] = store.counts(d);
            if (!d.isAfter(today)) {
                doneSum += counts[i][0];
                totalSum += counts[i][1];
                if (counts[i][1] > 0 && counts[i][0] == counts[i][1]) perfect++;
            }
        }
        String stat = totalSum == 0
                ? "아직 기록이 없어요"
                : "완료율 " + Math.round(doneSum * 100f / totalSum) + "% · 모두 끝낸 날 " + perfect + "일";
        TextView st = Ui.text(this, stat, 13, false, Ui.GRAY);
        body.addView(st, Ui.topMargin(this, Ui.MATCH, Ui.WRAP, 4));

        // 요일 머리
        LinearLayout wk = Ui.hbox(this);
        for (int i = 0; i < 7; i++) {
            TextView t = Ui.text(this, Fmt.weekdayShort(i), 12, false, Ui.GRAY);
            t.setGravity(Gravity.CENTER);
            wk.addView(t, Ui.weight(1));
        }
        body.addView(wk, Ui.topMargin(this, Ui.MATCH, Ui.WRAP, 20));

        // 날짜 칸
        int offset = month.getDayOfWeek().getValue() - 1;
        int rows = (int) Math.ceil((offset + days) / 7.0);
        for (int r = 0; r < rows; r++) {
            LinearLayout row = Ui.hbox(this);
            for (int c = 0; c < 7; c++) {
                int dayNum = r * 7 + c - offset + 1;
                if (dayNum < 1 || dayNum > days) {
                    row.addView(new View(this), new LinearLayout.LayoutParams(0, dp(62), 1f));
                    continue;
                }
                final LocalDate d = month.withDayOfMonth(dayNum);
                LinearLayout cell = Ui.vbox(this);
                cell.setGravity(Gravity.CENTER);
                FillBox box = new FillBox(this);
                box.set(counts[dayNum][0], counts[dayNum][1], d.isBefore(today));
                cell.addView(box, Ui.lp(dp(28), dp(28)));
                TextView num = Ui.text(this, String.valueOf(dayNum), 12, false, Ui.BLACK);
                num.setGravity(Gravity.CENTER);
                if (d.equals(today)) {
                    num.setBackground(Ui.shape(Ui.BLACK, dp(11), 0, 0));
                    num.setTextColor(Ui.WHITE);
                    num.setTypeface(Typeface.DEFAULT_BOLD);
                } else if (d.equals(selected)) {
                    num.setBackground(Ui.shape(Ui.WHITE, dp(11), dp(1.5f), Ui.BLACK));
                }
                cell.addView(num, Ui.topMargin(this, dp(22), dp(22), 4));
                cell.setContentDescription(Fmt.monthDay(d) + ", " + counts[dayNum][1] + "개 중 " + counts[dayNum][0] + "개 완료");
                cell.setOnClickListener(v -> pick(d));
                Ui.ripple(cell);
                row.addView(cell, new LinearLayout.LayoutParams(0, dp(62), 1f));
            }
            body.addView(row, Ui.topMargin(this, Ui.MATCH, Ui.WRAP, 4));
        }

        TextView hint = Ui.text(this, "날짜를 누르면 그날 할 일로 이동해요", 12, false, Ui.MUTED);
        body.addView(hint, Ui.topMargin(this, Ui.MATCH, Ui.WRAP, 16));
    }
}
