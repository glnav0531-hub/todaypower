package com.todaypower.widget;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;

/** 每天在用户设定的时间触发一次自动刷新。 */
public final class DailyScheduler {
    public static final String DEFAULT_TIME = "07:30";

    private DailyScheduler() {}

    /** 把 "HH:mm" 解析为 {时, 分}，格式不对时回退到默认 07:30。 */
    public static int[] parse(String hhmm) {
        try {
            if (hhmm != null) {
                String[] p = hhmm.trim().split(":");
                if (p.length == 2) {
                    int h = Integer.parseInt(p[0]);
                    int m = Integer.parseInt(p[1]);
                    if (h >= 0 && h <= 23 && m >= 0 && m <= 59) return new int[]{h, m};
                }
            }
        } catch (Exception ignored) {
        }
        return new int[]{7, 30};
    }

    public static String normalize(String hhmm) {
        int[] hm = parse(hhmm);
        return String.format(java.util.Locale.US, "%02d:%02d", hm[0], hm[1]);
    }

    /** 今天（或下一个）该时间点的时间戳：严格晚于 now。 */
    public static long nextTriggerMillis(String hhmm, long now) {
        int[] hm = parse(hhmm);
        Calendar t = Calendar.getInstance();
        t.setTimeInMillis(now);
        t.set(Calendar.HOUR_OF_DAY, hm[0]);
        t.set(Calendar.MINUTE, hm[1]);
        t.set(Calendar.SECOND, 0);
        t.set(Calendar.MILLISECOND, 0);
        if (t.getTimeInMillis() <= now) t.add(Calendar.DAY_OF_YEAR, 1);
        return t.getTimeInMillis();
    }

    /** 最近一个已经到点的触发时间（用于判断“今天这次”是否已经成功刷新过）。 */
    public static long lastTriggerMillis(String hhmm, long now) {
        int[] hm = parse(hhmm);
        Calendar t = Calendar.getInstance();
        t.setTimeInMillis(now);
        t.set(Calendar.HOUR_OF_DAY, hm[0]);
        t.set(Calendar.MINUTE, hm[1]);
        t.set(Calendar.SECOND, 0);
        t.set(Calendar.MILLISECOND, 0);
        if (t.getTimeInMillis() > now) t.add(Calendar.DAY_OF_YEAR, -1);
        return t.getTimeInMillis();
    }

    public static void schedule(Context ctx) {
        Context app = ctx.getApplicationContext();
        AlarmManager am = (AlarmManager) app.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Intent i = new Intent(app, DailyRefreshReceiver.class);
        i.setAction(DailyRefreshReceiver.ACTION_DAILY);
        PendingIntent pi = PendingIntent.getBroadcast(app, 2, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        long at = nextTriggerMillis(PowerStore.getRefreshTime(app), System.currentTimeMillis());
        boolean exact = false;
        try {
            if (Build.VERSION.SDK_INT >= 31) exact = am.canScheduleExactAlarms();
        } catch (Throwable ignored) {
        }
        try {
            if (exact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            }
        } catch (Throwable ignored) {
            try {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            } catch (Throwable ignored2) {
            }
        }
    }
}
