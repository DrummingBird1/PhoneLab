package com.sensolab.devicemonitor;

import androidx.annotation.StringRes;

/** A named selection of checks, run one after the other. */
public enum DiagTrack {
    QUICK(R.string.diag_track_quick, DiagTest.TOUCH, DiagTest.DISPLAY, DiagTest.SPEAKER,
            DiagTest.MICROPHONE, DiagTest.VIBRATION, DiagTest.BUTTONS, DiagTest.BATTERY),
    FULL(R.string.diag_track_full, DiagTest.values()),
    BUYING(R.string.diag_track_buying, DiagTest.BATTERY, DiagTest.DISPLAY, DiagTest.TOUCH,
            DiagTest.MULTITOUCH, DiagTest.CAMERA, DiagTest.SPEAKER, DiagTest.EARPIECE,
            DiagTest.MICROPHONE, DiagTest.BUTTONS, DiagTest.CHARGING, DiagTest.BIOMETRIC,
            DiagTest.PROXIMITY, DiagTest.SENSORS, DiagTest.GPS);

    @StringRes public final int title;
    private final DiagTest[] tests;

    DiagTrack(int title, DiagTest... tests) {
        this.title = title;
        this.tests = tests;
    }

    public int size() { return tests.length; }
    public DiagTest get(int i) { return tests[i]; }
}
