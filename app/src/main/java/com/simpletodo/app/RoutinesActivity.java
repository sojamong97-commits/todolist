package com.simpletodo.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.time.LocalDate;

/** 루틴 관리: 목록 */
public class RoutinesActivity extends Activity {
    private Store store;
    private LinearLayout body;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = Store.get(this);
        LinearLayout root = Ui.screen(this);
        root.addView(Ui.topBar(this, "루틴 관리", "추가",
                () -> startActivity(new Intent(this, RoutineEditActivity.class))));
        ScrollView sv = new ScrollView(this);
        body = Ui.vbox(this);
        int p = Ui.dp(this, 20);
        body.setPadding(p, Ui.dp(this, 8), p, p);
        sv.addView(body, new ScrollView.LayoutParams(Ui.MATCH, Ui.WRAP));
        root.addView(sv, new LinearLayout.LayoutParams(Ui.MATCH, 0, 1f));
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        body.removeAllViews();
        if (store.routines.isEmpty()) {
            TextView t = Ui.text(this, "아직 루틴이 없어요.\n오른쪽 위 '추가'를 눌러 만들어 보세요.", 14, false, Ui.GRAY);
            t.setGravity(Gravity.CENTER);
            t.setLineSpacing(0, 1.3f);
            body.addView(t, Ui.topMargin(this, Ui.MATCH, Ui.WRAP, 80));
            return;
        }
        for (Store.Routine r : store.routines) {
            LinearLayout card = Ui.vbox(this);
            card.setBackground(Ui.shape(Ui.LIGHT, Ui.dp(this, 20), 0, 0));
            int p = Ui.dp(this, 16);
            card.setPadding(Ui.dp(this, 18), p, p, p);

            card.addView(Ui.text(this, r.title, 16, true, Ui.BLACK));

            StringBuilder sb = new StringBuilder(Fmt.repeat(r.days));
            if (!r.time.isEmpty()) sb.append(" · ").append(r.time);
            Store.Category c = store.category(r.catId);
            if (c != null) sb.append(" · ").append(c.name);
            if (r.manual) sb.append(" · 수동 추가");
            TextView sub = Ui.text(this, sb, 13, false, Ui.GRAY);
            card.addView(sub, Ui.topMargin(this, Ui.WRAP, Ui.WRAP, 4));

            String range = dateText(r.start) + " ~ " + (r.end.isEmpty() ? "종료 없음" : dateText(r.end));
            card.addView(Ui.text(this, range, 12, false, Ui.MUTED), Ui.topMargin(this, Ui.WRAP, Ui.WRAP, 2));

            final long id = r.id;
            card.setOnClickListener(v -> {
                Intent i = new Intent(this, RoutineEditActivity.class);
                i.putExtra("id", id);
                startActivity(i);
            });
            Ui.ripple(card);
            LinearLayout.LayoutParams l = Ui.lp(Ui.MATCH, Ui.WRAP);
            l.bottomMargin = Ui.dp(this, 10);
            body.addView(card, l);
        }
    }

    private static String dateText(String iso) {
        if (iso == null || iso.isEmpty()) return "-";
        try {
            return Fmt.dotted(LocalDate.parse(iso));
        } catch (Exception e) {
            return iso;
        }
    }
}
