package com.simpletodo.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 위젯에서 체크 토글 / 자정 갱신 */
public class WidgetActionReceiver extends BroadcastReceiver {
    public static final String ACTION_TOGGLE = "com.simpletodo.app.TOGGLE";
    public static final String ACTION_REFRESH = "com.simpletodo.app.REFRESH";
    public static final String EXTRA_KEY = "key";

    @Override
    public void onReceive(Context context, Intent intent) {
        String key = intent.getStringExtra(EXTRA_KEY);
        if (ACTION_TOGGLE.equals(intent.getAction()) && key != null) {
            Store.get(context).toggle(key);   // 저장하면서 위젯도 갱신됨
        } else {
            Widgets.updateAll(context);
        }
    }
}
