package com.sensolab.devicemonitor;

/** The arithmetic behind {@link GraphView}. */
final class GraphMath {
    private GraphMath() {}

    /** Decimals for five axis labels across this range, enough that no two read the same. */
    static int labelDecimals(float range) {
        double step = range / 4.0;
        if (step <= 0) return 2;
        return (int) Math.max(0, Math.min(4, Math.ceil(-Math.log10(step)) + 1));
    }

    /**
     * Indices to draw when there are more points than the screen can show: the lowest and the
     * highest of every bucket, in their order, so a spike is never skipped.
     */
    static int[] thin(float[] v, int maxPoints) {
        if (v.length <= Math.max(maxPoints, 2)) {
            int[] all = new int[v.length];
            for (int i = 0; i < all.length; i++) all[i] = i;
            return all;
        }
        int buckets = Math.max(1, maxPoints / 2);
        int[] out = new int[buckets * 2];
        int n = 0;
        for (int b = 0; b < buckets; b++) {
            int from = (int) ((long) b * v.length / buckets);
            int to = (int) ((long) (b + 1) * v.length / buckets);
            int low = from, high = from;
            for (int i = from + 1; i < to; i++) {
                if (v[i] < v[low]) low = i;
                if (v[i] > v[high]) high = i;
            }
            out[n++] = Math.min(low, high);
            if (low != high) out[n++] = Math.max(low, high);
        }
        return java.util.Arrays.copyOf(out, n);
    }
}
