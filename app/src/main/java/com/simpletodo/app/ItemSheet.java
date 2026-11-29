package com.simpletodo.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.Dialog;
import android.app.TimePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** 할 일을 누르면 아래에서 올라오는 옵션 창과 각 옵션 동작 */
public final class ItemSheet {
    private ItemSheet() {}

    public interface Host {
        void refresh();

        void startInlineEdit(String key);
    }

    private static final int MOVE = 0xFF5B6CF0;
    private static final int TIME = 0xFFD95BD0;
    private static final int SUB = 0xFF2E9E78;
    private static final int MEMO = 0xFFE9B500;
    private static final int INFO = 0xFF2B2B2B;
    private static final int RED = 0xFFE0453A;

    private static final class Opt {
        final String label;
        final int icon;
        final int color;
        final Runnable run;

        Opt(String label, int icon, int color, Runnable run) {
            this.label = label;
            this.icon = icon;
            this.color = color;
            this.run = run;
        }
    }

    public static void show(Activity a, Store.Item it, Host host) {
        Store store = Store.get(a);
        LocalDate day = LocalDate.parse(it.date);

        List<Opt> opts = new ArrayList<>();
        opts.add(new Opt("내일 하기", R.drawable.ic_arrow_right, MOVE, () -> {
            store.moveItem(it, day.plusDays(1));
            toast(a, "내일로 옮겼어요");
            host.refresh();
        }));
        opts.add(new Opt("다른 날 하기", R.drawable.ic_redo, MOVE, () ->
                new DatePickerDialog(a, (p, y, m, d) -> {
                    store.moveItem(it, LocalDate.of(y, m + 1, d));
                    toast(a, (m + 1) + "월 " + d + "일로 옮겼어요");
                    host.refresh();
                }, day.getYear(), day.getMonthValue() - 1, day.getDayOfMonth()).show()));
        opts.add(new Opt("보관함으로 이동", R.drawable.ic_archive, MOVE, () -> {
            store.moveItem(it, null);
            toast(a, "보관함으로 옮겼어요");
            host.refresh();
        }));
        if (it.routine) {
            opts.add(new Opt("루틴 수정하기", R.drawable.ic_routine, MOVE, () -> {
                Intent i = new Intent(a, RoutineEditActivity.class);
                i.putExtra("id", it.refId);
                a.startActivity(i);
            }));
        }
        opts.add(new Opt("시간 알림", R.drawable.ic_clock, TIME, () -> pickTime(a, it, host)));
        opts.add(new Opt("타이머 열기", R.drawable.ic_timer, TIME, () -> {
            Intent i = new Intent(a, TimerActivity.class);
            i.putExtra("key", it.key);
            i.putExtra("title", it.title);
            i.putExtra("color", store.colorOf(it.catId));
            i.putExtra("done", it.done);
            a.startActivity(i);
        }));
        opts.add(new Opt("하위 할 일", R.drawable.ic_list, SUB, () -> subtasks(a, it.key, it.title, host)));
        opts.add(new Opt("메모", R.drawable.ic_memo, MEMO, () -> memo(a, it, host)));
        opts.add(new Opt("정보 보기", R.drawable.ic_info, INFO, () -> info(a, it)));

        Dialog dlg = new Dialog(a);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout box = Ui.vbox(a);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Ui.WHITE);
        float r = dp(a, 28);
        bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        box.setBackground(bg);
        box.setPadding(dp(a, 22), dp(a, 10), dp(a, 22), dp(a, 18));

        View handle = new View(a);
        handle.setBackground(Ui.shape(0xFFD9D9D9, dp(a, 2), 0, 0));
        LinearLayout.LayoutParams hl = Ui.lp(dp(a, 40), dp(a, 4));
        hl.gravity = Gravity.CENTER_HORIZONTAL;
        box.addView(handle, hl);

        TextView title = Ui.text(a, it.title, 18, true, Ui.BLACK);
        title.setGravity(Gravity.CENTER);
        title.setMaxLines(2);
        box.addView(title, Ui.topMargin(a, Ui.MATCH, Ui.WRAP, 18));

