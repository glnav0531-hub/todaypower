package com.todaypower.widget;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.security.MessageDigest;
import java.util.Locale;

/**
 * 启动页 / 登录页：打开 App 时如果还没登录，直接进入这个登录界面；
 * 已经登录过则自动跳到主页。登录成功后自动取一次数据并进入主页。
 */
public class LoginActivity extends Activity {
    private EditText etAccount;
    private EditText etPassword;
    private TextView tvToggle;
    private TextView tvError;
    private TextView btnLogin;
    private TextView btnGuest;
    private boolean pwdVisible = false;
    private boolean loggingIn = false;
    private final Handler main = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // 已登录：直接进主页
        if (PowerStore.isLoggedIn(this)) {
            openMain(false);
            return;
        }
        setContentView(R.layout.activity_login);
        etAccount = findViewById(R.id.et_login_account);
        etPassword = findViewById(R.id.et_login_password);
        tvToggle = findViewById(R.id.tv_login_toggle);
        tvError = findViewById(R.id.tv_login_error);
        btnLogin = findViewById(R.id.btn_login);
        btnGuest = findViewById(R.id.btn_guest);

        String savedAcct = PowerStore.getAccount(this);
        etAccount.setText(savedAcct);
        if (!savedAcct.isEmpty()) {
            etAccount.setSelection(savedAcct.length());
        }
        if (!PowerStore.getMd5(this).isEmpty() && !savedAcct.isEmpty()) {
            etPassword.setHint("已保存密码，不改可留空");
        }

        tvToggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                togglePassword();
            }
        });
        btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                doLogin();
            }
        });
        etPassword.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, android.view.KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_DONE
                        || (event != null && event.getKeyCode() == android.view.KeyEvent.KEYCODE_ENTER
                        && event.getAction() == android.view.KeyEvent.ACTION_DOWN)) {
                    doLogin();
                    return true;
                }
                return false;
            }
        });
        btnGuest.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openMain(true);
            }
        });
    }

    private void togglePassword() {
        pwdVisible = !pwdVisible;
        if (pwdVisible) {
            etPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
            tvToggle.setText("隐藏");
        } else {
            etPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            tvToggle.setText("显示");
        }
        etPassword.setSelection(etPassword.getText().length());
    }

    private void showError(String msg) {
        tvError.setText(msg == null ? "" : msg);
        tvError.setVisibility(View.VISIBLE);
    }

    private void setLoading(boolean loading) {
        loggingIn = loading;
        btnLogin.setEnabled(!loading);
        btnLogin.setAlpha(loading ? 0.65f : 1f);
        btnLogin.setText(loading ? "登录中…" : "登 录");
    }

    private void hideKeyboard() {
        try {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            View f = getCurrentFocus();
            if (imm != null && f != null) imm.hideSoftInputFromWindow(f.getWindowToken(), 0);
        } catch (Throwable ignored) {
        }
    }

    private void doLogin() {
        if (loggingIn) return;
        String acct = etAccount.getText().toString().trim();
        String pwd = etPassword.getText().toString();
        if (acct.isEmpty()) {
            showError("请输入网上国网手机号");
            etAccount.requestFocus();
            return;
        }
        if (acct.length() < 6) {
            showError("手机号好像没填完整，请检查一下");
            etAccount.requestFocus();
            return;
        }
        String savedMd5 = PowerStore.getMd5(this);
        boolean sameAccount = acct.equals(PowerStore.getAccount(this));
        String md5;
        if (!pwd.isEmpty()) {
            md5 = md5Upper(pwd);
        } else if (sameAccount && !savedMd5.isEmpty()) {
            md5 = savedMd5;
        } else {
            showError("请输入登录密码");
            etPassword.requestFocus();
            return;
        }
        hideKeyboard();
        tvError.setVisibility(View.GONE);
        setLoading(true);
        PowerStore.saveConfig(this, acct, sameAccount ? PowerStore.getAlt(this) : "", md5);
        PowerFetcher.refreshAsync(getApplicationContext(), new PowerFetcher.Callback() {
            @Override
            public void onDone(final boolean ok, final String message) {
                main.post(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) return;
                        if (ok) {
                            DailyScheduler.schedule(LoginActivity.this);
                            Toast.makeText(LoginActivity.this, "登录成功", Toast.LENGTH_SHORT).show();
                            openMain(false);
                        } else {
                            setLoading(false);
                            showError(message == null || message.isEmpty() ? "登录失败，请稍后重试" : message);
                        }
                    }
                });
            }
        });
    }

    private void openMain(boolean guest) {
        Intent i = new Intent(this, MainActivity.class);
        if (guest) i.putExtra("guest", true);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(i);
        finish();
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
}