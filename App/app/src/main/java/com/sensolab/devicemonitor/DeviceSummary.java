package com.sensolab.devicemonitor;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.text.format.Formatter;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;
import java.util.function.BooleanSupplier;

/** The facts a buyer asks about, measured once and put in the used-phone report. */
final class DeviceSummary {
    private DeviceSummary() {}

    /** Takes the better part of a minute: it includes the benchmark. Null when cancelled. */
    @WorkerThread @Nullable
    @SuppressWarnings("deprecation") // getRealMetrics is the API that exists down to minSdk
    static String measure(Context c, BooleanSupplier cancelled) {
        Benchmark.Result bench = new Benchmark(cancelled).run(phase -> {});
        if (bench == null) return null;
        StringBuilder sb = new StringBuilder();

        ActivityManager.MemoryInfo memory = new ActivityManager.MemoryInfo();
        ((ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(memory);
        line(sb, c.getString(R.string.summary_memory), Formatter.formatShortFileSize(c, memory.totalMem));

        StatFs data = new StatFs(Environment.getDataDirectory().getPath());
        line(sb, c.getString(R.string.summary_storage), c.getString(R.string.summary_storage_value,
                Formatter.formatShortFileSize(c, data.getTotalBytes()),
                Formatter.formatShortFileSize(c, data.getAvailableBytes())));

        DisplayMetrics screen = new DisplayMetrics();
        ((WindowManager) c.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRealMetrics(screen);
        line(sb, c.getString(R.string.summary_screen), screen.widthPixels + " × " + screen.heightPixels);

        line(sb, c.getString(R.string.summary_security_patch), Build.VERSION.SECURITY_PATCH);
        line(sb, c.getString(R.string.summary_battery),
                DiagnosticsReport.batteryNote(c, BatteryInfo.read(c)));
        line(sb, c.getString(R.string.summary_benchmark),
                bench.score + " · " + c.getString(Benchmark.ratingLabel(bench.score)));
        long speed = Benchmark.writeMbPerSec(c.getCacheDir());
        if (speed >= 0) line(sb, c.getString(R.string.summary_write_speed), speed + " MB/s");
        return sb.toString().trim();
    }

    private static void line(StringBuilder sb, String label, String value) {
        sb.append(label).append(": ").append(value).append('\n');
    }
}
