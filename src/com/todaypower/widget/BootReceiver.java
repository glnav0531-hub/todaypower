package com.todaypower.widget;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 开机、改时间/时区、App 更新后，重新登记每天定时刷新的闹钟。 */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        DailyScheduler.schedule(context.getApplicationContext());
    }
}
