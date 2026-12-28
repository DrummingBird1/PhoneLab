package com.sensolab.devicemonitor;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

public class DiagHistoryTest {
    private static Map<String, String> run(String touch, String mic) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("TOUCH", touch);
        m.put("MICROPHONE", mic);
        return m;
    }

    @Test public void keepsNewestFirstAndReportsChanges() {
        String stored = DiagHistory.prepend("", 1L, run("PASS", "PASS"));
        stored = DiagHistory.prepend(stored, 2L, run("PASS", "FAIL"));
        List<DiagHistory.Entry> all = DiagHistory.parse(stored);
        assertEquals(2, all.size());
        assertEquals(2L, all.get(0).time);
        assertEquals(Arrays.asList("MICROPHONE"), DiagHistory.changed(all.get(0), all.get(1)));
    }

    @Test public void skipsBrokenLinesAndScores() {
        assertEquals(0, DiagHistory.parse("garbage\nx;TOUCH=PASS").size());
        assertEquals(67, DiagHistory.score(2, 1));
        assertEquals(-1, DiagHistory.score(0, 0));
    }
}
