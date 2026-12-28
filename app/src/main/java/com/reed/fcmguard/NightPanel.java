package com.reed.fcmguard;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;
import android.widget.Button;
import android.widget.Switch;
import android.widget.TextView;

/** The night rule has its own opt-in. The primary switch continues to control MILLET only. */
final class NightPanel {
    private final Activity activity;
    private final Switch toggle;
    private final TextView summary;
    private final Button action;
    private final Runnable permissions;
    private final Runnable reconcileService;
    private final SharedPreferences.OnSharedPreferenceChangeListener listener;
    private boolean binding;

    NightPanel(Activity activity, Runnable permissions, Runnable reconcileService, Runnable refresh) {
        this.activity = activity;
        this.permissions = permissions;
        this.reconcileService = reconcileService;
        toggle = activity.findViewById(R.id.nightSwitch);
        summary = activity.findViewById(R.id.nightSummary);
        action = activity.findViewById(R.id.nightAction);
        listener = (prefs, key) -> {
            if (NightGuard.RESULT.equals(key)) {
                render();
                refresh.run();
            }
        };
        toggle.setOnCheckedChangeListener((button, checked) -> {
            if (binding) return;
            if (!checked) {
                configure(false);
                return;
            }
            render(); // Leave the switch off until the user has read the trade-off.
            if (!SettingsGuard.canWrite(activity)) {
                permissions.run();
                return;
            }
            new AlertDialog.Builder(activity)
                    .setTitle(R.string.night_title)
                    .setMessage(R.string.night_confirm)
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(android.R.string.ok, (dialog, which) -> configure(true))
                    .show();
        });
        action.setOnClickListener(v -> retry());
    }

    private void configure(boolean on) {
        NightGuard.setEnabled(activity, on);
        render();
        reconcileService.run();
    }

    private void retry() {
        if (!SettingsGuard.canWrite(activity)) {
            permissions.run();
        } else if (NightGuard.enabled(activity)) {
            reconcileService.run();
            NightGuard.check(activity, true);
        } else if (NightGuard.pending(activity)) {
            if (lastResult(activity) == NightRule.Result.REVIEW) {
                new AlertDialog.Builder(activity)
                        .setMessage(R.string.night_review)
                        .setNeutralButton(android.R.string.cancel, null)
                        .setNegativeButton(R.string.night_keep,
                                (d, w) -> NightGuard.cleanup(activity, false, true))
                        .setPositiveButton(R.string.night_remove,
                                (d, w) -> NightGuard.cleanup(activity, true, false))
                        .show();
            } else {
                NightGuard.cleanup(activity, false, false);
            }
        }
    }

    void resume() {
        NightGuard.prefs(activity).registerOnSharedPreferenceChangeListener(listener);
        render();
    }

    void pause() {
        NightGuard.prefs(activity).unregisterOnSharedPreferenceChangeListener(listener);
    }

    private static NightRule.Result lastResult(Context context) {
        String result = NightGuard.prefs(context).getString(NightGuard.RESULT, "OFF");
        try { return NightRule.Result.valueOf(result); }
        catch (IllegalArgumentException invalid) { return NightRule.Result.FAILED; }
    }

    static boolean needsAttention(Context context) {
        return NightGuard.pending(context)
                || (NightGuard.enabled(context) && lastResult(context) != NightRule.Result.PRESENT);
    }

    private void render() {
        boolean enabled = NightGuard.enabled(activity);
        boolean pending = NightGuard.pending(activity);
        boolean visible = NightGuard.supportedVendor() || enabled || pending;
        activity.findViewById(R.id.nightPanel).setVisibility(visible ? View.VISIBLE : View.GONE);
        if (!visible) return;
        binding = true;
        toggle.setChecked(enabled);
        toggle.setEnabled(!pending);
        binding = false;
        NightRule.Result result = lastResult(activity);
        int label = R.string.night_hint;
        if (pending) {
            label = R.string.night_pending;
        } else if (enabled) {
            switch (result) {
                case PRESENT: label = R.string.night_present; break;
                case LIMITED: label = R.string.night_limited; break;
                case FAILED: label = R.string.night_failed; break;
                case UNSUPPORTED: label = R.string.night_unsupported; break;
                default: label = R.string.night_waiting;
            }
        }
        summary.setText(label);
        action.setVisibility(pending || enabled ? View.VISIBLE : View.GONE);
        action.setText(pending ? R.string.night_resolve : R.string.night_retry);
    }
}
