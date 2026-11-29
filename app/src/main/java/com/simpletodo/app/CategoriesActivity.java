package com.simpletodo.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;

import java.util.Collections;

/** 카테고리 관리 */
public class CategoriesActivity extends Activity {
    private Store store;
    private LinearLayout body;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = Store.get(this);
        LinearLayout root = Ui.screen(this);
        root.addView(Ui.topBar(this, "카테고리 관리", "추가", () -> nameDialog(null)));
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
        LinearLayout g = Ui.group(this);
        for (Store.Category c : store.categories) {
            Ui.groupRow(this, g, c.name, "", v -> options(c));
        }
        body.addView(g, Ui.lp(Ui.MATCH, Ui.WRAP));
        body.addView(Ui.text(this, "카테고리를 누르면 이름 변경, 순서 이동, 삭제를 할 수 있어요", 12, false, Ui.MUTED),
                Ui.topMargin(this, Ui.MATCH, Ui.WRAP, 12));
    }

    private void options(Store.Category c) {
        String[] opts = {"이름 바꾸기", "위로 올리기", "아래로 내리기", "삭제"};
        new AlertDialog.Builder(this)
                .setTitle(c.name)
                .setItems(opts, (d, w) -> {
                    int idx = store.categories.indexOf(c);
                    if (w == 0) {
                        nameDialog(c);
                    } else if (w == 1 && idx > 0) {
                        Collections.swap(store.categories, idx, idx - 1);
                        store.save();
                        render();
                    } else if (w == 2 && idx >= 0 && idx < store.categories.size() - 1) {
                        Collections.swap(store.categories, idx, idx + 1);
                        store.save();
                        render();
                    } else if (w == 3) {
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
        wrap.setPadding(Ui.dp(this, 22), Ui.dp(this, 8), Ui.dp(this, 22), 0);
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
