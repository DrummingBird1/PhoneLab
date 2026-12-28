package com.sensolab.devicemonitor;

/**
 * Turns the four benchmark timings into one number: 1000 is a phone that runs every phase in the
 * reference time, twice as fast is 2000.
 */
public final class BenchScore {
    private BenchScore() {}

    // Reference times of a 2025 flagship (release build).
    static final double REF_INT_MS = 60, REF_FLOAT_MS = 120, REF_MEM_MS = 40, REF_MULTI_MS = 100;
    static final int REF_CORES = 8;

    public enum Tier { FLAGSHIP, HIGH_END, MID_RANGE, BUDGET, ENTRY }

    public static long score(long intMs, long floatMs, long memMs, long multiMs, int cores) {
        double multi = (cores / (double) Math.max(multiMs, 1)) / (REF_CORES / REF_MULTI_MS);
        return Math.round(1000 * (0.25 * REF_INT_MS / Math.max(intMs, 1)
                + 0.25 * REF_FLOAT_MS / Math.max(floatMs, 1)
                + 0.15 * REF_MEM_MS / Math.max(memMs, 1)
                + 0.35 * multi));
    }

    public static Tier tier(long score) {
        if (score >= 750) return Tier.FLAGSHIP;
        if (score >= 500) return Tier.HIGH_END;
        if (score >= 300) return Tier.MID_RANGE;
        if (score >= 150) return Tier.BUDGET;
        return Tier.ENTRY;
    }
}
