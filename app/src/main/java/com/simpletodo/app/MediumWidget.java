package com.simpletodo.app;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.os.Bundle;
import android.widget.RemoteViews;

import java.time.LocalDate;
import java.util.List;

/** 중형 위젯: 날짜 + 진행률 + 오늘 할 일 (체크 상자만 체크, 나머지는 앱 열기) */
public class MediumWidget extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) update(context, manager, id);
        Widgets.scheduleMidnight(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, Bundle newOptions) {
        update(context, manager, id);
    }

    static void update(Context c, AppWidgetManager m, int id) {
        LocalDate today = LocalDate.now();
        List<Store.Item> items = Widgets.today(c);
        int done = Widgets.doneCount(items);

        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_medium);
        v.setTextViewText(R.id.wm_day, String.valueOf(today.getDayOfMonth()));
        v.setTextViewText(R.id.wm_weekday, today.getMonthValue() + "월 · " + Fmt.weekdayLong(today));
        v.setProgressBar(R.id.wm_progress, Math.max(1, items.size()), done, false);
        v.setTextViewText(R.id.wm_count, done + "/" + items.size() + " 완료");
        v.setOnClickPendingIntent(R.id.wm_left, Widgets.openApp(c));
        // 위아래 여백 28dp를 뺀 높이만큼 줄을 채움
        Widgets.fillRows(c, v, items, Widgets.capacity(m, id, 28, 3));
        m.updateAppWidget(id, v);
    }
}
