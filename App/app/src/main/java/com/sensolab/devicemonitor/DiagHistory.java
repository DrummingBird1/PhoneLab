package com.sensolab.devicemonitor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Past check runs, stored as one line each: {@code time;TEST=RESULT,TEST=RESULT}. Newest
 * first. Plain Java so it is unit-testable.
 */
public final class DiagHistory {
    private DiagHistory() {}

    public static final int MAX = 20;

    public static final class Entry {
        public final long time;
        public final Map<String, String> results;
        Entry(long time, Map<String, String> results) {
            this.time = time;
            this.results = results;
        }
    }

    public static String prepend(String existing, long time, Map<String, String> results) {
        StringBuilder row = new StringBuilder().append(time).append(';');
        for (Map.Entry<String, String> e : results.entrySet()) {
            row.append(e.getKey()).append('=').append(e.getValue()).append(',');
        }
        return Formatters.historyPrepend(existing, row.toString(), MAX);
    }

    public static List<Entry> parse(String stored) {
        List<Entry> out = new ArrayList<>();
        if (stored == null) return out;
        for (String line : stored.split("\n")) {
            int split = line.indexOf(';');
            if (split <= 0) continue;
            long time;
            try {
                time = Long.parseLong(line.substring(0, split));
            } catch (NumberFormatException e) {
                continue;
            }
            Map<String, String> results = new LinkedHashMap<>();
            for (String pair : line.substring(split + 1).split(",")) {
                int eq = pair.indexOf('=');
                if (eq > 0) results.put(pair.substring(0, eq), pair.substring(eq + 1));
            }
            out.add(new Entry(time, results));
        }
        return out;
    }

    /** Tests whose result differs between the two runs. */
    public static List<String> changed(Entry newer, Entry older) {
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, String> e : newer.results.entrySet()) {
            String before = older.results.get(e.getKey());
            if (before != null && !before.equals(e.getValue())) out.add(e.getKey());
        }
        return out;
    }

    /** Percentage of the decided checks that passed, or -1 when nothing was decided. */
    public static int score(int passed, int failed) {
        return passed + failed == 0 ? -1 : Math.round(passed * 100f / (passed + failed));
    }
}
