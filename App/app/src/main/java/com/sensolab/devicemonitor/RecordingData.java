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
    public static final String GPS = "GPS";
    static final int HEAD_ROWS = 1024;
    private static final double METRES_PER_DEGREE = 111_320;

    /**
     * One sensor's rows. A long recording is thinned as it is read, so it is shown whole rather
     * than cut off: of every stretch of rows the weakest and the strongest stay, so a knock or a
     * spike survives. The first {@link #HEAD_ROWS} rows are also kept as recorded, for the
     * frequency spectrum.
     */
    public static final class Track {
        public final String name;
        private final List<float[]> rows = new ArrayList<>();
        private final List<float[]> head = new ArrayList<>();
        private final int maxPoints;
        private int stride = 1;
        private int count;
        private float[] low, high; // the stretch of rows being thinned
        private int lowAt, highAt, pending;
        private long firstStamp, lastStamp;
        // Statistics over every row, not only the ones kept for drawing. Slot 6 is column -1.
        private final double[] sum = new double[7], squares = new double[7];
        private final float[] min = new float[7], max = new float[7];
        private final int[] counted = new int[7];

        Track(String name, int maxPoints) {
            this.name = name;
            this.maxPoints = maxPoints;
        }

        private void add(long t, float[] v) {
            if (count == 0) firstStamp = t;
            lastStamp = t;
            count++;
            for (int k = 0; k < 6; k++) if (!Float.isNaN(v[k])) tally(k, v[k]);
            tally(6, (float) Math.sqrt(strength(v)));
            if (head.size() < HEAD_ROWS) head.add(v);
            if (stride == 1) {
                rows.add(v);
            } else {
                if (pending == 0) {
                    low = high = v;
                    lowAt = highAt = 0;
                } else if (strength(v) < strength(low)) {
                    low = v;
                    lowAt = pending;
                } else if (strength(v) > strength(high)) {
                    high = v;
                    highAt = pending;
                }
                if (++pending == 2 * stride) {
                    addPending(rows);
                    pending = 0;
                }
            }
            if (rows.size() > maxPoints) halve();
        }

        private void tally(int slot, float x) {
            min[slot] = counted[slot] == 0 ? x : Math.min(min[slot], x);
            max[slot] = counted[slot] == 0 ? x : Math.max(max[slot], x);
            sum[slot] += x;
            squares[slot] += (double) x * x;
            counted[slot]++;
        }

        /** {lowest, average, highest, RMS} of a column (-1 as in {@link #column}), or null. */
        public double[] stats(int column) {
            int slot = column < 0 ? 6 : column;
            int n = counted[slot];
            return n == 0 ? null : new double[]{min[slot], sum[slot] / n, max[slot], Math.sqrt(squares[slot] / n)};
        }

        /** Where the given timestamps fall within this sensor's rows, 0 to 1; others are left out. */
        public float[] positions(List<Long> stamps) {
            float[] out = new float[stamps.size()];
            int n = 0;
            long span = lastStamp - firstStamp;
            for (long t : stamps) {
                if (span > 0 && t >= firstStamp && t <= lastStamp) out[n++] = (float) (t - firstStamp) / span;
            }
            return java.util.Arrays.copyOf(out, n);
        }

        public long durationSeconds() { return count < 2 ? 0 : (lastStamp - firstStamp) / 1_000_000_000L; }

        private void addPending(List<float[]> to) {
            to.add(lowAt <= highAt ? low : high);
            to.add(lowAt <= highAt ? high : low);
        }

        /** Four points become two: the weakest and the strongest, in the order they came. */
        private void halve() {
            int kept = 0, i = 0;
            for (; i + 4 <= rows.size(); i += 4) {
                int min = i, max = i;
                for (int k = i + 1; k < i + 4; k++) {
                    if (strength(rows.get(k)) < strength(rows.get(min))) min = k;
                    if (strength(rows.get(k)) > strength(rows.get(max))) max = k;
                }
                if (min == max) max = min == i ? i + 1 : i; // four equal points
                float[] first = rows.get(Math.min(min, max)), second = rows.get(Math.max(min, max));
                rows.set(kept++, first);
                rows.set(kept++, second);
            }
            for (; i < rows.size(); i++) rows.set(kept++, rows.get(i));
            rows.subList(kept, rows.size()).clear();
            stride *= 2;
        }

        private double strength(float[] v) {
            int axes = isGps() ? 2 : 3; // height is not part of the distance on the map
            double sum = 0;
            for (int k = 0; k < axes; k++) if (!Float.isNaN(v[k])) sum += (double) v[k] * v[k];
            return sum;
        }

        /** Rows in the recording, which can be more than the points {@link #column} returns. */
        public int size() { return count; }

        public boolean isGps() { return GPS.equals(name); }

        /** Number of value columns the sensor filled. */
        public int columns() {
            if (rows.isEmpty()) return 0;
            float[] first = rows.get(0);
            int n = 0;
            while (n < first.length && !Float.isNaN(first[n])) n++;
            return n;
        }

        /**
         * One column, or for column -1 the magnitude of the first three (for GPS, the distance
         * from the first fix).
         */
        public float[] column(int column) {
            if (pending == 0) return column(rows, column);
            List<float[]> all = new ArrayList<>(rows);
            addPending(all);
            return column(all, column);
        }

        /** The same column over the first rows, every one of them, for the spectrum. */
        public float[] headColumn(int column) { return column(head, column); }

        private float[] column(List<float[]> from, int column) {
            float[] out = new float[from.size()];
            for (int i = 0; i < out.length; i++) {
                float[] v = from.get(i);
                if (column >= 0) {
                    out[i] = !Float.isNaN(v[column]) ? v[column] : i > 0 ? out[i - 1] : 0f;
                } else {
                    out[i] = (float) Math.sqrt(strength(v));
                }
            }
            return out;
        }

        public float sampleRateHz() {
            if (count < 2) return 0f;
            long span = lastStamp - firstStamp;
            return span <= 0 ? 0f : (count - 1) * 1e9f / span;
        }
    }

    private final Map<String, Track> tracks = new LinkedHashMap<>();
    private long first = Long.MAX_VALUE, last = Long.MIN_VALUE;
    private final List<Long> markers = new ArrayList<>();
    private double originLat = Double.NaN, originLon = Double.NaN;

    public List<Track> tracks() { return new ArrayList<>(tracks.values()); }
    public Track track(String name) { return tracks.get(name); }
    public int markers() { return markers.size(); }
    public List<Long> markerStamps() { return markers; }
    public long durationSeconds() { return last < first ? 0 : (last - first) / 1_000_000_000L; }

    /** Reads at most {@code maxRows} data rows; malformed lines are skipped. */
    public static RecordingData read(Reader source, int maxPoints) throws IOException {
        RecordingData data = new RecordingData();
        BufferedReader in = new BufferedReader(source);
        in.readLine(); // header, translated per locale
        String line;
        while ((line = in.readLine()) != null) {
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
                data.markers.add(t);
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
            if (GPS.equals(name) && !data.toMetres(f, v)) continue;
            Track track = data.tracks.get(name);
            if (track == null) {
                track = new Track(name, maxPoints);
                data.tracks.put(name, track);
            }
            track.add(t, v);
            data.first = Math.min(data.first, t);
            data.last = Math.max(data.last, t);
        }
        return data;
    }

    /** RFC-4180 field splitting, enough for the quoted sensor names we write. */
    /**
     * Replaces latitude and longitude with metres north and east of the first fix. A float of
     * degrees is only good to about half a metre, so the subtraction happens in double.
     */
    private boolean toMetres(List<String> f, float[] v) {
        if (f.size() < 4) return false;
        double lat, lon;
        try {
            lat = Double.parseDouble(f.get(2));
            lon = Double.parseDouble(f.get(3));
        } catch (NumberFormatException e) {
            return false;
        }
        if (Double.isNaN(originLat)) {
            originLat = lat;
            originLon = lon;
        }
        v[0] = (float) ((lat - originLat) * METRES_PER_DEGREE);
        v[1] = (float) ((lon - originLon) * METRES_PER_DEGREE * Math.cos(Math.toRadians(originLat)));
        return true;
    }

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
