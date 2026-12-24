package com.todaypower.widget;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.net.Uri;
import android.text.Editable;
import android.text.TextWatcher;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.util.TypedValue;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.NumberPicker;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.TreeSet;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;

public class MainActivity extends Activity {
    private EditText etAccount;
    private EditText etPassword;
    private EditText etAlt;
    private Spinner spMeter;
    private Spinner spTheme;
    private Spinner spUnit;
    private EditText etPrice;
    private RadioGroup rgPriceMode;
    private RadioButton rbModeAuto;
    private RadioButton rbModeManual;
    private Spinner spProvince;
    private TextView tvAutoPrice;
    private LinearLayout llPriceAuto;
    private LinearLayout llPriceManual;
    private boolean fillingPrice = false;
    private GridLayout gridCal;
    private TextView tvCalTitle;
    private TextView tvCalTotal;
    private TextView btnCalPrev;
    private TextView btnCalNext;
    private String calMonth = null;
    private EditText etCity;
    private TextView btnWeatherRefresh;
    private TextView tvWeatherNote;
    private TextView tvWeatherModel;
    private TextView tvFcMonthValue;
    private TextView tvFcMonthMoney;
    private TextView tvFcMonthNote;
    private TextView tvFcNextValue;
    private TextView tvFcNextMoney;
    private LinearLayout llModelChips;
    private LinearLayout llForecastDays;
    private TextView tvHeroDate;
    private TextView tvHeroPlace;
    private TextView tvHeroValue;
    private TextView tvHeroUnit;
    private TextView tvHeroSub;
    private TextView tvHeroBalance;
    private TextView tvHeroMonth;
    private TextView btnRefreshNow;
    private TextView tvTierTitle;
    private TextView tvTierNote;
    private ProgressBar pbTier;
    private BarChartView chart7d;
    private Button btnShare;
    private Button btnSave;
    private Button btnPin;
    private TextView tvStatus;
    private TextView tvRefreshTime;
    private CheckBox cbBalance;
    private CheckBox cbMonth;
    private CheckBox cbPlace;
    private CheckBox cbFooter;
    private Button btnAlipay;
    private Button btnWechat;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<String> meterKeys = new ArrayList<>();
    private boolean fillingSpinner = false;
    private boolean fillingTheme = false;
    private boolean fillingUnit = false;
    private boolean editingLogin = false;
    private LinearLayout llLogin;
    private LinearLayout llLogged;
    private TextView tvLogged;
    private TextView btnGoLogin;
    private TextView btnLogout;
    private ScrollView[] tabPanels;
    private LinearLayout[] tabButtons;
    private int currentTab = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        boolean guest = getIntent() != null && getIntent().getBooleanExtra("guest", false);
        if (!guest && !PowerStore.isLoggedIn(this)) {
            // 没登录：直接进登录页
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_main);
        try {
            getWindow().setStatusBarColor(0xFFFFFFFF);
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        } catch (Exception ignored) {
        }
        setupTabs(savedInstanceState);
        etAccount = findViewById(R.id.et_account);
        etPassword = findViewById(R.id.et_password);
        etAlt = findViewById(R.id.et_alt);
        spMeter = findViewById(R.id.sp_meter);
        spTheme = findViewById(R.id.sp_theme);
        spUnit = findViewById(R.id.sp_unit);
        etPrice = findViewById(R.id.et_price);
        etPrice.setText(PowerStore.getPriceText(this));
        etPrice.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                String t = s == null ? "" : s.toString().trim();
                if (t.isEmpty()) return;
                try {
                    double v = Double.parseDouble(t);
                    if (v > 0 && v < 100) {
                        PowerStore.setPrice(MainActivity.this, t);
                        Widgets.updateAll(MainActivity.this);
                        render();
                    }
                } catch (Exception ignored) {
                }
            }
        });
        rgPriceMode = findViewById(R.id.rg_price_mode);
        rbModeAuto = findViewById(R.id.rb_mode_auto);
        rbModeManual = findViewById(R.id.rb_mode_manual);
        spProvince = findViewById(R.id.sp_province);
        tvAutoPrice = findViewById(R.id.tv_auto_price);
        llPriceAuto = findViewById(R.id.ll_price_auto);
        llPriceManual = findViewById(R.id.ll_price_manual);
        ArrayAdapter<String> provAd = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, Tariff.PROVINCES);
        provAd.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spProvince.setAdapter(provAd);
        spProvince.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (fillingPrice) return;
                if (position != PowerStore.getProvinceIndex(MainActivity.this)) {
                    PowerStore.setProvinceIndex(MainActivity.this, position);
                    refreshPriceUi();
                    Widgets.updateAll(MainActivity.this);
                    render();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        rgPriceMode.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                if (fillingPrice) return;
                String mode = checkedId == R.id.rb_mode_manual ? "manual" : "auto";
                if (!mode.equals(PowerStore.getPriceMode(MainActivity.this))) {
                    PowerStore.setPriceMode(MainActivity.this, mode);
                    refreshPriceUi();
                    Widgets.updateAll(MainActivity.this);
                    render();
                }
            }
        });
        ArrayAdapter<String> unitAd = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item,
                new String[]{"显示用电度数（度）", "显示用电金额（元）"});
        unitAd.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spUnit.setAdapter(unitAd);
        spUnit.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (fillingUnit) return;
                boolean money = position == 1;
                if (money != PowerStore.getShowMoney(MainActivity.this)) {
                    PowerStore.setShowMoney(MainActivity.this, money);
                    Widgets.updateAll(MainActivity.this);
                    render();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        cbBalance = findViewById(R.id.cb_balance);
        cbMonth = findViewById(R.id.cb_month);
        cbPlace = findViewById(R.id.cb_place);
        cbFooter = findViewById(R.id.cb_footer);
        CompoundButton.OnCheckedChangeListener optListener = new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (buttonView == cbBalance) PowerStore.setShowBalance(MainActivity.this, isChecked);
                else if (buttonView == cbMonth) PowerStore.setShowMonth(MainActivity.this, isChecked);
                else if (buttonView == cbPlace) PowerStore.setShowPlace(MainActivity.this, isChecked);
                else if (buttonView == cbFooter) PowerStore.setShowFooter(MainActivity.this, isChecked);
                Widgets.updateAll(MainActivity.this);
            }
        };
        cbBalance.setOnCheckedChangeListener(optListener);
        cbMonth.setOnCheckedChangeListener(optListener);
        cbPlace.setOnCheckedChangeListener(optListener);
        cbFooter.setOnCheckedChangeListener(optListener);
        btnSave = findViewById(R.id.btn_save);
        btnPin = findViewById(R.id.btn_pin);
        tvStatus = findViewById(R.id.tv_status);
        tvRefreshTime = findViewById(R.id.tv_refresh_time);
        gridCal = findViewById(R.id.grid_cal);
        tvCalTitle = findViewById(R.id.tv_cal_title);
        tvCalTotal = findViewById(R.id.tv_cal_total);
        btnCalPrev = findViewById(R.id.btn_cal_prev);
        btnCalNext = findViewById(R.id.btn_cal_next);
        btnCalPrev.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                refreshCalendar(-1);
            }
        });
        btnCalNext.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                refreshCalendar(1);
            }
        });
        etCity = findViewById(R.id.et_city);
        btnWeatherRefresh = findViewById(R.id.btn_weather_refresh);
        tvWeatherNote = findViewById(R.id.tv_weather_note);
        tvWeatherModel = findViewById(R.id.tv_weather_model);
        tvFcMonthValue = findViewById(R.id.tv_fc_month_value);
        tvFcMonthMoney = findViewById(R.id.tv_fc_month_money);
        tvFcMonthNote = findViewById(R.id.tv_fc_month_note);
        tvFcNextValue = findViewById(R.id.tv_fc_next_value);
        tvFcNextMoney = findViewById(R.id.tv_fc_next_money);
        llModelChips = findViewById(R.id.ll_model_chips);
        llForecastDays = findViewById(R.id.ll_forecast_days);
        tvHeroDate = findViewById(R.id.tv_hero_date);
        tvHeroPlace = findViewById(R.id.tv_hero_place);
        tvHeroValue = findViewById(R.id.tv_hero_value);
        tvHeroUnit = findViewById(R.id.tv_hero_unit);
        tvHeroSub = findViewById(R.id.tv_hero_sub);
        tvHeroBalance = findViewById(R.id.tv_hero_balance);
        tvHeroMonth = findViewById(R.id.tv_hero_month);
        btnRefreshNow = findViewById(R.id.btn_refresh_now);
        tvTierTitle = findViewById(R.id.tv_tier_title);
        tvTierNote = findViewById(R.id.tv_tier_note);
        pbTier = findViewById(R.id.pb_tier);
        chart7d = findViewById(R.id.chart_7d);
        btnShare = findViewById(R.id.btn_share);
        btnRefreshNow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onRefreshNowClicked(false);
            }
        });
        // 长按 = 强制刷新（明知道今天已经取过还再试）
        btnRefreshNow.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                onRefreshNowClicked(true);
                return true;
            }
        });
        btnShare.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                shareSummary();
            }
        });
        etCity.setText(PowerStore.resolveCity(this));
        btnWeatherRefresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                updateWeatherNow();
            }
        });
        llLogin = findViewById(R.id.ll_login);
        llLogged = findViewById(R.id.ll_logged);
        tvLogged = findViewById(R.id.tv_logged);
        findViewById(R.id.btn_edit_login).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                editingLogin = true;
                render();
            }
        });
        btnGoLogin = findViewById(R.id.btn_go_login);
        btnGoLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, LoginActivity.class));
                finish();
            }
        });
        btnLogout = findViewById(R.id.btn_logout);
        btnLogout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmLogout();
            }
        });

        tvRefreshTime.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showTimePicker();
            }
        });

        etAccount.setText(PowerStore.getAccount(this));
        etAlt.setText(PowerStore.getAlt(this));
        if (!PowerStore.getMd5(this).isEmpty()) {
            etPassword.setHint("已保存，不修改就留空");
        }

        ArrayAdapter<String> themeAd = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, Themes.NAMES);
        themeAd.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spTheme.setAdapter(themeAd);
        spTheme.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (fillingTheme) return;
                if (position != PowerStore.getTheme(MainActivity.this)) {
                    PowerStore.setTheme(MainActivity.this, position);
                    Widgets.updateAll(MainActivity.this);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        spMeter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (fillingSpinner || position < 0 || position >= meterKeys.size()) return;
                String cur = PowerStore.getSelectedCons(MainActivity.this);
                if (cur.isEmpty()) return; // 还没登录成功过，不自动触发
                String key = meterKeys.get(position);
                if (key.equals(cur)) return;
                PowerStore.setSelectedCons(MainActivity.this, key);
                startRefresh();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onSaveClicked();
            }
        });
        btnAlipay = findViewById(R.id.btn_alipay);
        btnWechat = findViewById(R.id.btn_wechat);
        btnAlipay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openRecharge(true);
            }
        });
        btnWechat.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openRecharge(false);
            }
        });
        View btnVoiceTest = findViewById(R.id.btn_voice_test);
        if (btnVoiceTest != null) {
            btnVoiceTest.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Intent vi = new Intent(MainActivity.this, VoiceQueryActivity.class);
                    vi.setAction(VoiceQueryActivity.ACTION_VOICE);
                    vi.putExtra("what", "month");
                    startActivity(vi);
                }
            });
        }
        btnPin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onPinClicked(PowerWidgetProvider.class, "2×2 小窗");
            }
        });
        findViewById(R.id.btn_pin_wide).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onPinClicked(PowerWidgetWideProvider.class, "4×2 宽版小窗");
            }
        });
        findViewById(R.id.btn_pin_large).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onPinClicked(PowerWidgetLargeProvider.class, "4×4 大版小窗");
            }
        });
        findViewById(R.id.btn_pin_calendar).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onPinClicked(CalendarWidgetProvider.class, "用电日历小窗");
            }
        });
        render();
    }

    /** 底部四个分区：首页 / 日历 / 预测 / 设置，同一时间只显示一个分区的滚动页。 */
    private void setupTabs(Bundle savedInstanceState) {
        final int[] panelIds = {R.id.scroll_home, R.id.scroll_calendar, R.id.scroll_forecast, R.id.scroll_settings};
        int[] btnIds = {R.id.tab_home, R.id.tab_calendar, R.id.tab_forecast, R.id.tab_settings};
        tabPanels = new ScrollView[4];
        tabButtons = new LinearLayout[4];
        for (int i = 0; i < 4; i++) {
            tabPanels[i] = findViewById(panelIds[i]);
            tabButtons[i] = findViewById(btnIds[i]);
            final int idx = i;
            if (tabButtons[i] != null) {
                tabButtons[i].setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        selectTab(idx);
                    }
                });
            }
        }
        int start = savedInstanceState != null ? savedInstanceState.getInt("tab", 0) : 0;
        Intent it = getIntent();
        if (it != null && it.hasExtra("tab")) {
            start = it.getIntExtra("tab", 0);
            it.removeExtra("tab");
        }
        selectTab(start >= 0 && start < 4 ? start : 0);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent != null && intent.hasExtra("tab")) {
            setIntent(intent);
            int t = intent.getIntExtra("tab", 0);
            intent.removeExtra("tab");
            selectTab(t >= 0 && t < 4 ? t : 0);
        }
    }

    private void selectTab(int idx) {
        if (tabPanels == null || idx < 0 || idx >= tabPanels.length) return;
        currentTab = idx;
        for (int i = 0; i < tabPanels.length; i++) {
            if (tabPanels[i] != null) tabPanels[i].setVisibility(i == idx ? View.VISIBLE : View.GONE);
            if (tabButtons[i] != null) tabButtons[i].setSelected(i == idx);
        }
        if (tabPanels[idx] != null) tabPanels[idx].scrollTo(0, 0);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("tab", currentTab);
    }

    @Override
    protected void onResume() {
        super.onResume();
        DailyScheduler.schedule(this);
        render();
    }

    private void showTimePicker() {
        int[] hm = DailyScheduler.parse(PowerStore.getRefreshTime(this));
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_time, null);
        final NumberPicker pickHour = view.findViewById(R.id.pick_hour);
        final NumberPicker pickMinute = view.findViewById(R.id.pick_minute);
        final TextView preview = view.findViewById(R.id.dlg_preview);
        pickHour.setMinValue(0);
        pickHour.setMaxValue(23);
        pickHour.setFormatter(new NumberPicker.Formatter() {
            @Override
            public String format(int value) {
                return String.format(Locale.US, "%02d", value);
            }
        });
        pickMinute.setMinValue(0);
        pickMinute.setMaxValue(59);
        pickMinute.setFormatter(new NumberPicker.Formatter() {
            @Override
            public String format(int value) {
                return String.format(Locale.US, "%02d", value);
            }
        });
        pickHour.setDescendantFocusability(NumberPicker.FOCUS_BLOCK_DESCENDANTS);
        pickMinute.setDescendantFocusability(NumberPicker.FOCUS_BLOCK_DESCENDANTS);
        pickHour.setValue(hm[0]);
        pickMinute.setValue(hm[1]);

        final NumberPicker.OnValueChangeListener onChange = new NumberPicker.OnValueChangeListener() {
            @Override
            public void onValueChange(NumberPicker picker, int oldVal, int newVal) {
                preview.setText(String.format(Locale.US, "%02d:%02d",
                        pickHour.getValue(), pickMinute.getValue()));
            }
        };
        pickHour.setOnValueChangedListener(onChange);
        pickMinute.setOnValueChangedListener(onChange);
        preview.setText(String.format(Locale.US, "%02d:%02d", hm[0], hm[1]));

        final AlertDialog dlg = new AlertDialog.Builder(this).setView(view).create();
        String[] presets = {"06:00", "07:00", "07:30", "08:00", "20:00"};
        int[] presetIds = {R.id.btn_time_p1, R.id.btn_time_p2, R.id.btn_time_p3, R.id.btn_time_p4, R.id.btn_time_p5};
        for (int i = 0; i < presets.length; i++) {
            final int[] hhmm = DailyScheduler.parse(presets[i]);
            view.findViewById(presetIds[i]).setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    pickHour.setValue(hhmm[0]);
                    pickMinute.setValue(hhmm[1]);
                    preview.setText(String.format(Locale.US, "%02d:%02d", hhmm[0], hhmm[1]));
                }
            });
        }
        view.findViewById(R.id.btn_time_cancel).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
            }
        });
        view.findViewById(R.id.btn_time_ok).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String t = String.format(Locale.US, "%02d:%02d", pickHour.getValue(), pickMinute.getValue());
                PowerStore.setRefreshTime(MainActivity.this, t);
                DailyScheduler.schedule(MainActivity.this);
                render();
                dlg.dismiss();
                Toast.makeText(MainActivity.this, "已设置每天 " + t + " 自动刷新", Toast.LENGTH_SHORT).show();
            }
        });
        dlg.show();
    }

    private boolean isLoggedIn() {
        return PowerStore.isLoggedIn(this);
    }

    /** 退出登录：确认后清掉本机账号与会话，回到登录页。 */
    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setTitle("退出登录")
                .setMessage("退出后会清除本机保存的账号、密码和会话记录，桌面小窗保留但不再自动更新，下次打开需要重新登录。")
                .setNegativeButton("取消", null)
                .setPositiveButton("退出登录", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        if (PowerFetcher.isRunning()) {
                            Toast.makeText(MainActivity.this, "正在刷新数据，请稍等几秒再退出", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        PowerStore.clearLogin(MainActivity.this);
                        Widgets.updateAll(MainActivity.this);
                        Intent i = new Intent(MainActivity.this, LoginActivity.class);
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(i);
                        finish();
                    }
                })
                .show();
    }

    private static String maskAccount(String acct) {
        if (acct == null) return "";
        String a = acct.trim();
        if (a.length() >= 7) return a.substring(0, 3) + "****" + a.substring(a.length() - 4);
        if (a.length() >= 3) return a.substring(0, 1) + "***" + a.substring(a.length() - 1);
        return a;
    }

    private static String md5Upper(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] d = md.digest(s.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte x : d) sb.append(String.format(Locale.US, "%02X", x & 0xFF));
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private void onSaveClicked() {
        String acct = etAccount.getText().toString().trim();
        String pwd = etPassword.getText().toString();
        String alt = etAlt.getText().toString().trim();
        if (acct.isEmpty()) {
            Toast.makeText(this, "请填写网上国网手机号", Toast.LENGTH_SHORT).show();
            return;
        }
        String md5 = pwd.isEmpty() ? PowerStore.getMd5(this) : md5Upper(pwd);
        if (md5.isEmpty()) {
            Toast.makeText(this, "请填写网上国网密码", Toast.LENGTH_SHORT).show();
            return;
        }
        PowerStore.saveConfig(this, acct, alt, md5);
        DailyScheduler.schedule(this);
        etPassword.setText("");
        etPassword.setHint("已保存，不修改就留空");
        startRefresh();
    }

    /** 「立即刷新」：今天已经取过数就先确认一下，别为了看一眼数据把登录额度撞满。 */
    private void onRefreshNowClicked(boolean force) {
        if (PowerFetcher.isRunning()) {
            Toast.makeText(this, "正在刷新中，请稍候…", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!PowerFetcher.isConfigured(this)) {
            Toast.makeText(this, "请先在下面填写网上国网账号并保存", Toast.LENGTH_LONG).show();
            return;
        }
        if (!force && PowerStore.isFreshToday(this)) {
            String at = PowerStore.lastSuccessText(this);
            new AlertDialog.Builder(this)
                    .setTitle("今天已经取过数据了")
                    .setMessage("用电数据每天只更新一次，今天 " + (at.isEmpty() ? "已经" : at + " ") + "取到的是最新一天的数据。"
                            + "\n\n每次刷新都要向网上国网登录一次，短时间内反复刷新容易被限流（RK001）。"
                            + "\n\n仍然要再试一次吗？")
                    .setNegativeButton("不用了", null)
                    .setPositiveButton("仍然刷新", new android.content.DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(android.content.DialogInterface dialog, int which) {
                            startRefresh();
                        }
                    })
                    .show();
            return;
        }
        startRefresh();
    }

    private void startRefresh() {
        btnSave.setEnabled(false);
        if (btnRefreshNow != null) {
            btnRefreshNow.setEnabled(false);
            btnRefreshNow.setAlpha(0.55f);
            btnRefreshNow.setText("刷新中…");
        }
        tvStatus.setText("正在登录网上国网并获取数据…\n（需要几秒钟，请不要退出）");
        PowerFetcher.refreshAsync(getApplicationContext(), new PowerFetcher.Callback() {
            @Override
            public void onDone(final boolean ok, final String message) {
                main.post(new Runnable() {
                    @Override
                    public void run() {
                        btnSave.setEnabled(true);
                        if (btnRefreshNow != null) {
                            btnRefreshNow.setEnabled(true);
                            btnRefreshNow.setAlpha(1f);
                            btnRefreshNow.setText("↻ 立即刷新");
                        }
                        if (ok) {
                            editingLogin = false;
                            selectTab(0);
                        }
                        render();
                        Toast.makeText(MainActivity.this,
                                ok ? "已更新，桌面小组件会同步刷新" : message,
                                ok ? Toast.LENGTH_SHORT : Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    private String currentConsNo() {
        String cons = PowerStore.getSelectedCons(this);
        if (!cons.isEmpty()) return cons;
        String json = PowerStore.getResult(this);
        if (!json.isEmpty()) {
            try {
                return new JSONObject(json).optString("consNo", "");
            } catch (Exception ignored) {
            }
        }
        return "";
    }

    private void copyText(String text) {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("电费户号", text));
        } catch (Throwable ignored) {
        }
    }

    /** 复制当前户号并跳到支付宝生活缴费 / 微信。 */
    private void openRecharge(boolean alipay) {
        String cons = currentConsNo();
        if (!cons.isEmpty()) copyText(cons);
        String tip = cons.isEmpty() ? "" : "已复制户号 " + cons + "，";
        if (alipay) {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("alipays://platformapi/startapp?appId=20000193"));
            try {
                startActivity(i);
                Toast.makeText(this, tip + "在支付宝生活缴费里选“电费”并粘贴户号", Toast.LENGTH_LONG).show();
                return;
            } catch (Exception e1) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("alipay://platformapi/startapp?appId=20000193")));
                    Toast.makeText(this, tip + "在支付宝生活缴费里选“电费”并粘贴户号", Toast.LENGTH_LONG).show();
                    return;
                } catch (Exception e2) {
                    if (cons.isEmpty()) Toast.makeText(this, "没检测到支付宝，请先安装或手动打开支付宝", Toast.LENGTH_LONG).show();
                    else Toast.makeText(this, "没检测到支付宝。户号已复制，可手动打开支付宝 → 生活缴费 → 电费，粘贴户号缴费", Toast.LENGTH_LONG).show();
                    return;
                }
            }
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("weixin://")));
            Toast.makeText(this, tip + "在微信里点 我 → 服务 → 生活缴费 → 电费，粘贴户号", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            if (cons.isEmpty()) Toast.makeText(this, "没检测到微信，请先安装或手动打开微信", Toast.LENGTH_LONG).show();
            else Toast.makeText(this, "没检测到微信。户号已复制，可手动打开微信 → 我 → 服务 → 生活缴费 → 电费，粘贴户号缴费", Toast.LENGTH_LONG).show();
        }
    }

    private void onPinClicked(Class<?> provider, String label) {
        AppWidgetManager manager = AppWidgetManager.getInstance(this);
        ComponentName cn = new ComponentName(this, provider);
        if (android.os.Build.VERSION.SDK_INT >= 26 && manager.isRequestPinAppWidgetSupported()) {
            boolean asked = manager.requestPinAppWidget(cn, null, null);
            if (asked) {
                Toast.makeText(this, "请按系统提示把\u201c今日用电\u201d" + label + "添加到桌面", Toast.LENGTH_LONG).show();
                return;
            }
        }
        Toast.makeText(this, "这台手机的桌面不支持一键添加：请长按桌面空白处 → 小部件/小组件 → 今日用电 → 选\u201c" + label + "\u201d拖到桌面", Toast.LENGTH_LONG).show();
    }

    private static String trimNum(double v) {
        try {
            return new java.math.BigDecimal(String.valueOf(v)).stripTrailingZeros().toPlainString();
        } catch (Exception e) {
            return String.format(Locale.CHINA, "%.2f", v);
        }
    }

    /** 把保存下来的户号列表填进下拉框，默认选中当前正在显示的那块电表。 */
    private void renderMeters() {
        fillingSpinner = true;
        List<String> labels = new ArrayList<>();
        meterKeys.clear();
        String saved = PowerStore.getSelectedCons(this);
        int sel = 0;
        String accountsJson = PowerStore.getAccounts(this);
        if (!accountsJson.isEmpty()) {
            try {
                JSONArray arr = new JSONArray(accountsJson);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject a = arr.optJSONObject(i);
                    if (!SgClient.isUsableAccount(a)) continue;
                    meterKeys.add(SgClient.accountKey(a));
                    labels.add(SgClient.accountFullLabel(a));
                    if (SgClient.accountKey(a).equals(saved)) sel = labels.size() - 1;
                }
            } catch (Exception ignored) {
            }
        }
        if (labels.isEmpty()) labels.add("登录后在此选择电表");
        ArrayAdapter<String> ad = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, labels);
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spMeter.setAdapter(ad);
        if (!meterKeys.isEmpty()) {
            spMeter.setSelection(sel, false);
        }
        fillingSpinner = false;
    }

    private static String fmtPrice(double v) {
        return new java.math.BigDecimal(String.valueOf(v)).stripTrailingZeros().toPlainString();
    }

    /** 刷新“电价设置”区块的选中状态与自动阶梯价说明。 */
    private void refreshPriceUi() {
        fillingPrice = true;
        boolean manual = "manual".equals(PowerStore.getPriceMode(this));
        if (manual) rbModeManual.setChecked(true);
        else rbModeAuto.setChecked(true);
        int prov = PowerStore.resolveProvince(this);
        if (prov >= 0 && prov < Tariff.PROVINCES.length) spProvince.setSelection(prov, false);
        fillingPrice = false;
        llPriceAuto.setVisibility(manual ? View.GONE : View.VISIBLE);
        llPriceManual.setVisibility(manual ? View.VISIBLE : View.GONE);

        double monthKwh = PowerStore.getResultMonthKwh(this);
        int tier = Tariff.tier(prov, monthKwh);
        double p = Tariff.priceFor(prov, monthKwh);
        StringBuilder sb = new StringBuilder();
        sb.append(Tariff.PROVINCES[prov]).append(" 居民阶梯电价（月用电量分档）\n");
        sb.append("一档 ").append(fmtPrice(Tariff.tierPrice(prov, 1))).append(" 元/度（≤").append((int) Tariff.tierLimit(prov, 1)).append(" 度）\n");
        sb.append("二档 ").append(fmtPrice(Tariff.tierPrice(prov, 2))).append(" 元/度（").append((int) Tariff.tierLimit(prov, 1)).append("~").append((int) Tariff.tierLimit(prov, 2)).append(" 度）\n");
        sb.append("三档 ").append(fmtPrice(Tariff.tierPrice(prov, 3))).append(" 元/度（>").append((int) Tariff.tierLimit(prov, 2)).append(" 度）");
        if (monthKwh > 0) {
            sb.append("\n本月已用 ").append(trimNum(monthKwh)).append(" 度 → 当前按").append(Tariff.tierName(tier))
                    .append(" ").append(fmtPrice(p)).append(" 元/度计");
        } else {
            sb.append("\n获取到用电数据后，会自动判断本月落在哪一档");
        }
        tvAutoPrice.setText(sb.toString());
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private View makeCalCell(final String dateKey, final String dayLabel, final String valText,
                             final boolean hasData, final boolean isToday, final double ele, final double cost) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER);
        cell.setPadding(0, dp(5), 0, dp(5));
        if (isToday) cell.setBackgroundResource(R.drawable.cal_today_bg);

        TextView tvDay = new TextView(this);
        tvDay.setText(dayLabel);
        tvDay.setTextSize(11);
        tvDay.setGravity(Gravity.CENTER);
        tvDay.setTextColor(isToday ? Color.parseColor("#2563EB") : Color.parseColor("#64748B"));
        cell.addView(tvDay);

        TextView tvVal = new TextView(this);
        tvVal.setText(hasData ? valText : "—");
        tvVal.setTextSize(11);
        tvVal.setGravity(Gravity.CENTER);
        tvVal.setTypeface(null, android.graphics.Typeface.BOLD);
        tvVal.setTextColor(hasData
                ? Color.parseColor(isToday ? "#1D4ED8" : "#0F172A")
                : Color.parseColor("#CBD5E1"));
        cell.addView(tvVal);

        GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
        lp.width = 0;
        lp.height = GridLayout.LayoutParams.WRAP_CONTENT;
        lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1, 1f);
        lp.setMargins(dp(1), dp(1), dp(1), dp(1));
        cell.setLayoutParams(lp);

        if (hasData) {
            cell.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Toast.makeText(MainActivity.this,
                            dateKey + "：用电 " + trimNum(ele) + " 度，约 " + trimNum(round2(cost)) + " 元",
                            Toast.LENGTH_SHORT).show();
                }
            });
        }
        return cell;
    }

    /** 用电日历：按最近一次同步的日用电量逐日显示（度或金额，跟随当前电价与显示单位）。 */
    private void refreshCalendar(int delta) {
        if (gridCal == null) return;
        gridCal.removeAllViews();
        Map<String, Double> eleByDay = new LinkedHashMap<>();
        TreeSet<String> monthSet = new TreeSet<>();
        String json = PowerStore.getResult(this);
        if (!json.isEmpty()) {
            try {
                JSONArray days = new JSONObject(json).optJSONArray("days");
                if (days != null) {
                    for (int i = 0; i < days.length(); i++) {
                        JSONObject d = days.optJSONObject(i);
                        if (d == null) continue;
                        String dd = d.optString("day", "");
                        if (dd.length() < 10) continue;
                        dd = dd.substring(0, 10);
                        eleByDay.put(dd, d.optDouble("ele", 0));
                        monthSet.add(dd.substring(0, 7));
                    }
                }
            } catch (Exception ignored) {
            }
        }
        if (eleByDay.isEmpty()) {
            calMonth = null;
            tvCalTitle.setText("用电日历");
            tvCalTotal.setText("还没有日用电数据，登录并获取数据后这里会按天显示。");
            btnCalPrev.setAlpha(0.25f);
            btnCalNext.setAlpha(0.25f);
            return;
        }
        List<String> months = new ArrayList<>(monthSet);
        if (calMonth == null || !months.contains(calMonth)) {
            calMonth = months.get(months.size() - 1);
            delta = 0;
        }
        int idx = months.indexOf(calMonth) + delta;
        if (idx < 0) idx = 0;
        if (idx >= months.size()) idx = months.size() - 1;
        calMonth = months.get(idx);
        btnCalPrev.setAlpha(idx > 0 ? 1f : 0.25f);
        btnCalNext.setAlpha(idx < months.size() - 1 ? 1f : 0.25f);

        String[] ym = calMonth.split("-");
        int y = Integer.parseInt(ym[0]);
        int m = Integer.parseInt(ym[1]);
        boolean money = PowerStore.getShowMoney(this);
        tvCalTitle.setText(y + "年" + m + "月 · 单位：" + (money ? "元" : "度"));

        Calendar c = Calendar.getInstance();
        c.set(y, m - 1, 1);
        int firstIdx = (c.get(Calendar.DAY_OF_WEEK) + 5) % 7; // 周一为 0
        int dim = c.getActualMaximum(Calendar.DAY_OF_MONTH);
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());

        for (int i = 0; i < firstIdx; i++) {
            View blank = new View(this);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = 0;
            lp.height = dp(40);
            lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1, 1f);
            blank.setLayoutParams(lp);
            gridCal.addView(blank);
        }

        double cum = 0;
        double sumEle = 0;
        for (int d = 1; d <= dim; d++) {
            String key = String.format(Locale.US, "%s-%02d", calMonth, d);
            boolean has = eleByDay.containsKey(key);
            double ele = has ? eleByDay.get(key) : 0;
            double cost = 0;
            if (has) {
                cum += ele;
                sumEle += ele;
                cost = PowerStore.dayCost(this, ele, cum);
            }
            String val = has ? trimNum(money ? round2(cost) : ele) : "";
            gridCal.addView(makeCalCell(key, String.valueOf(d), val, has, key.equals(today), ele, cost));
        }
        double monthMoney = PowerStore.monthCost(this, sumEle);
        tvCalTotal.setText("本月合计：用电 " + trimNum(round2(sumEle)) + " 度 · 约 "
                + trimNum(round2(monthMoney)) + " 元"
                + (money ? "（日历数字为元）" : "（日历数字为度）"));
    }

    private void refreshCalendar() {
        refreshCalendar(0);
    }
    private void updateWeatherNow() {
        final String city = etCity.getText().toString().trim();
        if (city.isEmpty()) {
            Toast.makeText(this, "请先填写城市，例如：长沙", Toast.LENGTH_SHORT).show();
            return;
        }
        PowerStore.setCity(this, city);
        btnWeatherRefresh.setEnabled(false);
        tvWeatherNote.setText("正在获取 " + city + " 的天气…");
        final Context app = getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                String err = null;
                try {
                    JSONObject w = Weather.fetch(city);
                    PowerStore.setWeather(app, w.toString());
                } catch (Exception e) {
                    err = e.getMessage();
                }
                final String ferr = err;
                main.post(new Runnable() {
                    @Override
                    public void run() {
                        btnWeatherRefresh.setEnabled(true);
                        render();
                        Toast.makeText(MainActivity.this,
                                ferr == null ? "天气已更新，预测已重算" : ("天气获取失败：" + ferr),
                                ferr == null ? Toast.LENGTH_SHORT : Toast.LENGTH_LONG).show();
                    }
                });
            }
        }).start();
    }

    private static String f1(double v) {
        return String.format(Locale.CHINA, "%.1f", v);
    }

    private static String f2(double v) {
        return String.format(Locale.CHINA, "%.2f", v);
    }

    /** 天气 + 周末/节假日 + 温度对用电量影响的模型，以及本月/下月用电量预测。 */
    private void refreshForecast() {
        if (tvWeatherModel == null) return;
        JSONObject wDays = null;
        String wCity = "";
        long wUpdated = 0;
        String wjson = PowerStore.getWeather(this);
        if (!wjson.isEmpty()) {
            try {
                JSONObject w = new JSONObject(wjson);
                wDays = w.optJSONObject("days");
                wCity = w.optString("city", "");
                wUpdated = w.optLong("updatedAt", 0);
            } catch (Exception ignored) {
            }
        }
        if (wDays == null || wDays.length() == 0) {
            tvWeatherNote.setText("还没有天气数据：填好城市点右侧“更新天气”（每天刷新电量时也会顺带更新）。城市默认按电表地址识别，也可手动改。");
        } else {
            List<String> wd = new ArrayList<>();
            java.util.Iterator<String> it = wDays.keys();
            while (it.hasNext()) wd.add(it.next());
            java.util.Collections.sort(wd);
            String upd = wUpdated > 0
                    ? new SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(new Date(wUpdated)) : "-";
            tvWeatherNote.setText("天气城市：" + wCity + " · 更新于 " + upd + " · 覆盖 " + wd.get(0) + " ~ " + wd.get(wd.size() - 1)
                    + "（过去 62 天 + 未来 16 天）");
        }

        Map<String, Double> eleByDay = new HashMap<>();
        String json = PowerStore.getResult(this);
        if (!json.isEmpty()) {
            try {
                JSONArray days = new JSONObject(json).optJSONArray("days");
                if (days != null) {
                    for (int i = 0; i < days.length(); i++) {
                        JSONObject d = days.optJSONObject(i);
                        if (d == null) continue;
                        String dd = d.optString("day", "");
                        if (dd.length() >= 10) {
                            eleByDay.put(dd.substring(0, 10), d.optDouble("ele", 0));
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }
        if (eleByDay.isEmpty()) {
            tvWeatherModel.setVisibility(View.VISIBLE);
            tvWeatherModel.setText("获取到用电数据后，这里会用角标列出天气 / 周末 / 节假日对每天用电量的影响，并给出本月预测和未来 7 天预计用电。");
            if (llModelChips != null) llModelChips.removeAllViews();
            tvFcMonthValue.setText("约 -- 度");
            tvFcMonthMoney.setText("≈ ¥ --");
            tvFcMonthNote.setText("登录并获取数据后显示");
            tvFcNextValue.setText("-- 度");
            tvFcNextMoney.setText("≈ ¥ --");
            if (llForecastDays != null) llForecastDays.removeAllViews();
            return;
        }

        // 训练样本：有电量和有天气的日期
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
            double[] r = new double[7];
            System.arraycopy(f, 0, r, 0, 6);
            r[6] = en.getValue();
            rows.add(r);
        }
        double avgDaily = eleCnt > 0 ? eleSum / eleCnt : 0;
        UsageModel m = UsageModel.fit(rows);

        if (!m.valid) {
            tvWeatherModel.setVisibility(View.VISIBLE);
            tvWeatherModel.setText("模型样本不足：目前只有 " + rows.size() + " 天同时有电量和天气的数据（至少需要 8 天）。"
                    + "先用近期平均值 " + f1(avgDaily) + " 度/天 估算；多同步几天后就会自动拟合天气影响模型。");
            llModelChips.removeAllViews();
        } else {
            tvWeatherModel.setVisibility(View.GONE);
            tvWeatherModel.setText("");
            List<String[]> chips = new ArrayList<>();
            chips.add(new String[]{"基准 " + f1(m.b0) + " 度/天", String.valueOf(R.drawable.chip_gray_bg), "#FF475569"});
            if (Math.abs(m.bWeekend) >= 0.03) {
                chips.add(new String[]{"周末 " + (m.bWeekend >= 0 ? "+" : "−") + f1(Math.abs(m.bWeekend)) + " 度/天",
                        String.valueOf(R.drawable.chip_amber_bg), "#FFB45309"});
            }
            if (Math.abs(m.bHoliday) >= 0.03) {
                chips.add(new String[]{"节假日 " + (m.bHoliday >= 0 ? "+" : "−") + f1(Math.abs(m.bHoliday)) + " 度/天",
                        String.valueOf(R.drawable.chip_rose_bg), "#FFB91C1C"});
            }
            if (Math.abs(m.bCdd) >= 0.03) {
                chips.add(new String[]{"高温 >26℃ 每+1℃ " + (m.bCdd >= 0 ? "+" : "−") + f1(Math.abs(m.bCdd)) + " 度",
                        String.valueOf(R.drawable.chip_light_bg), "#FF1D4ED8"});
            }
            if (Math.abs(m.bHdd) >= 0.03) {
                chips.add(new String[]{"低温 <18℃ 每-1℃ " + (m.bHdd >= 0 ? "+" : "−") + f1(Math.abs(m.bHdd)) + " 度",
                        String.valueOf(R.drawable.chip_light_bg), "#FF1D4ED8"});
            }
            if (Math.abs(m.bRain) >= 0.03) {
                chips.add(new String[]{"雨天 " + (m.bRain >= 0 ? "+" : "−") + f1(Math.abs(m.bRain)) + " 度/天",
                        String.valueOf(R.drawable.chip_light_bg), "#FF1D4ED8"});
            }
            chips.add(new String[]{"样本 " + m.n + " 天", String.valueOf(R.drawable.chip_gray_bg), "#FF475569"});
            chips.add(new String[]{"拟合度 R² " + f2(m.r2), String.valueOf(R.drawable.chip_blue_bg), "#FFFFFFFF"});
            fillChipRows(llModelChips, chips);
        }

        // 近期气候（最后 14 个有天气的日子）作为预报缺失时的兜底
        double climT = 0, climRainRate = 0;
        int climN = 0;
        if (wDays != null) {
            List<String> wd = new ArrayList<>();
            java.util.Iterator<String> it = wDays.keys();
            while (it.hasNext()) wd.add(it.next());
            java.util.Collections.sort(wd);
            Calendar todayC = Calendar.getInstance();
            String todayKey = String.format(Locale.US, "%04d-%02d-%02d", todayC.get(Calendar.YEAR),
                    todayC.get(Calendar.MONTH) + 1, todayC.get(Calendar.DAY_OF_MONTH));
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

        // 本月预测：已实测 + 剩余天数逐日预测
        Calendar now = Calendar.getInstance();
        final String ym = String.format(Locale.US, "%04d-%02d", now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1);
        int dim = now.getActualMaximum(Calendar.DAY_OF_MONTH);
        double observed = 0;
        int obsDays = 0;
        String latest = "";
        for (Map.Entry<String, Double> en : eleByDay.entrySet()) {
            if (en.getKey().startsWith(ym)) {
                observed += en.getValue();
                obsDays++;
                if (en.getKey().compareTo(latest) > 0) latest = en.getKey();
            }
        }
        double remainPred = 0;
        int remainDays = 0;
        for (int d = 1; d <= dim; d++) {
            String key = String.format(Locale.US, "%s-%02d", ym, d);
            if (eleByDay.containsKey(key)) continue;
            if (!latest.isEmpty() && key.compareTo(latest) <= 0) continue;
            JSONObject wd = wDays != null ? wDays.optJSONObject(key) : null;
            double tt = wd != null ? Weather.tmean(wd) : climT;
            boolean rain = wd != null ? Weather.isRain(wd) : (climRainRate >= 0.5);
            double p = m.valid ? m.predict(tt, DayType.isWeekend(key), DayType.isHoliday(key), rain) : avgDaily;
            remainPred += p;
            remainDays++;
        }
        double monthTotal = observed + remainPred;
        double monthMoney = PowerStore.costOf(this, monthTotal);
        tvFcMonthValue.setText("约 " + f1(monthTotal) + " 度");
        tvFcMonthMoney.setText("≈ ¥ " + f1(monthMoney));
        tvFcMonthNote.setText("已实测 " + obsDays + " 天 " + f1(observed) + " 度\n剩余 " + remainDays + " 天预测 " + f1(remainPred) + " 度");

        // 下月粗估
        Calendar next = (Calendar) now.clone();
        next.add(Calendar.MONTH, 1);
        int nY = next.get(Calendar.YEAR), nM = next.get(Calendar.MONTH) + 1;
        int nDim = next.getActualMaximum(Calendar.DAY_OF_MONTH);
        double nextSum = 0;
        for (int d = 1; d <= nDim; d++) {
            String key = String.format(Locale.US, "%04d-%02d-%02d", nY, nM, d);
            nextSum += m.valid ? m.predict(climT, DayType.isWeekend(key), DayType.isHoliday(key), climRainRate >= 0.5)
                    : avgDaily;
        }
        tvFcNextValue.setText("约 " + f1(nextSum) + " 度");
        tvFcNextMoney.setText("≈ ¥ " + f1(PowerStore.costOf(this, nextSum)));

        // 未来 7 天：一天一张小卡片，日期做成蓝色角标
        llForecastDays.removeAllViews();
        Calendar dayC = Calendar.getInstance();
        LayoutInflater inf = LayoutInflater.from(this);
        for (int i = 0; i < 7; i++) {
            String key = String.format(Locale.US, "%04d-%02d-%02d", dayC.get(Calendar.YEAR),
                    dayC.get(Calendar.MONTH) + 1, dayC.get(Calendar.DAY_OF_MONTH));
            JSONObject wd = wDays != null ? wDays.optJSONObject(key) : null;
            double tt = wd != null ? Weather.tmean(wd) : climT;
            boolean rain = wd != null ? Weather.isRain(wd) : (climRainRate >= 0.5);
            double p = m.valid ? m.predict(tt, DayType.isWeekend(key), DayType.isHoliday(key), rain) : avgDaily;

            View row = inf.inflate(R.layout.item_forecast_day, llForecastDays, false);
            TextView tvDay = row.findViewById(R.id.tv_fd_day);
            TextView tvWeek = row.findViewById(R.id.tv_fd_week);
            TextView tvWeather = row.findViewById(R.id.tv_fd_weather);
            TextView tvTag = row.findViewById(R.id.tv_fd_tag);
            TextView tvValue = row.findViewById(R.id.tv_fd_value);
            tvDay.setText(String.valueOf(dayC.get(Calendar.DAY_OF_MONTH)));
            tvWeek.setText(DayType.weekName(key));
            if (wd != null) {
                tvWeather.setText(wd.optString("text", "") + "  "
                        + Math.round(wd.optDouble("tmin", 0)) + "~" + Math.round(wd.optDouble("tmax", 0)) + "℃");
            } else {
                tvWeather.setText("天气待更新，按近期平均估算");
            }
            if (DayType.isHoliday(key)) {
                tvTag.setVisibility(View.VISIBLE);
                tvTag.setText("节假日");
                tvTag.setBackgroundResource(R.drawable.chip_rose_bg);
                tvTag.setTextColor(0xFFB91C1C);
            } else if (DayType.isWeekend(key)) {
                tvTag.setVisibility(View.VISIBLE);
                tvTag.setText("周末");
                tvTag.setBackgroundResource(R.drawable.chip_amber_bg);
                tvTag.setTextColor(0xFFB45309);
            } else {
                tvTag.setVisibility(View.GONE);
            }
            tvValue.setText(f1(p) + " 度");
            llForecastDays.addView(row);
            dayC.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    /** 把若干“角标”按宽度自动换行填进容器。item = {文字, 背景资源 id 字符串, 文字颜色}。 */
    private void fillChipRows(LinearLayout container, List<String[]> items) {
        container.removeAllViews();
        final int padH = dp(18);
        int avail = getResources().getDisplayMetrics().widthPixels - dp(14 * 2 + 16 * 2) - dp(2);
        LinearLayout row = null;
        int used = 0;
        for (String[] it : items) {
            TextView tv = new TextView(this);
            tv.setText(it[0]);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            try {
                tv.setTextColor((int) Long.parseLong(it[2].substring(2), 16));
            } catch (Exception e) {
                tv.setTextColor(0xFF475569);
            }
            try {
                tv.setBackgroundResource(Integer.parseInt(it[1]));
            } catch (Exception ignored) {
            }
            tv.setPadding(dp(10), dp(5), dp(10), dp(5));
            tv.setSingleLine(true);
            float w = tv.getPaint().measureText(it[0]) + padH;
            if (row == null || used + w > avail) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rlp.bottomMargin = dp(6);
                container.addView(row, rlp);
                used = 0;
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(6);
            row.addView(tv, lp);
            used += (int) w + dp(6);
        }
    }

    /** 主卡片大数字、近 7 天柱状图、阶梯进度。 */
    private void refreshHero() {
        if (tvHeroValue == null) return;
        String json = PowerStore.getResult(this);
        boolean money = PowerStore.getShowMoney(this);
        if (json.isEmpty()) {
            tvHeroDate.setText("最新一天");
            tvHeroPlace.setText("地址：登录后显示");
            tvHeroValue.setText("--");
            tvHeroUnit.setText("度");
            tvHeroSub.setText("登录并获取数据后显示");
            tvHeroBalance.setText("—");
            tvHeroMonth.setText("—");
            chart7d.setData(new String[0], new double[0], money);
            tvTierTitle.setText("本月阶梯进度");
            pbTier.setProgress(0);
            tvTierNote.setText("获取到用电数据后，这里会显示本月处于第几档、距下一档还差多少度。");
            return;
        }
        try {
            JSONObject r = new JSONObject(json);
            String day = r.optString("latestDay", "");
            double kwh = r.optDouble("latestKwh", 0);
            double monthKwh = r.optDouble("monthKwh", 0);
            boolean hasBalance = r.optBoolean("hasBalance", false);
            double balance = r.optDouble("balance", 0);
            double dayMoney = PowerStore.dayCost(this, kwh, monthKwh);
            double monthMoney = PowerStore.monthCost(this, monthKwh);

            tvHeroDate.setText("最新一天" + (day.length() >= 10 ? " · " + day.substring(5) : ""));
            String place = r.optString("place", "").trim();
            String tail = r.optString("consNoTail", "").trim();
            if (place.isEmpty()) place = r.optString("addr", "").trim();
            if (place.isEmpty()) place = r.optString("name", "").trim();
            if (!place.isEmpty()) {
                tvHeroPlace.setText("地址：" + place + (tail.isEmpty() ? "" : "（尾号" + tail + "）"));
            } else {
                tvHeroPlace.setText("地址：未获取到，请在下方切换电表");
            }
            tvHeroValue.setText(money ? trimNum(round2(dayMoney)) : trimNum(kwh));
            tvHeroUnit.setText(money ? "元" : "度");
            tvHeroSub.setText(money
                    ? "约 " + trimNum(kwh) + " 度"
                    : "约 " + trimNum(round2(dayMoney)) + " 元");
            if (hasBalance) {
                tvHeroBalance.setText(balance < -0.005 ? "-¥ " + trimNum(round2(Math.abs(balance))) : "¥ " + trimNum(round2(balance)));
            } else {
                tvHeroBalance.setText("—");
            }
            tvHeroMonth.setText(money
                    ? "¥ " + trimNum(round2(monthMoney))
                    : trimNum(monthKwh) + " 度");

            // 近 7 天（逐日金额按本月累计电量逐天递推，跨档日按差额算）
            JSONArray days = r.optJSONArray("days");
            final int n = 7;
            List<String> labels = new ArrayList<>();
            List<Double> vals = new ArrayList<>();
            if (days != null && days.length() > 0) {
                double running = 0;
                String curMonth = "";
                List<String> allLabels = new ArrayList<>();
                List<Double> allVals = new ArrayList<>();
                for (int i = 0; i < days.length(); i++) {
                    JSONObject d = days.optJSONObject(i);
                    if (d == null) continue;
                    String dd = d.optString("day", "");
                    if (dd.length() < 10) continue;
                    String m = dd.substring(0, 7);
                    if (!m.equals(curMonth)) {
                        curMonth = m;
                        running = 0;
                    }
                    double ele = d.optDouble("ele", 0);
                    running += ele;
                    double cost = PowerStore.dayCost(this, ele, running);
                    allLabels.add(dd.substring(5));
                    allVals.add(money ? round2(cost) : ele);
                }
                int from = Math.max(0, allLabels.size() - n);
                for (int i = from; i < allLabels.size(); i++) {
                    labels.add(allLabels.get(i));
                    vals.add(allVals.get(i));
                }
            }
            String[] ls = labels.toArray(new String[0]);
            double[] vs = new double[vals.size()];
            for (int i = 0; i < vs.length; i++) vs[i] = vals.get(i);
            chart7d.setData(ls, vs, money);

            // 阶梯进度 / 手动电价
            if ("manual".equals(PowerStore.getPriceMode(this))) {
                tvTierTitle.setText("本月电费（手动电价 " + PowerStore.getPriceText(this) + " 元/度）");
                pbTier.setProgress(0);
                tvTierNote.setText("已用 " + trimNum(monthKwh) + " 度 → 约 " + trimNum(round2(monthMoney)) + " 元；手动模式不计算阶梯档位。");
            } else {
                int prov = PowerStore.resolveProvince(this);
                int tier = Tariff.tier(prov, monthKwh);
                double t1 = Tariff.tierLimit(prov, 1);
                double t2 = Tariff.tierLimit(prov, 2);
                int pct;
                if (tier == 1) {
                    pct = (int) Math.min(100, Math.round(monthKwh / t1 * 100));
                    tvTierTitle.setText(Tariff.PROVINCES[prov] + " 一档进度 " + trimNum(monthKwh) + " / " + (int) t1 + " 度");
                    tvTierNote.setText("本档 " + fmtPrice(Tariff.tierPrice(prov, 1)) + " 元/度；用到 " + (int) t1
                            + " 度后进入二档（" + fmtPrice(Tariff.tierPrice(prov, 2)) + " 元/度），还剩 "
                            + trimNum(round2(t1 - monthKwh)) + " 度。");
                } else if (tier == 2) {
                    pct = (int) Math.max(0, Math.min(100, Math.round((monthKwh - t1) / (t2 - t1) * 100)));
                    tvTierTitle.setText(Tariff.PROVINCES[prov] + " 二档进度 " + trimNum(monthKwh) + " / " + (int) t2 + " 度");
                    tvTierNote.setText("本档 " + fmtPrice(Tariff.tierPrice(prov, 2)) + " 元/度；用到 " + (int) t2
                            + " 度后进入三档（" + fmtPrice(Tariff.tierPrice(prov, 3)) + " 元/度），还剩 "
                            + trimNum(round2(t2 - monthKwh)) + " 度。");
                } else {
                    pct = 100;
                    tvTierTitle.setText(Tariff.PROVINCES[prov] + " 三档（" + trimNum(monthKwh) + " 度）");
                    tvTierNote.setText("已进入三档 " + fmtPrice(Tariff.tierPrice(prov, 3)) + " 元/度，超档电量会比一档贵 "
                            + trimNum(round2(Tariff.tierPrice(prov, 3) - Tariff.tierPrice(prov, 1))) + " 元/度，注意省电。");
                }
                pbTier.setProgress(pct);
            }
        } catch (Exception e) {
            tvHeroValue.setText("--");
            tvHeroSub.setText("数据读取失败");
        }
    }

    private Bitmap shareBitmap;
    private Uri shareUri;
    private String shareText;

    private static void drawTxt(Canvas c, String t, float x, float y, float px, int color, boolean bold) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setTextSize(px);
        p.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        c.drawText(t, x, y, p);
    }

    private static void drawTxtCenter(Canvas c, String t, float cx, float y, float px, int color, boolean bold) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setTextSize(px);
        p.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        c.drawText(t, cx - p.measureText(t) / 2f, y, p);
    }

    private static void drawTxtRight(Canvas c, String t, float right, float y, float px, int color, boolean bold) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setTextSize(px);
        p.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        c.drawText(t, right - p.measureText(t), y, p);
    }

    /** 用代码画一张 900×1240 的“本月用电小结”分享图。 */
    private Bitmap buildShareCard(JSONObject r) throws Exception {
        final int W = 900, H = 1240;
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0xFFF1F5F9);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0, 0, W, 430, new int[]{0xFF0B1B34, 0xFF12306B, 0xFF1D4ED8},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, 430, p);
        p.setShader(null);
        p.setColor(0x22FFFFFF);
        c.drawCircle(W - 60, 40, 150, p);
        p.setColor(0x14FFFFFF);
        c.drawCircle(W - 200, 220, 90, p);

        double kwh = r.optDouble("latestKwh", 0);
        double monthKwh = r.optDouble("monthKwh", 0);
        double dayMoney = PowerStore.dayCost(this, kwh, monthKwh);
        double monthMoney = PowerStore.monthCost(this, monthKwh);
        String day = r.optString("latestDay", "");
        if (day.length() >= 10) day = day.substring(5);
        String place = r.optString("place", r.optString("addr", ""));
        String tail = r.optString("consNoTail", "");

        drawTxt(c, "今日用电 · 月度小结", 56, 78, 34, 0xFFB8CCF5, false);
        String stamp = new SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(new Date());
        drawTxtRight(c, stamp, W - 56, 78, 26, 0xFFC7D7FE, false);
        drawTxt(c, "本月累计用电", 56, 162, 28, 0xFFB8CCF5, false);
        drawTxt(c, trimNum(round2(monthKwh)) + " 度", 56, 270, 88, 0xFFFFFFFF, true);
        drawTxt(c, "约 ¥ " + trimNum(round2(monthMoney)), 56, 330, 38, 0xFFDBEAFE, false);
        String addrLine = "地址：" + (place.isEmpty() ? "未获取到" : place) + (tail.isEmpty() ? "" : "（尾号" + tail + "）");
        if (addrLine.length() > 30) addrLine = addrLine.substring(0, 29) + "…";
        drawTxt(c, addrLine, 56, 394, 26, 0xFFC7D7FE, false);

        // 卡片通用底
        Paint card = new Paint(Paint.ANTI_ALIAS_FLAG);
        card.setColor(0xFFFFFFFF);

        // 卡 1：最新一天 / 电费余额
        c.drawRoundRect(new RectF(48, 470, W - 48, 648), 28, 28, card);
        drawTxt(c, "最新一天（" + day + "）", 82, 518, 24, 0xFF64748B, false);
        drawTxt(c, trimNum(kwh) + " 度", 82, 584, 50, 0xFF0F172A, true);
        drawTxt(c, "约 ¥ " + trimNum(round2(dayMoney)), 82, 624, 26, 0xFF64748B, false);
        Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        line.setColor(0xFFE2E8F0);
        c.drawRect(W / 2f - 1, 500, W / 2f + 1, 622, line);
        boolean hasBal = r.optBoolean("hasBalance", false);
        double bal = r.optDouble("balance", 0);
        drawTxt(c, "电费余额", W / 2f + 34, 518, 24, 0xFF64748B, false);
        if (hasBal) {
            String btxt = (bal < -0.005 ? "-¥ " : "¥ ") + trimNum(round2(Math.abs(bal)));
            drawTxt(c, btxt, W / 2f + 34, 584, 50, bal < -0.005 ? 0xFFDC2626 : 0xFF0F172A, true);
            if (r.optDouble("estiAmt", 0) > 0) {
                drawTxt(c, "应缴 ¥ " + trimNum(round2(r.optDouble("estiAmt", 0))), W / 2f + 34, 624, 26, 0xFF64748B, false);
            } else {
                drawTxt(c, bal < 0 ? "余额为负，请及时缴费" : "余额充足", W / 2f + 34, 624, 26, 0xFF64748B, false);
            }
        } else {
            drawTxt(c, "—", W / 2f + 34, 584, 50, 0xFF94A3B8, true);
            drawTxt(c, "暂未查到余额", W / 2f + 34, 624, 26, 0xFF94A3B8, false);
        }

        // 卡 2：电价 / 阶梯进度
        c.drawRoundRect(new RectF(48, 676, W - 48, 880), 28, 28, card);
        drawTxt(c, "当前电价", 82, 724, 24, 0xFF64748B, false);
        int pct = 0;
        String priceMain, priceNote;
        if ("manual".equals(PowerStore.getPriceMode(this))) {
            priceMain = "手动电价 " + PowerStore.getPriceText(this) + " 元/度";
            priceNote = "已用 " + trimNum(monthKwh) + " 度 → 约 " + trimNum(round2(monthMoney)) + " 元";
        } else {
            int prov = PowerStore.resolveProvince(this);
            int tier = Tariff.tier(prov, monthKwh);
            double t1 = Tariff.tierLimit(prov, 1);
            double t2 = Tariff.tierLimit(prov, 2);
            if (tier == 1) {
                pct = (int) Math.min(100, Math.round(monthKwh / t1 * 100));
                priceNote = "一档进度 " + pct + "% · 距下一档还差 " + trimNum(round2(Math.max(0, t1 - monthKwh))) + " 度";
            } else if (tier == 2) {
                pct = (int) Math.max(0, Math.min(100, Math.round((monthKwh - t1) / (t2 - t1) * 100)));
                priceNote = "二档进度 " + pct + "% · 距下一档还差 " + trimNum(round2(Math.max(0, t2 - monthKwh))) + " 度";
            } else {
                pct = 100;
                priceNote = "已进入三档 " + fmtPrice(Tariff.tierPrice(prov, 3)) + " 元/度，注意省电";
            }
            priceMain = Tariff.PROVINCES[prov] + " · " + Tariff.tierName(tier) + " "
                    + fmtPrice(Tariff.priceFor(prov, monthKwh)) + " 元/度";
        }
        drawTxt(c, priceMain, 82, 776, 36, 0xFF0F172A, true);
        Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        track.setColor(0xFFE2E8F0);
        c.drawRoundRect(new RectF(82, 806, W - 82, 822), 8, 8, track);
        if (pct > 0) {
            Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
            fill.setColor(0xFF2563EB);
            float right = 82 + (W - 164) * Math.max(0, Math.min(100, pct)) / 100f;
            c.drawRoundRect(new RectF(82, 806, Math.max(82 + 16, right), 822), 8, 8, fill);
        }
        drawTxt(c, priceNote, 82, 856, 24, 0xFF64748B, false);

        // 卡 3：本月预测 / 下月粗估
        c.drawRoundRect(new RectF(48, 908, W - 48, 1118), 28, 28, card);
        c.drawRect(W / 2f - 1, 940, W / 2f + 1, 1090, line);
        drawTxt(c, "本月预测", 82, 956, 24, 0xFF64748B, false);
        String mv = tvFcMonthValue == null ? "" : tvFcMonthValue.getText().toString();
        String mm = tvFcMonthMoney == null ? "" : tvFcMonthMoney.getText().toString();
        if (mv.isEmpty() || mv.contains("--")) mv = "获取数据后显示";
        drawTxt(c, mv, 82, 1014, 40, 0xFF2563EB, true);
        drawTxt(c, mm, 82, 1058, 28, 0xFF64748B, false);
        drawTxt(c, "下月粗估", W / 2f + 34, 956, 24, 0xFF64748B, false);
        String nv = tvFcNextValue == null ? "" : tvFcNextValue.getText().toString();
        String nm = tvFcNextMoney == null ? "" : tvFcNextMoney.getText().toString();
        if (nv.isEmpty()) nv = "--";
        drawTxt(c, nv, W / 2f + 34, 1014, 40, 0xFF1D4ED8, true);
        drawTxt(c, nm, W / 2f + 34, 1058, 28, 0xFF64748B, false);

        drawTxtCenter(c, "数据来自网上国网 95598 · 由「今日用电」桌面小组件生成", W / 2f, 1176, 23, 0xFF94A3B8, false);
        return bmp;
    }

    private void shareSummary() {
        String json = PowerStore.getResult(this);
        if (json.isEmpty()) {
            Toast.makeText(this, "还没有数据，先刷新一次再分享", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            JSONObject r = new JSONObject(json);
            StringBuilder sb = new StringBuilder("【今日用电 · 用电小结】\n");
            String place = r.optString("place", "");
            if (!place.isEmpty()) sb.append("电表：").append(place).append("\n");
            if (r.optBoolean("hasBalance", false)) {
                sb.append("电费余额：").append(trimNum(round2(r.optDouble("balance", 0)))).append(" 元\n");
            }
            double kwh = r.optDouble("latestKwh", 0);
            double monthKwh = r.optDouble("monthKwh", 0);
            String day = r.optString("latestDay", "");
            sb.append("最新一天（").append(day).append("）：").append(trimNum(kwh)).append(" 度，约 ")
                    .append(trimNum(round2(PowerStore.dayCost(this, kwh, monthKwh)))).append(" 元\n");
            String month = r.optString("month", "");
            sb.append((month.length() == 7 ? month.substring(5) + " 月" : "本月")).append("累计：")
                    .append(trimNum(monthKwh)).append(" 度，约 ")
                    .append(trimNum(round2(PowerStore.monthCost(this, monthKwh)))).append(" 元\n");
            if (tvFcMonthValue != null && tvFcMonthValue.getText().length() > 0) {
                String mv = tvFcMonthValue.getText().toString();
                String mm = tvFcMonthMoney == null ? "" : tvFcMonthMoney.getText().toString();
                if (!mv.contains("--")) {
                    sb.append("本月预测：").append(mv).append("（").append(mm).append("）\n");
                }
            }
            sb.append("—— 来自 “今日用电”桌面小组件");
            shareText = sb.toString();

            shareBitmap = buildShareCard(r);
            File dir = new File(getCacheDir(), "share");
            if (!dir.exists()) dir.mkdirs();
            File out = new File(dir, "summary.png");
            FileOutputStream fos = new FileOutputStream(out);
            shareBitmap.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.close();
            shareUri = Uri.parse("content://" + ShareFileProvider.AUTHORITY + "/summary.png");
            showShareDialog();
        } catch (Exception e) {
            Toast.makeText(this, "生成分享图片失败：" + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void showShareDialog() {
        View v = LayoutInflater.from(this).inflate(R.layout.dialog_share, null);
        android.widget.ImageView iv = v.findViewById(R.id.iv_share_preview);
        iv.setImageBitmap(shareBitmap);
        final AlertDialog dlg = new AlertDialog.Builder(this).setView(v).create();
        v.findViewById(R.id.btn_share_wechat).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                shareImageTo("com.tencent.mm", "微信", dlg);
            }
        });
        v.findViewById(R.id.btn_share_qq).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                shareImageTo("com.tencent.mobileqq", "QQ", dlg);
            }
        });
        v.findViewById(R.id.btn_share_weibo).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                shareImageTo("com.sina.weibo", "微博", dlg);
            }
        });
        v.findViewById(R.id.btn_share_more).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                shareImageTo(null, null, dlg);
            }
        });
        v.findViewById(R.id.btn_share_copy).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                copyText(shareText);
                Toast.makeText(MainActivity.this, "已复制文字版小结，可粘贴到任意聊天窗口", Toast.LENGTH_SHORT).show();
                dlg.dismiss();
            }
        });
        dlg.show();
        try {
            if (dlg.getWindow() != null) {
                dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
                int w = (int) (getResources().getDisplayMetrics().widthPixels * 0.92f);
                dlg.getWindow().setLayout(w, ViewGroup.LayoutParams.WRAP_CONTENT);
            }
        } catch (Throwable ignored) {
        }
    }

    /** pkg 为 null 时打开系统分享选择器；指定 pkg 时直接发到该应用，没装则回退到系统分享。 */
    private void shareImageTo(String pkg, String appName, AlertDialog dlg) {
        if (shareUri == null) return;
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("image/png");
        send.putExtra(Intent.EXTRA_STREAM, shareUri);
        send.putExtra(Intent.EXTRA_TEXT, shareText);
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        if (pkg != null) send.setPackage(pkg);
        try {
            startActivity(pkg == null ? Intent.createChooser(send, "分享本月用电小结") : send);
            if (dlg != null) dlg.dismiss();
        } catch (Exception e) {
            if (pkg != null) {
                Toast.makeText(this, "没检测到" + appName + "，已打开系统分享", Toast.LENGTH_SHORT).show();
                shareImageTo(null, null, dlg);
            } else {
                Toast.makeText(this, "没有可用的分享应用", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void render() {
        renderMeters();
        refreshPriceUi();
        fillingTheme = true;
        spTheme.setSelection(PowerStore.getTheme(this), false);
        fillingTheme = false;
        fillingUnit = true;
        spUnit.setSelection(PowerStore.getShowMoney(this) ? 1 : 0, false);
        fillingUnit = false;
        cbBalance.setChecked(PowerStore.getShowBalance(this));
        cbMonth.setChecked(PowerStore.getShowMonth(this));
        cbPlace.setChecked(PowerStore.getShowPlace(this));
        cbFooter.setChecked(PowerStore.getShowFooter(this));
        boolean logged = isLoggedIn();
        if (btnGoLogin != null) {
            btnGoLogin.setVisibility(logged ? View.GONE : View.VISIBLE);
        }
        if (logged && !editingLogin) {
            llLogin.setVisibility(View.GONE);
            llLogged.setVisibility(View.VISIBLE);
            tvLogged.setText("已登录：" + maskAccount(PowerStore.getAccount(this)) + "　·　密码已保存");
        } else {
            llLogin.setVisibility(View.VISIBLE);
            llLogged.setVisibility(View.GONE);
        }
        tvRefreshTime.setText("每天 " + PowerStore.getRefreshTime(this) + " 自动刷新　·　点击修改");
        StringBuilder sb = new StringBuilder();
        String json = PowerStore.getResult(this);
        String err = PowerStore.getError(this);
        if (json.isEmpty()) {
            sb.append("还没有数据。\n请到「设置」页填写网上国网手机号和密码，点\u201c保存并获取数据\u201d。");
        } else {
            try {
                JSONObject r = new JSONObject(json);
                String day = r.optString("latestDay", "");
                double kwh = r.optDouble("latestKwh", 0);
                double monthKwh = r.optDouble("monthKwh", 0);
                long updatedAt = r.optLong("updatedAt", 0);
                String month = r.optString("month", "");
                String place = r.optString("place", "");
                if (!place.isEmpty()) {
                    sb.append("当前电表：").append(place).append("（尾号").append(r.optString("consNoTail", "")).append("）\n");
                }
                if (r.optBoolean("hasBalance", false)) {
                    double bal = r.optDouble("balance", 0);
                    sb.append("电费余额：").append(trimNum(Math.abs(bal) < 0.005 ? 0 : bal)).append(" 元");
                    if (bal < 0) sb.append("（欠费）");
                    if (r.optDouble("estiAmt", 0) > 0) {
                        sb.append("　应缴：").append(trimNum(r.optDouble("estiAmt", 0))).append(" 元");
                    }
                    sb.append("\n");
                }
                double dayMoney = PowerStore.dayCost(this, kwh, monthKwh);
                double monthMoney = PowerStore.monthCost(this, monthKwh);
                sb.append("最新一天（").append(day).append("）用电：").append(trimNum(kwh)).append(" 度")
                        .append("（约 ").append(trimNum(Math.round(dayMoney * 100) / 100.0)).append(" 元）\n");
                sb.append(month.length() == 7 ? month.substring(5) + " 月" : "本月")
                        .append("累计：").append(trimNum(monthKwh)).append(" 度")
                        .append("（约 ").append(trimNum(Math.round(monthMoney * 100) / 100.0)).append(" 元）\n");
                if ("manual".equals(PowerStore.getPriceMode(this))) {
                    sb.append("当前电价：手动设置 ").append(PowerStore.getPriceText(this)).append(" 元/度\n");
                } else {
                    int provIdx = PowerStore.resolveProvince(this);
                    int tier = Tariff.tier(provIdx, monthKwh);
                    sb.append("当前电价：自动（").append(Tariff.PROVINCES[provIdx]).append(" ")
                            .append(Tariff.tierName(tier)).append("阶梯价 ")
                            .append(fmtPrice(Tariff.priceFor(provIdx, monthKwh))).append(" 元/度）\n");
                }
                if (updatedAt > 0) {
                    sb.append("更新时间：")
                            .append(new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(new Date(updatedAt)))
                            .append("\n");
                }
                JSONArray days = r.optJSONArray("days");
                if (days != null && days.length() > 0) {
                    List<String> lines = new ArrayList<>();
                    for (int i = days.length() - 1; i >= 0 && lines.size() < 7; i--) {
                        JSONObject d = days.optJSONObject(i);
                        if (d == null) continue;
                        String dd = d.optString("day", "");
                        lines.add((dd.length() >= 10 ? dd.substring(5) : dd) + "    " + trimNum(d.optDouble("ele", 0)) + " 度");
                    }
                    if (!lines.isEmpty()) {
                        sb.append("\n最近几天：\n");
                        for (String line : lines) sb.append(line).append("\n");
                    }
                }
            } catch (Exception e) {
                sb.append("本地数据读取失败：").append(e.getMessage());
            }
        }
        if (err != null && !err.isEmpty()) {
            sb.append("\n\n上次刷新失败：").append(err);
        }
        tvStatus.setText(sb.toString().trim());
        refreshHero();
        refreshCalendar();
        refreshForecast();
    }
}