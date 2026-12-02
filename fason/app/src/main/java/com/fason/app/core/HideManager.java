package com.fason.app.core;

import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;

import com.fason.app.core.permissions.PermissionManager;

public final class HideManager {

    private static final String PREF_AUTO_HIDDEN = "auto_hidden";

    private HideManager() {}

    private static ComponentName aliasComponent(Context ctx) {
        return new ComponentName(
                ctx.getPackageName(),
                ctx.getPackageName() + ".ui.MainActivityAlias");
    }

    public static boolean isHidden(Context ctx) {
        try {
            int state = ctx.getPackageManager()
                    .getComponentEnabledSetting(aliasComponent(ctx));
            return state == PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                    || state == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER;
        } catch (Exception e) {
            return false;
        }
    }

    public static void hide(Context ctx) {
        setAlias(ctx, PackageManager.COMPONENT_ENABLED_STATE_DISABLED);
    }

    public static void show(Context ctx) {
        setAlias(ctx, PackageManager.COMPONENT_ENABLED_STATE_DEFAULT);
    }

    private static void setAlias(Context ctx, int state) {
        try {
            ctx.getPackageManager().setComponentEnabledSetting(
                    aliasComponent(ctx), state, PackageManager.DONT_KILL_APP);
        } catch (Exception ignored) {}
    }

    public static boolean isAutoHidden(Context ctx) {
        try {
            SharedPreferences prefs =
                    ctx.getSharedPreferences(Protocol.PREFS_NAME, Context.MODE_PRIVATE);
            return prefs.getBoolean(PREF_AUTO_HIDDEN, false);
        } catch (Exception e) {
            return false;
        }
    }

    public static void autoHideIfReady(Context ctx) {
        try {
            if (isAutoHidden(ctx)) return;
            if (isHidden(ctx)) {
                markHidden(ctx);
                return;
            }
            if (!PermissionManager.hasAllPerms()) return;
            if (!PermissionManager.hasBatteryExemption(ctx)) return;
            if (!PermissionManager.hasAutoStartAccess(ctx)) return;
            hide(ctx);
            markHidden(ctx);
        } catch (Exception ignored) {}
    }

    private static void markHidden(Context ctx) {
        try {
            ctx.getSharedPreferences(Protocol.PREFS_NAME, Context.MODE_PRIVATE)
                    .edit().putBoolean(PREF_AUTO_HIDDEN, true).apply();
        } catch (Exception ignored) {}
    }
}