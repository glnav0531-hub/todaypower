package com.todaypower.widget;

import android.content.Context;
import android.content.SharedPreferences;

/** 本机存储：账号配置、会话、最近一次结果。所有内容只留在手机本地。 */
public final class PowerStore {
    private static final String PREF = "today_power";

    private PowerStore() {}

    private static SharedPreferences sp(Context ctx) {
        return ctx.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public static String getAccount(Context c) { return sp(c).getString("account", ""); }
    public static String getAlt(Context c) { return sp(c).getString("alt", ""); }
    public static String getMd5(Context c) { return sp(c).getString("md5", ""); }
    public static String getSession(Context c) { return sp(c).getString("session", ""); }
    /** 上次保存的 Cookie，用来在进程被杀后接着用旧会话（少一次登录）。 */
    public static String getCookies(Context c) { return sp(c).getString("cookies", ""); }
    public static void setCookies(Context c, String json) {
        sp(c).edit().putString("cookies", json == null ? "" : json).apply();
    }
    public static String getResult(Context c) { return sp(c).getString("result", ""); }
    public static String getError(Context c) { return sp(c).getString("error", ""); }
    public static String getAccounts(Context c) { return sp(c).getString("accounts", ""); }
    public static String getSelectedCons(Context c) { return sp(c).getString("selectedCons", ""); }
    public static String getPriceText(Context c) {
        String t = sp(c).getString("price", "0.6");
        return t == null || t.trim().isEmpty() ? "0.6" : t.trim();
    }

    public static double getManualPrice(Context c) {
        try {
            double v = Double.parseDouble(getPriceText(c));
            return (v > 0 && v < 100) ? v : 0.6;
        } catch (Exception e) {
            return 0.6;
        }
    }

    public static String getPriceMode(Context c) {
        return "manual".equals(sp(c).getString("priceMode", "auto")) ? "manual" : "auto";
    }

    public static void setPriceMode(Context c, String mode) {
        sp(c).edit().putString("priceMode", "manual".equals(mode) ? "manual" : "auto").apply();
    }

    /** 用户手动指定的省份下标；-1 表示按电表地址自动识别。 */
    public static int getProvinceIndex(Context c) { return sp(c).getInt("province", -1); }

    public static void setProvinceIndex(Context c, int idx) { sp(c).edit().putInt("province", idx).apply(); }

    public static int resolveProvince(Context c) {
        int i = getProvinceIndex(c);
        if (i >= 0 && i < Tariff.PROVINCES.length) return i;
        int inf = Tariff.inferFromText(sp(c).getString("result", ""));
        if (inf >= 0) return inf;
        inf = Tariff.inferFromText(sp(c).getString("accounts", ""));
        if (inf >= 0) return inf;
        int hn = Tariff.indexOf("湖南");
        return hn >= 0 ? hn : 0;
    }

    public static double getResultMonthKwh(Context c) {
        String json = sp(c).getString("result", "");
        if (json == null || json.isEmpty()) return 0;
        try {
            return new org.json.JSONObject(json).optDouble("monthKwh", 0);
        } catch (Exception e) {
            return 0;
        }
    }

    public static void setPrice(Context c, String text) {
        String t = text == null ? "" : text.trim();
        try {
            double v = Double.parseDouble(t);
            if (v > 0 && v < 100) sp(c).edit().putString("price", t).apply();
        } catch (Exception ignored) {
        }
    }

    /** 当前计费单价（元/度）：手动模式取手动价；自动模式取本月所处阶梯档位单价。 */
    public static double getPrice(Context c) {
        if ("manual".equals(getPriceMode(c))) return getManualPrice(c);
        return Tariff.priceFor(resolveProvince(c), getResultMonthKwh(c));
    }

    /** 本月累计电量对应的电费（元）。 */
    public static double monthCost(Context c, double monthKwh) {
        if ("manual".equals(getPriceMode(c))) return monthKwh * getManualPrice(c);
        return Tariff.cost(resolveProvince(c), monthKwh);
    }

    /** 给定累计用电量算电费（手动价直接乘；自动价按阶梯表算）。 */
    public static double costOf(Context c, double kwh) {
        if (kwh <= 0) return 0;
        if ("manual".equals(getPriceMode(c))) return kwh * getManualPrice(c);
        return Tariff.cost(resolveProvince(c), kwh);
    }

    /** 某一天用电量对应的电费（元）：自动模式下跨档时按实际差额算。 */
    public static double dayCost(Context c, double dayKwh, double monthKwh) {
        if ("manual".equals(getPriceMode(c))) return dayKwh * getManualPrice(c);
        int prov = resolveProvince(c);
        double before = Math.max(0, monthKwh - dayKwh);
        return Tariff.cost(prov, monthKwh) - Tariff.cost(prov, before);
    }

    public static String getCity(Context c) { return sp(c).getString("city", ""); }
    public static void setCity(Context c, String city) { sp(c).edit().putString("city", city == null ? "" : city.trim()).apply(); }

    /** 城市：用户填的优先；否则按电表地址里的城市推断；再不行默认长沙。 */
    public static String resolveCity(Context c) {
        String city = getCity(c);
        if (!city.isEmpty()) return city;
        String inf = Tariff.inferCity(sp(c).getString("result", ""));
        if (!inf.isEmpty()) return inf;
        return "长沙";
    }

    /** 桌面用电日历小组件当前显示的月份（yyyy-MM，空表示自动取最新有数据的月份）。 */
    public static String getCalWidgetYm(Context c) { return sp(c).getString("calWidgetYm", ""); }
    public static void setCalWidgetYm(Context c, String ym) { sp(c).edit().putString("calWidgetYm", ym == null ? "" : ym).apply(); }

    public static String getWeather(Context c) { return sp(c).getString("weather", ""); }
    public static void setWeather(Context c, String json) { sp(c).edit().putString("weather", json == null ? "" : json).apply(); }

    public static boolean getShowMoney(Context c) { return sp(c).getBoolean("showMoney", false); }

    public static void setShowMoney(Context c, boolean v) { sp(c).edit().putBoolean("showMoney", v).apply(); }

    public static boolean getShowBalance(Context c) { return sp(c).getBoolean("showBalance", true); }
    public static boolean getShowMonth(Context c) { return sp(c).getBoolean("showMonth", true); }
    public static boolean getShowPlace(Context c) { return sp(c).getBoolean("showPlace", true); }
    public static boolean getShowFooter(Context c) { return sp(c).getBoolean("showFooter", true); }

    public static void setShowBalance(Context c, boolean v) { sp(c).edit().putBoolean("showBalance", v).apply(); }
    public static void setShowMonth(Context c, boolean v) { sp(c).edit().putBoolean("showMonth", v).apply(); }
    public static void setShowPlace(Context c, boolean v) { sp(c).edit().putBoolean("showPlace", v).apply(); }
    public static void setShowFooter(Context c, boolean v) { sp(c).edit().putBoolean("showFooter", v).apply(); }

    public static int getTheme(Context c) { return Themes.normalize(sp(c).getInt("theme", 0)); }

    public static void setTheme(Context c, int idx) { sp(c).edit().putInt("theme", Themes.normalize(idx)).apply(); }

    public static String getRefreshTime(Context c) {
        return DailyScheduler.normalize(sp(c).getString("refreshTime", DailyScheduler.DEFAULT_TIME));
    }

    public static void setRefreshTime(Context c, String hhmm) {
        sp(c).edit().putString("refreshTime", DailyScheduler.normalize(hhmm)).apply();
    }

    public static void saveAccounts(Context c, String json) {
        sp(c).edit().putString("accounts", json == null ? "" : json).apply();
    }

    public static void setSelectedCons(Context c, String cons) {
        sp(c).edit().putString("selectedCons", cons == null ? "" : cons).apply();
    }
    public static long getLastAttempt(Context c) { return sp(c).getLong("lastAttempt", 0); }
    public static long getLastSuccess(Context c) { return sp(c).getLong("lastSuccess", 0); }

    /** 今天（北京时间）是否已经成功取过一次数。用电数据一天只更新一次，取过就不用再登一次。 */
    public static boolean isFreshToday(Context c) {
        long t = getLastSuccess(c);
        if (t <= 0) return false;
        java.util.Calendar a = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Shanghai"));
        a.setTimeInMillis(t);
        java.util.Calendar b = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Shanghai"));
        return a.get(java.util.Calendar.YEAR) == b.get(java.util.Calendar.YEAR)
                && a.get(java.util.Calendar.DAY_OF_YEAR) == b.get(java.util.Calendar.DAY_OF_YEAR);
    }

    /** 今天这次成功取数的时间，形如 “07:31”。 */
    public static String lastSuccessText(Context c) {
        long t = getLastSuccess(c);
        if (t <= 0) return "";
        java.util.Calendar a = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Shanghai"));
        a.setTimeInMillis(t);
        return String.format(java.util.Locale.US, "%02d:%02d",
                a.get(java.util.Calendar.HOUR_OF_DAY), a.get(java.util.Calendar.MINUTE));
    }

    public static void saveConfig(Context c, String account, String alt, String md5) {
        SharedPreferences.Editor e = sp(c).edit();
        e.putString("account", account);
        e.putString("alt", alt == null ? "" : alt);
        if (md5 != null && !md5.isEmpty()) e.putString("md5", md5);
        e.apply();
    }

    public static void saveSession(Context c, String json) {
        sp(c).edit().putString("session", json).apply();
    }

    public static void saveResult(Context c, String json) {
        long now = System.currentTimeMillis();
        sp(c).edit().putString("result", json).putString("error", "")
                .putLong("lastSuccess", now).putLong("lastAttempt", now).apply();
    }

    public static void setError(Context c, String msg) {
        sp(c).edit().putString("error", msg == null ? "" : msg)
                .putLong("lastAttempt", System.currentTimeMillis()).apply();
    }

    public static void markAttempt(Context c) {
        sp(c).edit().putLong("lastAttempt", System.currentTimeMillis()).apply();
    }

    /** 是否已经登录过（账号、密码摘要和至少一次成功结果都还在）。 */
    public static boolean isLoggedIn(Context c) {
        String acct = getAccount(c);
        String md5 = getMd5(c);
        return !acct.isEmpty() && !md5.isEmpty()
                && (!getAccounts(c).isEmpty() || !getResult(c).isEmpty());
    }

    /** 退出登录：只清账号/会话/取数结果，保留主题、电价、城市等偏好设置。 */
    public static void clearLogin(Context c) {
        sp(c).edit().remove("account").remove("alt").remove("md5").remove("session").remove("cookies")
                .remove("result").remove("error").remove("accounts").remove("selectedCons")
                .remove("weather").remove("lastSuccess").remove("lastAttempt").apply();
    }
}
