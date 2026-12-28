package com.sensolab.devicemonitor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import org.junit.Test;

public class StressRulesTest {
    @Test public void stopsAtEitherLimitAndIgnoresUnknown() {
        assertTrue(StressRules.tooHot(45f, 0f));
        assertTrue(StressRules.tooHot(30f, 95f));
        assertFalse(StressRules.tooHot(30f, 94f));
        assertFalse(StressRules.tooHot(Float.NaN, -1f));
    }

    @Test public void sustainedIsTheEndComparedWithTheBest() {
        float[] speeds = new float[20];
        Arrays.fill(speeds, 0, 15, 100f);
        Arrays.fill(speeds, 15, 20, 60f);
        assertEquals(60, StressRules.sustained(speeds));
        assertEquals(-1, StressRules.sustained(new float[3]));
    }
}
