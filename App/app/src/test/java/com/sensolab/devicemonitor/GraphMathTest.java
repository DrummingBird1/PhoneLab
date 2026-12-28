package com.sensolab.devicemonitor;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class GraphMathTest {
    @Test public void axisLabelsGetEnoughDecimals() {
        assertEquals(2, GraphMath.labelDecimals(1f));   // 100.00 100.25 …
        assertEquals(1, GraphMath.labelDecimals(5f));   // steps of 1.25
        assertEquals(0, GraphMath.labelDecimals(100f));
    }

    @Test public void thinningKeepsASpike() {
        float[] v = new float[1000];
        v[501] = 9f;
        boolean found = false;
        for (int i : GraphMath.thin(v, 20)) found |= i == 501;
        assertEquals(true, found);
    }

    @Test public void shortSeriesAreDrawnWhole() {
        assertArrayEquals(new int[]{0, 1, 2}, GraphMath.thin(new float[]{1, 2, 3}, 100));
    }
}
