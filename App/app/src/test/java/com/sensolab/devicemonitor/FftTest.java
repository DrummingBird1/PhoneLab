package com.sensolab.devicemonitor;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class FftTest {
    @Test public void findsTheBinAndAmplitudeOfASine() {
        float[] s = new float[256];
        for (int i = 0; i < s.length; i++) s[i] = (float) (3 + 0.5 * Math.sin(2 * Math.PI * 16 * i / 256.0));
        float[] m = Fft.magnitudes(s, 256);
        assertEquals(128, m.length);
        assertEquals(16, Fft.peakBin(m));
        assertEquals(0.5f, m[16], 0.01f);
    }
}
