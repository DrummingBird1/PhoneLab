package com.sensolab.devicemonitor;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SeriesTest {
    @Test public void keepsNewestValuesButStatisticsOverEverything() {
        Series s = new Series(3);
        for (int i = 1; i <= 5; i++) s.add(i);
        assertArrayEquals(new float[]{3, 4, 5}, s.values(), 0f);
        assertEquals(1f, s.min(), 0f);
        assertEquals(5f, s.max(), 0f);
        assertEquals(3f, s.average(), 0f);
    }

    @Test public void ignoresNotANumberAndResets() {
        Series s = new Series(2);
        s.add(Float.NaN);
        assertEquals(0, s.size());
        s.add(2f);
        s.reset();
        assertEquals(0, s.count());
        assertTrue(Float.isNaN(s.average()));
    }
}
