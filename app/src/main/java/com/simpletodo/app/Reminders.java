package com.simpletodo.app;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

/**
 * 시간 알림: 알림이 켜진 할 일 중 가장 가까운 시각 하나만 예약해 두고,
 * 울리면 그 시각의 할 일들을 알린 뒤 다음 것을 다시 예약한다.
 */
public final class Reminders {
    private Reminders() {}

    public static final String CHANNEL = "reminder";
    public static final String ACTION_FIRE = "com.simpletodo.app.REMIND";
    public static final String EXTRA_AT = "at";

    public static void reschedule(Context c) {
        try {
            AlarmManager am = c.getSystemService(AlarmManager.class);
            if (am == null) return;
            Store s = Store.get(c);
            LocalDateTime now = LocalDateTime.now();
            LocalDate today = now.toLocalDate();
            LocalDateTime best = null;
            for (int d = 0; d < 8; d++) {
                LocalDate day = today.plusDays(d);
                for (Store.Item it : s.itemsFor(day)) {
                    LocalDateTime at = when(it, day);
                    if (at == null || !at.isAfter(now)) continue;
                    if (best == null || at.isBefore(best)) best = at;
                }
            }
            Intent i = new Intent(c, ReminderReceiver.class).setAction(ACTION_FIRE);
            if (best != null) i.putExtra(EXTRA_AT, best.toString());
            PendingIntent pi = PendingIntent.getBroadcast(c, 500, i,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            if (best == null) {
                am.cancel(pi);
                return;
            }
            long ms = best.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi);
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi);
            }
        } catch (Exception ignored) {
        }
    }

    /** 알림이 켜져 있고 시간이 있는 안 끝낸 할 일이면 그 시각 */
    static LocalDateTime when(Store.Item it, LocalDate day) {
        if (!it.remind || it.done || it.time == null || it.time.length() < 5) return null;
        try {
            return day.atTime(LocalTime.parse(it.time.substring(0, 5)));
        } catch (Exception e) {
            return null;
        }
    }

    /** at 시각에 울려야 할 할 일들을 알림으로 보여주기 */
    static void fire(Context c, String atText) {
        try {
            LocalDateTime at = LocalDateTime.parse(atText);
            Store s = Store.get(c);
            List<Store.Item> items = s.itemsFor(at.toLocalDate());
            NotificationManager nm = c.getSystemService(NotificationManager.class);
            if (nm == null) return;
            ensureChannel(nm);
            for (Store.Item it : items) {
                LocalDateTime w = when(it, at.toLocalDate());
                if (w == null || !w.equals(at)) continue;
                Store.Category cat = s.category(it.catId);
                Notification n = new Notification.Builder(c, CHANNEL)
                        .setSmallIcon(R.drawable.ic_notify)
                        .setContentTitle(it.title)
                        .setContentText(it.time + (cat != null ? " · " + cat.name : ""))
                        .setColor(cat != null ? cat.color : Ui.BLACK)
                        .setContentIntent(Widgets.openApp(c))
                        .setAutoCancel(true)
                        .build();
                nm.notify(it.key.hashCode(), n);
            }
        } catch (Exception ignored) {
        }
    }

    static void ensureChannel(NotificationManager nm) {
        if (nm.getNotificationChannel(CHANNEL) == null) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "할 일 시간 알림", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("시간 알림을 켠 할 일을 그 시간에 알려줘요");
            nm.createNotificationChannel(ch);
        }
    }
}
