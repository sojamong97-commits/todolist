package com.simpletodo.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.widget.RemoteViews;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/** 모든 위젯 갱신 + 자정 갱신 예약 */
public final class Widgets {
    private Widgets() {}

    public static void updateAll(Context c) {
        try {
            AppWidgetManager m = AppWidgetManager.getInstance(c);
            if (m == null) return;

            int[] small = m.getAppWidgetIds(new ComponentName(c, SmallWidget.class));
            for (int id : small) SmallWidget.update(c, m, id);

            int[] medium = m.getAppWidgetIds(new ComponentName(c, MediumWidget.class));
            for (int id : medium) MediumWidget.update(c, m, id);
            if (medium.length > 0) m.notifyAppWidgetViewDataChanged(medium, R.id.w_list);

            int[] large = m.getAppWidgetIds(new ComponentName(c, LargeWidget.class));
            for (int id : large) LargeWidget.update(c, m, id);
            if (large.length > 0) m.notifyAppWidgetViewDataChanged(large, R.id.w_list);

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

    public static PendingIntent openApp(Context c) {
        Intent i = new Intent(c, MainActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(c, 200, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** 목록 항목을 누르면 체크가 토글되도록 하는 템플릿 (항목별 key는 fill-in으로 채움) */
    public static PendingIntent toggleTemplate(Context c) {
        Intent i = new Intent(c, WidgetActionReceiver.class).setAction(WidgetActionReceiver.ACTION_TOGGLE);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 31) flags |= PendingIntent.FLAG_MUTABLE;
        return PendingIntent.getBroadcast(c, 300, i, flags);
    }

    /** 목록 위젯에 오늘 할 일 목록 연결 */
    public static void bindList(Context c, RemoteViews v, int widgetId) {
        Intent svc = new Intent(c, TodoWidgetService.class);
        svc.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId);
        svc.setData(Uri.parse(svc.toUri(Intent.URI_INTENT_SCHEME)));
        v.setRemoteAdapter(R.id.w_list, svc);
        v.setEmptyView(R.id.w_list, R.id.w_empty);
        v.setPendingIntentTemplate(R.id.w_list, toggleTemplate(c));
    }

    public static int doneCount(List<Store.Item> items) {
        int n = 0;
        for (Store.Item i : items) if (i.done) n++;
        return n;
    }
}
