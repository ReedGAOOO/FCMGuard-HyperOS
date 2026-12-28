package com.reed.fcmguard;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Settings;
import java.util.Objects;

public final class SettingsGuard {
    public static final String PREFS = "guard_state";
    public static final String PREF_ENABLED = "enabled";
    public static final String PREF_PERSISTENT_NOTIFICATION = "persistent_notification";
    private static final String LAST_GOOD_PREFIX = "last_good_";

    private SettingsGuard() {}

    public static String getConfiguredKey(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString("settings_key", context.getString(R.string.default_key));
    }

    public static String getConfiguredRequiredItem(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString("required_item", context.getString(R.string.default_required_item));
    }

    static boolean canWrite(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) return Settings.System.canWrite(context);
        return context.checkCallingOrSelfPermission(Manifest.permission.WRITE_SETTINGS)
                == PackageManager.PERMISSION_GRANTED;
    }

    static boolean needsService(Context context) {
        return isProtectionEnabled(context) || NightGuard.enabled(context);
    }

    public static boolean isProtectionEnabled(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(PREF_ENABLED, false);
    }

    public static boolean usePersistentNotification(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(PREF_PERSISTENT_NOTIFICATION, true);
    }

    public static void setProtectionEnabled(Context context, boolean enabled) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(PREF_ENABLED, enabled).apply();
    }

    public static void setPersistentNotification(Context context, boolean enabled) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(PREF_PERSISTENT_NOTIFICATION, enabled).apply();
    }

    public static void saveConfig(Context context, String key, String requiredItem) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString("settings_key", safe(key, context.getString(R.string.default_key)))
                .putString("required_item", safe(requiredItem, context.getString(R.string.default_required_item)))
                .apply();
    }

    private static String safe(String s, String fallback) {
        if (s == null) return fallback;
        String t = s.trim();
        return t.isEmpty() ? fallback : t;
    }

    public static String read(Context context) {
        try {
            return Settings.System.getString(context.getContentResolver(), getConfiguredKey(context));
        } catch (RuntimeException inaccessible) {
            // Display-only path. Repair must distinguish read failure from an empty list.
            return null;
        }
    }

    public static boolean hasRequiredItem(Context context, String value) {
        return containsPackage(value, getConfiguredRequiredItem(context));
    }

    /** True when the comma-separated whitelist {@code value} contains {@code packageName}. */
    public static boolean containsPackage(String value, String packageName) {
        return MilletList.contains(value, packageName);
    }

    /**
     * Repairs only when necessary.  A no-op repair performs no Settings write and, unless
     * the actual package list changed, no SharedPreferences write either.  This is
     * important because the common background path should be practically idle.
     */
    public static synchronized Result repair(Context context) {
        if (!canWrite(context)) {
            return new Result(false, false, read(context), context.getString(R.string.permission_missing));
        }

        String key = getConfiguredKey(context);
        // The night allowlist is not CSV. Never let Advanced configuration overwrite it.
        if (NightRule.KEY.equals(key)) {
            return new Result(false, false, null, context.getString(R.string.night_reserved));
        }
        String required = getConfiguredRequiredItem(context);
        if (required == null || required.trim().isEmpty() || required.indexOf(',') >= 0) {
            return new Result(false, false, null, context.getString(R.string.write_rejected));
        }
        String current;
        try {
            current = Settings.System.getString(context.getContentResolver(), key);
        } catch (RuntimeException inaccessible) {
            return new Result(false, false, null, context.getString(R.string.write_failed,
                    inaccessible.getClass().getSimpleName()));
        }

        if (containsPackage(current, required)) {
            rememberIfUseful(context, current);
            return new Result(true, false, current, context.getString(R.string.already_protected));
        }

        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String repaired = MilletList.repair(current, prefs.getString(LAST_GOOD_PREFIX + key, null), required);
        try {
            // The provider has no compare-and-set. Defer if we can already see a concurrent edit.
            String latest = Settings.System.getString(context.getContentResolver(), key);
            if (!Objects.equals(current, latest)
                    || !Settings.System.putString(context.getContentResolver(), key, repaired)) {
                return new Result(false, false, latest, context.getString(R.string.write_rejected));
            }
            String actual = Settings.System.getString(context.getContentResolver(), key);
            if (!MilletList.verified(repaired, actual, required)) {
                return new Result(false, false, actual, context.getString(R.string.write_rejected));
            }
            saveLastGoodIfChanged(prefs, key, actual);
            return new Result(true, true, actual, context.getString(R.string.repaired));
        } catch (RuntimeException t) {
            return new Result(false, false, current,
                    context.getString(R.string.write_failed, t.getClass().getSimpleName()));
        }
    }

    public static synchronized void rememberIfUseful(Context context) {
        rememberIfUseful(context, read(context));
    }

    private static void rememberIfUseful(Context context, String current) {
        if (current == null || current.trim().isEmpty()) return;
        String key = getConfiguredKey(context);
        String normalized = MilletList.normalize(current);
        if (normalized.isEmpty()) return;
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        saveLastGoodIfChanged(prefs, key, normalized);
    }

    private static void saveLastGoodIfChanged(SharedPreferences prefs, String key, String value) {
        String prefKey = LAST_GOOD_PREFIX + key;
        String old = prefs.getString(prefKey, null);
        if (!value.equals(old)) {
            prefs.edit().putString(prefKey, value).apply();
        }
    }

    public static final class Result {
        public final boolean success;
        public final boolean changed;
        public final String value;
        public final String message;

        Result(boolean success, boolean changed, String value, String message) {
            this.success = success;
            this.changed = changed;
            this.value = value;
            this.message = message;
        }
    }
}
