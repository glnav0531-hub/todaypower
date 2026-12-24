package com.todaypower.widget;

import java.util.Calendar;
import java.util.HashSet;
import java.util.Set;

/** 日期类型：工作日 / 周末 / 法定节假日（2026 年节假日按国务院放假安排整理，仅供参考）。 */
public final class DayType {
    private DayType() {}

    private static final Set<String> HOLIDAYS = new HashSet<>();

    private static void addRange(String from, String to) {
        try {
            String[] a = from.split("-"), b = to.split("-");
            Calendar c = Calendar.getInstance();
            c.set(Integer.parseInt(a[0]), Integer.parseInt(a[1]) - 1, Integer.parseInt(a[2]));
            Calendar e = Calendar.getInstance();
            e.set(Integer.parseInt(b[0]), Integer.parseInt(b[1]) - 1, Integer.parseInt(b[2]));
            while (!c.after(e)) {
                HOLIDAYS.add(String.format("%04d-%02d-%02d", c.get(Calendar.YEAR),
                        c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH)));
                c.add(Calendar.DAY_OF_MONTH, 1);
            }
        } catch (Exception ignored) {
        }
    }

    static {
        // 2026 年主要法定节假日（元旦 / 春节 / 清明 / 劳动节 / 端午 / 中秋 / 国庆）
        addRange("2026-01-01", "2026-01-03");
        addRange("2026-02-15", "2026-02-23");
        addRange("2026-04-04", "2026-04-06");
        addRange("2026-05-01", "2026-05-05");
        addRange("2026-06-19", "2026-06-21");
        addRange("2026-09-25", "2026-09-27");
        addRange("2026-10-01", "2026-10-07");
        addRange("2027-01-01", "2027-01-03");
    }

    private static Calendar cal(String date) {
        try {
            String[] p = date.split("-");
            Calendar c = Calendar.getInstance();
            c.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]), 12, 0, 0);
            c.set(Calendar.MILLISECOND, 0);
            return c;
        } catch (Exception e) {
            return null;
        }
    }

    public static boolean isHoliday(String date) {
        return date != null && HOLIDAYS.contains(date.substring(0, Math.min(10, date.length())));
    }

    public static boolean isWeekend(String date) {
        Calendar c = cal(date);
        if (c == null) return false;
        int w = c.get(Calendar.DAY_OF_WEEK);
        return w == Calendar.SATURDAY || w == Calendar.SUNDAY;
    }

    public static String weekName(String date) {
        Calendar c = cal(date);
        if (c == null) return "";
        String[] names = {"周日", "周一", "周二", "周三", "周四", "周五", "周六"};
        return names[c.get(Calendar.DAY_OF_WEEK) - 1];
    }

    /** 如：节假日 / 周末 / 工作日 */
    public static String kind(String date) {
        if (isHoliday(date)) return "节假日";
        if (isWeekend(date)) return "周末";
        return "工作日";
    }
}
