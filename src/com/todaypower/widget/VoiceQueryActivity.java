package com.todaypower.widget;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 语音助手查询页：给手机自带语音助手（小爱同学 / 小艺 / Breeno / Jovi 等）调用。
 * 入口：桌面图标长按快捷方式、todaypower://voice?what=month、或 action VOICE_QUERY + extra what。
 * 打开后大字展示结果并自动语音播报，方便语音助手识屏朗读。
 */
public class VoiceQueryActivity extends Activity {

    public static final String ACTION_VOICE = "com.todaypower.widget.action.VOICE_QUERY";

    private TextView tvBadge, tvHeadline, tvSub, tvDetail, tvSpeak, tvRefresh, tvOpen, tvLogin, tvAddress;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private boolean destroyed = false;
    private String pendingSpeak = "";
    private String what = "all";
    private String speakText = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setStatusBarColor(0xFF0B1B34);
        setContentView(R.layout.activity_voice);

        tvBadge = (TextView) findViewById(R.id.tv_voice_badge);
        tvHeadline = (TextView) findViewById(R.id.tv_voice_headline);
        tvSub = (TextView) findViewById(R.id.tv_voice_sub);
        tvDetail = (TextView) findViewById(R.id.tv_voice_detail);
        tvAddress = (TextView) findViewById(R.id.tv_voice_address);
        tvSpeak = (TextView) findViewById(R.id.btn_voice_again);
        tvRefresh = (TextView) findViewById(R.id.btn_voice_refresh);
        tvOpen = (TextView) findViewById(R.id.btn_voice_open);
        tvLogin = (TextView) findViewById(R.id.btn_voice_login);

