package com.simpletodo.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.DialogInterface;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.time.LocalDate;

/** 루틴 추가 / 수정 */
public class RoutineEditActivity extends Activity {
    private Store store;
    private Store.Routine editing;

    private EditText nameInput;
    private EditText memoInput;
    private LinearLayout chipRow;
    private LinearLayout dayRow;
    private TextView startValue, endValue, repeatValue, timeValue;
    private Switch manualSwitch;

    private long catId;
    private LocalDate start;
    private LocalDate end;     // null = 종료 없음
    private int days = 127;
    private String time = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = Store.get(this);
        long id = getIntent().getLongExtra("id", -1);
        editing = id >= 0 ? store.routine(id) : null;

        if (editing != null) {
            catId = editing.catId;
            start = parse(editing.start, LocalDate.now());
            end = editing.end.isEmpty() ? null : parse(editing.end, null);
            days = editing.days;
            time = editing.time;
        } else {
            long want = getIntent().getLongExtra("catId", -1);
            catId = store.category(want) != null ? want
                    : (store.categories.isEmpty() ? 0 : store.categories.get(0).id);
            start = LocalDate.now();
            end = start.plusYears(1);
        }

        LinearLayout root = Ui.screen(this);
        root.addView(Ui.topBar(this, "루틴", "확인", this::save));

        ScrollView sv = new ScrollView(this);
        LinearLayout body = Ui.vbox(this);
        body.setPadding(dp(20), dp(4), dp(20), dp(40));
        sv.addView(body, new ScrollView.LayoutParams(Ui.MATCH, Ui.WRAP));
        root.addView(sv, new LinearLayout.LayoutParams(Ui.MATCH, 0, 1f));

        // 이름
        nameInput = Ui.input(this, "루틴 입력", 20);
        nameInput.setSingleLine(true);
        if (editing != null) nameInput.setText(editing.title);
        body.addView(nameInput, Ui.lp(Ui.MATCH, Ui.WRAP));

        // 카테고리
        body.addView(Ui.text(this, "카테고리", 13, false, Ui.GRAY), Ui.topMargin(this, Ui.WRAP, Ui.WRAP, 18));
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        chipRow = Ui.hbox(this);
        hs.addView(chipRow);
        body.addView(hs, Ui.topMargin(this, Ui.MATCH, Ui.WRAP, 8));
        renderChips();

        // 날짜
        LinearLayout g1 = Ui.group(this);
        startValue = Ui.groupRow(this, g1, "시작 날짜", Fmt.dotted(start), v -> pickStart());
        endValue = Ui.groupRow(this, g1, "종료 날짜", end == null ? "없음" : Fmt.dotted(end), v -> pickEnd());
        body.addView(g1, Ui.topMargin(this, Ui.MATCH, Ui.WRAP, 18));

        // 반복
        LinearLayout g2 = Ui.group(this);
        repeatValue = Ui.groupRow(this, g2, "반복", Fmt.repeat(days), null);
        dayRow = Ui.hbox(this);
        dayRow.setPadding(dp(14), 0, dp(14), dp(14));
        g2.addView(dayRow, Ui.lp(Ui.MATCH, Ui.WRAP));
        renderDays();
        body.addView(g2, Ui.topMargin(this, Ui.MATCH, Ui.WRAP, 10));

        // 시간
        LinearLayout g3 = Ui.group(this);
        timeValue = Ui.groupRow(this, g3, "시간", time.isEmpty() ? "없음" : time, v -> pickTime());
        body.addView(g3, Ui.topMargin(this, Ui.MATCH, Ui.WRAP, 10));

        // 메모
        memoInput = Ui.input(this, "메모", 15);
        memoInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        memoInput.setSingleLine(false);
        memoInput.setMinLines(3);
        memoInput.setGravity(Gravity.TOP | Gravity.START);
        memoInput.setBackground(Ui.shape(Ui.LIGHT, dp(20), 0, 0));
        memoInput.setPadding(dp(18), dp(16), dp(18), dp(16));
        if (editing != null) memoInput.setText(editing.memo);
        body.addView(memoInput, Ui.topMargin(this, Ui.MATCH, Ui.WRAP, 10));

        // 수동 추가
        LinearLayout g4 = Ui.group(this);
        LinearLayout mrow = Ui.hbox(this);
        mrow.setPadding(dp(18), dp(14), dp(14), dp(14));
        LinearLayout texts = Ui.vbox(this);
        texts.addView(Ui.text(this, "수동으로 할 일 추가", 15, false, Ui.BLACK));
        TextView desc = Ui.text(this, "켜면 홈에서 탭한 날에만 할 일로 추가돼요", 12, false, Ui.GRAY);
        texts.addView(desc, Ui.topMargin(this, Ui.WRAP, Ui.WRAP, 2));
        mrow.addView(texts, Ui.weight(1));
        manualSwitch = new Switch(this);
        manualSwitch.setChecked(editing != null && editing.manual);
        mrow.addView(manualSwitch);
        g4.addView(mrow, Ui.lp(Ui.MATCH, Ui.WRAP));
        body.addView(g4, Ui.topMargin(this, Ui.MATCH, Ui.WRAP, 10));

        // 삭제
        if (editing != null) {
            TextView del = Ui.text(this, "삭제", 15, true, 0xFFC0392B);
            del.setGravity(Gravity.CENTER);
            del.setBackground(Ui.shape(Ui.LIGHT, dp(20), 0, 0));
            Ui.ripple(del);
            del.setOnClickListener(v -> askDelete());
            body.addView(del, Ui.topMargin(this, Ui.MATCH, dp(52), 16));
        }

