package com.sensolab.devicemonitor;

/**
 * Fixed-size history of one measured value with running statistics. Plain Java so it is
 * unit-testable. Main thread only.
 */
public final class Series {
    private final float[] ring;
    private int next, size;
    private float min = Float.NaN, max = Float.NaN;
    private double sum;
    private long count;

    public Series(int capacity) { ring = new float[capacity]; }

    public void add(float v) {
        if (Float.isNaN(v) || Float.isInfinite(v)) return;
        ring[next] = v;
        next = (next + 1) % ring.length;
        if (size < ring.length) size++;
        // Statistics cover everything since the last reset, not only what is still on screen.
        if (count == 0 || v < min) min = v;
        if (count == 0 || v > max) max = v;
        sum += v;
        count++;
    }

    public void reset() {
        next = 0;
        size = 0;
        count = 0;
        sum = 0;
        min = max = Float.NaN;
    }

    /** Oldest first. */
    public float[] values() {
        float[] out = new float[size];
        int start = (next - size + ring.length) % ring.length;
        for (int i = 0; i < size; i++) out[i] = ring[(start + i) % ring.length];
        return out;
    }

    public int size() { return size; }
    public long count() { return count; }
    public float min() { return min; }
    public float max() { return max; }
    public float average() { return count == 0 ? Float.NaN : (float) (sum / count); }
}
