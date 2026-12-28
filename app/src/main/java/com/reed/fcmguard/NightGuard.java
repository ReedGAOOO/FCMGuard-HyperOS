package com.reed.fcmguard;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Serializes Settings I/O and the private rollback journal off the main thread. */
final class NightGuard implements NightRule.Port {
    static volatile boolean observing;
    static final String RESULT = "last_result";
    private static final String ENABLED = "enabled";
    private static final String EXPECTED = "expected";
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
    private static NightGuard instance; // Worker thread only, application context only.
    private final Context context;
    private final SharedPreferences prefs;
    private final NightRule rule;
    private boolean writingCleanup;

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("night_guard", Context.MODE_PRIVATE);
    }

    static boolean enabled(Context context) {
        return prefs(context).getBoolean(ENABLED, false);
    }

    static boolean pending(Context context) {
        return !enabled(context) && prefs(context).contains(EXPECTED);
    }

    static boolean supportedVendor() {
        return "Xiaomi".equalsIgnoreCase(Build.MANUFACTURER)
                || "Redmi".equalsIgnoreCase(Build.BRAND) || "POCO".equalsIgnoreCase(Build.BRAND);
    }

    private NightGuard(Context app) {
        context = app;
        prefs = prefs(app);
        int boot = -1;
        try {
            boot = Settings.Global.getInt(app.getContentResolver(), "boot_count", -1);
        } catch (RuntimeException ignored) {
            // With no boot count, refresh on activation only.
        }
        boolean os4 = Build.VERSION.INCREMENTAL.startsWith("OS4.") || Build.DISPLAY.contains("OS4.");
        rule = new NightRule(this, boot, os4);
    }

    static void setEnabled(Context context, boolean enabled) {
        if (enabled && (pending(context) || !supportedVendor())) return;
        prefs(context).edit().putBoolean(ENABLED, enabled).remove(RESULT).apply();
        if (!enabled) cleanup(context, false, false);
    }

    static void check(Context context, boolean manual) {
        if (!enabled(context)) return;
        Context app = context.getApplicationContext();
        WORKER.execute(() -> {
            if (!enabled(app)) return;
            if (instance == null) instance = new NightGuard(app);
            instance.runCheck(manual);
        });
    }

    private void runCheck(boolean manual) {
        NightRule.Result result;
        try {
            if (!supportedVendor() || !context.getPackageManager()
                    .getApplicationInfo(NightRule.GMS, 0).enabled) {
                result = NightRule.Result.UNSUPPORTED;
            } else {
                result = rule.check(load(), SystemClock.elapsedRealtime(), manual);
            }
        } catch (PackageManager.NameNotFoundException missingGms) {
            result = NightRule.Result.UNSUPPORTED;
        } catch (RuntimeException unavailable) {
            result = NightRule.Result.FAILED;
        }
        if (!observing && result == NightRule.Result.PRESENT) result = NightRule.Result.LIMITED;
        if (enabled(context)) report(result);
    }

    static void cleanup(Context context, boolean confirmed, boolean keepCurrent) {
        Context app = context.getApplicationContext();
        WORKER.execute(() -> {
            if (enabled(app)) return;
            if (instance == null) instance = new NightGuard(app);
            instance.runCleanup(confirmed, keepCurrent);
        });
    }

    private void runCleanup(boolean confirmed, boolean keepCurrent) {
        writingCleanup = true;
        NightRule.Result result;
        try {
            if (keepCurrent) {
                save(null);
                result = NightRule.Result.OFF;
            } else {
                result = rule.disable(load(), confirmed);
            }
        } catch (RuntimeException unavailable) {
            result = NightRule.Result.FAILED;
        } finally {
            writingCleanup = false;
        }
        if (!enabled(context)) report(result);
    }

    private void report(NightRule.Result result) {
        if (!result.name().equals(prefs.getString(RESULT, ""))) {
            prefs.edit().putString(RESULT, result.name()).apply();
        }
    }

    private NightRule.Change load() {
        String expected = prefs.getString(EXPECTED, null);
        if (expected == null) return null;
        return new NightRule.Change(prefs.getString("before", null), expected,
                prefs.getBoolean("keep", true), prefs.getBoolean("verified", false),
                prefs.getInt("boot", -1));
    }

    @Override public void save(NightRule.Change change) {
        SharedPreferences.Editor edit = prefs.edit();
        if (change == null) {
            edit.remove("before").remove(EXPECTED).remove("keep").remove("verified").remove("boot");
        } else {
            edit.putString("before", change.before).putString(EXPECTED, change.expected)
                    .putBoolean("keep", change.keepGms).putBoolean("verified", change.verified)
                    .putInt("boot", change.boot);
        }
        if (!edit.commit()) throw new IllegalStateException("Night journal unavailable");
    }

    @Override public boolean canWrite() {
        return SettingsGuard.canWrite(context);
    }

    @Override public String read() {
        return Settings.System.getString(context.getContentResolver(), NightRule.KEY);
    }

    @Override public boolean write(String value) {
        // A queued worker may have outlived a switch change on the main thread.
        boolean expectedEnabled = !writingCleanup;
        if (enabled(context) != expectedEnabled) return false;
        return Settings.System.putString(context.getContentResolver(), NightRule.KEY, value);
    }

    @Override public void thaw() {
        if (!enabled(context)) return;
        context.sendBroadcast(new Intent("com.xiaomi.mipush.REFRESH_WHITE_LIST_ACTION")
                .setPackage("android").putExtra("pkgName", NightRule.GMS).putExtra("option", -1));
    }

    @Override public void reconnect() {
        if (!enabled(context)) return;
        context.sendBroadcast(new Intent("com.google.android.intent.action.GCM_RECONNECT")
                .setPackage(NightRule.GMS));
    }
}
