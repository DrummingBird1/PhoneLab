package com.sensolab.devicemonitor;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.io.StringReader;
import org.junit.Test;

public class RecordingDataTest {

    @Test public void statisticsCoverEveryRowAndMarkersHavePlaces() throws Exception {
        StringBuilder csv = new StringBuilder("header\n");
        for (int i = 0; i <= 1000; i++) {
            csv.append(i * 1_000_000_000L).append(",Accel,").append(i == 500 ? 101 : 1).append(",0,0,,,\n");
            if (i == 250) csv.append(i * 1_000_000_000L).append(",MARKER,,,,,,\n");
        }
        RecordingData data = RecordingData.read(new java.io.StringReader(csv.toString()), 20);
        RecordingData.Track t = data.track("Accel");
        double[] s = t.stats(0);
        org.junit.Assert.assertEquals(1, s[0], 1e-6);
        org.junit.Assert.assertEquals(1101.0 / 1001, s[1], 1e-6);
        org.junit.Assert.assertEquals(101, s[2], 1e-6);
        org.junit.Assert.assertArrayEquals(new float[]{0.25f}, t.positions(data.markerStamps()), 1e-6f);
        org.junit.Assert.assertEquals(1000, t.durationSeconds());
    }
    private static final String CSV = "timestamp_ns,sensor,v1,v2,v3,v4,v5,v6\n"
            + "1000000000,Accel,3,4,0\n"
            + "1500000000,MARKER,,,,,,\n"
            + "broken line\n"
            + "2000000000,\"Light, front\",12\n"
            + "3000000000,Accel,0,0,2\n";

    private static RecordingData parse(int maxPoints) throws IOException {
        return RecordingData.read(new StringReader(CSV), maxPoints);
    }

    @Test public void groupsRowsBySensorAndCountsMarkers() throws IOException {
        RecordingData d = parse(100);
        assertEquals(2, d.tracks().size());
        assertEquals(1, d.markers());
        assertEquals(2, d.durationSeconds());
        RecordingData.Track accel = d.track("Accel");
        assertEquals(3, accel.columns());
        assertArrayEquals(new float[]{5, 2}, accel.column(-1), 1e-4f);
        assertArrayEquals(new float[]{3, 0}, accel.column(0), 0f);
        assertEquals(0.5f, accel.sampleRateHz(), 1e-4f);
        assertEquals(1, d.track("Light, front").columns());
    }

    @Test public void thinsALongTrackWithoutCuttingIt() throws IOException {
        StringBuilder csv = new StringBuilder("header\n");
        for (int i = 0; i < 5000; i++) {
            int v = i == 2501 ? 100_000 : i; // one knock
            csv.append(i * 10_000_000L).append(",Accel,").append(v).append(",0,0\n");
        }
        RecordingData.Track t = RecordingData.read(new StringReader(csv.toString()), 100).track("Accel");
        assertEquals(5000, t.size());
        assertEquals(100f, t.sampleRateHz(), 1e-2f);
        float[] shown = t.column(0);
        assertTrue(shown.length <= 102); // the limit, plus the stretch still open
        float peak = 0;
        for (float f : shown) peak = Math.max(peak, f);
        assertEquals(100_000f, peak, 0f); // thinning kept the knock
        assertTrue(shown[shown.length - 1] > 4800); // reaches the end of the recording
        assertEquals(RecordingData.HEAD_ROWS, t.headColumn(0).length);
    }

    @Test public void readsGpsAsMetresFromTheFirstFix() throws IOException {
        String csv = "header\n1,GPS,32.0000000,34.8000000,20.0,,,\n2,GPS,32.0001000,34.8000000,NaN,,,\n";
        RecordingData.Track gps = RecordingData.read(new StringReader(csv), 100).track("GPS");
        assertArrayEquals(new float[]{0, 11.132f}, gps.column(-1), 1e-2f);
        assertArrayEquals(new float[]{20, 20}, gps.column(2), 0f);
    }

    @Test public void cleansTypedFileNames() {
        assertEquals("walk.csv", Recordings.cleanName("  ../walk "));
        assertEquals("a.CSV", Recordings.cleanName("a.CSV"));
        assertNull(Recordings.cleanName("//.."));
        assertEquals("a.b.csv", Recordings.cleanName("a...b."));
    }
}
