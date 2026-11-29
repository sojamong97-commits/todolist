package com.simpletodo.app;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 화면을 코드로 만들 때 쓰는 공용 도구. 흰 바탕 + 검은 글자. */
public final class Ui {
    private Ui() {}

    public static final int BLACK = 0xFF111111;
    public static final int GRAY = 0xFF6B6B6B;
    public static final int MUTED = 0xFF8A8A8A;
    public static final int LINE = 0xFFE6E6E6;
    public static final int LIGHT = 0xFFF2F2F2;
    public static final int WHITE = 0xFFFFFFFF;

    public static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    public static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    public static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static TextView text(Context c, CharSequence s, float sp, boolean bold, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    public static LinearLayout hbox(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout vbox(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static LinearLayout.LayoutParams weight(float w) {
        return new LinearLayout.LayoutParams(0, WRAP, w);
    }

    public static LinearLayout.LayoutParams topMargin(Context c, int w, int h, float marginDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.topMargin = dp(c, marginDp);
        return p;
    }

    public static GradientDrawable shape(int fill, float radiusPx, int strokePx, int strokeColor) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(radiusPx);
        if (strokePx > 0) g.setStroke(strokePx, strokeColor);
        return g;
    }

    public static void ripple(View v) {
        TypedValue tv = new TypedValue();
        if (v.getContext().getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true)) {
            Drawable d = v.getContext().getDrawable(tv.resourceId);
            v.setForeground(d);
        }
        v.setClickable(true);
    }

    public static void rippleBorderless(View v) {
        TypedValue tv = new TypedValue();
        if (v.getContext().getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, tv, true)) {
            v.setBackground(v.getContext().getDrawable(tv.resourceId));
        }
        v.setClickable(true);
    }

    /** 44dp 터치 영역 안에 아이콘 */
    public static ImageView icon(Context c, int res, int boxDp, int iconDp) {
        ImageView iv = new ImageView(c);
        iv.setImageResource(res);
        int pad = dp(c, (boxDp - iconDp) / 2f);
        iv.setPadding(pad, pad, pad, pad);
        iv.setLayoutParams(new LinearLayout.LayoutParams(dp(c, boxDp), dp(c, boxDp)));
        rippleBorderless(iv);
        return iv;
    }

    /** 테두리 있는 동그란 아이콘 버튼 */
    public static ImageView circleIcon(Context c, int res, String desc) {
        ImageView iv = new ImageView(c);
        iv.setImageResource(res);
        int pad = dp(c, 10);
        iv.setPadding(pad, pad, pad, pad);
        iv.setBackground(shape(WHITE, dp(c, 20), dp(c, 1.5f), 0xFFD6D6D6));
        iv.setContentDescription(desc);
        iv.setClickable(true);
        return iv;
    }

    public static TextView pill(Context c, String label, boolean filled) {
        TextView t = text(c, label, 13, filled, filled ? WHITE : BLACK);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(c, 40));
        t.setPadding(dp(c, 16), 0, dp(c, 16), 0);
        t.setBackground(filled
                ? shape(BLACK, dp(c, 20), 0, 0)
                : shape(WHITE, dp(c, 20), dp(c, 1.5f), 0xFFD6D6D6));
        t.setClickable(true);
        return t;
    }

    public static View line(Context c) {
        View v = new View(c);
        v.setBackgroundColor(LINE);
        v.setLayoutParams(new LinearLayout.LayoutParams(MATCH, Math.max(1, dp(c, 1))));
        return v;
    }

    public static EditText input(Context c, String hint, float sp) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setHintTextColor(0xFFA0A0A0);
        e.setTextColor(BLACK);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        return e;
    }

    /** 흰 바탕 기본 화면 (상태바 영역 피해서 배치) */
    public static LinearLayout screen(Activity a) {
        LinearLayout root = vbox(a);
        root.setBackgroundColor(WHITE);
        root.setFitsSystemWindows(true);
        return root;
    }

    /** 뒤로가기 + 가운데 제목 + 오른쪽 글자 버튼 */
    public static FrameLayout topBar(Activity a, String title, String action, Runnable onAction) {
        FrameLayout bar = new FrameLayout(a);
        bar.setLayoutParams(new LinearLayout.LayoutParams(MATCH, dp(a, 56)));
        bar.setPadding(dp(a, 6), 0, dp(a, 10), 0);

        ImageView back = icon(a, R.drawable.ic_left, 44, 22);
        back.setContentDescription("뒤로");
        back.setOnClickListener(v -> a.finish());
        bar.addView(back, new FrameLayout.LayoutParams(dp(a, 44), dp(a, 44), Gravity.START | Gravity.CENTER_VERTICAL));

        TextView t = text(a, title, 17, true, BLACK);
        bar.addView(t, new FrameLayout.LayoutParams(WRAP, WRAP, Gravity.CENTER));

        if (action != null) {
            TextView act = text(a, action, 16, true, BLACK);
            act.setGravity(Gravity.CENTER);
            act.setMinWidth(dp(a, 44));
            act.setPadding(dp(a, 8), 0, dp(a, 8), 0);
            ripple(act);
            act.setOnClickListener(v -> {
                if (onAction != null) onAction.run();
            });
            bar.addView(act, new FrameLayout.LayoutParams(WRAP, dp(a, 44), Gravity.END | Gravity.CENTER_VERTICAL));
        }
        return bar;
    }

    /** 둥근 회색 묶음 상자 */
    public static LinearLayout group(Context c) {
        LinearLayout g = vbox(c);
        g.setBackground(shape(LIGHT, dp(c, 20), 0, 0));
        return g;
    }

    /** 묶음 상자 안의 한 줄 (왼쪽 이름, 오른쪽 값). 값 TextView를 돌려준다. */
    public static TextView groupRow(Context c, LinearLayout group, String label, String value, View.OnClickListener l) {
        if (group.getChildCount() > 0) {
            View div = new View(c);
            div.setBackgroundColor(0xFFE2E2E2);
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(MATCH, Math.max(1, dp(c, 1)));
            dl.leftMargin = dp(c, 18);
            dl.rightMargin = dp(c, 18);
            group.addView(div, dl);
        }
        LinearLayout row = hbox(c);
        row.setMinimumHeight(dp(c, 54));
        row.setPadding(dp(c, 18), 0, dp(c, 14), 0);
        row.addView(text(c, label, 15, false, BLACK), weight(1));
        TextView v = text(c, value, 15, true, BLACK);
        row.addView(v);
        if (l != null) {
            ImageView chev = new ImageView(c);
            chev.setImageResource(R.drawable.ic_right);
            chev.setAlpha(0.45f);
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(dp(c, 16), dp(c, 16));
            cl.leftMargin = dp(c, 6);
            row.addView(chev, cl);
            row.setOnClickListener(l);
            ripple(row);
        }
        group.addView(row, new LinearLayout.LayoutParams(MATCH, WRAP));
        return v;
    }
}
