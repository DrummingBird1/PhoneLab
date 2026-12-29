package com.sensolab.devicemonitor;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class BenchScoreTest {
    @Test public void referenceTimesScoreOneThousand() {
        assertEquals(1000, BenchScore.score(40, 27, 54, 29, 8));
    }

    @Test public void halfTheSpeedIsHalfTheScore() {
        assertEquals(500, BenchScore.score(80, 54, 108, 58, 8));
    }

    @Test public void tiersSeparateDevices() {
        assertEquals(BenchScore.Tier.FLAGSHIP, BenchScore.tier(1000));
        assertEquals(BenchScore.Tier.MID_RANGE, BenchScore.tier(BenchScore.score(150, 100, 200, 110, 8)));
        assertEquals(BenchScore.Tier.ENTRY, BenchScore.tier(90));
    }
}
