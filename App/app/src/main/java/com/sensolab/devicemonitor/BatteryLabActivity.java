package com.sensolab.devicemonitor;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.sensolab.devicemonitor.databinding.ActivityBatteryLabBinding;
import java.util.List;
import java.util.Locale;

/** Live charge/discharge rate, what changed since the screen opened, and the past week. */
public class BatteryLabActivity extends AppCompatActivity {

    private ActivityBatteryLabBinding binding;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Poller poller = new Poller(handler, 1000L, this::tick);
    private long startMs, lastMs;
    private int startLevel = -1;
    private double milliampHours;
    private int counterAtPauseMah = -1;

    @Override protected void onCreate(@Nullable Bundle s) {
        super.onCreate(s);
        binding = ActivityBatteryLabBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Screens.edgeToEdge(this, binding.root);
        binding.toolbar.setTitle(R.string.battery_lab);
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        showWeek();
    }

    @Override protected void onResume() {
        super.onResume();
        lastMs = SystemClock.elapsedRealtime();
        if (startLevel < 0) {
            startMs = lastMs;
        } else {
            // What flowed while the screen was away, as far as the fuel gauge tells.
            int counter = BatteryInfo.read(this).chargeCounterMah;
            if (counter > 0 && counterAtPauseMah > 0) milliampHours += Math.abs(counter - counterAtPauseMah);
        }
        poller.start();
    }

    @Override protected void onPause() {
        poller.stop();
        counterAtPauseMah = BatteryInfo.read(this).chargeCounterMah;
        super.onPause();
    }

    private void tick() {
        BatteryInfo b = BatteryInfo.read(this);
        long now = SystemClock.elapsedRealtime();
        if (startLevel < 0) startLevel = b.levelPct;
        float current = Float.isNaN(b.currentMa) ? 0f : Math.abs(b.currentMa);
        milliampHours += current * (now - lastMs) / 3_600_000.0;
        lastMs = now;
        float watts = b.powerW();
        binding.tvNow.setText(Float.isNaN(watts) ? "--" : String.format(Locale.US, "%.2f W", watts));
        binding.tvDetail.setText(String.format(Locale.US, "%s · %d%% · \u2066%.0f mA\u2069 · \u2066%.2f V\u2069 · \u2066%.1f°C\u2069",
                getString(b.statusLabel()), b.levelPct, current, b.voltageMv / 1000f, b.tempC));
        binding.tvSession.setText(getString(R.string.battery_session,
                Formatters.duration((now - startMs) / 1000), b.levelPct - startLevel, milliampHours));
    }

    private void showWeek() {
        List<BatteryHistory.Sample> rows = BatteryHistory.load(this);
        float[] levels = new float[rows.size()];
        for (int i = 0; i < levels.length; i++) levels[i] = rows.get(i).level;
        binding.tvWeekTitle.setText(R.string.battery_week);
        binding.graphWeek.setData(levels);
        float drain = BatteryHistory.drainPerHour(rows);
        if (!AppPrefs.isBatteryHistoryEnabled(this)) binding.tvDrain.setText(R.string.hw_batt_history_off);
        else if (Float.isNaN(drain) || drain < 0.2f) binding.tvDrain.setText(R.string.battery_drain_unknown);
        else binding.tvDrain.setText(getString(R.string.battery_drain, drain, 100f / Math.max(drain, 0.1f)));
    }
}
