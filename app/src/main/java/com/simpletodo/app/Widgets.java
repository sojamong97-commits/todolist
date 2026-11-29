package com.simpletodo.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.RemoteViews;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/** 모든 위젯 갱신 + 자정 갱신 예약 + 할 일 줄 채우기 */
public final class Widgets {
    private Widgets() {}

    public static final int MAX_ROWS = 8;
    private static final int ROW_DP = 36;

    private static final int[] ROW = {R.id.r0, R.id.r1, R.id.r2, R.id.r3, R.id.r4, R.id.r5, R.id.r6, R.id.r7};
    private static final int[] CHECK = {R.id.r0_check, R.id.r1_check, R.id.r2_check, R.id.r3_check,
            R.id.r4_check, R.id.r5_check, R.id.r6_check, R.id.r7_check};
    private static final int[] EMPTY = {R.id.r0_empty, R.id.r1_empty, R.id.r2_empty, R.id.r3_empty,
            R.id.r4_empty, R.id.r5_empty, R.id.r6_empty, R.id.r7_empty};
    private static final int[] FILL = {R.id.r0_fill, R.id.r1_fill, R.id.r2_fill, R.id.r3_fill,
            R.id.r4_fill, R.id.r5_fill, R.id.r6_fill, R.id.r7_fill};
    private static final int[] TICK = {R.id.r0_tick, R.id.r1_tick, R.id.r2_tick, R.id.r3_tick,
            R.id.r4_tick, R.id.r5_tick, R.id.r6_tick, R.id.r7_tick};
    private static final int[] TITLE = {R.id.r0_title, R.id.r1_title, R.id.r2_title, R.id.r3_title,
            R.id.r4_title, R.id.r5_title, R.id.r6_title, R.id.r7_title};
    private static final int[] TIME = {R.id.r0_time, R.id.r1_time, R.id.r2_time, R.id.r3_time,
            R.id.r4_time, R.id.r5_time, R.id.r6_time, R.id.r7_time};

    public static void updateAll(Context c) {
        try {
            AppWidgetManager m = AppWidgetManager.getInstance(c);
            if (m == null) return;

            int[] small = m.getAppWidgetIds(new ComponentName(c, SmallWidget.class));
            for (int id : small) SmallWidget.update(c, m, id);

            int[] medium = m.getAppWidgetIds(new ComponentName(c, MediumWidget.class));
            for (int id : medium) MediumWidget.update(c, m, id);

            int[] large = m.getAppWidgetIds(new ComponentName(c, LargeWidget.class));
            for (int id : large) LargeWidget.update(c, m, id);

            if (small.length + medium.length + large.length > 0) scheduleMidnight(c);
        } catch (Exception ignored) {
        }
    }

    /** 날짜가 바뀌면 위젯을 오늘 기준으로 다시 그리도록 예약 */
    public static void scheduleMidnight(Context c) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        if (am == null) return;
        long at = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault())
                .toInstant().toEpochMilli() + 60_000L;
        Intent i = new Intent(c, WidgetActionReceiver.class).setAction(WidgetActionReceiver.ACTION_REFRESH);
        PendingIntent pi = PendingIntent.getBroadcast(c, 100, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        am.set(AlarmManager.RTC, at, pi);
    }

    /** 위젯을 누르면 앱 열기 */
    public static PendingIntent openApp(Context c) {
        Intent i = new Intent(c, MainActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(c, 200, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** 줄마다 체크 상자를 누르면 그 할 일만 토글 */
    private static PendingIntent toggle(Context c, int slot, String key) {
        Intent i = new Intent(c, WidgetActionReceiver.class).setAction(WidgetActionReceiver.ACTION_TOGGLE);
        i.putExtra(WidgetActionReceiver.EXTRA_KEY, key);
        return PendingIntent.getBroadcast(c, 1000 + slot, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** 오늘 할 일: 안 한 것 먼저, 한 것은 뒤로 */
    public static List<Store.Item> today(Context c) {
        List<Store.Item> all = Store.get(c).itemsFor(LocalDate.now());
        List<Store.Item> out = new ArrayList<>();
        for (Store.Item i : all) if (!i.done) out.add(i);
        for (Store.Item i : all) if (i.done) out.add(i);
        return out;
    }

    /** 위젯 실제 높이(dp)에 맞춰 몇 줄 보여줄지 */
    public static int capacity(AppWidgetManager m, int id, int fixedDp, int fallback) {
        int h = 0;
        try {
            Bundle o = m.getAppWidgetOptions(id);
            if (o != null) h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0);
        } catch (Exception ignored) {
        }
        if (h <= 0) return fallback;
        return Math.max(1, Math.min(MAX_ROWS, (h - fixedDp) / ROW_DP));
    }

    /**
     * 할 일 줄 채우기.
     * 체크 상자 → 체크 토글, 나머지(글자·빈 곳·위젯 전체) → 앱 열기
     */
    public static void fillRows(Context c, RemoteViews v, List<Store.Item> items, int capacity) {
        Store store = Store.get(c);
        PendingIntent open = openApp(c);
        v.setOnClickPendingIntent(R.id.w_root, open);
        v.setOnClickPendingIntent(R.id.w_rows, open);

        int shown = Math.min(items.size(), capacity);
        if (items.size() > capacity && capacity > 1) shown = capacity - 1; // '더 보기' 자리
        for (int i = 0; i < MAX_ROWS; i++) {
            if (i >= shown) {
                v.setViewVisibility(ROW[i], View.GONE);
                continue;
            }
            Store.Item it = items.get(i);
            v.setViewVisibility(ROW[i], View.VISIBLE);
            v.setTextViewText(TITLE[i], it.title);
            v.setTextViewText(TIME[i], it.time == null ? "" : it.time);
            v.setTextColor(TITLE[i], it.done ? Ui.MUTED : Ui.BLACK);
            v.setViewVisibility(EMPTY[i], it.done ? View.GONE : View.VISIBLE);
            v.setViewVisibility(FILL[i], it.done ? View.VISIBLE : View.GONE);
            v.setViewVisibility(TICK[i], it.done ? View.VISIBLE : View.GONE);
            if (it.done) v.setInt(FILL[i], "setColorFilter", store.colorOf(it.catId));
            v.setOnClickPendingIntent(CHECK[i], toggle(c, i, it.key));
            v.setOnClickPendingIntent(ROW[i], open);
        }
        int more = items.size() - shown;
        v.setViewVisibility(R.id.w_more, more > 0 ? View.VISIBLE : View.GONE);
        v.setTextViewText(R.id.w_more, "+" + more + "개 더 보기");
        v.setOnClickPendingIntent(R.id.w_more, open);
        v.setViewVisibility(R.id.w_empty, items.isEmpty() ? View.VISIBLE : View.GONE);
        v.setOnClickPendingIntent(R.id.w_empty, open);
    }

    public static int doneCount(List<Store.Item> items) {
        int n = 0;
        for (Store.Item i : items) if (i.done) n++;
        return n;
    }
}