        LinearLayout grid = Ui.vbox(a);
        for (int i = 0; i < opts.size(); i += 2) {
            LinearLayout row = Ui.hbox(a);
            row.addView(cell(a, dlg, opts.get(i)), Ui.weight(1));
            if (i + 1 < opts.size()) row.addView(cell(a, dlg, opts.get(i + 1)), Ui.weight(1));
            else row.addView(new View(a), Ui.weight(1));
            grid.addView(row, Ui.lp(Ui.MATCH, Ui.WRAP));
        }
        box.addView(grid, Ui.topMargin(a, Ui.MATCH, Ui.WRAP, 14));

        LinearLayout buttons = Ui.hbox(a);
        View edit = bottomButton(a, "수정하기", R.drawable.ic_edit, MOVE);
        edit.setOnClickListener(v -> {
            dlg.dismiss();
            host.startInlineEdit(it.key);
        });
        View del = bottomButton(a, "삭제하기", R.drawable.ic_trash, RED);
        del.setOnClickListener(v -> {
            dlg.dismiss();
            confirmDelete(a, it, host);
        });
        LinearLayout.LayoutParams bl = Ui.weight(1);
        bl.height = dp(a, 52);
        bl.rightMargin = dp(a, 5);
        buttons.addView(edit, bl);
        LinearLayout.LayoutParams br = Ui.weight(1);
        br.height = dp(a, 52);
        br.leftMargin = dp(a, 5);
        buttons.addView(del, br);
        box.addView(buttons, Ui.topMargin(a, Ui.MATCH, Ui.WRAP, 16));

