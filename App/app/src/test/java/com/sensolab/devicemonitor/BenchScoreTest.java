package com.sensolab.devicemonitor;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class BenchScoreTest {
    @Test public void referenceTimesScoreOneThousand() {
        assertEquals(1000, BenchScore.score(60, 120, 40, 100, 8));
    }

    @Test public void halfTheSpeedIsHalfTheScore() {
        assertEquals(500, BenchScore.score(120, 240, 80, 200, 8));
    }

    @Test public void tiersSeparateDevices() {
        assertEquals(BenchScore.Tier.FLAGSHIP, BenchScore.tier(1000));
        assertEquals(BenchScore.Tier.MID_RANGE, BenchScore.tier(BenchScore.score(150, 300, 100, 250, 8)));
        assertEquals(BenchScore.Tier.ENTRY, BenchScore.tier(100));
    }
}
