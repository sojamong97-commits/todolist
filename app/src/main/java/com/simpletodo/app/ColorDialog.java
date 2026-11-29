package com.simpletodo.app;

import android.app.AlertDialog;
import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Locale;

/** 카테고리 색 고르기: 기본 색 12개 + 직접 고르기 */
public final class ColorDialog {
    private ColorDialog() {}

    public interface Done {
        void onPicked(int color);
    }

    public static void show(Context c, String title, int current, Done done) {
        final int[] chosen = {current};

        LinearLayout box = Ui.vbox(c);
        box.setPadding(Ui.dp(c, 20), Ui.dp(c, 6), Ui.dp(c, 20), 0);

        // 미리보기
        LinearLayout preview = Ui.hbox(c);
        View swatch = new View(c);
        TextView sample = Ui.text(c, title, 16, true, current);
        TextView hex = Ui.text(c, hex(current), 12, false, Ui.GRAY);
        swatch.setBackground(Ui.shape(current, Ui.dp(c, 12), 0, 0));
        preview.addView(swatch, Ui.lp(Ui.dp(c, 24), Ui.dp(c, 24)));
        LinearLayout.LayoutParams sl = Ui.weight(1);
        sl.leftMargin = Ui.dp(c, 10);
        preview.addView(sample, sl);
        preview.addView(hex);
        box.addView(preview, Ui.lp(Ui.MATCH, Ui.WRAP));

        ColorPickerView picker = new ColorPickerView(c);
        picker.setColor(current);

        Runnable refresh = () -> {
            swatch.setBackground(Ui.shape(chosen[0], Ui.dp(c, 12), 0, 0));
            sample.setTextColor(chosen[0]);
            hex.setText(hex(chosen[0]));
        };

        // 기본 색 2줄
        TextView label1 = Ui.text(c, "기본 색", 13, false, Ui.GRAY);
        box.addView(label1, Ui.topMargin(c, Ui.WRAP, Ui.WRAP, 16));
        for (int row = 0; row < 2; row++) {
            LinearLayout line = Ui.hbox(c);
            for (int i = 0; i < 6; i++) {
                final int col = Store.PALETTE[row * 6 + i];
                TextView dot = new TextView(c);
                dot.setBackground(Ui.shape(col, Ui.dp(c, 18), 0, 0));
                dot.setGravity(Gravity.CENTER);
                dot.setContentDescription("색 " + (row * 6 + i + 1));
                dot.setOnClickListener(v -> {
                    chosen[0] = col;
                    picker.setColor(col);
                    refresh.run();
                });
                LinearLayout cell = Ui.hbox(c);
                cell.setGravity(Gravity.CENTER);
                cell.addView(dot, Ui.lp(Ui.dp(c, 36), Ui.dp(c, 36)));
                line.addView(cell, Ui.weight(1));
            }
            box.addView(line, Ui.topMargin(c, Ui.MATCH, Ui.WRAP, 8));
        }

        TextView label2 = Ui.text(c, "직접 고르기", 13, false, Ui.GRAY);
        box.addView(label2, Ui.topMargin(c, Ui.WRAP, Ui.WRAP, 16));
        picker.setListener(color -> {
            chosen[0] = color;
            refresh.run();
        });
        box.addView(picker, Ui.topMargin(c, Ui.MATCH, Ui.dp(c, 210), 4));

        ScrollView scroll = new ScrollView(c);
        scroll.addView(box);
        new AlertDialog.Builder(c)
                .setTitle("카테고리 색상")
                .setView(scroll)
                .setPositiveButton("확인", (d, w) -> done.onPicked(chosen[0]))
                .setNegativeButton("취소", null)
                .show();
    }

    private static String hex(int color) {
        return String.format(Locale.US, "#%06X", color & 0xFFFFFF);
    }
}
