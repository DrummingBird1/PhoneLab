package com.sensolab.devicemonitor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BatteryHistoryTest {
    private static final long QUARTER = 15 * 60 * 1000L;

    private static String row(long t, int level) { return t + "|" + level + "|250"; }

    @Test public void drainIgnoresChargingAndLongGaps() {
        String raw = String.join("\n", row(0, 90), row(QUARTER, 88), row(2 * QUARTER, 86),
                row(3 * QUARTER, 95), row(40 * QUARTER, 50), row(41 * QUARTER, 49));
        // 5 % over three quarter hours.
        assertEquals(6.667f, BatteryHistory.drainPerHour(BatteryHistory.parse(raw)), 0.01f);
    }

    @Test public void tooLittleDataIsNotANumber() {
        assertTrue(Float.isNaN(BatteryHistory.drainPerHour(BatteryHistory.parse(row(0, 50)))));
        assertEquals(1, BatteryHistory.since(BatteryHistory.parse(row(0, 50) + "\n" + row(10, 49)), 5).size());
    }
}
