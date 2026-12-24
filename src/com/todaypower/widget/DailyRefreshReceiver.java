package com.todaypower.widget;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 每天定时闹钟触发：先排好明天的闹钟，再联网取一次数。 */
public class DailyRefreshReceiver extends BroadcastReceiver {
    public static final String ACTION_DAILY = "com.todaypower.widget.ACTION_DAILY_REFRESH";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !ACTION_DAILY.equals(intent.getAction())) return;
        final Context app = context.getApplicationContext();
        DailyScheduler.schedule(app);
        if (!PowerFetcher.isConfigured(app)) return;
        PowerStore.markAttempt(app);
        final PendingResult pending = goAsync();
        PowerFetcher.refreshAsync(app, new PowerFetcher.Callback() {
            @Override
            public void onDone(boolean ok, String message) {
                try {
                    pending.finish();
                } catch (Throwable ignored) {
                }
            }
        });
    }
}