        what = resolveWhat(getIntent());
        tvSpeak.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                speak(speakText);
            }
        });
        tvRefresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!PowerFetcher.isConfigured(VoiceQueryActivity.this)) {
                    Toast.makeText(VoiceQueryActivity.this, "请先登录网上国网账号", Toast.LENGTH_SHORT).show();
                    return;
                }
                tvRefresh.setText("刷新中…");
                tvRefresh.setEnabled(false);
                PowerFetcher.refreshAsync(VoiceQueryActivity.this, new PowerFetcher.Callback() {
                    @Override
                    public void onDone(final boolean ok, final String message) {
                        if (destroyed) return;
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                tvRefresh.setText("刷新数据");
                                tvRefresh.setEnabled(true);
                                if (!ok) Toast.makeText(VoiceQueryActivity.this,
                                        "刷新失败：" + (message == null ? "请稍后再试" : message), Toast.LENGTH_SHORT).show();
                                render(ok);
                            }
                        });
                    }
                });
            }
        });
        tvOpen.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(VoiceQueryActivity.this, MainActivity.class);
                i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(i);
                finish();
            }
        });
        tvLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(VoiceQueryActivity.this, LoginActivity.class);
                i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(i);
                finish();
            }
        });

        try {
            tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
                @Override
                public void onInit(int status) {
                    if (status == TextToSpeech.SUCCESS && tts != null) {
                        int r = tts.setLanguage(Locale.CHINA);
                        ttsReady = r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED;
                        if (ttsReady && !pendingSpeak.isEmpty()) {
                            tts.speak(pendingSpeak, TextToSpeech.QUEUE_FLUSH, null, "voice_query");
                            pendingSpeak = "";
                        }
                    }
                }
            });
        } catch (Exception ignored) {
            ttsReady = false;
        }
        render(false);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        what = resolveWhat(intent);
        render(false);
    }

    private void speak(String text) {
        if (text == null || text.isEmpty()) return;
        try {
            if (ttsReady && tts != null) {
                tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "voice_query");
            } else {
                pendingSpeak = text;
            }
        } catch (Exception ignored) {
        }
    }

    private String resolveWhat(Intent intent) {
        String w = intent == null ? null : intent.getStringExtra("what");
        if (w == null && intent != null && intent.getData() != null) {
            Uri u = intent.getData();
            w = u.getQueryParameter("what");
            if (w == null) w = u.getHost();
        }
        if (w == null && intent != null) {
            String q = intent.getStringExtra("q");
            if (q == null) q = intent.getStringExtra(Intent.EXTRA_TEXT);
            if (q == null) q = intent.getStringExtra("query");
            w = guessWhat(q);
        }
        if (w == null) w = "all";
        w = w.trim().toLowerCase(Locale.ROOT);
        if (w.equals("bill") || w.equals("money") || w.equals("cost") || w.equals("fee")) w = "balance";
        if (w.equals("today") || w.equals("day") || w.equals("latest")) w = "today";
        if (w.equals("month") || w.equals("summary")) w = "month";
        if (w.equals("forecast") || w.equals("predict")) w = "forecast";
        if (!w.equals("month") && !w.equals("today") && !w.equals("balance") && !w.equals("forecast")) w = "all";
        return w;
    }

    private String guessWhat(String q) {
        if (q == null || q.trim().isEmpty()) return null;
        if (q.contains("余额") || q.contains("欠费") || q.contains("多少钱") || q.contains("电费"))
            return q.contains("余额") || q.contains("欠费") ? "balance" : "all";
        if (q.contains("预测") || q.contains("预计") || q.contains("下月")) return "forecast";
        if (q.contains("今天") || q.contains("今日") || q.contains("昨天") || q.contains("最近")) return "today";
        if (q.contains("本月") || q.contains("这个月") || q.contains("用电量") || q.contains("多少度")) return "month";
        return null;
    }

    private static String f1(double v) {
        if (Math.abs(v - Math.round(v)) < 0.05) return String.valueOf(Math.round(v));
        return String.format(Locale.US, "%.1f", v);
    }

    private void render(boolean justRefreshed) {
        boolean logged = PowerStore.isLoggedIn(this);
        String json = PowerStore.getResult(this);
        if (!logged || json.isEmpty()) {
            tvBadge.setText("语音查询 · 今日用电");
            tvHeadline.setText("还没有用电数据");
            tvSub.setText(logged ? "已登录，但还没获取到电量" : "先登录网上国网，语音助手才能查到你的用电");
            tvDetail.setText(logged ? "点下面的「刷新数据」马上取一次。" : "登录只保存在本机，不会上传到别处。");
            tvAddress.setText("");
            tvLogin.setVisibility(logged ? View.GONE : View.VISIBLE);
            tvRefresh.setVisibility(logged ? View.VISIBLE : View.GONE);
            tvSpeak.setVisibility(View.GONE);
            tvOpen.setVisibility(View.VISIBLE);
            speakText = logged ? "还没有获取到用电数据，请先在今日用电里刷新一下。" : "还没有登录网上国网，请先打开今日用电登录账号。";
            speak(speakText);
            return;
        }

        JSONObject r;
        try {
            r = new JSONObject(json);
        } catch (Exception e) {
            tvHeadline.setText("数据读取失败");
            tvSub.setText("点「刷新数据」重新获取");
            tvDetail.setText("");
            return;
        }

        double monthKwh = r.optDouble("monthKwh", 0);
        double latestKwh = r.optDouble("latestKwh", 0);
        String latestDay = r.optString("latestDay", "");
        if (latestDay.length() >= 10) latestDay = latestDay.substring(5);
        boolean hasBalance = r.optBoolean("hasBalance", false);
        double balance = r.optDouble("balance", 0);
        double esti = r.optDouble("estiAmt", 0);
        double monthMoney = PowerStore.monthCost(this, monthKwh);
        double dayMoney = PowerStore.dayCost(this, latestKwh, monthKwh);
        String place = r.optString("place", "").trim();
        if (place.isEmpty()) place = r.optString("addr", "").trim();
        if (place.isEmpty()) place = r.optString("name", "").trim();
        String tail = r.optString("consNoTail", "").trim();
        String price = PowerStore.getPriceText(this);

        tvLogin.setVisibility(View.GONE);
        tvSpeak.setVisibility(View.VISIBLE);
        tvRefresh.setVisibility(View.VISIBLE);
        tvOpen.setVisibility(View.VISIBLE);
        tvBadge.setText("语音查询 · 今日用电");
        tvAddress.setText((place.isEmpty() ? "" : "地址：" + place + (tail.isEmpty() ? "" : "（尾号" + tail + "）"))
                + "\n更新于 " + new SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(new Date(PowerStore.getLastSuccess(this) > 0 ? PowerStore.getLastSuccess(this) : System.currentTimeMillis())));

        double[] fc = forecast(r);
        if ("month".equals(what)) {
            tvBadge.setText("本月累计用电");
            tvHeadline.setText(f1(monthKwh) + " 度");
            tvSub.setText("约 ¥ " + f1(monthMoney));
            tvDetail.setText("当前电价 " + price + "\n最新一天（" + latestDay + "）" + f1(latestKwh) + " 度 ¥ " + f1(dayMoney));
            speakText = "本月累计用电 " + f1(monthKwh) + " 度，按当前电价大约 " + f1(monthMoney) + " 元。";
        } else if ("today".equals(what)) {
            tvBadge.setText("最新一天 · " + latestDay);
            tvHeadline.setText(f1(latestKwh) + " 度");
            tvSub.setText("约 ¥ " + f1(dayMoney));
            tvDetail.setText("本月累计 " + f1(monthKwh) + " 度 · 约 ¥ " + f1(monthMoney) + "\n当前电价 " + price);
            speakText = "最新一天 " + latestDay + " 用了 " + f1(latestKwh) + " 度电，大约 " + f1(dayMoney) + " 元。";
        } else if ("balance".equals(what)) {
            tvBadge.setText("电费余额");
            if (hasBalance) {
                tvHeadline.setText((balance < -0.005 ? "-¥ " : "¥ ") + f1(Math.abs(balance)));
                tvSub.setText(balance < -0.005 ? "余额为负，请及时缴费" : (esti > 0 ? "应缴 ¥ " + f1(esti) : "余额充足"));
                speakText = "电费余额 " + f1(Math.abs(balance)) + " 元。" + (balance < -0.005 ? "已经欠费，请及时缴费。" : (esti > 0 ? "应缴电费 " + f1(esti) + " 元。" : "余额充足。"));
            } else {
                tvHeadline.setText("—");
                tvSub.setText("这次没查到余额");
                speakText = "这次没有查到电费余额。";
            }
            tvDetail.setText("本月累计 " + f1(monthKwh) + " 度 · 约 ¥ " + f1(monthMoney) + "\n最新一天 " + latestDay + "：" + f1(latestKwh) + " 度");
        } else if ("forecast".equals(what)) {
            tvBadge.setText("本月用电预测");
            tvHeadline.setText(fc[0] > 0 ? "约 " + f1(fc[0]) + " 度" : "-- 度");
            tvSub.setText(fc[0] > 0 ? "预计电费 ≈ ¥ " + f1(PowerStore.costOf(this, fc[0])) : "样本还不够，先用日均估算");
            tvDetail.setText("本月已用 " + f1(monthKwh) + " 度，还剩 " + Math.max(0, Math.round(fc[0] - monthKwh)) + " 度左右\n下月粗估 " + (fc[1] > 0 ? "约 " + f1(fc[1]) + " 度" : "--"));
            speakText = fc[0] > 0 ? "预计本月一共用 " + f1(fc[0]) + " 度电，电费大约 " + f1(PowerStore.costOf(this, fc[0])) + " 元。" : "样本还不够，暂时无法预测本月用电。";
        } else {
            tvBadge.setText("今日用电 · 语音速报");
            tvHeadline.setText(f1(monthKwh) + " 度");
            tvSub.setText("本月累计 · 约 ¥ " + f1(monthMoney));
            StringBuilder sb = new StringBuilder();
            sb.append("最新一天（").append(latestDay).append("）：").append(f1(latestKwh)).append(" 度 · 约 ¥ ").append(f1(dayMoney));
            if (hasBalance) sb.append("\n电费余额：").append(balance < -0.005 ? "-¥ " : "¥ ").append(f1(Math.abs(balance))).append(esti > 0 ? " · 应缴 ¥ " + f1(esti) : "");
            if (fc[0] > 0) sb.append("\n本月预测：约 ").append(f1(fc[0])).append(" 度 · ≈ ¥ ").append(f1(PowerStore.costOf(this, fc[0])));
            sb.append("\n当前电价：").append(price);
            tvDetail.setText(sb.toString());
            StringBuilder sp = new StringBuilder();
            sp.append("本月累计用电 ").append(f1(monthKwh)).append(" 度，大约 ").append(f1(monthMoney)).append(" 元。");
            if (hasBalance) sp.append("电费余额 ").append(f1(Math.abs(balance))).append(" 元").append(balance < -0.005 ? "，已经欠费。" : "。");
            if (fc[0] > 0) sp.append("预计本月一共 ").append(f1(fc[0])).append(" 度。");
            speakText = sp.toString();
        }
        if (justRefreshed) Toast.makeText(this, "数据已更新", Toast.LENGTH_SHORT).show();
        speak(speakText);
    }

    /** 复用预测页同一套模型：返回 {本月预计总度数, 下月粗估度数}。 */
    private double[] forecast(JSONObject r) {
        Map<String, Double> eleByDay = new HashMap<>();
        JSONArray days = r.optJSONArray("days");
        if (days != null) {
            for (int i = 0; i < days.length(); i++) {
                JSONObject d = days.optJSONObject(i);
                if (d == null) continue;
                String dd = d.optString("day", "");
                if (dd.length() >= 10) eleByDay.put(dd.substring(0, 10), d.optDouble("ele", 0));
            }
        }
        if (eleByDay.isEmpty()) return new double[]{0, 0};
        JSONObject wDays = null;
        String wjson = PowerStore.getWeather(this);
        if (!wjson.isEmpty()) {
            try {
                wDays = new JSONObject(wjson).optJSONObject("days");
            } catch (Exception ignored) {
            }
        }
        List<double[]> rows = new ArrayList<>();
        double eleSum = 0;
        int eleCnt = 0;
        for (Map.Entry<String, Double> en : eleByDay.entrySet()) {
            eleSum += en.getValue();
            eleCnt++;
            if (wDays == null) continue;
            JSONObject wd = wDays.optJSONObject(en.getKey());
            if (wd == null) continue;
            double[] f = UsageModel.features(Weather.tmean(wd), DayType.isWeekend(en.getKey()),
                    DayType.isHoliday(en.getKey()), Weather.isRain(wd));
            double[] row = new double[7];
            System.arraycopy(f, 0, row, 0, 6);
            row[6] = en.getValue();
            rows.add(row);
        }
        double avgDaily = eleCnt > 0 ? eleSum / eleCnt : 0;
        UsageModel m = UsageModel.fit(rows);

        double climT = 0, climRainRate = 0;
        int climN = 0;
        if (wDays != null) {
            List<String> wd = new ArrayList<>();
            Iterator<String> it = wDays.keys();
            while (it.hasNext()) wd.add(it.next());
            Collections.sort(wd);
            Calendar tc = Calendar.getInstance();
            String todayKey = String.format(Locale.US, "%04d-%02d-%02d", tc.get(Calendar.YEAR), tc.get(Calendar.MONTH) + 1, tc.get(Calendar.DAY_OF_MONTH));
            for (int i = wd.size() - 1; i >= 0 && climN < 14; i--) {
                if (wd.get(i).compareTo(todayKey) > 0) continue;
                JSONObject d = wDays.optJSONObject(wd.get(i));
                if (d == null) continue;
                climT += Weather.tmean(d);
                if (Weather.isRain(d)) climRainRate += 1;
                climN++;
            }
        }
        if (climN > 0) {
            climT /= climN;
            climRainRate /= climN;
        } else {
            climT = 18;
            climRainRate = 0.2;
        }

        Calendar now = Calendar.getInstance();
        String ym = String.format(Locale.US, "%04d-%02d", now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1);
        int dim = now.getActualMaximum(Calendar.DAY_OF_MONTH);
        double observed = 0;
        String latest = "";
        for (Map.Entry<String, Double> en : eleByDay.entrySet()) {
            if (en.getKey().startsWith(ym)) {
                observed += en.getValue();
                if (en.getKey().compareTo(latest) > 0) latest = en.getKey();
            }
        }
        double remainPred = 0;
        for (int d = 1; d <= dim; d++) {
            String key = String.format(Locale.US, "%s-%02d", ym, d);
            if (eleByDay.containsKey(key)) continue;
            if (!latest.isEmpty() && key.compareTo(latest) <= 0) continue;
            JSONObject wd = wDays != null ? wDays.optJSONObject(key) : null;
            double tt = wd != null ? Weather.tmean(wd) : climT;
            boolean rain = wd != null ? Weather.isRain(wd) : (climRainRate >= 0.5);
            remainPred += m.valid ? m.predict(tt, DayType.isWeekend(key), DayType.isHoliday(key), rain) : avgDaily;
        }
        Calendar next = (Calendar) now.clone();
        next.add(Calendar.MONTH, 1);
        int nY = next.get(Calendar.YEAR), nM = next.get(Calendar.MONTH) + 1;
        int nDim = next.getActualMaximum(Calendar.DAY_OF_MONTH);
        double nextSum = 0;
        for (int d = 1; d <= nDim; d++) {
            String key = String.format(Locale.US, "%04d-%02d-%02d", nY, nM, d);
            nextSum += m.valid ? m.predict(climT, DayType.isWeekend(key), DayType.isHoliday(key), climRainRate >= 0.5) : avgDaily;
        }
        return new double[]{observed + remainPred, nextSum};
    }

    @Override
    protected void onDestroy() {
        destroyed = true;
        if (tts != null) {
            try {
                tts.stop();
                tts.shutdown();
            } catch (Exception ignored) {
            }
            tts = null;
        }
        super.onDestroy();
    }
}