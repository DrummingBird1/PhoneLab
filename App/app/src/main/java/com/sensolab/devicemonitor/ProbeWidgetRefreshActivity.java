package com.sensolab.devicemonitor;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import androidx.annotation.NonNull;
import java.util.EnumSet;

/**
 * Nothing to see: being on screen for a moment is what lets the app read a sensor. Takes one
 * reading for the tapped widget and closes.
 */
public class ProbeWidgetRefreshActivity extends Activity implements ProbeHub.Listener {

    private static final long GIVE_UP_MS = 3_000L;

    private final Handler main = new Handler(Looper.getMainLooper());
    private ProbeHub hub;
    private Probe probe;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        probe = ProbeWidgetProvider.probeOf(this,
                getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0));
        if (probe == null) {
            finish();
            return;
        }
        hub = new ProbeHub(this, this);
    }

    @Override protected void onResume() {
        super.onResume();
        if (hub == null) return;
        hub.start(EnumSet.of(probe));
        main.postDelayed(this::finish, GIVE_UP_MS);
    }

    @Override protected void onPause() {
        main.removeCallbacksAndMessages(null);
        if (hub != null) hub.stop();
        super.onPause();
    }

    @Override public void onState(@NonNull Probe p, @NonNull ProbeHub.State state) {}

    @Override public void onReading(@NonNull Probe p, @NonNull SensorReadouts.Readout r) {
        if (p == probe) finish(); // the hub has already stored it for the widget
    }
}
