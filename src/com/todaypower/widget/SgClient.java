package com.todaypower.widget;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.CookieHandler;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 网上国网（95598）网页通道的安卓移植：握手 → 登录 → 换 bearer → 业务接口。
 * 流程与字段口径来自开源项目 tiejiang29/state_grid（MIT）的 web_api.py / data_client.py，
 * 属于对非公开接口的个人自用实现，官方随时可能改动。
 *
 * 本类不依赖 android.*，可在普通 JVM 上直接自测。
 */
public class SgClient {
    public static final String BASE = "https://www.95598.cn/api";
    private static final String KEY_API = "/oauth2/outer/c02/f02";
    private static final String AUTHORIZE_API = "/oauth2/oauth/authorize";
    private static final String WEB_TOKEN_API = "/oauth2/outer/getWebToken";
    private static final String LOGIN_API = "/osg-web0004/open/c44/f06";

    private static final String APP_KEY = "0329843199564c55809c77959792b558";
    private static final String APP_SECRET = "4c1974786ee54d3bb4fb82c1ec5cd1a8";
    private static final String SERVER_PUBLIC_KEY =
            "04461932EDC916BFEF2EA324056296214E8281FDF9F962C82E28D59C7B98BB5ED"
          + "479801B8AB8F86E933B73A136A431D40E0FF769A7209E63E67C8B9326F277A058";
    private static final String JSON_TYPE = "application/json;charset=UTF-8";
    private static final String UA = "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 "
            + "(KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36";

    private static final String GET_DOOR_NUMBER_API = "/osg-open-uc0001/member/c9/f02";
    private static final String GET_DOOR_BALANCE_API = "/osg-open-bc0001/member/c05/f01";
    private static final String GET_DOOR_DAILY_BILL_API = "/osg-web0004/member/c24/f01";
    private static final Set<String> AUTH_APIS = new HashSet<>(Arrays.asList(
            GET_DOOR_NUMBER_API,
            GET_DOOR_BALANCE_API,
            "/osg-open-bc0001/member/c01/f02",
            "/osg-open-bc0001/member/c04/f03",
            GET_DOOR_DAILY_BILL_API));

    private static final String SERVICE_CODE_JSON = "{\"order\":\"0101154\",\"uploadPic\":\"0101296\","
            + "\"pauseSCode\":\"0101250\",\"pauseTCode\":\"0101251\",\"listconsumers\":\"0101093\","
            + "\"messageList\":\"0101343\",\"submit\":\"0101003\",\"sbcMsg\":\"0101210\","
            + "\"powercut\":\"0104514\",\"BkAuth01\":\"f15\",\"BkAuth02\":\"f18\",\"BkAuth03\":\"f02\","
            + "\"BkAuth04\":\"f17\",\"BkAuth05\":\"f05\",\"BkAuth06\":\"f16\",\"BkAuth07\":\"f01\","
            + "\"BkAuth08\":\"f03\"}";

    private static final SecureRandom RNG = new SecureRandom();

    // ---- 会话 ----
    public String keyCode = "";
    public String publicKey = SERVER_PUBLIC_KEY;
    public String token = "";
    public String accessToken = "";
    public String userId = "";
    public String loginAccount = "";
    public String account = "";
    public String primaryAccount = "";
    public String altAccount = "";
    public long bearerDeadline = 0; // 秒
    public long expiresAt = 0;      // 秒
    public long cooldownUntil = 0;  // 秒
    public int loginDay = 0;        // 登录计数所属日期（yyyyMMdd，北京时间）
    public int loginCount = 0;      // 当天已用掉的密码登录次数
    public JSONObject userInfo = new JSONObject();

    // ---- 最近一次错误 ----
    public String lastError = "";
    public String lastMessage = "";
    /** 限流来自登录接口（RK001）还是网关（11401），决定冷却多久。 */
    public String limitKind = "";

    private String md5Upper = "";

    /** 一天最多主动登录几次：国网按天计登录次数，超了就被 RK001 挡住，留点余量。 */
    public static final int MAX_LOGIN_PER_DAY = 3;
    /** 会话结构版本：3.7 起带“当天登录次数”和更短的冷却，旧会话升级时清掉旧的锁。 */
    private static final int SESSION_VERSION = 2;
    /** 登录被限流（RK001）后的冷却，先短一点，避免误判成“今天都不行”。 */
    private static final long COOLDOWN_RK001 = 3L * 3600L;
    /** 网关层“请求过于频繁”（11401 等）后的冷却。 */
    private static final long COOLDOWN_GATEWAY = 30L * 60L;

    private final CookieJar jar = new CookieJar();

    public SgClient() {
        try {
            CookieHandler.setDefault(new CookieManager(jar, CookiePolicy.ACCEPT_ALL));
        } catch (Throwable ignored) {
        }
    }

    /** 恢复上次保存的 Cookie，让旧会话还能用。 */
    public void loadCookies(String json) {
        jar.load(json);
    }

