package com.sensolab.devicemonitor;

import androidx.annotation.Nullable;

/**
 * Scale and colour bands of a probe's dial in the gauge view. Values are on the scale of
 * {@link SensorReadouts.Readout#gauge}; NaN bands mean the dial keeps one colour.
 */
final class GaugeRange {
    final float min, max, warn, hot;

    private GaugeRange(float min, float max) { this(min, max, Float.NaN, Float.NaN); }

    private GaugeRange(float min, float max, float warn, float hot) {
        this.min = min;
        this.max = max;
        this.warn = warn;
        this.hot = hot;
    }

    /** Null for values that say nothing on a dial (triggers, raw uncalibrated readings). */
    @Nullable static GaugeRange of(Probe p) {
        switch (p) {
            case ACCELEROMETER: return new GaugeRange(0, 5, 2.5f, 4);       // g
            case LINEAR_ACCEL:  return new GaugeRange(0, 10);
            case GRAVITY:       return new GaugeRange(0, 90);               // tilt
            case GYROSCOPE:     return new GaugeRange(0, 360);
            case MAGNETOMETER:  return new GaugeRange(0, 200);
            case ROTATION:
            case GAME_ROTATION:
            case GEOMAG_ROTATION: return new GaugeRange(0, 360);
            case PROXIMITY:     return new GaugeRange(0, 1);
            case LIGHT:         return new GaugeRange(0, 5);                // log10 lux
            case PRESSURE:      return new GaugeRange(950, 1050);
            case HUMIDITY:      return new GaugeRange(0, 100);
            case AMBIENT_TEMP:  return new GaugeRange(-10, 45, 30, 38);
            case SOUND:         return new GaugeRange(30, 120, 70, 85);
            case SPEED:         return new GaugeRange(0, 160);
            case STEP_COUNTER:
            case STEP_DETECTOR: return new GaugeRange(0, 10_000);
            case HEART_RATE:    return new GaugeRange(40, 200, 100, 140);
            case HINGE:         return new GaugeRange(0, 180);
            default:            return null;
        }
    }
}
