package com.fason.app.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import com.fason.app.core.Protocol;
import com.fason.app.service.MainService;

import java.util.concurrent.TimeUnit;

public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context ctx, Intent intent) {
        String action = intent == null ? null : intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            return;
        }
        Log.i("BootReceiver", "boot signal: " + action);
        try {
            Intent svc = new Intent(ctx, MainService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ctx.startForegroundService(svc);
            } else {
                ctx.startService(svc);
            }
        } catch (Exception e) {
            Log.w("BootReceiver", "service start failed", e);
        }
        try {
            androidx.work.PeriodicWorkRequest keepAlive =
                    new androidx.work.PeriodicWorkRequest.Builder(
                            com.fason.app.worker.KeepAliveWorker.class,
                            15, TimeUnit.MINUTES)
                            .build();
            androidx.work.WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(
                    Protocol.WORK_KEEP_ALIVE,
                    androidx.work.ExistingPeriodicWorkPolicy.KEEP,
                    keepAlive);
        } catch (Exception ignored) {}
    }
}