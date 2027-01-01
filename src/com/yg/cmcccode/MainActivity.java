package com.yg.cmcccode;

import android.Manifest;
import android.app.Activity;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private EditText urlEdit;
    private TextView status;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        urlEdit = new EditText(this);
        urlEdit.setHint("把 Orca 自动化卡片里复制的 webhook URL 粘贴到这里");
        final SharedPreferences prefs = getSharedPreferences("cfg", MODE_PRIVATE);
        urlEdit.setText(SmsReceiver.resolveUrl(this));
        KeepAliveService.start(this);
        UpdateChecker.check(this);
        status = new TextView(this);
        String notice = prefs.getString("notice", "");
        status.setText("只转发「中国移动线上营业厅」话费券兑换验证码；请允许读取短信权限。"
                + "\n后台保活需要常驻前台服务；不想在通知栏看到它，可在系统通知设置里关掉本 App 通知，不影响转发。"
                + (notice != null && notice.length() > 0 ? "\n" + notice : ""));

        Button save = new Button(this);
        save.setText("保存接收地址");
        save.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String u = urlEdit.getText().toString().trim();
                if (!u.startsWith("https://")) {
                    status.setText("地址需以 https:// 开头（加密传输）");
                    return;
                }
                prefs.edit().putString("url", u).apply();
                status.setText("已保存接收地址");
            }
        });

        Button perm = new Button(this);
        perm.setText("允许读取短信");
        perm.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                requestPermissions(new String[]{Manifest.permission.RECEIVE_SMS,
                        Manifest.permission.READ_SMS}, 1);
            }
        });

        Button test = new Button(this);
        test.setText("发送测试");
        test.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                final String u = SmsReceiver.resolveUrl(MainActivity.this);
                if (!u.startsWith("https://")) { status.setText("请先保存 https 接收地址"); return; }
                new Thread(new Runnable() {
                    @Override public void run() {
                        try {
                            String payload = "{\"test\":true,\"source\":\"cmcc-code-forward\"}";
                            HttpURLConnection base = (HttpURLConnection) new URL(u).openConnection();
                            if (base instanceof javax.net.ssl.HttpsURLConnection)
                                SmsReceiver.trustReceiver((javax.net.ssl.HttpsURLConnection) base);
                            HttpURLConnection conn = base;
                            conn.setRequestMethod("POST");
                            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                            conn.setConnectTimeout(6000);
                            conn.setReadTimeout(6000);
                            conn.setDoOutput(true);
                            OutputStream os = conn.getOutputStream();
                            os.write(payload.getBytes(StandardCharsets.UTF_8));
                            os.close();
                            final int code = conn.getResponseCode();
                            conn.disconnect();
                            runOnUiThread(new Runnable() {
                                @Override public void run() { status.setText("测试发送完成 HTTP " + code); }
                            });
                        } catch (final Exception e) {
                            runOnUiThread(new Runnable() {
                                @Override public void run() { status.setText("测试失败: " + e.getClass().getSimpleName()); }
                            });
                        }
                    }
                }, "cmcc-test").start();
            }
        });

        Button hideNotif = new Button(this);
        hideNotif.setText("通知设置（关掉通知也不影响转发）");
        hideNotif.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    android.content.Intent i = new android.content.Intent(
                            android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                    i.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, getPackageName());
                    startActivity(i);
                } catch (Exception e) {
                    try {
                        startActivity(new android.content.Intent(
                                android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                android.net.Uri.parse("package:" + getPackageName())));
                    } catch (Exception ignored) {}
                }
            }
        });

        android.widget.LinearLayout layout = new android.widget.LinearLayout(this);
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        layout.setPadding(24, 24, 24, 24);
        layout.addView(status);
        layout.addView(urlEdit);
        layout.addView(save);
        layout.addView(perm);
        layout.addView(test);
        layout.addView(hideNotif);
        setContentView(layout);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        boolean ok = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
        status.setText(ok ? "短信读取权限已允许" : "短信读取权限未允许，需在系统设置里打开");
    }
}
