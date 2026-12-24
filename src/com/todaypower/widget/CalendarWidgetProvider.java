package com.todaypower.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

/**
 * 桌面「用电日历」小组件：4×4 月历，每格显示当天度数（或电费），今天蓝底高亮，
 * 右上角 ‹ › 切换有数据的月份，点日历本体打开 App 的「日历」页。
 */
public class CalendarWidgetProvider extends AppWidgetProvider {
    public static final String ACTION_PREV = "com.todaypower.widget.CALW_PREV";
    public static final String ACTION_NEXT = "com.todaypower.widget.CALW_NEXT";

    private static final int[] ROW_IDS = {
            R.id.calw_row0, R.id.calw_row1, R.id.calw_row2,
            R.id.calw_row3, R.id.calw_row4, R.id.calw_row5
    };

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        renderAll(context);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (intent == null || intent.getAction() == null) return;
        String action = intent.getAction();
        if (ACTION_PREV.equals(action) || ACTION_NEXT.equals(action)) {
            shiftMonth(context, ACTION_PREV.equals(action) ? -1 : 1);
            renderAll(context);
        } else if (PowerWidgetProvider.ACTION_REFRESH.equals(action)) {
            renderAll(context);
        }
    }

    public static void updateAll(Context context) {
        renderAll(context);
    }

    private static String currentYm() {
        Calendar c = Calendar.getInstance();
        return String.format(Locale.US, "%04d-%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1);
    }

    private static void shiftMonth(Context context, int delta) {
        List<String> months = dataMonths(context);
        if (months.isEmpty()) return;
        String cur = PowerStore.getCalWidgetYm(context);
        if (!months.contains(cur)) cur = months.get(months.size() - 1);
        int idx = months.indexOf(cur) + delta;
        if (idx < 0) idx = 0;
        if (idx >= months.size()) idx = months.size() - 1;
        PowerStore.setCalWidgetYm(context, months.get(idx));
    }

    private static Map<String, Double> readDays(Context context) {
        Map<String, Double> map = new HashMap<>();
        String json = PowerStore.getResult(context);
        if (json.isEmpty()) return map;
        try {
            JSONArray days = new JSONObject(json).optJSONArray("days");
            if (days != null) {
                for (int i = 0; i < days.length(); i++) {
                    JSONObject d = days.optJSONObject(i);
                    if (d == null) continue;
                    String dd = d.optString("day", "");
                    if (dd.length() < 10) continue;
                    map.put(dd.substring(0, 10), d.optDouble("ele", 0));
                }
            }
        } catch (Exception ignored) {
        }
        return map;
    }

    private static List<String> dataMonths(Context context) {
        String json = PowerStore.getResult(context);
        TreeSet<String> set = new TreeSet<>();
        if (!json.isEmpty()) {
            try {
                JSONArray days = new JSONObject(json).optJSONArray("days");
                if (days != null) {
                    for (int i = 0; i < days.length(); i++) {
                        JSONObject d = days.optJSONObject(i);
                        if (d == null) continue;
                        String dd = d.optString("day", "");
                        if (dd.length() >= 10) set.add(dd.substring(0, 7));
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return new ArrayList<>(set);
    }

    private static String trim(double v) {
        try {
            return new java.math.BigDecimal(String.valueOf(v)).stripTrailingZeros().toPlainString();
        } catch (Exception e) {
            return String.format(Locale.CHINA, "%.1f", v);
        }
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    static void renderAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        if (manager == null) return;
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, CalendarWidgetProvider.class));
        if (ids == null || ids.length == 0) return;

        String pkg = context.getPackageName();
        int theme = PowerStore.getTheme(context);
        boolean money = PowerStore.getShowMoney(context);
        Map<String, Double> eleByDay = readDays(context);
        List<String> months = new ArrayList<>(new TreeSet<>(monthKeys(eleByDay)));
        boolean hasData = !eleByDay.isEmpty();

        String ym = PowerStore.getCalWidgetYm(context);
        int idx = -1;
        if (hasData) {
            if (!months.contains(ym)) {
                ym = months.get(months.size() - 1);
                idx = months.size() - 1;
            } else {
                idx = months.indexOf(ym);
            }
        } else {
            ym = currentYm();
        }
        boolean canPrev = idx > 0;
        boolean canNext = idx >= 0 && idx < months.size() - 1;

        String[] ymp = ym.split("-");
        int y = Integer.parseInt(ymp[0]);
        int m = Integer.parseInt(ymp[1]);
        Calendar cal = Calendar.getInstance();
        cal.set(y, m - 1, 1);
        int firstIdx = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7; // 周一为 0
        int dim = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());

        String title = y + "年" + m + "月 用电日历";
        String totalText;
        double sumEle = 0;
        for (Map.Entry<String, Double> en : eleByDay.entrySet()) {
            if (en.getKey().startsWith(ym)) sumEle += en.getValue();
        }
        if (hasData) {
            double monthMoney = PowerStore.monthCost(context, sumEle);
            totalText = "合计 " + trim(round2(sumEle)) + " 度 · 约 " + trim(round2(monthMoney)) + " 元"
                    + (money ? "（数字为元）" : "（数字为度）");
        } else {
            totalText = "登录并获取数据后显示每天用电";
        }

        for (int widgetId : ids) {
            RemoteViews views = new RemoteViews(pkg, R.layout.widget_calendar);
            views.setInt(R.id.calw_root, "setBackgroundResource", Themes.bg(theme));
            views.setTextViewText(R.id.calw_title, title);
            views.setTextColor(R.id.calw_title, Themes.primary(theme));
            views.setTextColor(R.id.calw_prev, canPrev ? Themes.accent(theme) : Themes.dim(theme));
            views.setTextColor(R.id.calw_next, canNext ? Themes.accent(theme) : Themes.dim(theme));
            views.setFloat(R.id.calw_prev, "setAlpha", canPrev ? 1f : 0.35f);
            views.setFloat(R.id.calw_next, "setAlpha", canNext ? 1f : 0.35f);
            views.setTextViewText(R.id.calw_total, totalText);
            views.setTextColor(R.id.calw_total, Themes.accent(theme));

            // 每日数值（跨阶梯按差额算金额）
            Map<Integer, String> valByDay = new HashMap<>();
            Map<Integer, Double> eleInt = new HashMap<>();
            for (int d = 1; d <= dim; d++) {
                String key = String.format(Locale.US, "%s-%02d", ym, d);
                if (!eleByDay.containsKey(key)) continue;
                double ele = eleByDay.get(key);
                eleInt.put(d, ele);
            }
            double cum = 0;
            for (int d = 1; d <= dim; d++) {
                Double ele = eleInt.get(d);
                if (ele == null) continue;
                cum += ele;
                double cost = PowerStore.dayCost(context, ele, cum);
                valByDay.put(d, trim(money ? round2(cost) : ele));
            }

            int totalCells = firstIdx + dim;
            int rows = (totalCells + 6) / 7;
            if (rows < 1) rows = 1;
            if (rows > 6) rows = 6;
            int dayNum = 1;
            for (int r = 0; r < 6; r++) {
                int rowId = ROW_IDS[r];
                if (r >= rows) {
                    views.setViewVisibility(rowId, android.view.View.GONE);
                    continue;
                }
                views.setViewVisibility(rowId, android.view.View.VISIBLE);
                views.removeAllViews(rowId);
                for (int c = 0; c < 7; c++) {
                    int cellIndex = r * 7 + c;
                    RemoteViews cell = new RemoteViews(pkg, R.layout.widget_cal_cell);
                    boolean inMonth = cellIndex >= firstIdx && c < 7 && dayNum <= dim && cellIndex < firstIdx + dim;
                    if (inMonth) {
                        String key = String.format(Locale.US, "%s-%02d", ym, dayNum);
                        boolean isToday = key.equals(today);
                        String val = valByDay.get(dayNum);
                        cell.setTextViewText(R.id.cal_cell_day, String.valueOf(dayNum));
                        cell.setTextViewText(R.id.cal_cell_val, val != null ? val : (hasData ? "–" : ""));
                        if (isToday) {
                            cell.setInt(R.id.cal_cell_root, "setBackgroundResource", R.drawable.widget_cal_today);
                            cell.setTextColor(R.id.cal_cell_day, 0xFFFFFFFF);
                            cell.setTextColor(R.id.cal_cell_val, 0xFFFFFFFF);
                        } else {
                            cell.setTextColor(R.id.cal_cell_day, Themes.secondary(theme));
                            cell.setTextColor(R.id.cal_cell_val, val != null ? Themes.primary(theme) : Themes.dim(theme));
                        }
                        dayNum++;
                    } else {
                        cell.setTextViewText(R.id.cal_cell_day, "");
                        cell.setTextViewText(R.id.cal_cell_val, "");
                    }
                    views.addView(rowId, cell);
                }
            }

            // 点击：本体/标题打开 App 日历页；‹ › 切月
            Intent open = new Intent(context, MainActivity.class);
            open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            open.putExtra("tab", 1);
            PendingIntent piOpen = PendingIntent.getActivity(context, 20, open,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            views.setOnClickPendingIntent(R.id.calw_root, piOpen);
            views.setOnClickPendingIntent(R.id.calw_title, piOpen);

            Intent prev = new Intent(context, CalendarWidgetProvider.class);
            prev.setAction(ACTION_PREV);
            views.setOnClickPendingIntent(R.id.calw_prev, PendingIntent.getBroadcast(context, 21, prev,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
            Intent next = new Intent(context, CalendarWidgetProvider.class);
            next.setAction(ACTION_NEXT);
            views.setOnClickPendingIntent(R.id.calw_next, PendingIntent.getBroadcast(context, 22, next,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));

            manager.updateAppWidget(widgetId, views);
        }
    }

    private static java.util.Set<String> monthKeys(Map<String, Double> eleByDay) {
        java.util.Set<String> set = new java.util.HashSet<>();
        for (String k : eleByDay.keySet()) {
            if (k.length() >= 7) set.add(k.substring(0, 7));
        }
        return set;
    }
}