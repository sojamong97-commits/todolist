package com.simpletodo.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Collections;

/** 카테고리 관리: 이름, 색상, 순서, 삭제 */
public class CategoriesActivity extends Activity {
    private Store store;
    private LinearLayout body;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = Store.get(this);
        LinearLayout root = Ui.screen(this);
        root.addView(Ui.topBar(this, "카테고리 관리", null, null));
        ScrollView sv = new ScrollView(this);
        body = Ui.vbox(this);
        int p = dp(20);
        body.setPadding(p, dp(4), p, p);
        sv.addView(body, new ScrollView.LayoutParams(Ui.MATCH, Ui.WRAP));
        root.addView(sv, new LinearLayout.LayoutParams(Ui.MATCH, 0, 1f));
        setContentView(root);
        render();
    }

    private int dp(float v) {
        return Ui.dp(this, v);
    }

    private void render() {
        body.removeAllViews();
        body.addView(Ui.text(this, "카테고리를 탭하여 이름, 색상, 순서를 바꾸거나 삭제할 수 있습니다.", 13, false, Ui.GRAY),
                Ui.lp(Ui.MATCH, Ui.WRAP));

        for (Store.Category c : store.categories) {
            LinearLayout row = Ui.hbox(this);
            row.setBackground(Ui.shape(Ui.LIGHT, dp(22), 0, 0));
            row.setPadding(dp(18), 0, dp(14), 0);
            View dot = new View(this);
            dot.setBackground(Ui.shape(c.color, dp(6), 0, 0));
            row.addView(dot, Ui.lp(dp(12), dp(12)));
            TextView name = Ui.text(this, c.name, 15, true, c.color);
            LinearLayout.LayoutParams nl = Ui.weight(1);
            nl.leftMargin = dp(10);
            row.addView(name, nl);
            ImageView chev = new ImageView(this);
            chev.setImageResource(R.drawable.ic_right);
            chev.setAlpha(0.45f);
            row.addView(chev, Ui.lp(dp(16), dp(16)));
            row.setContentDescription(c.name + " 카테고리 설정");
            row.setOnClickListener(v -> options(c));
            Ui.ripple(row);
            body.addView(row, Ui.topMargin(this, Ui.MATCH, dp(48), 10));
        }

        TextView add = Ui.text(this, "+ 카테고리 추가", 15, true, Ui.BLACK);
        add.setGravity(Gravity.CENTER);
        add.setBackground(Ui.shape(Ui.WHITE, dp(22), dp(1.5f), 0xFFD6D6D6));
        add.setOnClickListener(v -> nameDialog(null));
        Ui.ripple(add);
        body.addView(add, Ui.topMargin(this, Ui.MATCH, dp(48), 16));
    }

    private void options(Store.Category c) {
        String[] opts = {"이름 바꾸기", "색상 바꾸기", "위로 올리기", "아래로 내리기", "삭제"};
        new AlertDialog.Builder(this)
                .setTitle(c.name)
                .setItems(opts, (d, w) -> {
                    int idx = store.categories.indexOf(c);
                    if (w == 0) {
                        nameDialog(c);
                    } else if (w == 1) {
                        ColorDialog.show(this, c.name, c.color, color -> {
                            c.color = color;
                            store.save();
                            render();
                        });
                    } else if (w == 2 && idx > 0) {
                        Collections.swap(store.categories, idx, idx - 1);
                        store.save();
                        render();
                    } else if (w == 3 && idx >= 0 && idx < store.categories.size() - 1) {
                        Collections.swap(store.categories, idx, idx + 1);
                        store.save();
                        render();
                    } else if (w == 4) {
                        confirmDelete(c);
                    }
                })
                .show();
    }

    private void confirmDelete(Store.Category c) {
        if (store.categories.size() <= 1) {
            Toast.makeText(this, "카테고리는 하나 이상 있어야 해요", Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setMessage("'" + c.name + "' 카테고리와 안에 있는 할 일, 루틴이 모두 삭제돼요.")
                .setPositiveButton("삭제", (d, w) -> {
                    store.deleteCategory(c.id);
                    render();
                })
                .setNegativeButton("취소", null)
                .show();
    }

    private void nameDialog(Store.Category existing) {
        EditText et = Ui.input(this, "카테고리 이름", 16);
        et.setSingleLine(true);
        if (existing != null) {
            et.setText(existing.name);
            et.setSelection(existing.name.length());
        }
        FrameLayout wrap = new FrameLayout(this);
        wrap.setPadding(dp(22), dp(8), dp(22), 0);
        wrap.addView(et);
        new AlertDialog.Builder(this)
                .setTitle(existing == null ? "카테고리 추가" : "이름 바꾸기")
                .setView(wrap)
                .setPositiveButton("확인", (d, w) -> {
                    String s = et.getText().toString().trim();
                    if (s.isEmpty()) return;
                    if (existing == null) {
                        Store.Category c = new Store.Category();
                        c.id = store.newId();
                        c.name = s;
                        c.color = store.nextColor();
                        store.categories.add(c);
                    } else {
                        existing.name = s;
                    }
                    store.save();
                    render();
                })
                .setNegativeButton("취소", null)
                .show();
    }
}