    /** 把当前 Cookie 导出，交给 PowerStore 落盘。 */
    public String dumpCookies() {
        return jar.dump();
    }

    // ------------------------------------------------------------------ 会话存取

    public JSONObject exportSession() {
        JSONObject o = new JSONObject();
        try {
            o.put("keyCode", keyCode);
            o.put("publicKey", publicKey);
            o.put("token", token);
            o.put("userInfo", userInfo);
            o.put("accessToken", accessToken);
            o.put("bearerDeadline", bearerDeadline);
            o.put("expiresAt", expiresAt);
            o.put("account", account);
            o.put("cooldownUntil", cooldownUntil);
            o.put("loginDay", loginDay);
            o.put("loginCount", loginCount);
            o.put("sv", SESSION_VERSION);
        } catch (Exception ignored) {
        }
        return o;
    }

    public void loadSession(JSONObject o) {
        if (o == null) return;
        keyCode = o.optString("keyCode", "");
        publicKey = o.optString("publicKey", "");
        if (publicKey.isEmpty()) publicKey = SERVER_PUBLIC_KEY;
        token = o.optString("token", "");
        JSONObject ui = o.optJSONObject("userInfo");
        userInfo = ui != null ? ui : new JSONObject();
        userId = userInfo.optString("userId", "");
        loginAccount = userInfo.optString("loginAccount", "");
        accessToken = o.optString("accessToken", "");
        bearerDeadline = o.optLong("bearerDeadline", 0);
        expiresAt = o.optLong("expiresAt", 0);
        account = o.optString("account", "");
        cooldownUntil = o.optLong("cooldownUntil", 0);
        loginDay = o.optInt("loginDay", 0);
        loginCount = o.optInt("loginCount", 0);
        // 3.7 之前的版本会把“被限流”记成一直锁到今天 24 点。升级上来先把这个旧锁清掉，
        // 否则明明可能已经恢复了，App 自己还不肯试。
        if (o.optInt("sv", 1) < SESSION_VERSION) {
            cooldownUntil = 0;
            loginDay = 0;
            loginCount = 0;
        }
    }

    private static long nowSec() {
        return System.currentTimeMillis() / 1000;
    }

