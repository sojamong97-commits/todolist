package com.simpletodo.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 재부팅, 시간 변경, 앱 업데이트 후 위젯 다시 그리기 */
public class SystemEventReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        Widgets.updateAll(context);
        Reminders.reschedule(context);
    }
}
