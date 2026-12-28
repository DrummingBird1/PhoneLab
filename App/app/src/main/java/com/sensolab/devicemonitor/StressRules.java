package com.sensolab.devicemonitor;

/** When a stress test must stop, and how to summarise it. Plain Java for unit tests. */
public final class StressRules {
    private StressRules() {}

    public static final float BATTERY_LIMIT_C = 45f;
    public static final float CPU_LIMIT_C = 95f;
    public static final int DURATION_S = 300;

    /** Unknown temperatures (NaN or not positive) never count as too hot. */
    public static boolean tooHot(float batteryC, float cpuC) {
        return batteryC >= BATTERY_LIMIT_C || cpuC >= CPU_LIMIT_C;
    }

    /**
     * Speed at the end as a percentage of the best speed seen, averaging the last five
     * seconds. 100 means no throttling; -1 when there are too few samples.
     */
    public static int sustained(float[] speeds) {
        if (speeds.length < 10) return -1;
        float best = 0f, last = 0f;
        for (float s : speeds) best = Math.max(best, s);
        for (int i = speeds.length - 5; i < speeds.length; i++) last += speeds[i] / 5f;
        return best <= 0 ? -1 : Math.min(100, Math.round(last * 100f / best));
    }
}