        ScrollView sv = new ScrollView(a);
        sv.addView(box);
        dlg.setContentView(sv);
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setGravity(Gravity.BOTTOM);
            w.setWindowAnimations(R.style.SheetAnimation);
            w.setDimAmount(0.45f);
        }
        dlg.show();
        if (w != null) w.setLayout(Ui.MATCH, Ui.WRAP);
    }

    private static int dp(Activity a, float v) {
        return Ui.dp(a, v);
    }

    private static void toast(Activity a, String s) {
        Toast.makeText(a, s, Toast.LENGTH_SHORT).show();
    }

    private static View cell(Activity a, Dialog dlg, Opt o) {
        LinearLayout c = Ui.hbox(a);
        c.setMinimumHeight(dp(a, 54));
        FrameLayout circle = new FrameLayout(a);
        circle.setBackground(Ui.shape(o.color, dp(a, 19), 0, 0));
        ImageView ic = new ImageView(a);
        ic.setImageResource(o.icon);
        ic.setColorFilter(Ui.WHITE);
        circle.addView(ic, new FrameLayout.LayoutParams(dp(a, 20), dp(a, 20), Gravity.CENTER));
        c.addView(circle, Ui.lp(dp(a, 38), dp(a, 38)));
        TextView t = Ui.text(a, o.label, 16, false, Ui.BLACK);
        t.setPadding(dp(a, 12), 0, 0, 0);
        c.addView(t);
        c.setOnClickListener(v -> {
            dlg.dismiss();
            o.run.run();
        });
        Ui.ripple(c);
        return c;
    }

    private static View bottomButton(Activity a, String label, int icon, int iconColor) {
        LinearLayout b = Ui.hbox(a);
        b.setGravity(Gravity.CENTER);
        b.setBackground(Ui.shape(Ui.LIGHT, dp(a, 14), 0, 0));
        ImageView ic = new ImageView(a);
        ic.setImageResource(icon);
        ic.setColorFilter(iconColor);
        b.addView(ic, Ui.lp(dp(a, 20), dp(a, 20)));
        TextView t = Ui.text(a, label, 16, false, Ui.BLACK);
        t.setPadding(dp(a, 8), 0, 0, 0);
        b.addView(t);
        Ui.ripple(b);
        return b;
    }

    // ---------------- 옵션 동작 ----------------

    private static void confirmDelete(Activity a, Store.Item it, Host host) {
        String msg = it.routine
                ? "'" + it.title + "' 루틴은 그대로 두고 이 날 할 일만 삭제할까요?"
                : "'" + it.title + "'을(를) 삭제할까요?";
        new AlertDialog.Builder(a)
                .setMessage(msg)
                .setPositiveButton("삭제", (d, w) -> {
                    Store.get(a).deleteItem(it);
                    host.refresh();
                })
                .setNegativeButton("취소", null)
                .show();
    }

    private static void pickTime(Activity a, Store.Item it, Host host) {
        int h = 9, m = 0;
        if (it.time != null && it.time.length() >= 5) {
            try {
                h = Integer.parseInt(it.time.substring(0, 2));
                m = Integer.parseInt(it.time.substring(3, 5));
            } catch (Exception ignored) {
            }
        }
        TimePickerDialog dlg = new TimePickerDialog(a, (tp, hh, mm) -> {
            Store.get(a).setTime(it, Fmt.time(hh, mm), true);
            askNotificationPermission(a);
            toast(a, Fmt.time(hh, mm) + "에 알려드릴게요");
            host.refresh();
        }, h, m, true);
        if (it.remind) {
            dlg.setButton(DialogInterface.BUTTON_NEUTRAL, "알림 끄기", (d, w) -> {
                Store.get(a).setTime(it, it.time, false);
                host.refresh();
            });
        } else if (it.time != null && !it.time.isEmpty()) {
            dlg.setButton(DialogInterface.BUTTON_NEUTRAL, "시간 지우기", (d, w) -> {
                Store.get(a).setTime(it, "", false);
                host.refresh();
            });
        }
        dlg.show();
    }

    /** 안드로이드 13 이상은 알림 권한을 따로 받아야 함 */
    static void askNotificationPermission(Activity a) {
        if (Build.VERSION.SDK_INT >= 33
                && a.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            a.requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 77);
        }
    }

    private static void memo(Activity a, Store.Item it, Host host) {
        EditText et = Ui.input(a, "메모를 입력하세요", 15);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        et.setSingleLine(false);
        et.setMinLines(3);
        et.setGravity(Gravity.TOP | Gravity.START);
        et.setText(it.memo);
        et.setSelection(it.memo.length());
        FrameLayout wrap = new FrameLayout(a);
        wrap.setPadding(dp(a, 22), dp(a, 8), dp(a, 22), 0);
        wrap.addView(et);
        new AlertDialog.Builder(a)
                .setTitle("메모")
                .setView(wrap)
                .setPositiveButton("저장", (d, w) -> {
                    Store s = Store.get(a);
                    s.extra(it.key).memo = et.getText().toString().trim();
                    s.save();
                    host.refresh();
                })
                .setNegativeButton("취소", null)
                .show();
    }

    private static void info(Activity a, Store.Item it) {
        Store s = Store.get(a);
        StringBuilder sb = new StringBuilder();
        Store.Category cat = s.category(it.catId);
        sb.append("카테고리   ").append(cat != null ? cat.name : "-").append('\n');
        try {
            LocalDate d = LocalDate.parse(it.date);
            sb.append("날짜   ").append(Fmt.dotted(d)).append(" (").append(Fmt.weekdayShort(d)).append(")\n");
        } catch (Exception ignored) {
        }
        boolean hasTime = it.time != null && !it.time.isEmpty();
        sb.append("시간   ").append(hasTime ? it.time + (it.remind ? " · 알림 켜짐" : "") : "없음").append('\n');
        if (it.routine) {
            Store.Routine r = s.routine(it.refId);
            sb.append("종류   루틴").append(r != null ? " (" + Fmt.repeat(r.days) + ")" : "").append('\n');
        } else {
            sb.append("종류   할 일\n");
        }
        sb.append("상태   ").append(it.done ? "완료" : "미완료").append('\n');
        if (!it.subs.isEmpty()) {
            int dn = 0;
            for (Store.Sub sub : it.subs) if (sub.done) dn++;
            sb.append("하위 할 일   ").append(dn).append('/').append(it.subs.size()).append('\n');
        }
        sb.append("타이머 기록   ").append(it.spent > 0 ? duration(it.spent) : "없음");
        if (!it.memo.isEmpty()) sb.append("\n\n메모\n").append(it.memo);
        new AlertDialog.Builder(a)
                .setTitle(it.title)
                .setMessage(sb.toString())
                .setPositiveButton("확인", null)
                .show();
    }

    static String duration(int sec) {
        int h = sec / 3600, m = (sec % 3600) / 60, s = sec % 60;
        if (h > 0) return h + "시간 " + m + "분";
        if (m > 0) return m + "분 " + s + "초";
        return s + "초";
    }

    /** 하위 할 일: 체크, 추가, 삭제 */
    private static void subtasks(Activity a, String key, String title, Host host) {
        Store s = Store.get(a);
        LinearLayout box = Ui.vbox(a);
        box.setPadding(dp(a, 16), dp(a, 4), dp(a, 16), 0);
        LinearLayout list = Ui.vbox(a);
        box.addView(list, Ui.lp(Ui.MATCH, Ui.WRAP));

        Runnable[] redraw = new Runnable[1];
        redraw[0] = () -> {
            list.removeAllViews();
            List<Store.Sub> subs = s.extra(key).subs;
            int color = 0xFF2E9E78;
            for (int i = 0; i < subs.size(); i++) {
                final int idx = i;
                Store.Sub sub = subs.get(i);
                LinearLayout row = Ui.hbox(a);
                row.setMinimumHeight(dp(a, 44));
                CheckMark cm = new CheckMark(a);
                cm.set(sub.done, color);
                cm.setOnClickListener(v -> {
                    s.toggleSub(key, idx);
                    redraw[0].run();
                });
                row.addView(cm, Ui.lp(dp(a, 40), dp(a, 44)));
                TextView t = Ui.text(a, sub.title, 15, false, sub.done ? Ui.MUTED : Ui.BLACK);
                row.addView(t, Ui.weight(1));
                ImageView x = Ui.icon(a, R.drawable.ic_trash, 40, 18);
                x.setColorFilter(Ui.MUTED);
                x.setContentDescription(sub.title + " 삭제");
                x.setOnClickListener(v -> {
                    s.extra(key).subs.remove(idx);
                    s.save();
                    redraw[0].run();
                });
                row.addView(x);
                list.addView(row, Ui.lp(Ui.MATCH, Ui.WRAP));
            }
            if (subs.isEmpty()) {
                list.addView(Ui.text(a, "아직 하위 할 일이 없어요", 13, false, Ui.MUTED),
                        Ui.topMargin(a, Ui.WRAP, Ui.WRAP, 4));
            }
        };
        redraw[0].run();

        LinearLayout addRow = Ui.hbox(a);
        EditText et = Ui.input(a, "하위 할 일 추가", 15);
        et.setSingleLine(true);
        addRow.addView(et, Ui.weight(1));
        TextView add = Ui.text(a, "추가", 15, true, Ui.BLACK);
        add.setGravity(Gravity.CENTER);
        add.setMinWidth(dp(a, 52));
        add.setMinHeight(dp(a, 44));
        Ui.ripple(add);
        add.setOnClickListener(v -> {
            String txt = et.getText().toString().trim();
            if (txt.isEmpty()) return;
            Store.Sub sub = new Store.Sub();
            sub.title = txt;
            s.extra(key).subs.add(sub);
            s.save();
            et.setText("");
            redraw[0].run();
        });
        addRow.addView(add);
        box.addView(addRow, Ui.topMargin(a, Ui.MATCH, Ui.WRAP, 8));

        ScrollView sv = new ScrollView(a);
        sv.addView(box);
        AlertDialog dlg = new AlertDialog.Builder(a)
                .setTitle("하위 할 일 · " + title)
                .setView(sv)
                .setPositiveButton("닫기", null)
                .create();
        dlg.setOnDismissListener(d -> host.refresh());
        dlg.show();
    }
}
