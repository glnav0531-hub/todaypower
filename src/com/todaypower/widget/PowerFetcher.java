package com.todaypower.widget;

import android.content.Context;

import org.json.JSONObject;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 后台取数：登录 → 取户号 → 取日电量 → 存本地 → 刷新小组件。 */
public final class PowerFetcher {
    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor();
    private static volatile boolean running = false;

    public interface Callback {
        void onDone(boolean ok, String message);
    }

    private PowerFetcher() {}

    public static boolean isRunning() {
        return running;
    }

    public static boolean isConfigured(Context ctx) {
        return !PowerStore.getAccount(ctx).isEmpty() && !PowerStore.getMd5(ctx).isEmpty();
    }

    public static void refreshAsync(Context ctx, final Callback cb) {
        final Context app = ctx.getApplicationContext();
        if (running) {
            if (cb != null) cb.onDone(!PowerStore.getResult(app).isEmpty(), PowerStore.getError(app));
            return;
        }
        if (!isConfigured(app)) {
            String msg = "请先填写网上国网的手机号和密码";
            PowerStore.setError(app, msg);
            PowerWidgetProvider.updateAll(app);
            if (cb != null) cb.onDone(false, msg);
            return;
        }
        running = true;
        EXEC.execute(new Runnable() {
            @Override
            public void run() {
                boolean ok = false;
                String msg = "";
                SgClient c = new SgClient();
                try {
                    String saved = PowerStore.getSession(app);
                    if (!saved.isEmpty()) {
                        try {
                            c.loadSession(new JSONObject(saved));
                        } catch (Exception ignored) {
                        }
                    }
                    // 带上上次的 Cookie：进程被回收后旧会话还能用，就不用再登录一次
                    c.loadCookies(PowerStore.getCookies(app));
                    JSONObject res = c.fetch(PowerStore.getAccount(app), PowerStore.getAlt(app),
                            PowerStore.getMd5(app), PowerStore.getSelectedCons(app));
                    if (c.lastAccounts != null) PowerStore.saveAccounts(app, c.lastAccounts.toString());
                    PowerStore.setSelectedCons(app, res.optString("consNo", PowerStore.getSelectedCons(app)));
                    PowerStore.saveResult(app, res.toString());
                    try {
                        JSONObject w = Weather.fetch(PowerStore.resolveCity(app));
                        PowerStore.setWeather(app, w.toString());
                    } catch (Exception ignored) {
                        // 天气拿不到不影响电量数据
                    }
                    ok = true;
                    msg = "更新成功";
                } catch (Exception e) {
                    msg = e.getMessage();
                    if (msg == null || msg.isEmpty()) msg = "获取失败";
                    PowerStore.setError(app, msg);
                } finally {
                    // 失败也要存：冷却时间、当天登录次数、Cookie 都得留住，
                    // 否则下一次点刷新又会去登录一次，白白把国网的额度撞满。
                    PowerStore.saveSession(app, c.exportSession().toString());
                    PowerStore.setCookies(app, c.dumpCookies());
                    running = false;
                }
                PowerWidgetProvider.updateAll(app);
                if (cb != null) cb.onDone(ok, msg);
            }
        });
    }
}