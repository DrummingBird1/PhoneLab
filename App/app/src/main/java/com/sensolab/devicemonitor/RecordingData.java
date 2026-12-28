package com.sensolab.devicemonitor;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A recorded CSV read back into per-sensor series. Plain Java so it is unit-testable. */
public final class RecordingData {

    /** Name of the rows written when the user taps "mark". */
    public static final String MARKER = "MARKER";

    /** Rows of one sensor; a missing column is NaN. */
    public static final class Track {
        public final String name;
        private final List<float[]> rows = new ArrayList<>();
        private long[] stamps = new long[64];

        Track(String name) { this.name = name; }

        private void add(long t, float[] v) {
            if (rows.size() == stamps.length) {
                long[] bigger = new long[stamps.length * 2];
                System.arraycopy(stamps, 0, bigger, 0, stamps.length);
                stamps = bigger;
            }
            stamps[rows.size()] = t;
            rows.add(v);
        }

        public int size() { return rows.size(); }

        /** Columns that hold a value in the first row. */
        public int columns() {
            if (rows.isEmpty()) return 0;
            float[] first = rows.get(0);
            int n = 0;
            while (n < first.length && !Float.isNaN(first[n])) n++;
            return n;
        }

        /** One column (0-5), or the vector length of the first three when {@code column} is -1. */
        public float[] column(int column) {
            float[] out = new float[rows.size()];
            for (int i = 0; i < out.length; i++) {
                float[] v = rows.get(i);
                if (column >= 0) {
                    out[i] = Float.isNaN(v[column]) ? 0f : v[column];
                } else {
                    double sum = 0;
                    for (int k = 0; k < 3; k++) if (!Float.isNaN(v[k])) sum += (double) v[k] * v[k];
                    out[i] = (float) Math.sqrt(sum);
                }
            }
            return out;
        }

        /** Average samples per second, or 0 when it can't be told. */
        public float sampleRateHz() {
            if (rows.size() < 2) return 0f;
            long span = stamps[rows.size() - 1] - stamps[0];
            return span <= 0 ? 0f : (rows.size() - 1) * 1e9f / span;
        }
    }

    private final Map<String, Track> tracks = new LinkedHashMap<>();
    private long first = Long.MAX_VALUE, last = Long.MIN_VALUE;
    private int markers;

    public List<Track> tracks() { return new ArrayList<>(tracks.values()); }
    public Track track(String name) { return tracks.get(name); }
    public int markers() { return markers; }
    public long durationSeconds() { return last < first ? 0 : (last - first) / 1_000_000_000L; }

    /** Reads at most {@code maxRows} data rows; malformed lines are skipped. */
    public static RecordingData read(Reader source, int maxRows) throws IOException {
        RecordingData data = new RecordingData();
        BufferedReader in = new BufferedReader(source);
        in.readLine(); // header, translated per locale
        String line;
        int n = 0;
        while (n < maxRows && (line = in.readLine()) != null) {
            List<String> f = split(line);
            if (f.size() < 2) continue;
            long t;
            try {
                t = Long.parseLong(f.get(0));
            } catch (NumberFormatException e) {
                continue;
            }
            String name = f.get(1);
            if (MARKER.equals(name)) {
                data.markers++;
                continue;
            }
            float[] v = new float[6];
            for (int i = 0; i < 6; i++) {
                v[i] = Float.NaN;
                if (f.size() > i + 2 && !f.get(i + 2).isEmpty()) {
                    try {
                        v[i] = Float.parseFloat(f.get(i + 2));
                    } catch (NumberFormatException ignored) {
                        // Left as NaN.
                    }
                }
            }
            Track track = data.tracks.get(name);
            if (track == null) {
                track = new Track(name);
                data.tracks.put(name, track);
            }
            track.add(t, v);
            data.first = Math.min(data.first, t);
            data.last = Math.max(data.last, t);
            n++;
        }
        return data;
    }

    /** RFC-4180 field splitting, enough for the quoted sensor names we write. */
    static List<String> split(String line) {
        List<String> out = new ArrayList<>(8);
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c != '"') field.append(c);
                else if (i + 1 < line.length() && line.charAt(i + 1) == '"') field.append(line.charAt(++i));
                else quoted = false;
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                out.add(field.toString());
                field.setLength(0);
            } else {
                field.append(c);
            }
        }
        out.add(field.toString());
        return out;
    }
}
