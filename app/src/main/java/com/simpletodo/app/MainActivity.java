package com.simpletodo.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** 홈: 주간 날짜 줄 + 카테고리별 할 일 */
public class MainActivity extends Activity {
    private static final int REQ_MONTH = 1;

    private Store store;
    private LocalDate selected;
    private LinearLayout content;
    private long addingCat = -1;
    private String draft = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = Store.get(this);
        selected = LocalDate.now();

        LinearLayout root = Ui.screen(this);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        content = Ui.vbox(this);
        content.setPadding(dp(20), dp(10), dp(20), dp(48));
        scroll.addView(content, new ScrollView.LayoutParams(Ui.MATCH, Ui.WRAP));
        root.addView(scroll, new LinearLayout.LayoutParams(Ui.MATCH, 0, 1f));
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        selected = LocalDate.now();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_MONTH && resultCode == RESULT_OK && data != null) {
            String d = data.getStringExtra("date");
            if (d != null) selected = LocalDate.parse(d);
        }
    }

    @Override
    public void onBackPressed() {
        if (addingCat != -1) {
            closeInput();
            return;
        }
        super.onBackPressed();
    }

    private int dp(float v) {
        return Ui.dp(this, v);
    }

    // ---------------- 화면 그리기 ----------------

    private void render() {
        content.removeAllViews();
        LocalDate today = LocalDate.now();
        buildHeader(today);
        buildWeekBar();
        buildWeekStrip(today);
        List<Store.Item> items = store.itemsFor(selected);
        for (Store.Category c : new ArrayList<>(store.categories)) buildSection(c, items);
    }

    private void buildHeader(LocalDate today) {
        LinearLayout row = Ui.hbox(this);
        LinearLayout titles = Ui.vbox(this);
        titles.addView(Ui.text(this, Fmt.monthDay(selected), 26, true, Ui.BLACK));
        StringBuilder sub = new StringBuilder(Fmt.weekdayLong(selected));
        if (selected.equals(today)) sub.append(" · 오늘");
        Store.Dday dd = store.nextDday(today);
        if (dd != null) {
            try {
                sub.append("   ").append(Fmt.dday(LocalDate.parse(dd.date), today)).append(' ').append(dd.title);
            } catch (Exception ignored) {
            }
        }
        TextView s = Ui.text(this, sub, 13, false, Ui.GRAY);
        s.setPadding(0, dp(2), 0, 0);
        titles.addView(s);
        titles.setOnClickListener(v -> {
            selected = LocalDate.now();
            render();
        });
        row.addView(titles, Ui.weight(1));

        ImageView menu = Ui.icon(this, R.drawable.ic_menu, 44, 24);
        menu.setContentDescription("메뉴");
        menu.setOnClickListener(v -> showMenu());
        row.addView(menu);
        content.addView(row, Ui.lp(Ui.MATCH, Ui.WRAP));
    }

    private void buildWeekBar() {
        LinearLayout row = Ui.hbox(this);
        row.addView(Ui.text(this, Fmt.weekTitle(selected), 17, true, Ui.BLACK), Ui.weight(1));

        TextView month = Ui.pill(this, "월간", false);
        month.setOnClickListener(v -> {
            Intent i = new Intent(this, MonthActivity.class);
            i.putExtra("date", selected.toString());
            startActivityForResult(i, REQ_MONTH);
        });
        row.addView(month, Ui.lp(Ui.WRAP, dp(40)));

        ImageView prev = Ui.circleIcon(this, R.drawable.ic_left, "이전 주");
        prev.setOnClickListener(v -> {
            selected = selected.minusWeeks(1);
            render();
        });
        LinearLayout.LayoutParams pl = Ui.lp(dp(40), dp(40));
        pl.leftMargin = dp(6);
        row.addView(prev, pl);

        ImageView next = Ui.circleIcon(this, R.drawable.ic_right, "다음 주");
        next.setOnClickListener(v -> {
            selected = selected.plusWeeks(1);
            render();
        });
        LinearLayout.LayoutParams nl = Ui.lp(dp(40), dp(40));
        nl.leftMargin = dp(6);
        row.addView(next, nl);

        content.addView(row, Ui.topMargin(this, Ui.MATCH, Ui.WRAP, 20));
    }

    private void buildWeekStrip(LocalDate today) {
        LinearLayout row = Ui.hbox(this);
        LocalDate monday = selected.with(DayOfWeek.MONDAY);
        for (int i = 0; i < 7; i++) {
            final LocalDate day = monday.plusDays(i);
            LinearLayout col = Ui.vbox(this);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            col.setPadding(0, dp(4), 0, dp(4));

            col.addView(Ui.text(this, Fmt.weekdayShort(i), 12, false, Ui.GRAY));

            FillBox box = new FillBox(this);
            int[] c = store.counts(day);
            box.set(c[0], c[1], day.isBefore(today));
            col.addView(box, Ui.topMargin(this, dp(30), dp(30), 6));

            TextView num = Ui.text(this, String.valueOf(day.getDayOfMonth()), 14, false, Ui.BLACK);
            num.setGravity(Gravity.CENTER);
            if (day.equals(selected)) {
                num.setBackground(Ui.shape(Ui.BLACK, dp(14), 0, 0));
                num.setTextColor(Ui.WHITE);
                num.setTypeface(Typeface.DEFAULT_BOLD);
            } else if (day.equals(today)) {
                num.setBackground(Ui.shape(Ui.WHITE, dp(14), dp(1.5f), Ui.BLACK));
                num.setTypeface(Typeface.DEFAULT_BOLD);
            }
            col.addView(num, Ui.topMargin(this, dp(28), dp(28), 6));

            col.setContentDescription(Fmt.monthDay(day) + ", " + c[1] + "개 중 " + c[0] + "개 완료");
            col.setOnClickListener(v -> {
                selected = day;
                addingCat = -1;
                render();
            });
            Ui.ripple(col);
            row.addView(col, Ui.weight(1));
        }
        content.addView(row, Ui.topMargin(this, Ui.MATCH, Ui.WRAP, 10));
    }

    private void buildSection(Store.Category cat, List<Store.Item> all) {
        LinearLayout sec = Ui.vbox(this);

        LinearLayout chip = Ui.hbox(this);
        chip.setBackground(Ui.shape(Ui.LIGHT, dp(22), 0, 0));
        chip.setPadding(dp(16), 0, dp(6), 0);
        chip.addView(Ui.text(this, cat.name, 15, true, Ui.BLACK));
        ImageView plus = new ImageView(this);
        plus.setImageResource(R.drawable.ic_plus);
        plus.setBackground(Ui.shape(Ui.WHITE, dp(16), 0, 0));
        int pp = dp(7);
        plus.setPadding(pp, pp, pp, pp);
        LinearLayout.LayoutParams pl = Ui.lp(dp(32), dp(32));
        pl.leftMargin = dp(10);
        chip.addView(plus, pl);
        chip.setContentDescription(cat.name + "에 할 일 추가");
        chip.setOnClickListener(v -> openInput(cat.id));
        Ui.ripple(chip);
        sec.addView(chip, Ui.lp(Ui.WRAP, dp(44)));

        LinearLayout list = Ui.vbox(this);
        for (Store.Item it : all) if (it.catId == cat.id) list.addView(itemRow(it));
        for (Store.Routine r : store.manualSuggestions(selected, cat.id)) list.addView(suggestionRow(r));
        if (addingCat == cat.id) list.addView(inputRow(cat.id));
        sec.addView(list, Ui.topMargin(this, Ui.MATCH, Ui.WRAP, 4));

        content.addView(sec, Ui.topMargin(this, Ui.MATCH, Ui.WRAP, 20));
    }

    private View itemRow(Store.Item it) {
        LinearLayout row = Ui.hbox(this);
        row.setMinimumHeight(dp(44));

        ImageView box = new ImageView(this);
        box.setImageResource(it.done ? R.drawable.ic_box_done : R.drawable.ic_box_empty);
        int bp = dp(11);
        box.setPadding(bp, bp, bp, bp);
        box.setContentDescription(it.title + (it.done ? " 완료됨" : " 완료 표시"));
        box.setOnClickListener(v -> toggle(it));
        Ui.rippleBorderless(box);
        row.addView(box, Ui.lp(dp(44), dp(44)));

        TextView title = Ui.text(this, it.title, 15, false, it.done ? Ui.MUTED : Ui.BLACK);
        if (it.done) title.setPaintFlags(title.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        row.addView(title, Ui.weight(1));

        if (it.time != null && !it.time.isEmpty()) {
            TextView tm = Ui.text(this, it.time, 12, false, Ui.GRAY);
            tm.setPadding(dp(8), 0, 0, 0);
            row.addView(tm);
        }
        if (it.routine) {
            ImageView rp = new ImageView(this);
            rp.setImageResource(R.drawable.ic_repeat);
            rp.setContentDescription("루틴");
            LinearLayout.LayoutParams rl = Ui.lp(dp(14), dp(14));
            rl.leftMargin = dp(8);
            row.addView(rp, rl);
        }
        row.setPadding(0, 0, dp(4), 0);
        row.setOnClickListener(v -> itemOptions(it));
        row.setOnLongClickListener(v -> {
            itemOptions(it);
            return true;
        });
        Ui.ripple(row);
        return row;
    }

    private View suggestionRow(Store.Routine r) {
        LinearLayout row = Ui.hbox(this);
        row.setMinimumHeight(dp(44));
        ImageView box = new ImageView(this);
        box.setImageResource(R.drawable.ic_box_dashed);
        int bp = dp(11);
        box.setPadding(bp, bp, bp, bp);
        row.addView(box, Ui.lp(dp(44), dp(44)));
        row.addView(Ui.text(this, r.title, 15, false, Ui.MUTED), Ui.weight(1));
        row.addView(Ui.text(this, "탭해서 추가", 12, false, Ui.MUTED));
        row.setPadding(0, 0, dp(4), 0);
        row.setContentDescription(r.title + " 오늘 할 일로 추가");
        row.setOnClickListener(v -> {
            store.addManualRoutine(r.id, selected);
            render();
        });
        Ui.ripple(row);
        return row;
    }

    private View inputRow(long catId) {
        LinearLayout row = Ui.hbox(this);
        row.setMinimumHeight(dp(48));
        ImageView box = new ImageView(this);
        box.setImageResource(R.drawable.ic_box_dashed);
        int bp = dp(11);
        box.setPadding(bp, bp, bp, bp);
        row.addView(box, Ui.lp(dp(44), dp(44)));

        EditText et = Ui.input(this, "할 일 입력", 15);
        et.setSingleLine(true);
        et.setImeOptions(EditorInfo.IME_ACTION_DONE);
        et.setText(draft);
        et.setSelection(draft.length());
        et.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { draft = s.toString(); }
        });
        et.setOnEditorActionListener((v, actionId, ev) -> {
            if (ev != null && ev.getAction() != KeyEvent.ACTION_DOWN) return true;
            String s = et.getText().toString().trim();
            if (s.isEmpty()) {
                closeInput();
                return true;
            }
            store.addTodo(catId, s, selected);
            draft = "";
            render();
            return true;
        });
        row.addView(et, Ui.weight(1));
        et.post(() -> {
            et.requestFocus();
            InputMethodManager imm = getSystemService(InputMethodManager.class);
            if (imm != null) imm.showSoftInput(et, InputMethodManager.SHOW_IMPLICIT);
        });
        return row;
    }

    // ---------------- 동작 ----------------

    private void toggle(Store.Item it) {
        if (addingCat != -1) hideKeyboard();
        addingCat = -1;
        store.toggle(it.key);
        render();
    }

    private void openInput(long catId) {
        if (addingCat != catId) draft = "";
        addingCat = catId;
        render();
    }

    private void closeInput() {
        addingCat = -1;
        draft = "";
        hideKeyboard();
        render();
    }

    private void hideKeyboard() {
        InputMethodManager imm = getSystemService(InputMethodManager.class);
        if (imm != null) imm.hideSoftInputFromWindow(content.getWindowToken(), 0);
    }

    private void showMenu() {
        Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = Ui.vbox(this);
        box.setBackground(Ui.shape(Ui.WHITE, dp(26), 0, 0));
        box.setPadding(dp(12), dp(12), dp(12), dp(4));
        String[] labels = {"카테고리 관리", "루틴 관리", "디데이 관리"};
        Class<?>[] targets = {CategoriesActivity.class, RoutinesActivity.class, DdayActivity.class};
        for (int i = 0; i < labels.length; i++) {
            final Class<?> target = targets[i];
            TextView b = Ui.text(this, labels[i], 16, false, Ui.BLACK);
            b.setGravity(Gravity.CENTER);
            b.setBackground(Ui.shape(Ui.LIGHT, dp(26), 0, 0));
            Ui.ripple(b);
            b.setOnClickListener(v -> {
                d.dismiss();
                startActivity(new Intent(this, target));
            });
            LinearLayout.LayoutParams l = Ui.lp(Ui.MATCH, dp(52));
            l.bottomMargin = dp(8);
            box.addView(b, l);
        }
        d.setContentView(box);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setGravity(Gravity.TOP | Gravity.END);
            WindowManager.LayoutParams a = w.getAttributes();
            a.x = dp(14);
            a.y = dp(64);
            w.setAttributes(a);
            w.setDimAmount(0.35f);
        }
        d.show();
        if (w != null) w.setLayout(dp(240), Ui.WRAP);
    }

    private void itemOptions(Store.Item it) {
        List<String> labels = new ArrayList<>();
        List<Runnable> acts = new ArrayList<>();
        if (it.routine) {
            labels.add("루틴 수정");
            acts.add(() -> {
                Intent i = new Intent(this, RoutineEditActivity.class);
                i.putExtra("id", it.refId);
                startActivity(i);
            });
            labels.add("이 날만 건너뛰기");
            acts.add(() -> {
                store.skipRoutine(it.refId, selected);
                render();
            });
        } else {
            Store.Todo t = store.todo(it.refId);
            if (t == null) return;
            labels.add("이름 수정");
            acts.add(() -> editTitle(t));
            labels.add(t.time.isEmpty() ? "시간 설정" : "시간 변경");
            acts.add(() -> pickTime(t));
            if (!t.time.isEmpty()) {
                labels.add("시간 지우기");
                acts.add(() -> {
                    t.time = "";
                    store.save();
                    render();
                });
            }
            labels.add("내일로 미루기");
            acts.add(() -> {
                t.date = LocalDate.parse(t.date).plusDays(1).toString();
                t.done = false;
                store.save();
                render();
            });
            labels.add("삭제");
            acts.add(() -> new AlertDialog.Builder(this)
                    .setMessage("'" + t.title + "'을(를) 삭제할까요?")
                    .setPositiveButton("삭제", (dlg, w) -> {
                        store.deleteTodo(t.id);
                        render();
                    })
                    .setNegativeButton("취소", null)
                    .show());
        }
        new AlertDialog.Builder(this)
                .setTitle(it.title)
                .setItems(labels.toArray(new String[0]), (dlg, w) -> acts.get(w).run())
                .show();
    }

    private void editTitle(Store.Todo t) {
        EditText et = Ui.input(this, "할 일", 16);
        et.setText(t.title);
        et.setSelection(t.title.length());
        FrameLayout wrap = new FrameLayout(this);
        wrap.setPadding(dp(22), dp(8), dp(22), 0);
        wrap.addView(et);
        new AlertDialog.Builder(this)
                .setTitle("할 일 수정")
                .setView(wrap)
                .setPositiveButton("확인", (d, w) -> {
                    String s = et.getText().toString().trim();
                    if (!s.isEmpty()) {
                        t.title = s;
                        store.save();
                        render();
                    }
                })
                .setNegativeButton("취소", null)
                .show();
    }

    private void pickTime(Store.Todo t) {
        int h = 9, m = 0;
        if (!t.time.isEmpty()) {
            try {
                h = Integer.parseInt(t.time.substring(0, 2));
                m = Integer.parseInt(t.time.substring(3, 5));
            } catch (Exception ignored) {
            }
        }
        new TimePickerDialog(this, (tp, hh, mm) -> {
            t.time = Fmt.time(hh, mm);
            store.save();
            render();
        }, h, m, true).show();
    }
}
