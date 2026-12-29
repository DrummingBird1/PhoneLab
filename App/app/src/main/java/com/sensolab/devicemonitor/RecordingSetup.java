package com.sensolab.devicemonitor;

import android.content.Context;
import android.hardware.SensorManager;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

/** What the next recording contains. */
final class RecordingSetup {
    private RecordingSetup() {}

    private static final String KEY_PROBES = "rec_probes";
    private static final String KEY_RATE = "rec_rate";
    private static final String KEY_MOTION = "rec_wait_motion";

    /** Indexes of the rate choices shown to the user. */
    static final int RATE_SLOW = 0, RATE_NORMAL = 1, RATE_FAST = 2;

    private static final Set<Probe> DEFAULTS = EnumSet.of(
            Probe.ACCELEROMETER, Probe.LINEAR_ACCEL, Probe.GRAVITY, Probe.GYROSCOPE, Probe.MAGNETOMETER,
            Probe.ROTATION, Probe.LIGHT, Probe.PRESSURE, Probe.PROXIMITY, Probe.SPEED);

    /** Probes that can be written to a file: hardware sensors plus GPS. */
    static boolean recordable(Probe p) {
        return p == Probe.SPEED || (p.sensorType != Probe.VIRTUAL && !p.isTrigger());
    }

    static Set<Probe> probes(Context c) {
        Set<String> saved = AppPrefs.get(c).getStringSet(KEY_PROBES, null);
        if (saved == null) return EnumSet.copyOf(DEFAULTS);
        Set<Probe> out = EnumSet.noneOf(Probe.class);
        for (String key : saved) {
            Probe p = Probe.byKey(key);
            if (p != null) out.add(p);
        }
        return out;
    }

    static void setProbes(Context c, Set<Probe> probes) {
        Set<String> keys = new HashSet<>();
        for (Probe p : probes) keys.add(p.key);
        AppPrefs.get(c).edit().putStringSet(KEY_PROBES, keys).apply();
    }

    static int rate(Context c) { return AppPrefs.get(c).getInt(KEY_RATE, RATE_NORMAL); }

    static void setRate(Context c, int rate) { AppPrefs.get(c).edit().putInt(KEY_RATE, rate).apply(); }

    static int delayUs(Context c) {
        switch (rate(c)) {
            case RATE_SLOW: return SensorManager.SENSOR_DELAY_NORMAL;
            case RATE_FAST: return SensorManager.SENSOR_DELAY_GAME;
            default: return SensorManager.SENSOR_DELAY_UI;
        }
    }

    /** Lengths the user can pick, in minutes; 0 records until stopped. */
    static final int[] LIMITS = {0, 1, 5, 10, 30, 60};

    static int limitMinutes(Context c) { return AppPrefs.get(c).getInt("rec_limit_min", 0); }

    static void setLimitMinutes(Context c, int minutes) {
        AppPrefs.get(c).edit().putInt("rec_limit_min", minutes).apply();
    }

    static boolean waitsForMotion(Context c) { return AppPrefs.get(c).getBoolean(KEY_MOTION, false); }

    static void setWaitsForMotion(Context c, boolean on) {
        AppPrefs.get(c).edit().putBoolean(KEY_MOTION, on).apply();
    }
}
