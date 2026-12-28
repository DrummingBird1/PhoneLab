package com.sensolab.devicemonitor;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class ProbeLayoutTest {
    private final List<String> defaults = Arrays.asList("a", "b", "c");

    @Test public void savedOrderWinsUnknownDroppedNewOnesAppended() {
        assertEquals(Arrays.asList("c", "a", "b"), ProbeLayout.order(defaults, "c,gone,a,c"));
        assertEquals(defaults, ProbeLayout.order(defaults, null));
    }

    @Test public void moveStaysInsideTheList() {
        assertEquals(Arrays.asList("b", "a", "c"), ProbeLayout.move(defaults, "a", 1));
        assertEquals(defaults, ProbeLayout.move(defaults, "a", -1));
        assertEquals(defaults, ProbeLayout.move(defaults, "missing", 1));
    }
}
