package com.sensolab.devicemonitor;

/**
 * Turns the four benchmark timings into one number: 1000 is a phone that runs every phase in the
 * reference time, twice as fast is 2000.
 */
public final class BenchScore {
    private BenchScore() {}

    // Reference times measured on a 2025 flagship (Galaxy S25+, release build, 2026-12).
    static final double REF_INT_MS = 40, REF_FLOAT_MS = 27, REF_MEM_MS = 54, REF_MULTI_MS = 29;
    static final int REF_CORES = 8;

    public enum Tier { FLAGSHIP, HIGH_END, MID_RANGE, BUDGET, ENTRY }

    public static long score(long intMs, long floatMs, long memMs, long multiMs, int cores) {
        double multi = (cores / (double) Math.max(multiMs, 1)) / (REF_CORES / REF_MULTI_MS);
        return Math.round(1000 * (0.25 * REF_INT_MS / Math.max(intMs, 1)
                + 0.25 * REF_FLOAT_MS / Math.max(floatMs, 1)
                + 0.15 * REF_MEM_MS / Math.max(memMs, 1)
                + 0.35 * multi));
    }

    // The bounds leave room for heat: the same flagship scores about half as much once its
    // clocks are capped, and it is still a flagship.
    public static Tier tier(long score) {
        if (score >= 500) return Tier.FLAGSHIP;
        if (score >= 330) return Tier.HIGH_END;
        if (score >= 200) return Tier.MID_RANGE;
        if (score >= 100) return Tier.BUDGET;
        return Tier.ENTRY;
    }
}
