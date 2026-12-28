package com.sensolab.devicemonitor;

import androidx.annotation.StringRes;

/** Shared wording for probe states and readout detail lines. */
final class ProbeText {
    private ProbeText() {}

    @StringRes static int of(ProbeHub.State state) {
        switch (state) {
            case NEEDS_PERMISSION: return R.string.status_tap_to_grant;
            case UNAVAILABLE: return R.string.status_not_available;
            case LOCATION_OFF: return R.string.status_gps_disabled;
            default: return R.string.status_waiting;
        }
    }

    static String detail(SensorReadouts.Readout r) {
        if (r.caption == null || r.caption.equals(r.detail)) return r.detail == null ? "" : r.detail;
        if (r.detail == null) return r.caption;
        return r.detail + "\n" + r.caption;
    }
}
