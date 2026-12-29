package com.sensolab.devicemonitor;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Persists the latest result (+ optional note) of each {@link DiagTest} on-device. */
public final class DiagnosticsStore {
    private DiagnosticsStore() {}

    public enum Result {
        NOT_RUN(R.string.diag_result_not_run, R.drawable.ic_result_pending),
        PASS(R.string.diag_result_pass, R.drawable.ic_result_pass),
        FAIL(R.string.diag_result_fail, R.drawable.ic_result_fail),
        SKIPPED(R.string.diag_result_skipped, R.drawable.ic_result_skipped);

        @StringRes public final int label;
        @DrawableRes public final int icon;
        Result(int label, int icon) { this.label = label; this.icon = icon; }
    }

    private static final String PREFS = "phonelab_diagnostics";
    private static final String KEY_TIME = "last_run_ms";

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static void save(Context ctx, DiagTest test, Result result, @Nullable String note) {
        prefs(ctx).edit()
                .putString("r_" + test.name(), result.name())
                .putString("n_" + test.name(), note == null ? "" : note)
                .putLong(KEY_TIME, System.currentTimeMillis())
                .apply();
    }

    public static Result result(Context ctx, DiagTest test) {
        String r = prefs(ctx).getString("r_" + test.name(), Result.NOT_RUN.name());
        try { return Result.valueOf(r); } catch (IllegalArgumentException e) { return Result.NOT_RUN; }
    }

    public static String note(Context ctx, DiagTest test) {
        return prefs(ctx).getString("n_" + test.name(), "");
    }

    public static long lastRunMs(Context ctx) {
        return prefs(ctx).getLong(KEY_TIME, 0L);
    }

    private static final String KEY_HISTORY = "history";
    private static final String KEY_SUMMARY = "device_summary";

    /** The used-phone check's measurements, or "" when the current results have none. */
    public static String deviceSummary(Context ctx) {
        return prefs(ctx).getString(KEY_SUMMARY, "");
    }

    public static void setDeviceSummary(Context ctx, String summary) {
        prefs(ctx).edit().putString(KEY_SUMMARY, summary).apply();
    }

    /** Forgets the current results; the history of past runs is kept. */
    public static void clear(Context ctx) {
        String history = prefs(ctx).getString(KEY_HISTORY, "");
        prefs(ctx).edit().clear().putString(KEY_HISTORY, history).apply();
    }

    /** Remembers the current results as a finished run. */
    public static void archive(Context ctx) {
        Map<String, String> results = new LinkedHashMap<>();
        for (DiagTest t : DiagTest.values()) {
            Result r = result(ctx, t);
            if (r != Result.NOT_RUN) results.put(t.name(), r.name());
        }
        // A run where everything was skipped has no score worth keeping.
        if (!results.containsValue(Result.PASS.name()) && !results.containsValue(Result.FAIL.name())) return;
        prefs(ctx).edit().putString(KEY_HISTORY, DiagHistory.prepend(
                prefs(ctx).getString(KEY_HISTORY, ""), System.currentTimeMillis(), results)).apply();
    }

    public static List<DiagHistory.Entry> history(Context ctx) {
        return DiagHistory.parse(prefs(ctx).getString(KEY_HISTORY, ""));
    }
}
