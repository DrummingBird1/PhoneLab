package com.sensolab.devicemonitor;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.io.IOException;
import java.io.StringReader;
import org.junit.Test;

public class RecordingDataTest {
    private static final String CSV = "timestamp_ns,sensor,v1,v2,v3,v4,v5,v6\n"
            + "1000000000,Accel,3,4,0\n"
            + "1500000000,MARKER,,,,,,\n"
            + "broken line\n"
            + "2000000000,\"Light, front\",12\n"
            + "3000000000,Accel,0,0,2\n";

    private static RecordingData parse(int maxRows) throws IOException {
        return RecordingData.read(new StringReader(CSV), maxRows);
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

    @Test public void stopsAtTheRowLimit() throws IOException {
        assertNull(parse(1).track("Light, front"));
    }

    @Test public void cleansTypedFileNames() {
        assertEquals("walk.csv", Recordings.cleanName("  ../walk "));
        assertEquals("a.CSV", Recordings.cleanName("a.CSV"));
        assertNull(Recordings.cleanName("//.."));
        assertEquals("a.b.csv", Recordings.cleanName("a...b."));
    }
}
