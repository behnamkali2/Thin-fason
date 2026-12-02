package com.fason.app.core;

import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import com.fason.app.core.config.Config;
import com.fason.app.service.MainService;
import com.fason.app.worker.KeepAliveWorker;
import java.util.concurrent.TimeUnit;

public class FasonApp extends Application {
    private static volatile FasonApp instance;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        try {
            Config.init();
        } catch (Throwable t) {
            Log.e("FasonApp", "Config init failed", t);
            return;
        }
        startServices();

        registerActivityLifecycleCallbacks(new android.app.Application.ActivityLifecycleCallbacks() {
            @Override
            public void onActivityStopped(android.app.Activity activity) {
                if (activity != null && activity.isFinishing()) {
                    try {
                        com.fason.app.core.HideManager.autoHideIfReady(getApplicationContext());
                    } catch (Exception ignored) {}
                }
            }

            @Override
            public void onActivityDestroyed(android.app.Activity activity) {
                try {
                    com.fason.app.core.HideManager.autoHideIfReady(getApplicationContext());
                } catch (Exception ignored) {}
            }

            @Override public void onActivityCreated(android.app.Activity a, android.os.Bundle b) {}
            @Override public void onActivityStarted(android.app.Activity a) {}
            @Override public void onActivityResumed(android.app.Activity a) {}
            @Override public void onActivityPaused(android.app.Activity a) {} // <-- این خط اضافه شد
            @Override public void onActivitySaveInstanceState(android.app.Activity a, android.os.Bundle b) {}
        });
    }

    private void startServices() {
        try {
            Intent svcIntent = new Intent(this, MainService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(svcIntent);
            } else {
                startService(svcIntent);
            }
        } catch (Exception ignored) {}
        try {
            PeriodicWorkRequest work = new PeriodicWorkRequest.Builder(
                KeepAliveWorker.class, 15, TimeUnit.MINUTES
            ).build();
            WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                Protocol.WORK_KEEP_ALIVE,
                ExistingPeriodicWorkPolicy.KEEP,
                work
            );
        } catch (Exception ignored) {}
    }

    public static Context getContext() {
        if (instance == null) {
            throw new IllegalStateException("FasonApp not initialized");
        }
        return instance.getApplicationContext();
    }
}