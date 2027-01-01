package com.yg.cmcccode;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 重启后把常驻前台服务拉起，避免系统冻结后短信广播收不到。 */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            KeepAliveService.start(context);
        } catch (Throwable ignored) {}
    }
}
