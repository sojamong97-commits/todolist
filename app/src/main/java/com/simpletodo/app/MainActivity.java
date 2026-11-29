package com.simpletodo.app;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.PathInterpolator;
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
public class MainActivity extends Activity implements ItemSheet.Host {
    private Store store;
    private LocalDate selected;
    private boolean monthMode;
    private LocalDate viewMonth;
    private LinearLayout content;
    private long addingCat = -1;
    private String draft = "";
    private String editingKey;      // 목록 안에서 이름을 고치는 중인 할 일

    // 달력 (주/월 전환 애니메이션용)
    private static final int ROW_DP = 60;
    private FrameLayout calBox;
    private LinearLayout calGrid;
    private TextView calTitle;
    private TextView modeBtn;
    private boolean animating;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = Store.get(this);
        selected = LocalDate.now();
        viewMonth = selected.withDayOfMonth(1);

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
        viewMonth = selected.withDayOfMonth(1);
    }

    @Override
    public void onBackPressed() {
        if (editingKey != null) {
            editingKey = null;
            hideKeyboard();
            render();
            return;
        }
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
        buildCalendarBar();
        buildCalendar(today);
        List<Store.Item> items = store.itemsFor(selected);
        for (Store.Category c : new ArrayList<>(store.categories)) buildSection(c, items);
        buildFooter();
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
            viewMonth = selected.withDayOfMonth(1);
            render();
        });
        row.addView(titles, Ui.weight(1));

        ImageView menu = Ui.icon(this, R.drawable.ic_menu, 44, 24);
        menu.setContentDescription("메뉴");
        menu.setOnClickListener(v -> showMenu());
        row.addView(menu);
        content.addView(row, Ui.lp(Ui.MATCH, Ui.WRAP));
    }

    private String calendarTitle() {
        return monthMode
                ? viewMonth.getYear() + "년 " + viewMonth.getMonthValue() + "월"
                : selected.getYear() + "년 " + Fmt.weekTitle(selected);
    }

    private void buildCalendarBar() {
        LinearLayout row = Ui.hbox(this);
        calTitle = Ui.text(this, calendarTitle(), 17, true, Ui.BLACK);
        calTitle.setSingleLine(true);
        row.addView(calTitle, Ui.weight(1));

        modeBtn = Ui.pill(this, monthMode ? "주" : "월", false);
        modeBtn.setContentDescription(monthMode ? "주간 보기로 바꾸기" : "월간 보기로 바꾸기");
        modeBtn.setOnClickListener(v -> toggleMode());
        row.addView(modeBtn, Ui.lp(Ui.WRAP, dp(40)));

        ImageView prev = Ui.circleIcon(this, R.drawable.ic_left, monthMode ? "이전 달" : "이전 주");
        prev.setOnClickListener(v -> shift(-1));
        LinearLayout.LayoutParams pl = Ui.lp(dp(40), dp(40));
        pl.leftMargin = dp(6);
        row.addView(prev, pl);

        ImageView next = Ui.circleIcon(this, R.drawable.ic_right, monthMode ? "다음 달" : "다음 주");
        next.setOnClickListener(v -> shift(1));
        LinearLayout.LayoutParams nl = Ui.lp(dp(40), dp(40));
        nl.leftMargin = dp(6);
        row.addView(next, nl);

        content.addView(row, Ui.topMargin(this, Ui.MATCH, Ui.WRAP, 20));
    }

    /**
     * 요일 머리 + 날짜 칸. 주간은 한 줄, 월간은 여러 줄.
     * 모든 줄 높이가 같아서 주/월 전환 때 높이만 늘이고 줄이면 된다.
     */
    private void buildCalendar(LocalDate today) {
        LinearLayout wk = Ui.hbox(this);
        for (int i = 0; i < 7; i++) {
            TextView t = Ui.text(this, Fmt.weekdayShort(i), 12, false, Ui.GRAY);
            t.setGravity(Gravity.CENTER);
            wk.addView(t, Ui.weight(1));
        }
        content.addView(wk, Ui.topMargin(this, Ui.MATCH, Ui.WRAP, 12));

        int rowH = dp(ROW_DP);
        List<LocalDate[]> rows = new ArrayList<>();
        if (monthMode) {
            rows.addAll(monthRows(viewMonth));
        } else {
            LocalDate monday = selected.with(DayOfWeek.MONDAY);
            LocalDate[] week = new LocalDate[7];
            for (int i = 0; i < 7; i++) week[i] = monday.plusDays(i);
            rows.add(week);
        }

        calGrid = Ui.vbox(this);
        for (LocalDate[] week : rows) {
            LinearLayout row = Ui.hbox(this);
            for (LocalDate day : week) {
                if (day == null) row.addView(new View(this), new LinearLayout.LayoutParams(0, rowH, 1f));
                else row.addView(dayCell(day, today), new LinearLayout.LayoutParams(0, rowH, 1f));
            }
            calGrid.addView(row, Ui.lp(Ui.MATCH, rowH));
        }
        int full = rows.size() * rowH;
        calBox = new FrameLayout(this);
        calBox.addView(calGrid, new FrameLayout.LayoutParams(Ui.MATCH, full));
        content.addView(calBox, Ui.topMargin(this, Ui.MATCH, full, 4));
    }

    /** 그 달의 주 목록 (월요일 시작, 그 달이 아닌 칸은 null) */
    private static List<LocalDate[]> monthRows(LocalDate month) {
        List<LocalDate[]> out = new ArrayList<>();
        int days = month.lengthOfMonth();
        int offset = month.getDayOfWeek().getValue() - 1;
        int rows = (int) Math.ceil((offset + days) / 7.0);
        for (int r = 0; r < rows; r++) {
            LocalDate[] week = new LocalDate[7];
            for (int c = 0; c < 7; c++) {
                int dayNum = r * 7 + c - offset + 1;
                week[c] = (dayNum < 1 || dayNum > days) ? null : month.withDayOfMonth(dayNum);
            }
            out.add(week);
        }
        return out;
    }

    /** 그 날짜가 월 달력의 몇 번째 줄인지 */
    private static int rowIndex(LocalDate day, LocalDate month) {
        int offset = month.getDayOfWeek().getValue() - 1;
        return (offset + day.getDayOfMonth() - 1) / 7;
    }

    private View dayCell(LocalDate day, LocalDate today) {
        LinearLayout cell = Ui.vbox(this);
        cell.setGravity(Gravity.CENTER);
        FillBox box = new FillBox(this);
        Store.DayStat st = store.stat(day);
        box.set(st);
        int[] cnt = {st.done, st.total};
        cell.addView(box, Ui.lp(dp(28), dp(28)));
        cell.addView(dateLabel(day, today, 13, 12), Ui.topMargin(this, dp(24), dp(24), 4));
        cell.setContentDescription(Fmt.monthDay(day) + ", " + cnt[1] + "개 중 " + cnt[0] + "개 완료");
        cell.setOnClickListener(v -> {
            if (animating) return;
            selected = day;
            if (!monthMode) viewMonth = day.withDayOfMonth(1);
            addingCat = -1;
            render();
        });
        Ui.ripple(cell);
        return cell;
    }

    /** 날짜 숫자: 선택한 날은 검은 원, 오늘은 테두리 원 */
    private TextView dateLabel(LocalDate day, LocalDate today, float sp, float radiusDp) {
        TextView num = Ui.text(this, String.valueOf(day.getDayOfMonth()), sp, false, Ui.BLACK);
        num.setGravity(Gravity.CENTER);
        if (day.equals(selected)) {
            num.setBackground(Ui.shape(Ui.BLACK, dp(radiusDp), 0, 0));
            num.setTextColor(Ui.WHITE);
            num.setTypeface(Typeface.DEFAULT_BOLD);
        } else if (day.equals(today)) {
            num.setBackground(Ui.shape(Ui.WHITE, dp(radiusDp), dp(1.5f), Ui.BLACK));
            num.setTypeface(Typeface.DEFAULT_BOLD);
        }
        return num;
    }

    // ---------------- 주/월 전환 애니메이션 ----------------

    private void toggleMode() {
        if (animating) return;
        int rowH = dp(ROW_DP);
        if (!monthMode) {
            // 주 → 월: 선택한 주가 제자리에 있고, 달력이 아래로 펼쳐지며 위쪽 주들이 내려온다
            monthMode = true;
            viewMonth = selected.withDayOfMonth(1);
            render();
            int rows = calGrid.getChildCount();
            int k = rowIndex(selected, viewMonth);
            animateCalendar(rowH, rows * rowH, -k * rowH, 0f, null);
        } else {
            // 월 → 주: 선택한 주 쪽으로 접히면서 아래 목록이 따라 올라온다
            int rows = calGrid.getChildCount();
            boolean sameMonth = selected.withDayOfMonth(1).equals(viewMonth);
            int k = sameMonth ? rowIndex(selected, viewMonth) : 0;
            monthMode = false;
            calTitle.setText(calendarTitle());
            modeBtn.setText("월");
            animateCalendar(rows * rowH, rowH, 0f, -k * rowH, () -> {
                viewMonth = selected.withDayOfMonth(1);
                render();
            });
        }
    }

    private void animateCalendar(int fromH, int toH, float fromY, float toY, Runnable onEnd) {
        final View box = calBox;
        final View grid = calGrid;
        animating = true;
        setHeight(box, fromH);
        grid.setTranslationY(fromY);
        ValueAnimator a = ValueAnimator.ofFloat(0f, 1f);
        a.setDuration(360);
        a.setInterpolator(new PathInterpolator(0.2f, 0f, 0f, 1f));
        a.addUpdateListener(an -> {
            float t = (float) an.getAnimatedValue();
            setHeight(box, Math.round(fromH + (toH - fromH) * t));
            grid.setTranslationY(fromY + (toY - fromY) * t);
        });
        a.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                animating = false;
                if (onEnd != null) onEnd.run();
            }
        });
        a.start();
    }

    private static void setHeight(View v, int h) {
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        lp.height = h;
        v.setLayoutParams(lp);
    }

    /** 이전/다음 주(달): 달력이 옆으로 살짝 밀려 들어온다 */
    private void shift(int dir) {
        if (animating) return;
        if (monthMode) viewMonth = viewMonth.plusMonths(dir);
        else selected = selected.plusWeeks(dir);
        render();
        calGrid.setTranslationX(dir * dp(36));
        calGrid.setAlpha(0f);
        calGrid.animate()
                .translationX(0f)
                .alpha(1f)
                .setDuration(220)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    private void buildSection(Store.Category cat, List<Store.Item> all) {
        LinearLayout sec = Ui.vbox(this);

        LinearLayout chip = Ui.hbox(this);
        chip.setBackground(Ui.shape(Ui.LIGHT, dp(22), 0, 0));
        chip.setPadding(dp(16), 0, dp(6), 0);
        chip.addView(Ui.text(this, cat.name, 15, true, cat.color));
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
        if (addingCat == cat.id) list.addView(inputRow(cat.id));
        for (Store.Item it : all) if (it.catId == cat.id) list.addView(itemRow(it, cat.color));
        for (Store.Routine r : store.manualSuggestions(selected, cat.id)) list.addView(suggestionRow(r));
        sec.addView(list, Ui.topMargin(this, Ui.MATCH, Ui.WRAP, 4));

        content.addView(sec, Ui.topMargin(this, Ui.MATCH, Ui.WRAP, 20));
    }

    private View itemRow(Store.Item it, int color) {
        LinearLayout wrap = Ui.vbox(this);
        LinearLayout row = Ui.hbox(this);
        row.setMinimumHeight(dp(44));

        CheckMark box = new CheckMark(this);
        box.set(it.done, color);
        box.setContentDescription(it.title + (it.done ? " 완료됨" : " 완료 표시"));
        box.setOnClickListener(v -> toggle(it));
        Ui.rippleBorderless(box);
        row.addView(box, Ui.lp(dp(44), dp(44)));

        if (it.key.equals(editingKey)) {
            // 수정하기: 목록 안에서 바로 고치기
            EditText et = Ui.input(this, "할 일 입력", 15);
            et.setBackgroundTintList(ColorStateList.valueOf(color));
            et.setSingleLine(true);
            et.setImeOptions(EditorInfo.IME_ACTION_DONE);
            et.setText(it.title);
            et.setSelection(it.title.length());
            et.setOnEditorActionListener((v, actionId, ev) -> {
                if (ev != null && ev.getAction() != KeyEvent.ACTION_DOWN) return true;
                String txt = et.getText().toString().trim();
                editingKey = null;
                if (!txt.isEmpty() && !txt.equals(it.title)) store.renameItem(it, txt);
                hideKeyboard();
                render();
                return true;
            });
            row.addView(et, Ui.weight(1));
            et.post(() -> {
                et.requestFocus();
                InputMethodManager imm = getSystemService(InputMethodManager.class);
                if (imm != null) imm.showSoftInput(et, InputMethodManager.SHOW_IMPLICIT);
            });
            wrap.addView(row, Ui.lp(Ui.MATCH, Ui.WRAP));
            return wrap;
        }

        LinearLayout texts = Ui.vbox(this);
        TextView title = Ui.text(this, it.title, 15, false, it.done ? Ui.MUTED : Ui.BLACK);
        if (it.done) title.setPaintFlags(title.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        texts.addView(title);
        if (!it.memo.isEmpty()) {
            TextView memo = Ui.text(this, it.memo, 12, false, Ui.GRAY);
            memo.setSingleLine(true);
            memo.setEllipsize(TextUtils.TruncateAt.END);
            texts.addView(memo, Ui.topMargin(this, Ui.WRAP, Ui.WRAP, 1));
        }
        texts.setPadding(0, dp(6), 0, dp(6));
        row.addView(texts, Ui.weight(1));

        if (it.time != null && !it.time.isEmpty()) {
            TextView tm = Ui.text(this, it.time, 12, false, Ui.GRAY);
            tm.setPadding(dp(8), 0, 0, 0);
            row.addView(tm);
        }
        if (it.remind) row.addView(smallIcon(R.drawable.ic_bell, "알림 켜짐"));
        if (it.routine) row.addView(smallIcon(R.drawable.ic_repeat, "루틴"));
        row.setPadding(0, 0, dp(4), 0);
        row.setOnClickListener(v -> openSheet(it));
        row.setOnLongClickListener(v -> {
            openSheet(it);
            return true;
        });
        Ui.ripple(row);
        wrap.addView(row, Ui.lp(Ui.MATCH, Ui.WRAP));

        // 하위 할 일
        for (int i = 0; i < it.subs.size(); i++) {
            final int idx = i;
            Store.Sub sub = it.subs.get(i);
            LinearLayout sr = Ui.hbox(this);
            sr.setPadding(dp(34), 0, 0, 0);
            CheckMark sc = new CheckMark(this);
            sc.setSizeDp(16);
            sc.set(sub.done, color);
            sr.addView(sc, Ui.lp(dp(32), dp(34)));
            TextView st = Ui.text(this, sub.title, 13, false, sub.done ? Ui.MUTED : Ui.BLACK);
            if (sub.done) st.setPaintFlags(st.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            sr.addView(st, Ui.weight(1));
            sr.setContentDescription(sub.title + (sub.done ? " 완료됨" : " 완료 표시"));
            sr.setOnClickListener(v -> {
                store.toggleSub(it.key, idx);
                render();
            });
            Ui.ripple(sr);
            wrap.addView(sr, Ui.lp(Ui.MATCH, Ui.WRAP));
        }
        return wrap;
    }

    private ImageView smallIcon(int res, String desc) {
        ImageView iv = new ImageView(this);
        iv.setImageResource(res);
        iv.setColorFilter(Ui.MUTED);
        iv.setContentDescription(desc);
        LinearLayout.LayoutParams l = Ui.lp(dp(14), dp(14));
        l.leftMargin = dp(8);
        iv.setLayoutParams(l);
        return iv;
    }

    private void openSheet(Store.Item it) {
        if (addingCat != -1) {
            addingCat = -1;
            hideKeyboard();
            render();
        }
        ItemSheet.show(this, it, this);
    }

    // ItemSheet.Host
    @Override
    public void refresh() {
        render();
    }

    @Override
    public void startInlineEdit(String key) {
        addingCat = -1;
        editingKey = key;
        render();
    }

    private View suggestionRow(Store.Routine r) {
        LinearLayout row = Ui.hbox(this);
        row.setMinimumHeight(dp(44));
        CheckMark box = new CheckMark(this);
        box.setDashed(true);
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
        CheckMark box = new CheckMark(this);
        box.setDashed(true);
        row.addView(box, Ui.lp(dp(44), dp(44)));

        EditText et = Ui.input(this, "할 일 입력", 15);
        Store.Category cat = store.category(catId);
        if (cat != null) et.setBackgroundTintList(ColorStateList.valueOf(cat.color));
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

    /** 목록 맨 아래: 점선 + 리스트 메뉴 */
    private void buildFooter() {
        View dash = new View(this) {
            private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

            @Override
            protected void onDraw(android.graphics.Canvas cv) {
                p.setColor(0xFFD6D6D6);
                p.setStrokeWidth(dp(1));
                float x = 0;
                float y = getHeight() / 2f;
                while (x < getWidth()) {
                    cv.drawLine(x, y, Math.min(x + dp(4), getWidth()), y, p);
                    x += dp(8);
                }
            }
        };
        content.addView(dash, Ui.topMargin(this, Ui.MATCH, dp(4), 28));

        LinearLayout row = Ui.hbox(this);
        row.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        LinearLayout btn = Ui.hbox(this);
        btn.setPadding(dp(8), 0, dp(4), 0);
        ImageView ic = new ImageView(this);
        ic.setImageResource(R.drawable.ic_menu);
        btn.addView(ic, Ui.lp(dp(18), dp(18)));
        TextView t = Ui.text(this, "리스트 메뉴", 14, true, Ui.BLACK);
        t.setPadding(dp(6), 0, 0, 0);
        btn.addView(t);
        btn.setOnClickListener(v -> showMenu());
        Ui.ripple(btn);
        row.addView(btn, Ui.lp(Ui.WRAP, dp(44)));
        content.addView(row, Ui.topMargin(this, Ui.MATCH, Ui.WRAP, 8));
    }

    // ---------------- 동작 ----------------

    private void toggle(Store.Item it) {
        if (addingCat != -1 || editingKey != null) hideKeyboard();
        addingCat = -1;
        editingKey = null;
        store.toggle(it.key);
        render();
    }

    private void openInput(long catId) {
        editingKey = null;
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
        String[] labels = {"카테고리 관리", "루틴 관리", "디데이 관리", "보관함"};
        Class<?>[] targets = {CategoriesActivity.class, RoutinesActivity.class, DdayActivity.class, ArchiveActivity.class};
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
}
