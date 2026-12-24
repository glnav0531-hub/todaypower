package com.todaypower.widget;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

/** 天气数据（Open-Meteo 免费接口，无需密钥）：按城市取过去 62 天 + 未来 16 天的逐日天气。 */
public final class Weather {
    private Weather() {}

    private static String get(String url) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(12000);
        conn.setReadTimeout(15000);
        conn.setRequestProperty("User-Agent", "TodayPower/2.1 (Android)");
        int code = conn.getResponseCode();
        InputStream is = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        if (is != null) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = is.read(buf)) > 0) bo.write(buf, 0, n);
            is.close();
        }
        conn.disconnect();
        if (code < 200 || code >= 300) throw new Exception("天气接口返回 " + code);
        return bo.toString("UTF-8");
    }

    // 主要城市坐标兜底（地理编码接口偶尔超时的情况下直接用）
    private static final String[][] COORDS = {
            {"北京", "39.90", "116.40"}, {"天津", "39.13", "117.20"}, {"石家庄", "38.04", "114.51"},
            {"太原", "37.87", "112.55"}, {"呼和浩特", "40.84", "111.75"}, {"沈阳", "41.80", "123.43"},
            {"长春", "43.82", "125.32"}, {"哈尔滨", "45.80", "126.53"}, {"上海", "31.23", "121.47"},
            {"南京", "32.06", "118.80"}, {"杭州", "30.27", "120.15"}, {"合肥", "31.82", "117.23"},
            {"福州", "26.07", "119.30"}, {"南昌", "28.68", "115.86"}, {"济南", "36.65", "117.12"},
            {"郑州", "34.75", "113.62"}, {"武汉", "30.59", "114.31"}, {"长沙", "28.23", "112.94"},
            {"广州", "23.13", "113.26"}, {"南宁", "22.82", "108.32"}, {"海口", "20.04", "110.34"},
            {"重庆", "29.56", "106.55"}, {"成都", "30.57", "104.07"}, {"贵阳", "26.65", "106.63"},
            {"昆明", "25.04", "102.71"}, {"拉萨", "29.65", "91.14"}, {"西安", "34.34", "108.94"},
            {"兰州", "36.06", "103.83"}, {"西宁", "36.62", "101.78"}, {"银川", "38.49", "106.23"},
            {"乌鲁木齐", "43.83", "87.62"}, {"深圳", "22.54", "114.06"}, {"苏州", "31.30", "120.58"},
            {"东莞", "23.02", "113.75"}, {"佛山", "23.02", "113.12"}, {"宁波", "29.87", "121.55"},
            {"厦门", "24.48", "118.09"}, {"青岛", "36.07", "120.38"}, {"大连", "38.91", "121.61"}
    };

    private static String[] fallbackCoords(String name) {
        String n = name.endsWith("市") ? name.substring(0, name.length() - 1) : name;
        for (String[] c : COORDS) {
            if (c[0].equals(n) || n.startsWith(c[0])) return new String[]{c[0], c[1], c[2]};
        }
        return null;
    }

    /** 返回 {city, updatedAt, days:{ "yyyy-MM-dd": {tmax,tmin,rain,code,text} }} */
    public static JSONObject fetch(String city) throws Exception {
        String name = city == null ? "" : city.trim();
        if (name.isEmpty()) throw new Exception("请先填写城市");
        double lat, lon;
        String cn = name;
        JSONObject place = null;
        for (int attempt = 0; attempt < 2 && place == null; attempt++) {
            try {
                String g = get("https://geocoding-api.open-meteo.com/v1/search?name="
                        + URLEncoder.encode(name, "UTF-8") + "&count=1&language=zh&format=json");
                JSONArray ga = new JSONObject(g).optJSONArray("results");
                if (ga != null && ga.length() > 0) place = ga.getJSONObject(0);
            } catch (Exception ignored) {
                try {
                    Thread.sleep(600);
                } catch (InterruptedException ignored2) {
                }
            }
        }
        if (place != null) {
            lat = place.optDouble("latitude");
            lon = place.optDouble("longitude");
            cn = place.optString("name", name);
        } else {
            String[] fb = fallbackCoords(name);
            if (fb == null) throw new Exception("找不到城市“" + name + "”，请换个写法（如长沙）");
            cn = fb[0];
            lat = Double.parseDouble(fb[1]);
            lon = Double.parseDouble(fb[2]);
        }

        String u = "https://api.open-meteo.com/v1/forecast?latitude=" + lat + "&longitude=" + lon
                + "&daily=temperature_2m_max,temperature_2m_min,precipitation_sum,weathercode"
                + "&timezone=Asia%2FShanghai&past_days=62&forecast_days=16";
        JSONObject fj;
        try {
            fj = new JSONObject(get(u));
        } catch (Exception e1) {
            Thread.sleep(800);
            fj = new JSONObject(get(u));
        }
        JSONObject daily = fj.getJSONObject("daily");
        JSONArray time = daily.getJSONArray("time");
        JSONArray tmax = daily.optJSONArray("temperature_2m_max");
        JSONArray tmin = daily.optJSONArray("temperature_2m_min");
        JSONArray rain = daily.optJSONArray("precipitation_sum");
        JSONArray wcode = daily.optJSONArray("weathercode");
        JSONObject days = new JSONObject();
        for (int i = 0; i < time.length(); i++) {
            String d = time.optString(i, "");
            if (d.length() < 10) continue;
            double hi = tmax != null ? tmax.optDouble(i, Double.NaN) : Double.NaN;
            double lo = tmin != null ? tmin.optDouble(i, Double.NaN) : Double.NaN;
            if (Double.isNaN(hi) || Double.isNaN(lo)) continue;
            double p = rain != null ? rain.optDouble(i, 0) : 0;
            int wc = wcode != null ? wcode.optInt(i, 0) : 0;
            JSONObject o = new JSONObject();
            o.put("tmax", hi);
            o.put("tmin", lo);
            o.put("rain", p);
            o.put("code", wc);
            o.put("text", textOf(wc, p));
            days.put(d.substring(0, 10), o);
        }
        if (days.length() == 0) throw new Exception("天气接口没有返回数据");
        JSONObject out = new JSONObject();
        out.put("city", cn);
        out.put("updatedAt", System.currentTimeMillis());
        out.put("days", days);
        return out;
    }

    public static String textOf(int code, double rainMm) {
        if (code == 0) return "晴";
        if (code == 1 || code == 2) return "多云";
        if (code == 3) return "阴";
        if (code >= 45 && code <= 48) return "雾";
        if (code >= 51 && code <= 57) return "毛毛雨";
        if (code >= 61 && code <= 63) return "小雨";
        if (code == 64 || code == 65) return "大到暴雨";
        if (code >= 66 && code <= 67) return "冻雨";
        if (code >= 71 && code <= 77) return "雪";
        if (code >= 80 && code <= 81) return "阵雨";
        if (code == 82) return "强阵雨";
        if (code >= 85 && code <= 86) return "阵雪";
        if (code >= 95) return "雷阵雨";
        return rainMm >= 0.5 ? "雨" : "多云";
    }

    public static boolean isRain(JSONObject d) {
        if (d == null) return false;
        int code = d.optInt("code", 0);
        double rain = d.optDouble("rain", 0);
        return rain >= 0.5 || (code >= 51 && code <= 67) || (code >= 80 && code <= 82) || code >= 95;
    }

    public static double tmean(JSONObject d) {
        return (d.optDouble("tmax", 20) + d.optDouble("tmin", 15)) / 2.0;
    }
}
