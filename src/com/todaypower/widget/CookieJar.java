package com.todaypower.widget;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.CookieStore;
import java.net.HttpCookie;
import java.net.URI;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 可以存成一段 JSON 的 CookieStore。
 *
 * 网上国网的会话是 Cookie + token 一起用的：进程被系统回收后内存里的 Cookie 就没了，
 * 下次只能重新走一遍登录——而国网对“一天内登录几次”有风控（RK001）。
 * 把 Cookie 落到本地，进程重启后直接带着旧会话去取数，就不用再登录一次。
 *
 * 本类不依赖 android.*，只依赖 org.json。
 */
public final class CookieJar implements CookieStore {

    private final List<HttpCookie> cookies = new ArrayList<>();

    /** 从本地保存的 JSON 恢复 Cookie。 */
    public synchronized void load(String json) {
        cookies.clear();
        if (json == null || json.trim().isEmpty()) return;
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String name = o.optString("name", "");
                if (name.isEmpty()) continue;
                HttpCookie c = new HttpCookie(name, o.optString("value", ""));
                String domain = o.optString("domain", "");
                if (!domain.isEmpty()) c.setDomain(domain);
                String path = o.optString("path", "/");
                c.setPath(path.isEmpty() ? "/" : path);
                long expires = o.optLong("expires", -1);
                if (expires > 0) {
                    long left = (expires - System.currentTimeMillis()) / 1000L;
                    if (left <= 0) continue;
                    c.setMaxAge(left);
                } else {
                    c.setMaxAge(-1);
                }
                c.setSecure(o.optBoolean("secure", false));
                c.setHttpOnly(o.optBoolean("httpOnly", false));
                cookies.add(c);
            }
        } catch (Exception ignored) {
                }
    }

    /** 序列化成 JSON，交给 PowerStore 保存。 */
    public synchronized String dump() {
        JSONArray arr = new JSONArray();
        long now = System.currentTimeMillis();
        for (HttpCookie c : cookies) {
            if (c.hasExpired()) continue;
            try {
                JSONObject o = new JSONObject();
                o.put("name", c.getName());
                o.put("value", c.getValue());
                if (c.getDomain() != null) o.put("domain", c.getDomain());
                o.put("path", c.getPath() == null ? "/" : c.getPath());
                o.put("secure", c.getSecure());
                o.put("httpOnly", c.isHttpOnly());
                o.put("expires", c.getMaxAge() > 0 ? now + c.getMaxAge() * 1000L : -1);
                arr.put(o);
            } catch (Exception ignored) {
            }
        }
        return arr.toString();
    }

    public synchronized void clearAll() {
        cookies.clear();
    }

    // ---------------------------------------------------------------- CookieStore

    @Override
    public synchronized void add(URI uri, HttpCookie cookie) {
        if (cookie == null) return;
        cookies.remove(cookie);
        cookies.add(cookie);
    }

    @Override
    public synchronized List<HttpCookie> get(URI uri) {
        return getCookies();
    }

    @Override
    public synchronized List<HttpCookie> getCookies() {
        purge();
        return Collections.unmodifiableList(new ArrayList<>(cookies));
    }

    @Override
    public synchronized List<URI> getURIs() {
        return Collections.emptyList();
    }

    @Override
    public synchronized boolean remove(URI uri, HttpCookie cookie) {
        return cookies.remove(cookie);
    }

    @Override
    public synchronized boolean removeAll() {
        cookies.clear();
        return true;
    }

    private void purge() {
        for (int i = cookies.size() - 1; i >= 0; i--) {
            if (cookies.get(i).hasExpired()) cookies.remove(i);
        }
    }
}