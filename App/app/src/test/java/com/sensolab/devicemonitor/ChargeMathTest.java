package com.sensolab.devicemonitor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ChargeMathTest {
    @Test public void speedFromCurrentAndCapacity() {
        assertEquals(50f, ChargeMath.percentPerHour(2000f, 4000), 0.01f);
        assertEquals(50f, ChargeMath.percentPerHour(-2000f, 4000), 0.01f);
        assertTrue(Float.isNaN(ChargeMath.percentPerHour(Float.NaN, 4000)));
        assertTrue(Float.isNaN(ChargeMath.percentPerHour(2000f, -1)));
    }

    @Test public void timeToTarget() {
        assertEquals(36, ChargeMath.minutesTo(50, 80, 50f));
        assertEquals(-1, ChargeMath.minutesTo(80, 80, 50f));
        assertEquals(-1, ChargeMath.minutesTo(50, 80, Float.NaN));
    }

    @Test public void looksMoreOftenNearTheTarget() {
        assertEquals(5, ChargeMath.nextCheckMinutes(-1));
        assertEquals(5, ChargeMath.nextCheckMinutes(60));
        assertEquals(2, ChargeMath.nextCheckMinutes(4));
        assertEquals(1, ChargeMath.nextCheckMinutes(1));
    }
}
