package com.simpletodo.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 예약한 시간이 되면 알림을 띄우고 다음 알림을 예약 */
public class ReminderReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String at = intent.getStringExtra(Reminders.EXTRA_AT);
        if (at != null) Reminders.fire(context, at);
        Reminders.reschedule(context);
    }
}
