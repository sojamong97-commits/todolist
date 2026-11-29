package com.simpletodo.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.time.LocalDate;

/** 루틴 관리: 카테고리별로 묶어서 보여주고, 카테고리의 + 로 추가 */
public class RoutinesActivity extends Activity {
    private static final int RED = 0xFFC0392B;

    private Store store;
    private LinearLayout body;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = Store.get(this);
        LinearLayout root = Ui.screen(this);
        root.addView(Ui.topBar(this, "루틴 관리", null, null));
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
        body.addView(Ui.text(this, "카테고리를 탭하여 루틴을 추가하고, 루틴을 탭하면 수정하거나 삭제할 수 있습니다.", 13, false, Ui.GRAY),
                Ui.lp(Ui.MATCH, Ui.WRAP));

        LocalDate today = LocalDate.now();
        for (Store.Category c : store.categories) {
            // 카테고리 줄
            LinearLayout head = Ui.hbox(this);
            head.setBackground(Ui.shape(Ui.LIGHT, dp(22), 0, 0));
            head.setPadding(dp(18), 0, dp(12), 0);
            head.addView(Ui.text(this, c.name, 15, true, c.color), Ui.weight(1));
            ImageView plus = new ImageView(this);
            plus.setImageResource(R.drawable.ic_plus);
            head.addView(plus, Ui.lp(dp(18), dp(18)));
            final long catId = c.id;
            head.setContentDescription(c.name + "에 루틴 추가");
            head.setOnClickListener(v -> {
                Intent i = new Intent(this, RoutineEditActivity.class);
                i.putExtra("catId", catId);
                startActivity(i);
            });
            Ui.ripple(head);
            body.addView(head, Ui.topMargin(this, Ui.MATCH, dp(48), 14));

            // 그 카테고리의 루틴들
            for (Store.Routine r : store.routines) {
                if (r.catId != c.id) continue;
                LinearLayout row = Ui.hbox(this);
                row.setPadding(dp(14), dp(10), dp(8), dp(10));
                LinearLayout texts = Ui.vbox(this);

                LinearLayout line1 = Ui.hbox(this);
                String status = status(r, today);
                if (!status.isEmpty()) {
                    line1.addView(Ui.text(this, status, 14, false, status.equals("시작 전") ? RED : Ui.MUTED));
                    TextView bar = Ui.text(this, " | ", 14, false, Ui.MUTED);
                    line1.addView(bar);
                }
                TextView title = Ui.text(this, r.title, 15, true, Ui.BLACK);
                title.setSingleLine(true);
                line1.addView(title);
                texts.addView(line1);

                StringBuilder sb = new StringBuilder();
                sb.append(dateText(r.start)).append(" ~ ")
                        .append(r.end.isEmpty() ? "종료 없음" : dateText(r.end))
                        .append(" / ").append(Fmt.repeat(r.days));
                if (!r.time.isEmpty()) sb.append(" / ").append(r.time);
                if (r.manual) sb.append(" / 수동");
                texts.addView(Ui.text(this, sb, 12, false, Ui.GRAY), Ui.topMargin(this, Ui.WRAP, Ui.WRAP, 3));
                row.addView(texts, Ui.weight(1));

                ImageView chev = new ImageView(this);
                chev.setImageResource(R.drawable.ic_right);
                chev.setAlpha(0.4f);
                row.addView(chev, Ui.lp(dp(16), dp(16)));

                final long id = r.id;
                row.setOnClickListener(v -> {
                    Intent i = new Intent(this, RoutineEditActivity.class);
                    i.putExtra("id", id);
                    startActivity(i);
                });
                Ui.ripple(row);
                body.addView(row, Ui.topMargin(this, Ui.MATCH, Ui.WRAP, 2));
            }
        }
    }

    private static String status(Store.Routine r, LocalDate today) {
        String t = today.toString();
        if (!r.start.isEmpty() && r.start.compareTo(t) > 0) return "시작 전";
        if (!r.end.isEmpty() && r.end.compareTo(t) < 0) return "종료";
        return "";
    }

    private static String dateText(String iso) {
        if (iso == null || iso.isEmpty()) return "-";
        try {
            return Fmt.dotted(LocalDate.parse(iso)).replaceAll("\\.$", "");
        } catch (Exception e) {
            return iso;
        }
    }
}
