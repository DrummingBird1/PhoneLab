package com.sensolab.devicemonitor;

import static org.junit.Assert.assertEquals;

import android.content.Context;
import android.content.Intent;
import androidx.lifecycle.Lifecycle;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Test;
import org.junit.runner.RunWith;

/** Opens every screen: catches undeclared activities and crashes that unit tests and lint miss. */
@RunWith(AndroidJUnit4.class)
public class ScreensTest {
    private final Context context = ApplicationProvider.getApplicationContext();

    private void opens(Intent intent) {
        try (ActivityScenario<?> scenario = ActivityScenario.launch(intent)) {
            assertEquals(Lifecycle.State.RESUMED, scenario.getState());
            scenario.recreate(); // the same screen must survive a rotation
            assertEquals(Lifecycle.State.RESUMED, scenario.getState());
        }
    }

    @Test public void everyMainScreen() {
        AppPrefs.get(context).edit().putBoolean("welcomed_2", true).commit();
        for (String screen : new String[]{MainActivity.SCREEN_MEASURE, MainActivity.SCREEN_CHECK,
                MainActivity.SCREEN_RECORD, MainActivity.SCREEN_MONITOR, MainActivity.SCREEN_DEVICE}) {
            opens(new Intent(context, MainActivity.class).putExtra(MainActivity.EXTRA_SCREEN, screen));
        }
    }

    @Test public void everyOtherScreen() {
        opens(new Intent(context, BatteryLabActivity.class));
        opens(new Intent(context, StressActivity.class));
        opens(new Intent(context, DeviceDetailsActivity.class));
        opens(ProbeActivity.intent(context, Probe.ACCELEROMETER));
        for (PanelActivity.Panel panel : PanelActivity.Panel.values()) {
            opens(PanelActivity.intent(context, panel));
        }
    }
}
