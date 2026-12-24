package com.todaypower.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;

/** 2×2 桌面小组件；同时作为三种尺寸的公共基类（自动刷新逻辑都在这里）。 */
public class PowerWidgetProvider extends AppWidgetProvider {
    public static final String ACTION_REFRESH = "com.todaypower.widget.ACTION_REFRESH";
    private static final long BACKUP_REFRESH_GAP_MS = 2L * 60L * 60L * 1000L;

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        Widgets.render(context, getClass(), manager, appWidgetIds);
    }

    @Override
    public void onReceive(final Context context, Intent intent) {
        super.onReceive(context, intent);
        if (intent == null) return;
        String action = intent.getAction();
        boolean manual = ACTION_REFRESH.equals(action);
        boolean periodic = AppWidgetManager.ACTION_APPWIDGET_UPDATE.equals(action);
        if (!manual && !periodic) return;
        if (!PowerFetcher.isConfigured(context)) return;
        if (!manual) {
            // 系统周期更新只做兜底：当天设定的刷新时间已到、且那之后还没成功刷新过，才联网
            long now = System.currentTimeMillis();
            long slot = DailyScheduler.lastTriggerMillis(PowerStore.getRefreshTime(context), now);
            if (PowerStore.getLastSuccess(context) >= slot) return;
            if (now - PowerStore.getLastAttempt(context) <= BACKUP_REFRESH_GAP_MS) return;
        }
        PowerStore.markAttempt(context);
        final PendingResult pending = goAsync();
        PowerFetcher.refreshAsync(context.getApplicationContext(), new PowerFetcher.Callback() {
            @Override
            public void onDone(boolean ok, String message) {
                try {
                    pending.finish();
                } catch (Throwable ignored) {
                }
            }
        });
    }

    public static void updateAll(Context context) {
        Widgets.updateAll(context);
    }
}