    private static long endOfDaySec() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Shanghai"));
        return today.plusDays(1).atStartOfDay(ZoneId.of("Asia/Shanghai")).toEpochSecond() - 1;
    }

    /** 北京时间的今天，形如 20261218，用来按天重置登录计数。 */
    private static int todayInt() {
        LocalDate d = LocalDate.now(ZoneId.of("Asia/Shanghai"));
        return d.getYear() * 10000 + d.getMonthValue() * 100 + d.getDayOfMonth();
    }

    private void resetDailyCountIfNeeded() {
        int today = todayInt();
        if (loginDay != today) {
            loginDay = today;
            loginCount = 0;
        }
    }

    /** 当天还能不能再尝试一次密码登录。 */
    public boolean canLoginToday() {
        resetDailyCountIfNeeded();
        return loginCount < MAX_LOGIN_PER_DAY;
    }

    public int loginLeftToday() {
        resetDailyCountIfNeeded();
        return Math.max(0, MAX_LOGIN_PER_DAY - loginCount);
    }

    /** 冷却还剩多少秒（0 表示没在冷却）。 */
    public long cooldownLeftSec() {
        long left = cooldownUntil - nowSec();
        return left > 0 ? left : 0;
    }

    /** 冷却后的可再试时间，形如 “18:40”。 */
    public String cooldownUntilText() {
        java.time.ZonedDateTime t = java.time.Instant.ofEpochSecond(cooldownUntil)
                .atZone(ZoneId.of("Asia/Shanghai"));
        return String.format(Locale.US, "%02d:%02d", t.getHour(), t.getMinute());
    }

    // ------------------------------------------------------------------ HTTP

    private static String readAll(InputStream is) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
        return new String(bos.toByteArray(), StandardCharsets.UTF_8);
    }

    private static String httpPost(String url, String body, Map<String, String> headers) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(20000);
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setUseCaches(false);
        conn.setRequestProperty("User-Agent", UA);
        for (Map.Entry<String, String> e : headers.entrySet()) {
            conn.setRequestProperty(e.getKey(), e.getValue());
        }
        byte[] data = body.getBytes(StandardCharsets.UTF_8);
        conn.setFixedLengthStreamingMode(data.length);
        OutputStream os = conn.getOutputStream();
        os.write(data);
        os.flush();
        os.close();
        int code = conn.getResponseCode();
        InputStream is = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
        String text = is == null ? "" : readAll(is);
        conn.disconnect();
        return text;
    }

    private JSONObject raw(String path, String body, Map<String, String> headers) {
        try {
            Thread.sleep(300 + RNG.nextInt(200));
        } catch (InterruptedException ignored) {
        }
        try {
            String text = httpPost(BASE + path, body, headers);
            if (text == null || !text.trim().startsWith("{")) {
                lastError = "cannot_connect";
                lastMessage = "服务器没有返回正常数据";
                return null;
            }
            return new JSONObject(text);
        } catch (Exception e) {
            lastError = "cannot_connect";
            lastMessage = e.getClass().getSimpleName() + ": " + e.getMessage();
            return null;
        }
    }

    // ------------------------------------------------------------------ JSON 小工具

    private static JSONObject payloadOf(JSONObject plain) {
        if (plain == null) return new JSONObject();
        Object data = plain.opt("data");
        if (data instanceof JSONObject) {
            JSONObject d = (JSONObject) data;
            Object biz = d.opt("bizrt");
            if (biz instanceof JSONObject) return (JSONObject) biz;
            return d;
        }
        return plain;
    }

    private static JSONObject srvrtOf(JSONObject plain) {
        if (plain == null) return new JSONObject();
        Object data = plain.opt("data");
        if (data instanceof JSONObject) {
            Object s = ((JSONObject) data).opt("srvrt");
            if (s instanceof JSONObject) return (JSONObject) s;
        }
        return new JSONObject();
    }

    private JSONObject decrypt(JSONObject plain, String key) {
        if (plain == null) return new JSONObject();
        Object blob = plain.opt("encryptData");
        if (blob == null || JSONObject.NULL.equals(blob) || "".equals(blob)) {
            Object d = plain.opt("data");
            blob = d instanceof String ? d : null;
        }
        if (blob instanceof String && !((String) blob).isEmpty() && key != null && !key.isEmpty()) {
            try {
                return new JSONObject(SmCrypto.sm4Decrypt((String) blob, key));
            } catch (Exception ignored) {
            }
        }
        return plain;
    }

    private void classify(JSONObject plain) {
        String code = plain == null ? "" : plain.optString("code", "");
        JSONObject srv = srvrtOf(plain);
        String text = srv.optString("resultMessage", plain == null ? "" : plain.optString("message", ""));
        String rcode = srv.optString("resultCode", "");
        lastMessage = (code + " " + text).trim();
        limitKind = "";
        if (code.equals("11401") || code.equals("RK001") || text.contains("RK001")) {
            lastError = "rate_limited";
            // 登录接口自己给的 RK001 才是“今天不让你登了”；网关 11401 往往只是短时频控
            if (code.equals("RK001") || text.contains("RK001")) limitKind = "login";
            else if (!"login".equals(limitKind)) limitKind = "gateway";
        } else if (code.equals("RK007") || code.equals("RK008") || code.equals("RK1003")) {
            lastError = "captcha_required";
        } else if (text.contains("验证码")) {
            lastError = "invalid_code";
        } else if (rcode.equals("0100") || rcode.equals("0101") || text.contains("密码") || text.contains("账号")) {
            lastError = "invalid_auth";
        } else if (plain == null || plain.length() == 0) {
            lastError = "cannot_connect";
        } else {
            lastError = "unknown";
        }
    }

    // ------------------------------------------------------------------ 信封

    private Map<String, String> baseHeaders(long ts) {
        Map<String, String> h = new LinkedHashMap<>();
        h.put("Accept", JSON_TYPE);
        h.put("Content-Type", JSON_TYPE);
        h.put("version", "1.0");
        h.put("source", "0901");
        h.put("timestamp", String.valueOf(ts));
        h.put("wsgwType", "web");
        h.put("appKey", APP_KEY);
        return h;
    }

    private JSONObject envelope(JSONObject payload, long ts, boolean wrap) throws Exception {
        Object inner = payload;
        if (wrap) {
            JSONObject w = new JSONObject();
            w.put("_access_token", accessToken.isEmpty() ? "" : accessToken.substring(accessToken.length() / 2));
            w.put("_t", token.isEmpty() ? "" : token.substring(token.length() / 2));
            w.put("_data", payload);
            w.put("_s", ts);
            inner = w;
        }
        String cipher = SmCrypto.sm4Encrypt(inner.toString(), keyCode);
        JSONObject env = new JSONObject();
        env.put("data", cipher + SmCrypto.sm3Hex(cipher + ts));
        env.put("skey", SmCrypto.sm2Encrypt(keyCode, publicKey));
        env.put("timestamp", String.valueOf(ts));
        return env;
    }

    private JSONObject post(String api, JSONObject payload, long ts, boolean wrap) throws Exception {
        long t = ts != 0 ? ts : System.currentTimeMillis();
        Map<String, String> h = baseHeaders(t);
        h.put("keyCode", keyCode);
        if (AUTH_APIS.contains(api) && !accessToken.isEmpty()) {
            h.put("Authorization", "Bearer " + accessToken.substring(0, accessToken.length() / 2));
            h.put("t", token.substring(0, token.length() / 2));
        }
        JSONObject env = envelope(payload, t, wrap);
        JSONObject plain = raw(api, env.toString(), h);
        return decrypt(plain, keyCode);
    }

    private JSONObject postForm(String api, LinkedHashMap<String, String> params, String key, long ts)
            throws Exception {
        Map<String, String> h = baseHeaders(ts);
        h.put("Content-Type", "application/x-www-form-urlencoded");
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : params.entrySet()) {
            if (sb.length() > 0) sb.append('&');
            sb.append(URLEncoder.encode(e.getKey(), "UTF-8"));
            sb.append('=');
            sb.append(URLEncoder.encode(e.getValue(), "UTF-8"));
        }
        JSONObject plain = raw(api, sb.toString(), h);
        return decrypt(plain, key);
    }

    // ------------------------------------------------------------------ 登录

    public boolean handshake() {
        try {
            String localKey = SmCrypto.randomKey(16);
            long ts = System.currentTimeMillis();
            JSONObject cred = new JSONObject();
            cred.put("client_id", APP_KEY);
            cred.put("client_secret", APP_SECRET);
            String cipher = SmCrypto.sm4Encrypt(cred.toString(), localKey);
            JSONObject body = new JSONObject();
            body.put("data", cipher + SmCrypto.sm3Hex(cipher + ts));
            body.put("skey", SmCrypto.sm2Encrypt(localKey, SERVER_PUBLIC_KEY));
            body.put("client_id", APP_KEY);
            body.put("timestamp", String.valueOf(ts));
            JSONObject plain = raw(KEY_API, body.toString(), baseHeaders(ts));
            JSONObject biz = payloadOf(decrypt(plain, localKey));
            keyCode = biz.optString("keyCode", "");
            String pk = biz.optString("publicKey", "");
            publicKey = pk.isEmpty() ? SERVER_PUBLIC_KEY : pk;
            if (keyCode.isEmpty()) {
                classify(plain);
                return false;
            }
            return true;
        } catch (Exception e) {
            lastError = "unknown";
            lastMessage = e.toString();
            return false;
        }
    }

    private JSONObject loginBody(boolean withAnswer, String acct, String md5) throws Exception {
        JSONObject usc = new JSONObject();
        usc.put("devciceIp", "");
        usc.put("tenant", "state_grid");
        usc.put("member", "0902");
        usc.put("devciceId", "");
        JSONObject qu = new JSONObject();
        qu.put("optSys", "android");
        qu.put("pushId", "000000");
        qu.put("addressProvince", "110100");
        qu.put("password", md5);
        qu.put("addressRegion", "110101");
        qu.put("account", acct);
        qu.put("addressCity", "330100");
        JSONObject params = new JSONObject();
        params.put("uscInfo", usc);
        params.put("quInfo", qu);
        JSONObject body = new JSONObject();
        body.put("params", params);
        if (withAnswer) {
            body.put("complexSliderRet", 0);
            body.put("complexSliderType", "clickImg");
        }
        return body;
    }

    private boolean attemptLogin(String acct, String md5) throws Exception {
        resetDailyCountIfNeeded();
        this.account = acct;
        // 先做握手（握手不算登录次数），握不上就别把当天的额度搭进去
        if (!handshake()) return false;
        if (loginCount >= MAX_LOGIN_PER_DAY) {
            lastError = "login_budget";
            lastMessage = "今天的自动登录次数已经用完";
            return false;
        }
        loginCount++;
        long ts = System.currentTimeMillis();
        JSONObject plain = post(LOGIN_API, loginBody(false, acct, md5), ts, true);
        String code = plain.optString("code", "");
        JSONObject biz = payloadOf(plain);
        if (biz.optString("token", "").isEmpty()) {
            if (!(code.equals("RK1003") || code.equals("RK007") || code.equals("RK008"))) {
                classify(plain);
                refundIfOffline();
                return false;
            }
            plain = post(LOGIN_API, loginBody(true, acct, md5), ts + 1, true);
            biz = payloadOf(plain);
        }
        String tk = biz.optString("token", "");
        if (tk.isEmpty()) {
            classify(plain);
            refundIfOffline();
            return false;
        }
        token = tk;
        Object info = biz.opt("userInfo");
        if (info instanceof JSONArray) {
            JSONArray arr = (JSONArray) info;
            if (arr.length() > 0 && arr.opt(0) instanceof JSONObject) userInfo = arr.optJSONObject(0);
        } else if (info instanceof JSONObject) {
            userInfo = (JSONObject) info;
        }
        if (userInfo == null) userInfo = new JSONObject();
        userId = userInfo.optString("userId", "");
        loginAccount = userInfo.optString("loginAccount", acct);
        expiresAt = nowSec() + 15L * 86400;
        cooldownUntil = 0;
        limitKind = "";
        lastError = "";
        lastMessage = "";
        return true;
    }

    public boolean login(boolean force, String primary, String alt, String md5) throws Exception {
        primaryAccount = primary == null ? "" : primary.trim();
        altAccount = alt == null ? "" : alt.trim();
        md5Upper = md5;
        long now = nowSec();
        if (cooldownUntil > 0 && now >= cooldownUntil) cooldownUntil = 0;
        if (cooldownUntil > now) {
            lastError = "rate_limited";
            lastMessage = "登录被限流，冷却到 " + cooldownUntilText();
            return false;
        }
        boolean usable = !token.isEmpty() && expiresAt > now + 86400
                && (account.isEmpty() || account.equals(primaryAccount) || account.equals(altAccount));
        if (usable && !force) {
            if (ensureBearer()) return true;
            // 网络抖动、短信验证这类问题不该拿密码再去撞登录接口：
            // 每撞一次就少一次当天额度，撞满了国网就直接给 RK001。
            if (!"invalid_auth".equals(lastError) && !"unknown".equals(lastError)) return false;
        }
        if (!canLoginToday()) {
            lastError = "login_budget";
            lastMessage = "今天的自动登录次数已经用完";
            return false;
        }
        List<String> ids = new ArrayList<>();
        if (!primaryAccount.isEmpty()) ids.add(primaryAccount);
        if (!altAccount.isEmpty() && !altAccount.equals(primaryAccount)) ids.add(altAccount);
        for (String id : ids) {
            if (attemptLogin(id, md5)) {
                ensureBearer();
                return true;
            }
            if (!"rate_limited".equals(lastError)) break;
        }
        if ("rate_limited".equals(lastError)) enterCooldown();
        return false;
    }

    /** 被限流后进一段冷却：登录接口的 RK001 冷却长一些，网关频控短一些，都不硬锁到明天。 */
    private void enterCooldown() {
        long dur = "login".equals(limitKind) ? COOLDOWN_RK001 : COOLDOWN_GATEWAY;
        cooldownUntil = Math.min(nowSec() + dur, endOfDaySec());
    }

    /** 请求根本没发出去（断网/超时），把刚扣掉的登录额度退回来。 */
    private void refundIfOffline() {
        if ("cannot_connect".equals(lastError) && loginCount > 0) loginCount--;
    }

    public boolean ensureBearer() throws Exception {
        if (!accessToken.isEmpty() && nowSec() < bearerDeadline) return true;
        long ts = System.currentTimeMillis();
        LinkedHashMap<String, String> f = new LinkedHashMap<>();
        f.put("client_id", APP_KEY);
        f.put("response_type", "code");
        f.put("redirect_url", "/test");
        f.put("timestamp", String.valueOf(ts));
        f.put("rsi", token);
        JSONObject auth = postForm(AUTHORIZE_API, f, token, ts);
        String url = payloadOf(auth).optString("redirect_url", "");
        int at = url.indexOf("code=");
        if (at < 0) {
            classify(auth);
            return false;
        }
        String code32 = url.substring(at + 5, Math.min(url.length(), at + 37));
        JSONObject payload = new JSONObject();
        payload.put("grant_type", "authorization_code");
        payload.put("sign", SmCrypto.sm3Hex(APP_KEY + ts));
        payload.put("client_secret", APP_SECRET);
        payload.put("state", "464606a4-184c-4beb-b442-2ab7761d0796");
        payload.put("key_code", keyCode);
        payload.put("client_id", APP_KEY);
        payload.put("timestamp", ts);
        payload.put("code", code32);
        JSONObject tok = post(WEB_TOKEN_API, payload, ts, false);
        JSONObject biz = payloadOf(tok);
        accessToken = biz.optString("access_token", "");
        int life = biz.optInt("expiresIn", 1800);
        bearerDeadline = nowSec() + Math.max(60, life - 300);
        if (accessToken.isEmpty()) {
            classify(tok);
            if (lastError.isEmpty()) lastError = "unknown";
            return false;
        }
        lastError = "";
        lastMessage = "";
        return true;
    }

    private boolean isSessionDead(JSONObject plain) {
        if (plain == null) return false;
        String code = plain.optString("code", "");
        String text = srvrtOf(plain).optString("resultMessage", plain.optString("message", ""));
        return code.equals("-200") || code.equals("-201") || text.contains("登录状态已失效");
    }

    public JSONObject call(String api, JSONObject payload) throws Exception {
        if (!ensureBearer()) {
            if ("cannot_connect".equals(lastError) || "captcha_required".equals(lastError)) return null;
            if (!login(true, primaryAccount, altAccount, md5Upper)) return null;
        }
        JSONObject plain = post(api, payload, 0, true);
        if (isSessionDead(plain)) {
            if (login(true, primaryAccount, altAccount, md5Upper)) {
                plain = post(api, payload, 0, true);
            }
        }
        return plain;
    }

    // ------------------------------------------------------------------ 业务接口

    private static JSONObject uscInfo() throws Exception {
        JSONObject usc = new JSONObject();
        usc.put("member", "0902");
        usc.put("devciceIp", "");
        usc.put("devciceId", "");
        usc.put("tenant", "state_grid");
        return usc;
    }

    /** c9/f02：取户号列表。成功返回 powerUserList，失败返回 null。 */
    public JSONArray fetchAccounts() throws Exception {
        JSONObject payload = new JSONObject();
        payload.put("serviceCode", "01010049");
        payload.put("source", "0902");
        payload.put("target", "-1");
        payload.put("uscInfo", uscInfo());
        JSONObject qu = new JSONObject();
        qu.put("userId", userId);
        payload.put("quInfo", qu);
        payload.put("token", token);
        JSONObject resp = call(GET_DOOR_NUMBER_API, payload);
        if (resp == null) return null;
        String code = resp.optString("code", "");
        boolean codeOk = code.equals("1") || code.equals("0000") || code.equals("000000");
        JSONObject data = resp.optJSONObject("data");
        JSONObject biz = data != null ? data.optJSONObject("bizrt") : null;
        JSONArray list = biz != null ? biz.optJSONArray("powerUserList") : null;
        if (list == null || !codeOk) {
            classify(resp);
            return null;
        }
        lastError = "";
        lastMessage = "";
        return list;
    }

    /** 解析日电量接口的回包，挑出最新一天、当月累计和最近几天明细。 */
    public JSONObject parseDaily(JSONObject resp) throws Exception {
        JSONObject out = new JSONObject();
        if (resp == null) return null;
        JSONObject data = resp.optJSONObject("data");
        JSONArray rows = data != null ? data.optJSONArray("sevenEleList") : null;
        if (rows == null) {
            classify(resp);
            return null;
        }
        String latestDay = "";
        double latestKwh = 0;
        JSONObject byDay = new JSONObject();
        for (int i = 0; i < rows.length(); i++) {
            JSONObject r = rows.optJSONObject(i);
            if (r == null) continue;
            String day = r.optString("day", "").replace("-", "");
            if (day.length() != 8) continue;
            double ele;
            try {
                ele = Double.parseDouble(r.optString("dayElePq", ""));
            } catch (Exception e) {
                continue;
            }
            if (!byDay.has(day)) byDay.put(day, ele);
            if (day.compareTo(latestDay) > 0) {
                latestDay = day;
                latestKwh = ele;
            }
        }
        if (latestDay.isEmpty()) {
            lastError = "unknown";
            lastMessage = "回包里没有可用的日电量";
            return null;
        }
        String ym = latestDay.substring(0, 6);
        double monthKwh = 0;
        List<String> keys = new ArrayList<>();
        for (java.util.Iterator<String> it = byDay.keys(); it.hasNext(); ) keys.add(it.next());
        java.util.Collections.sort(keys);
        JSONArray days = new JSONArray();
        for (String k : keys) {
            double v = byDay.getDouble(k);
            if (k.startsWith(ym)) monthKwh += v;
            JSONObject d = new JSONObject();
            d.put("day", k.substring(0, 4) + "-" + k.substring(4, 6) + "-" + k.substring(6, 8));
            d.put("ele", round2(v));
            days.put(d);
        }
        out.put("latestDay", latestDay.substring(0, 4) + "-" + latestDay.substring(4, 6) + "-" + latestDay.substring(6, 8));
        out.put("latestKwh", round2(latestKwh));
        out.put("month", ym.substring(0, 4) + "-" + ym.substring(4, 6));
        out.put("monthKwh", round2(monthKwh));
        out.put("days", days);
        out.put("updatedAt", System.currentTimeMillis());
        out.put("ok", true);
        return out;
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }


    private static double numOf(JSONObject o, String key) {
        if (o == null || !o.has(key)) return 0;
        try {
            return Double.parseDouble(String.valueOf(o.opt(key)).trim());
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * c05/f01：查某块电表的账户余额（元）。
     * 口径沿用开源项目 state_grid：一般就是 sumMoney；欠费户为负；
     * 账单制已缴清（consType=0 且 isMent=1）用 accountBalance；accountBalance 非 0 时优先。
     * 失败返回 null，不影响用电量获取。
     */
    public JSONObject fetchBalanceFor(JSONObject acct) throws Exception {
        String consNoSrc = accountKey(acct);
        String consNo = acct.optString("consNo", consNoSrc);
        if (consNo.isEmpty()) consNo = consNoSrc;
        if (consNo.isEmpty()) return null;
        String proCode = acct.optString("proNo", acct.optString("provinceId", ""));
        String sceneType = acct.optString("consSortCode", acct.optString("elecTypeCode", ""));
        String orgNo = acct.optString("orgNo", "");
        String userName = userInfo.optString("loginAccount",
                userInfo.optString("nickname", primaryAccount));

        JSONObject item = new JSONObject();
        item.put("consNoSrc", consNoSrc);
        item.put("proCode", proCode);
        item.put("sceneType", sceneType);
        item.put("consNo", consNo);
        item.put("orgNo", orgNo);
        JSONArray list = new JSONArray();
        list.put(item);

        JSONObject d = new JSONObject();
        d.put("srvCode", "");
        d.put("serialNo", "");
        d.put("channelCode", "0902");
        d.put("funcCode", "WEBA1007200");
        d.put("acctId", userId);
        d.put("userName", userName);
        d.put("promotType", "1");
        d.put("promotCode", "1");
        d.put("userAccountId", userId);
        d.put("list", list);

        JSONObject payload = new JSONObject();
        payload.put("serviceCode", "0101143");
        payload.put("source", "SGAPP");
        payload.put("target", proCode);
        payload.put("data", d);

        JSONObject resp = call(GET_DOOR_BALANCE_API, payload);
        if (resp == null) return null;
        String code = resp.optString("code", "");
        boolean ok = code.equals("1") || code.equals("0000") || code.equals("000000");
        JSONObject data = resp.optJSONObject("data");
        JSONArray rows = data != null ? data.optJSONArray("list") : null;
        if (!ok || rows == null || rows.length() == 0) return null;
        JSONObject row = rows.optJSONObject(0);
        if (row == null) return null;

        double sumMoney = numOf(row, "sumMoney");
        double accountBalance = numOf(row, "accountBalance");
        String consType = row.optString("consType", "");
        Object ment = row.opt("isMent");
        boolean isMent = "1".equals(String.valueOf(ment)) || "true".equalsIgnoreCase(String.valueOf(ment));
        double bal;
        if ("1".equals(consType)) {
            bal = sumMoney;
        } else if ("0".equals(consType)) {
            bal = isMent ? accountBalance : -Math.abs(sumMoney);
        } else {
            bal = sumMoney;
        }
        if (accountBalance != 0) bal = accountBalance;

        JSONObject out = new JSONObject();
        out.put("balance", round2(bal));
        out.put("balanceAt", System.currentTimeMillis());
        if (row.has("estiAmt")) out.put("estiAmt", round2(numOf(row, "estiAmt")));
        if (row.has("historyOwe")) out.put("historyOwe", round2(numOf(row, "historyOwe")));
        return out;
    }

    /** 用某个户号拉最近 40 天的日电量（截止到昨天，北京时间）。 */
    public JSONObject fetchDailyFor(JSONObject acct) throws Exception {
        String consNo = acct.optString("consNo_dst", acct.optString("consNo", ""));
        if (consNo.isEmpty()) {
            lastError = "unknown";
            lastMessage = "这个户号缺少 consNo";
            return null;
        }
        String proCode = acct.optString("proNo", acct.optString("provinceId", ""));
        String orgNo = acct.optString("orgNo", "");
        String userName = userInfo.optString("loginAccount", primaryAccount);
        LocalDate y = LocalDate.now(ZoneId.of("Asia/Shanghai")).minusDays(1);
        LocalDate start = y.minusDays(40);
        String endStr = y.toString();
        String startStr = start.toString();

        JSONObject params1 = new JSONObject();
        params1.put("serviceCode", new JSONObject(SERVICE_CODE_JSON));
        params1.put("source", "SGAPP");
        params1.put("target", "32101");
        params1.put("uscInfo", uscInfo());
        JSONObject qu = new JSONObject();
        qu.put("userId", userId);
        params1.put("quInfo", qu);
        params1.put("token", token);

        JSONObject d = new JSONObject();
        d.put("acctId", userId);
        d.put("consNo", consNo);
        d.put("consType", "01");
        d.put("endTime", endStr);
        d.put("orgNo", orgNo);
        d.put("queryYear", y.getYear());
        d.put("proCode", proCode);
        d.put("serialNo", "");
        d.put("srvCode", "");
        d.put("startTime", startStr);
        d.put("userName", userName);
        d.put("funcCode", "WEBALIPAY_01");
        d.put("channelCode", "0902");
        d.put("clearCache", "11");
        d.put("promotCode", "1");
        d.put("promotType", "1");

        JSONObject params3 = new JSONObject();
        params3.put("data", d);
        params3.put("serviceCode", "BCP_000026");
        params3.put("source", "app");
        params3.put("target", proCode);

        JSONObject payload = new JSONObject();
        payload.put("params1", params1);
        payload.put("params3", params3);
        payload.put("params4", "010103");

        JSONObject resp = call(GET_DOOR_DAILY_BILL_API, payload);
        if (resp == null) return null;
        return parseDaily(resp);
    }

    // ------------------------------------------------------------------ 对外主入口

    /** 最近一次 fetchAccounts() 拿到的户号列表（供界面保存下来做电表选择）。 */
    public JSONArray lastAccounts = null;

    public static String accountKey(JSONObject a) {
        if (a == null) return "";
        return a.optString("consNo_dst", a.optString("consNo", "")).trim();
    }

    public static boolean isUsableAccount(JSONObject a) {
        if (a == null) return false;
        if (a.optString("elecTypeCode", "").equals("05")) return false;
        return !accountKey(a).isEmpty();
    }

    public static String accountName(JSONObject a) {
        return a == null ? "" : a.optString("consName_dst", a.optString("consName", "")).trim();
    }

    public static String accountAddr(JSONObject a) {
        return a == null ? "" : a.optString("elecAddr_dst", a.optString("elecAddr", "")).trim();
    }

    public static String accountTail(JSONObject a) {
        String k = accountKey(a);
        return k.length() > 4 ? k.substring(k.length() - 4) : k;
    }

    /** 小组件上“位置”那一行的文案：优先地址，其次户名，再次户号尾号。 */
    public static String accountPlace(JSONObject a) {
        String addr = accountAddr(a);
        if (!addr.isEmpty()) return addr;
        String name = accountName(a);
        if (!name.isEmpty()) return name;
        return "户号尾号" + accountTail(a);
    }

    /** 电表下拉列表里的完整文案：户名 · 地址（尾号xxxx）。 */
    public static String accountFullLabel(JSONObject a) {
        String name = accountName(a);
        String addr = accountAddr(a);
        String tail = accountTail(a);
        StringBuilder sb = new StringBuilder();
        if (!name.isEmpty()) sb.append(name);
        if (!addr.isEmpty()) {
            if (sb.length() > 0) sb.append(" · ");
            sb.append(addr);
        }
        if (sb.length() > 0) {
            sb.append("（尾号").append(tail).append("）");
        } else {
            sb.append("户号 ").append(accountKey(a));
        }
        return sb.toString();
    }

    /**
     * 登录（必要时）、列出账号下的电表、按选中的户号取最新一天的用电量。
     * selectedCons 为空或找不到时退回第一个可用电表；实际使用的户号写回结果里的 consNo。
     */
    public JSONObject fetch(String primary, String alt, String md5, String selectedCons) throws Exception {
        if (!login(false, primary, alt, md5)) {
            throw new Exception(errText());
        }
        JSONArray list = fetchAccounts();
        lastAccounts = list;
        if (list == null) throw new Exception(errText());
        JSONObject chosen = null;
        JSONObject fallback = null;
        String want = selectedCons == null ? "" : selectedCons.trim();
        for (int i = 0; i < list.length(); i++) {
            JSONObject a = list.optJSONObject(i);
            if (!isUsableAccount(a)) continue;
            if (fallback == null) fallback = a;
            if (!want.isEmpty() && want.equals(accountKey(a))) {
                chosen = a;
                break;
            }
        }
        if (chosen == null) chosen = fallback;
        if (chosen == null) throw new Exception("账号下没有找到可用的电表户号");
        JSONObject res = fetchDailyFor(chosen);
        if (res == null) throw new Exception(errText());
        res.put("consNo", accountKey(chosen));
        res.put("consNoTail", accountTail(chosen));
        res.put("name", accountName(chosen));
        res.put("addr", accountAddr(chosen));
        res.put("place", accountPlace(chosen));
        // 余额单独查，失败不影响电量显示
        try {
            JSONObject bal = fetchBalanceFor(chosen);
            if (bal != null) {
                res.put("hasBalance", true);
                res.put("balance", bal.optDouble("balance", 0));
                res.put("balanceAt", bal.optLong("balanceAt", System.currentTimeMillis()));
                if (bal.has("estiAmt")) res.put("estiAmt", bal.optDouble("estiAmt", 0));
                if (bal.has("historyOwe")) res.put("historyOwe", bal.optDouble("historyOwe", 0));
            }
        } catch (Exception ignored) {
        }
        return res;
    }

    public String errText() {
        switch (lastError) {
            case "rate_limited":
                if (cooldownLeftSec() > 0) {
                    return "网上国网暂时拒绝了登录（被限流）。已显示最近一次数据，"
                            + cooldownUntilText() + " 之后可以再点一次「立即刷新」试试。";
                }
                return "网上国网暂时拒绝了登录（被限流），已显示最近一次数据，过一会儿再点「立即刷新」试试。";
            case "login_budget":
                return "今天的自动登录次数已经用完（" + MAX_LOGIN_PER_DAY
                        + " 次），为避免被国网限流先停手；明天 0 点后自动恢复，当前显示的是最近一次数据。";
            case "invalid_auth":
                return "手机号或密码不对，请检查后重试";
            case "captcha_required":
                return "网上国网要求验证，暂时无法自动登录";
            case "invalid_code":
                return "需要短信验证码，暂时无法自动登录";
            case "cannot_connect":
                return "连不上网上国网服务器，请检查手机网络";
            default:
                return "获取失败" + (lastMessage.isEmpty() ? "" : "（" + lastMessage + "）");
        }
    }
}