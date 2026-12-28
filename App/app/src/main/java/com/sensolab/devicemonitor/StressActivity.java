package com.sensolab.devicemonitor;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.WindowManager;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import com.sensolab.devicemonitor.databinding.ActivityStressBinding;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Loads every core and shows whether the phone slows down as it heats up. Stops by itself
 * after {@link StressRules#DURATION_S} seconds, at the temperature limit, or when left.
 */
public class StressActivity extends AppCompatActivity {

    private ActivityStressBinding binding;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final AtomicLong work = new AtomicLong();
    private AtomicBoolean running = new AtomicBoolean();
    private final Series speed = new Series(StressRules.DURATION_S);
    private final Series temperature = new Series(StressRules.DURATION_S);
    private long lastWork;
    private int seconds;

    @Override protected void onCreate(@Nullable Bundle s) {
        super.onCreate(s);
        binding = ActivityStressBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Screens.edgeToEdge(this, binding.root);
        binding.toolbar.setTitle(R.string.stress_test);
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.tvIntro.setText(getString(R.string.stress_intro, StressRules.DURATION_S / 60,
                (int) StressRules.BATTERY_LIMIT_C, (int) StressRules.CPU_LIMIT_C));
        binding.tvSpeedTitle.setText(R.string.stress_speed);
        binding.tvTempTitle.setText(R.string.stress_temperature);
        binding.btnStress.setOnClickListener(v -> {
            if (running.get()) stop(R.string.stress_stopped);
            else start();
        });
    }

    @Override protected void onPause() {
        if (running.get()) stop(R.string.stress_stopped);
        super.onPause();
    }

    private void start() {
        BatteryInfo b = BatteryInfo.read(this);
        if (StressRules.tooHot(b.tempC, ThermalZones.cpu())) {
            binding.tvDetail.setText(R.string.stress_already_hot);
            return;
        }
        speed.reset();
        temperature.reset();
        work.set(0);
        lastWork = 0;
        seconds = 0;
        running = new AtomicBoolean(true);
        AtomicBoolean mine = running;
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        for (int i = 0; i < Runtime.getRuntime().availableProcessors(); i++) {
            Thread t = new Thread(() -> {
                double x = 1;
                while (mine.get()) {
                    for (int k = 1; k < 100_000; k++) x += Math.sqrt(k + x % 7);
                    if (x > 0) work.incrementAndGet();
                }
            }, "Stress-" + i);
            t.setPriority(Thread.NORM_PRIORITY - 1); // the screen must stay responsive
            t.start();
        }
        binding.btnStress.setText(R.string.stress_stop);
        handler.postDelayed(tick, 1000);
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!running.get()) return;
            seconds++;
            long total = work.get();
            float perSecond = total - lastWork;
            lastWork = total;
            BatteryInfo b = BatteryInfo.read(StressActivity.this);
            float cpu = ThermalZones.cpu();
            speed.add(perSecond);
            temperature.add(cpu > 0 ? cpu : b.tempC);
            binding.tvValue.setText(Formatters.duration(seconds));
            binding.tvDetail.setText(String.format(Locale.US, "%s %.1f°C%s",
                    getString(R.string.temp_battery), b.tempC,
                    cpu > 0 ? String.format(Locale.US, " · CPU %.0f°C", cpu) : ""));
            binding.graphSpeed.setData(speed.values());
            binding.graphTemp.setData(temperature.values());
            if (StressRules.tooHot(b.tempC, cpu)) stop(R.string.stress_too_hot);
            else if (seconds >= StressRules.DURATION_S) stop(R.string.stress_done);
            else handler.postDelayed(this, 1000);
        }
    };

    private void stop(@StringRes int reason) {
        running.set(false);
        handler.removeCallbacks(tick);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        binding.btnStress.setText(R.string.stress_start);
        int sustained = StressRules.sustained(speed.values());
        String result = getString(reason);
        if (sustained >= 0) result += "\n" + getString(R.string.stress_sustained, sustained);
        binding.tvDetail.setText(result);
    }
}
