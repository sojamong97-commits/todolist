package com.simpletodo.app;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Bundle;
import android.widget.RemoteViews;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

/** 대형 위젯: 이번 주 진행 + 디데이 + 오늘 할 일 체크 목록 */
public class LargeWidget extends AppWidgetProvider {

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
        Store store = Store.get(c);
        LocalDate today = LocalDate.now();
        List<Store.Item> items = Widgets.today(c);
        int done = Widgets.doneCount(items);

        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_large);
        v.setTextViewText(R.id.wl_title, Fmt.weekTitle(today));
        Store.Dday dd = store.nextDday(today);
        String ddText = "";
        if (dd != null) {
            try {
                ddText = Fmt.dday(LocalDate.parse(dd.date), today) + " " + dd.title;
            } catch (Exception ignored) {
            }
        }
        v.setTextViewText(R.id.wl_dday, ddText);
        v.setTextViewText(R.id.wl_count, done + "/" + items.size());
        v.setImageViewBitmap(R.id.wl_week, weekBitmap(c, store, today));
        v.setOnClickPendingIntent(R.id.wl_header, Widgets.openApp(c));
        v.setOnClickPendingIntent(R.id.wl_week, Widgets.openApp(c));
        // 머리·이번 주 칸·구분선 등 위쪽 고정 영역 약 151dp를 뺀 높이만큼 줄을 채움
        Widgets.fillRows(c, v, items, Widgets.capacity(m, id, 151, 5));
        m.updateAppWidget(id, v);
    }

    /** 요일 / 달성률 칸 / 날짜를 비트맵 하나로 그림 */
    static Bitmap weekBitmap(Context c, Store store, LocalDate today) {
        float d = c.getResources().getDisplayMetrics().density;
        int w = Math.round(320 * d);
        int h = Math.round(64 * d);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
        text.setTextAlign(Paint.Align.CENTER);
        Paint shape = new Paint(Paint.ANTI_ALIAS_FLAG);

        LocalDate monday = today.with(DayOfWeek.MONDAY);
        float cw = w / 7f;
        for (int i = 0; i < 7; i++) {
            LocalDate day = monday.plusDays(i);
            float cx = cw * i + cw / 2f;

            text.setTypeface(Typeface.DEFAULT);
            text.setTextSize(11 * d);
            text.setColor(Ui.GRAY);
            cv.drawText(Fmt.weekdayShort(i), cx, 12 * d, text);

            RectF box = new RectF(cx - 12 * d, 18 * d, cx + 12 * d, 42 * d);
            FillBox.draw(cv, box, store.stat(day), d, shape);

            String num = String.valueOf(day.getDayOfMonth());
            float cy = 54 * d;
            if (day.equals(today)) {
                shape.setStyle(Paint.Style.FILL);
                shape.setColor(Ui.BLACK);
                cv.drawCircle(cx, cy, 9.5f * d, shape);
                text.setColor(Ui.WHITE);
                text.setTypeface(Typeface.DEFAULT_BOLD);
            } else {
                text.setColor(Ui.BLACK);
                text.setTypeface(Typeface.DEFAULT);
            }
            text.setTextSize(12 * d);
            Paint.FontMetrics fm = text.getFontMetrics();
            cv.drawText(num, cx, cy - (fm.ascent + fm.descent) / 2f, text);
        }
        return b;
    }
}
