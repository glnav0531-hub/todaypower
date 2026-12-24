package com.todaypower.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** 三种尺寸（2×2 / 4×2 / 4×4）的小组件渲染，统一套用所选配色。 */
public final class Widgets {
    public static final int KIND_SMALL = 0;
    public static final int KIND_WIDE = 1;
    public static final int KIND_LARGE = 2;

    private Widgets() {}

    static final Class<?>[] PROVIDERS = {
            PowerWidgetProvider.class, PowerWidgetWideProvider.class, PowerWidgetLargeProvider.class
    };

    static int layoutFor(Class<?> cls) {
        if (cls == PowerWidgetWideProvider.class) return R.layout.widget_power_wide;
        if (cls == PowerWidgetLargeProvider.class) return R.layout.widget_power_large;
        return R.layout.widget_power;
    }

    static int kindFor(Class<?> cls) {
        if (cls == PowerWidgetWideProvider.class) return KIND_WIDE;
        if (cls == PowerWidgetLargeProvider.class) return KIND_LARGE;
        return KIND_SMALL;
    }

    public static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        if (manager == null) return;
        for (Class<?> cls : PROVIDERS) {
            int[] ids = manager.getAppWidgetIds(new ComponentName(context, cls));
            if (ids != null && ids.length > 0) render(context, cls, manager, ids);
        }
        try {
            CalendarWidgetProvider.updateAll(context);
        } catch (Throwable ignored) {
        }
    }

    static double round2(double v) { return Math.round(v * 100.0) / 100.0; }

    static String trimNumber(double v) {
        try {
            return new java.math.BigDecimal(String.valueOf(v)).stripTrailingZeros().toPlainString();
        } catch (Exception e) {
            return String.format(Locale.CHINA, "%.2f", v);
        }
    }

    static void render(Context context, Class<?> providerCls, AppWidgetManager manager, int[] ids) {
        String json = PowerStore.getResult(context);
        String error = PowerStore.getError(context);
        JSONObject r = null;
        if (!json.isEmpty()) {
            try {
                r = new JSONObject(json);
            } catch (Exception ignored) {
            }
        }
        int layout = layoutFor(providerCls);
        int kind = kindFor(providerCls);
        int theme = PowerStore.getTheme(context);
        String pkg = context.getPackageName();

        boolean showMoney = PowerStore.getShowMoney(context);
        double price = PowerStore.getPrice(context);

        // 最近几天（大版用）
        List<String> recentDays = new ArrayList<>();
        if (r != null) {
            JSONArray days = r.optJSONArray("days");
            if (days != null) {
                for (int i = days.length() - 1; i >= 0 && recentDays.size() < 4; i--) {
                    JSONObject d = days.optJSONObject(i);
                    if (d == null) continue;
                    String dd = d.optString("day", "");
                    if (dd.length() >= 10) dd = dd.substring(5);
                    double ele = d.optDouble("ele", 0);
                    String val = showMoney
                            ? trimNumber(round2(ele * price)) + " 元"
                            : trimNumber(ele) + " 度";
                    recentDays.add(dd + "        " + val);
                }
            }
        }

        boolean hasBalance = r != null && r.optBoolean("hasBalance", false);
        double balance = r != null ? r.optDouble("balance", 0) : 0;
        double estiAmt = r != null ? r.optDouble("estiAmt", 0) : 0;
        String rPlace = r != null ? r.optString("place", "") : "";
        boolean optBalance = PowerStore.getShowBalance(context);
        boolean optMonth = PowerStore.getShowMonth(context);
        boolean optPlace = PowerStore.getShowPlace(context);
        boolean optFooter = PowerStore.getShowFooter(context);
        int visibleOpt = (hasBalance && optBalance ? 1 : 0) + (optMonth ? 1 : 0)
                + (!rPlace.isEmpty() && optPlace ? 1 : 0) + (optFooter ? 1 : 0);
        float smallValueSp = visibleOpt >= 4 ? 27f : visibleOpt == 3 ? 30f : visibleOpt == 2 ? 34f : visibleOpt == 1 ? 38f : 42f;
        String balanceShort = "余额 " + trimNumber(Math.abs(balance) < 0.005 ? 0 : balance) + " 元";
        String balanceLong = balanceShort;
        if (estiAmt > 0) balanceLong = balanceLong + " · 应缴 " + trimNumber(estiAmt) + " 元";

        for (int id : ids) {
            RemoteViews views = new RemoteViews(pkg, layout);

            // 配色
            views.setInt(R.id.widget_root, "setBackgroundResource", Themes.bg(theme));
            views.setTextColor(R.id.tv_title, Themes.primary(theme));
            views.setTextColor(R.id.tv_date, Themes.dim(theme));
            views.setTextColor(R.id.tv_value, Themes.primary(theme));
            views.setTextColor(R.id.tv_unit, Themes.secondary(theme));
            views.setTextColor(R.id.tv_month, Themes.secondary(theme));
            views.setTextColor(R.id.tv_place, Themes.accent(theme));
            views.setTextColor(R.id.tv_status, Themes.dim(theme));
            views.setTextColor(R.id.tv_refresh, Themes.accent(theme));
            boolean showBal = kind != KIND_SMALL || optBalance;
            boolean showMonth = kind != KIND_SMALL || optMonth;
            boolean showPlace = kind != KIND_SMALL || optPlace;
            boolean showFooter = kind != KIND_SMALL || optFooter;
            if (kind == KIND_SMALL) {
                views.setTextViewTextSize(R.id.tv_value, TypedValue.COMPLEX_UNIT_SP, smallValueSp);
            }
            if (hasBalance && showBal) {
                views.setViewVisibility(R.id.tv_balance, View.VISIBLE);
                views.setTextColor(R.id.tv_balance, Themes.money(theme));
                views.setTextViewText(R.id.tv_balance, kind == KIND_LARGE ? ("电费" + balanceLong) : balanceShort);
            } else {
                views.setViewVisibility(R.id.tv_balance, View.GONE);
            }
            views.setViewVisibility(R.id.tv_month, showMonth ? View.VISIBLE : View.GONE);
            if (!showPlace) views.setViewVisibility(R.id.tv_place, View.GONE);
            if (kind == KIND_SMALL) {
                views.setViewVisibility(R.id.row_footer, showFooter ? View.VISIBLE : View.GONE);
            }
            if (kind == KIND_LARGE) {
                int[] dIds = {R.id.tv_d1, R.id.tv_d2, R.id.tv_d3, R.id.tv_d4};
                for (int dId : dIds) {
                    views.setTextColor(dId, Themes.secondary(theme));
                    views.setTextViewText(dId, "");
                }
            }

            if (r != null) {
                String day = r.optString("latestDay", "");
                double kwh = r.optDouble("latestKwh", 0);
                double monthKwh = r.optDouble("monthKwh", 0);
                String month = r.optString("month", "");
                long updatedAt = r.optLong("updatedAt", 0);
                String today = java.time.LocalDate.now(java.time.ZoneId.of("Asia/Shanghai")).toString();
                String yesterday = java.time.LocalDate.now(java.time.ZoneId.of("Asia/Shanghai")).minusDays(1).toString();

                String title;
                if (day.equals(today)) title = "今日用电";
                else if (day.equals(yesterday)) title = "昨日用电";
                else title = "最新用电";

                views.setTextViewText(R.id.tv_title, title);
                views.setTextViewText(R.id.tv_date, day.length() >= 10 ? day.substring(5) : day);
                double dayMoney = PowerStore.dayCost(context, kwh, monthKwh);
                double monthMoney = PowerStore.monthCost(context, monthKwh);
                views.setTextViewText(R.id.tv_value, trimNumber(showMoney ? round2(dayMoney) : kwh));
                views.setTextViewText(R.id.tv_unit, showMoney ? "元" : "度");
                String monthLabel = month.length() == 7 ? month.substring(5) + "月" : "本月";
                if (showMoney) {
                    views.setTextViewText(R.id.tv_month,
                            monthLabel + "电费 " + trimNumber(round2(monthMoney)) + " 元");
                } else {
                    views.setTextViewText(R.id.tv_month, monthLabel + "已用 " + trimNumber(monthKwh) + " 度");
                }
                String place = rPlace;
                if (place.isEmpty() || !showPlace) {
                    views.setViewVisibility(R.id.tv_place, View.GONE);
                } else {
                    views.setViewVisibility(R.id.tv_place, View.VISIBLE);
                    views.setTextViewText(R.id.tv_place, place);
                }
                String when = updatedAt > 0
                        ? new SimpleDateFormat("HH:mm", Locale.CHINA).format(new Date(updatedAt)) + " 更新"
                        : "";
                if (error != null && !error.isEmpty()) when = when + " · 刷新失败";
                views.setTextViewText(R.id.tv_status, kind == KIND_WIDE && when.isEmpty() ? "" : when);
                if (kind == KIND_LARGE) {
                    int[] dIds = {R.id.tv_d1, R.id.tv_d2, R.id.tv_d3, R.id.tv_d4};
                    for (int i = 0; i < dIds.length; i++) {
                        views.setTextViewText(dIds[i], i < recentDays.size() ? recentDays.get(i) : "");
                    }
                }
            } else {
                views.setTextViewText(R.id.tv_title, "今日用电");
                views.setTextViewText(R.id.tv_date, "");
                views.setTextViewText(R.id.tv_value, "--");
                views.setTextViewText(R.id.tv_unit, "度");
                views.setViewVisibility(R.id.tv_month, View.VISIBLE);
                views.setTextViewText(R.id.tv_month, error != null && !error.isEmpty() ? error : "点按打开，填写账号后获取");
                views.setTextViewText(R.id.tv_place, "");
                views.setViewVisibility(R.id.tv_place, View.GONE);
                views.setTextViewText(R.id.tv_balance, "");
                views.setViewVisibility(R.id.tv_balance, View.GONE);
                views.setTextViewText(R.id.tv_status, "");
            }

            Intent open = new Intent(context, MainActivity.class);
            open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent piOpen = PendingIntent.getActivity(context, 0, open,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            views.setOnClickPendingIntent(R.id.widget_root, piOpen);
            views.setOnClickPendingIntent(R.id.tv_value, piOpen);

            Intent refresh = new Intent(context, providerCls);
            refresh.setAction(PowerWidgetProvider.ACTION_REFRESH);
            PendingIntent piRefresh = PendingIntent.getBroadcast(context, 10 + kind, refresh,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            views.setOnClickPendingIntent(R.id.tv_refresh, piRefresh);

            manager.updateAppWidget(id, views);
        }
    }
}
