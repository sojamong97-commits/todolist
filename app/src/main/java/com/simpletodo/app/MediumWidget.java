package com.simpletodo.app;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.widget.RemoteViews;

import java.time.LocalDate;
import java.util.List;

/** 중형 위젯: 날짜 + 진행률 + 오늘 할 일 체크 목록 */
public class MediumWidget extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) update(context, manager, id);
        manager.notifyAppWidgetViewDataChanged(ids, R.id.w_list);
        Widgets.scheduleMidnight(context);
    }

    static void update(Context c, AppWidgetManager m, int id) {
        LocalDate today = LocalDate.now();
        List<Store.Item> items = Store.get(c).itemsFor(today);
        int done = Widgets.doneCount(items);

        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_medium);
        v.setTextViewText(R.id.wm_day, String.valueOf(today.getDayOfMonth()));
        v.setTextViewText(R.id.wm_weekday, today.getMonthValue() + "월 · " + Fmt.weekdayLong(today));
        v.setProgressBar(R.id.wm_progress, Math.max(1, items.size()), done, false);
        v.setTextViewText(R.id.wm_count, done + "/" + items.size() + " 완료");
        v.setOnClickPendingIntent(R.id.wm_left, Widgets.openApp(c));
        Widgets.bindList(c, v, id);
        m.updateAppWidget(id, v);
    }
}
