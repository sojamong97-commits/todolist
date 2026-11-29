package com.simpletodo.app;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.widget.RemoteViews;

import java.time.LocalDate;
import java.util.List;

/** 소형 위젯: 오늘 진행률 + 남은 할 일 */
public class SmallWidget extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) update(context, manager, id);
        Widgets.scheduleMidnight(context);
    }

    static void update(Context c, AppWidgetManager m, int id) {
        LocalDate today = LocalDate.now();
        List<Store.Item> items = Store.get(c).itemsFor(today);
        int done = Widgets.doneCount(items);

        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_small);
        v.setTextViewText(R.id.ws_date, Fmt.shortDate(today));
        v.setTextViewText(R.id.ws_count, done + "/" + items.size());
        v.setProgressBar(R.id.ws_progress, Math.max(1, items.size()), done, false);

        StringBuilder rest = new StringBuilder();
        int shown = 0;
        for (Store.Item it : items) {
            if (it.done) continue;
            if (shown == 3) break;
            if (shown > 0) rest.append('\n');
            rest.append(it.title);
            shown++;
        }
        if (items.isEmpty()) rest.append("오늘 할 일이 없어요");
        else if (shown == 0) rest.append("모두 끝냈어요!");
        v.setTextViewText(R.id.ws_rest, rest.toString());

        v.setOnClickPendingIntent(R.id.ws_root, Widgets.openApp(c));
        m.updateAppWidget(id, v);
    }
}