        setContentView(root);
    }

    private int dp(float v) {
        return Ui.dp(this, v);
    }

    private void askDelete() {
        String[] opts = {"모두 삭제하기", "미완료 할 일만 삭제하기", "취소"};
        new AlertDialog.Builder(this)
                .setTitle("루틴을 삭제합니다. 루틴을 통해 작성했던 할 일도 삭제하시겠습니까?")
                .setItems(opts, (d, w) -> {
                    if (w == 0) {
                        new AlertDialog.Builder(this)
                                .setMessage("모두 삭제하기를 선택하셨습니다. 완료한 기록까지 모두 지워집니다. 진행하시겠습니까?")
                                .setPositiveButton("확인", (d2, w2) -> deleteNow(false))
                                .setNegativeButton("취소", null)
                                .show();
                    } else if (w == 1) {
                        deleteNow(true);
                    }
                })
                .show();
    }

    private void deleteNow(boolean keepCompleted) {
        store.deleteRoutine(editing.id, keepCompleted);
        Toast.makeText(this, "삭제가 완료되었습니다.", Toast.LENGTH_SHORT).show();
        finish();
    }

    private static LocalDate parse(String s, LocalDate fallback) {
        try {
            return LocalDate.parse(s);
        } catch (Exception e) {
            return fallback;
        }
    }

    private void renderChips() {
        chipRow.removeAllViews();
        for (Store.Category c : store.categories) {
            final long id = c.id;
            boolean on = id == catId;
            TextView chip = Ui.pill(this, c.name, on);
            chip.setTextColor(on ? Ui.WHITE : c.color);
            chip.setBackground(on
                    ? Ui.shape(c.color, dp(20), 0, 0)
                    : Ui.shape(Ui.WHITE, dp(20), dp(1.5f), 0xFFD6D6D6));
            chip.setOnClickListener(v -> {
                catId = id;
                renderChips();
            });
            LinearLayout.LayoutParams l = Ui.lp(Ui.WRAP, dp(40));
            l.rightMargin = dp(8);
            chipRow.addView(chip, l);
        }
    }

    private void renderDays() {
        dayRow.removeAllViews();
        for (int i = 0; i < 7; i++) {
            final int bit = 1 << i;
            boolean on = (days & bit) != 0;
            TextView t = Ui.text(this, Fmt.weekdayShort(i), 13, on, on ? Ui.WHITE : Ui.BLACK);
            t.setGravity(Gravity.CENTER);
            t.setBackground(on
                    ? Ui.shape(Ui.BLACK, dp(20), 0, 0)
                    : Ui.shape(Ui.WHITE, dp(20), dp(1.5f), 0xFFD6D6D6));
            if (on) t.setTypeface(Typeface.DEFAULT_BOLD);
            t.setContentDescription(Fmt.weekdayShort(i) + "요일 " + (on ? "선택됨" : "선택 안 됨"));
            t.setOnClickListener(v -> {
                days ^= bit;
                renderDays();
                repeatValue.setText(Fmt.repeat(days));
            });
            LinearLayout cell = Ui.hbox(this);
            cell.setGravity(Gravity.CENTER);
            cell.addView(t, Ui.lp(dp(40), dp(40)));
            dayRow.addView(cell, Ui.weight(1));
        }
    }

    private void pickStart() {
        new DatePickerDialog(this, (dp, y, m, d) -> {
            start = LocalDate.of(y, m + 1, d);
            startValue.setText(Fmt.dotted(start));
        }, start.getYear(), start.getMonthValue() - 1, start.getDayOfMonth()).show();
    }

    private void pickEnd() {
        LocalDate base = end != null ? end : start.plusYears(1);
        DatePickerDialog dlg = new DatePickerDialog(this, (dp, y, m, d) -> {
            end = LocalDate.of(y, m + 1, d);
            endValue.setText(Fmt.dotted(end));
        }, base.getYear(), base.getMonthValue() - 1, base.getDayOfMonth());
        dlg.setButton(DialogInterface.BUTTON_NEUTRAL, "종료 없음", (d, w) -> {
            end = null;
            endValue.setText("없음");
        });
        dlg.show();
    }

    private void pickTime() {
        int h = 9, m = 0;
        if (!time.isEmpty()) {
            try {
                h = Integer.parseInt(time.substring(0, 2));
                m = Integer.parseInt(time.substring(3, 5));
            } catch (Exception ignored) {
            }
        }
        TimePickerDialog dlg = new TimePickerDialog(this, (tp, hh, mm) -> {
            time = Fmt.time(hh, mm);
            timeValue.setText(time);
        }, h, m, true);
        dlg.setButton(DialogInterface.BUTTON_NEUTRAL, "시간 없음", (d, w) -> {
            time = "";
            timeValue.setText("없음");
        });
        dlg.show();
    }

    private void save() {
        String title = nameInput.getText().toString().trim();
        if (title.isEmpty()) {
            Toast.makeText(this, "루틴 이름을 입력해 주세요", Toast.LENGTH_SHORT).show();
            return;
        }
        if (days == 0) {
            Toast.makeText(this, "반복할 요일을 하나 이상 골라 주세요", Toast.LENGTH_SHORT).show();
            return;
        }
        if (end != null && end.isBefore(start)) {
            Toast.makeText(this, "종료 날짜가 시작 날짜보다 빨라요", Toast.LENGTH_SHORT).show();
            return;
        }
        Store.Routine r = editing;
        if (r == null) {
            r = new Store.Routine();
            r.id = store.newId();
            store.routines.add(r);
        }
        r.title = title;
        r.catId = catId;
        r.start = start.toString();
        r.end = end == null ? "" : end.toString();
        r.days = days;
        r.time = time;
        r.memo = memoInput.getText().toString();
        r.manual = manualSwitch.isChecked();
        store.save();
        Toast.makeText(this, "루틴이 저장되었습니다", Toast.LENGTH_SHORT).show();
        finish();
    }
}
