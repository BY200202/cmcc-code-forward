package com.yg.cmcccode;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

/**
 * 常驻前台服务：让进程保持 active（exempt-from-freeze），
 * 系统 Greezer 就不会因为 cached 而丢弃 SMS_RECEIVED 广播。
 */
public class KeepAliveService extends Service {
    private static final String TAG = "CMCCCodeForward";
    private static final String CHANNEL = "cmcc_forward_keep";

    public static void start(Context context) {
        Intent i = new Intent(context, KeepAliveService.class);
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                context.startForegroundService(i);
            } else {
                context.startService(i);
            }
        } catch (Throwable t) {
            Log.w(TAG, "start foreground service failed: " + t.getClass().getSimpleName());
            try { context.startService(i); } catch (Throwable ignored) {}
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Notification n = buildNotification();
        try {
            startForeground(1, n);
        } catch (Throwable t) {
            Log.w(TAG, "startForeground failed: " + t.getClass().getSimpleName());
        }
        Log.i(TAG, "keepalive foreground service started");
        return START_STICKY;
    }

    private Notification buildNotification() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null && nm.getNotificationChannel(CHANNEL) == null) {
                NotificationChannel ch = new NotificationChannel(
                        CHANNEL, "验证码转发保活", NotificationManager.IMPORTANCE_MIN);
                ch.setShowBadge(false);
                ch.enableLights(false);
                ch.enableVibration(false);
                ch.setSound(null, null);
                nm.createNotificationChannel(ch);
            }
            return new Notification.Builder(this, CHANNEL)
                    .setContentTitle("验证码转发运行中")
                    .setContentText("自动转发中国移动验证码")
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setOngoing(true)
                    .setDefaults(0)
                    .setOnlyAlertOnce(true)
                    .setShowWhen(false)
                    .setLocalOnly(true)
                    .build();
        }
        return new Notification.Builder(this)
                .setContentTitle("验证码转发运行中")
                .setContentText("自动转发中国移动验证码")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .build();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        Log.w(TAG, "keepalive service destroyed, restarting");
        try { start(this); } catch (Throwable ignored) {}
        super.onDestroy();
    }
}
