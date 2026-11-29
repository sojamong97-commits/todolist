package com.simpletodo.app;

import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** 중형·대형 위젯의 오늘 할 일 목록 */
public class TodoWidgetService extends RemoteViewsService {

    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        return new Factory(getApplicationContext());
    }

    static class Factory implements RemoteViewsFactory {
        private final Context context;
        private List<Store.Item> items = new ArrayList<>();

        Factory(Context context) {
            this.context = context;
        }

        @Override
        public void onCreate() {
        }

        @Override
        public void onDataSetChanged() {
            List<Store.Item> all = Store.get(context).itemsFor(LocalDate.now());
            List<Store.Item> sorted = new ArrayList<>();
            for (Store.Item i : all) if (!i.done) sorted.add(i);
            for (Store.Item i : all) if (i.done) sorted.add(i);
            items = sorted;
        }

        @Override
        public void onDestroy() {
            items = new ArrayList<>();
        }

        @Override
        public int getCount() {
            return items.size();
        }

        @Override
        public RemoteViews getViewAt(int position) {
            RemoteViews r = new RemoteViews(context.getPackageName(), R.layout.widget_item);
            if (position < 0 || position >= items.size()) return r;
            Store.Item it = items.get(position);
            r.setTextViewText(R.id.wi_title, it.title);
            r.setTextViewText(R.id.wi_time, it.time == null ? "" : it.time);
            r.setViewVisibility(R.id.wi_box, it.done ? View.GONE : View.VISIBLE);
            r.setViewVisibility(R.id.wi_fill, it.done ? View.VISIBLE : View.GONE);
            r.setViewVisibility(R.id.wi_check, it.done ? View.VISIBLE : View.GONE);
            if (it.done) r.setInt(R.id.wi_fill, "setColorFilter", Store.get(context).colorOf(it.catId));
            r.setTextColor(R.id.wi_title, it.done ? Ui.MUTED : Ui.BLACK);
            Intent fill = new Intent();
            fill.putExtra(WidgetActionReceiver.EXTRA_KEY, it.key);
            r.setOnClickFillInIntent(R.id.wi_root, fill);
            return r;
        }

        @Override
        public RemoteViews getLoadingView() {
            return null;
        }

        @Override
        public int getViewTypeCount() {
            return 1;
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public boolean hasStableIds() {
            return false;
        }
    }
}
