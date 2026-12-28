package com.sensolab.devicemonitor;

/** Time estimates for a charging battery. Plain Java so it is unit-testable. */
final class ChargeMath {
    private ChargeMath() {}

    /** Charging speed in percent per hour, or NaN without a current or a capacity. */
    static float percentPerHour(float currentMa, int fullMah) {
        if (Float.isNaN(currentMa) || currentMa == 0 || fullMah <= 0) return Float.NaN;
        return Math.abs(currentMa) * 100f / fullMah;
    }

    /** Minutes until {@code target} percent, or -1 when it can't be told. Charging slows near
     *  full, so this is the optimistic end. */
    static int minutesTo(int level, int target, float percentPerHour) {
        if (level < 0 || level >= target || Float.isNaN(percentPerHour) || percentPerHour < 0.5f) return -1;
        return Math.max(1, Math.round((target - level) * 60f / percentPerHour));
    }

    /** When to look again: sooner as the target gets close, never more than five minutes away. */
    static int nextCheckMinutes(int minutesToTarget) {
        return minutesToTarget < 0 ? 5 : Math.max(1, Math.min(5, minutesToTarget / 2));
    }
}
