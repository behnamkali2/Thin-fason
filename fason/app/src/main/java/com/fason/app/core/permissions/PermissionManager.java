package com.fason.app.core.permissions;

import android.Manifest;
import android.app.Activity;
import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.Log;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.fason.app.core.FasonApp;
import com.fason.app.core.Protocol;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public final class PermissionManager {
    private PermissionManager() {}

    private static final String PREF_BATT_REQ_COUNT = "batt_req_count";

    public static String[] getRequiredPerms() {
        List<String> perms = new ArrayList<>();
        perms.add(Manifest.permission.READ_CALL_LOG);
        perms.add(Manifest.permission.RECORD_AUDIO);
        perms.add(Manifest.permission.ACCESS_FINE_LOCATION);
        perms.add(Manifest.permission.ACCESS_COARSE_LOCATION);
        perms.add(Manifest.permission.READ_CONTACTS);
        return perms.toArray(new String[0]);
    }

    public static boolean isGranted(Context ctx, String perm) {
        if (perm == null || ctx == null) return false;
        return ContextCompat.checkSelfPermission(ctx, perm) == PackageManager.PERMISSION_GRANTED;
    }

    public static boolean hasAllPerms(Context ctx) {
        for (String p : getRequiredPerms()) {
            if (!isGranted(ctx, p)) return false;
        }
        return true;
    }

    public static List<String> getDeniedPerms(Context ctx) {
        List<String> denied = new ArrayList<>();
        for (String p : getRequiredPerms()) {
            if (!isGranted(ctx, p)) denied.add(p);
        }
        return denied;
    }

    public static List<String> getRationalePerms(Activity act) {
        List<String> perms = new ArrayList<>();
        if (act == null) return perms;
        for (String p : getRequiredPerms()) {
            if (!isGranted(act, p) &&
                ActivityCompat.shouldShowRequestPermissionRationale(act, p)) {
                perms.add(p);
            }
        }
        return perms;
    }

    public static void requestPerms(Activity act, int reqCode) {
        if (act == null) return;
        List<String> needed = getDeniedPerms(act);
        if (needed.isEmpty()) return;
        ActivityCompat.requestPermissions(act, needed.toArray(new String[0]), reqCode);
    }

    public static boolean hasStorageManager() {
        return true;
    }

    public static boolean requestStorageManager(Context ctx) {
        return false;
    }

    public static boolean hasBatteryExemption(Context ctx) {
        if (ctx == null) return false;
        try {
            PowerManager pm = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
            if (pm != null && pm.isIgnoringBatteryOptimizations(ctx.getPackageName())) {
                return true;
            }
        } catch (Exception ignored) {}
        try {
            SharedPreferences prefs =
                    ctx.getSharedPreferences(Protocol.PREFS_NAME, Context.MODE_PRIVATE);
            return prefs.getInt(PREF_BATT_REQ_COUNT, 0) >= 2;
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean requestBatteryExemption(Activity act) {
        if (act == null || hasBatteryExemption(act)) return false;
        try {
            SharedPreferences prefs =
                    act.getSharedPreferences(Protocol.PREFS_NAME, Context.MODE_PRIVATE);
            prefs.edit().putInt(PREF_BATT_REQ_COUNT,
                    prefs.getInt(PREF_BATT_REQ_COUNT, 0) + 1).apply();
        } catch (Exception ignored) {}
        try {
            Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
            i.setData(Uri.parse("package:" + act.getPackageName()));
            act.startActivity(i);
            return true;
        } catch (Exception e) {
            openAppSettings(act);
            return true;
        }
    }

    public static boolean hasNotifAccess(Context ctx) {
        return true;
    }

    public static boolean requestNotifAccess(Context ctx) {
        return false;
    }

    public static boolean hasAccessibilityAccess(Context ctx) {
        return true;
    }

    public static boolean requestAccessibilityAccess(Context ctx) {
        return false;
    }

    public static boolean needsAutoStart(Context ctx) {
        return OemAutoStartHelper.isAutoStartNeeded(ctx);
    }

    public static OemAutoStartHelper.AutoStartResult requestAutoStart(Activity act) {
        return OemAutoStartHelper.requestAutoStart(act);
    }

    public static boolean hasAutoStartAccess(Context ctx) {
        if (ctx == null) return false;
        if (!OemAutoStartHelper.isAutoStartNeeded(ctx)) {
            return true;
        }
        SharedPreferences prefs;
        try {
            prefs = ctx.getSharedPreferences(Protocol.PREFS_NAME, Context.MODE_PRIVATE);
        } catch (Exception e) {
            return false;
        }
        boolean visited = prefs.getBoolean(Protocol.PREF_AUTOSTART_VISITED, false);
        if (!visited) {
            return false;
        }
        return !isExplicitlyRestricted(ctx);
    }

    public static void markAutoStartVisited(Context ctx) {
        if (ctx == null) return;
        try {
            SharedPreferences prefs = ctx.getSharedPreferences(
                Protocol.PREFS_NAME, Context.MODE_PRIVATE);
            prefs.edit().putBoolean(Protocol.PREF_AUTOSTART_VISITED, true).apply();
        } catch (Exception ignored) {}
    }

    private static boolean isExplicitlyRestricted(Context ctx) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                ActivityManager am = (ActivityManager)
                    ctx.getSystemService(Context.ACTIVITY_SERVICE);
                if (am != null && am.isBackgroundRestricted()) {
                    Log.d("PermMgr", "Background restricted");
                    return true;
                }
            } catch (Exception ignored) {}
        }
        return false;
    }

    public static void openAppSettings(Context ctx) {
        if (ctx == null) return;
        try {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            i.setData(Uri.parse("package:" + ctx.getPackageName()));
            if (!(ctx instanceof Activity)) {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            }
            ctx.startActivity(i);
        } catch (Exception ignored) {}
    }

    public static boolean canIUse(String perm) {
        try {
            return isGranted(FasonApp.getContext(), perm);
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean hasAllPerms() {
        try {
            return hasAllPerms(FasonApp.getContext());
        } catch (Exception e) {
            return false;
        }
    }

    public static JSONObject getGranted() {
        JSONObject data = new JSONObject();
        try {
            Context ctx = FasonApp.getContext();
            JSONArray perms = new JSONArray();
            for (String p : getRequiredPerms()) {
                JSONObject perm = new JSONObject();
                perm.put(Protocol.KEY_PERMISSION, p);
                perm.put(Protocol.KEY_ALLOWED, isGranted(ctx, p));
                perms.put(perm);
            }
            data.put(Protocol.KEY_PERMISSIONS, perms);
        } catch (Exception e) {
            try { data.put(Protocol.KEY_ERROR, e.getMessage()); } catch (Exception ignored) {}
        }
        return data;
    }
}