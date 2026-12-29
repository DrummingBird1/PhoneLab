package com.sensolab.devicemonitor;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import java.util.Locale;
import java.util.concurrent.ExecutorService;

/**
 * System-tab state that must survive rotation / theme changes: the benchmark (previously
 * cancelled whenever the Fragment's view was destroyed) and the CPU-temperature history
 * behind the trend sparkline.
 */
public class SystemViewModel extends AndroidViewModel {

    /** Snapshot of the benchmark for the UI. */
    public static final class BenchState {
        public final boolean running;
        public final String text;
        /** True only for the state carrying a completed result (refresh history views). */
        public final boolean justFinished;
        BenchState(boolean running, String text, boolean justFinished) {
            this.running = running; this.text = text; this.justFinished = justFinished;
        }
    }

    private final MutableLiveData<BenchState> bench = new MutableLiveData<>();
    private ExecutorService executor;
    private volatile boolean benchCancelled = false;

    // Batch 7: CPU-temp ring buffer (the live card only shows the instantaneous value).
    private static final int CPU_HISTORY_SIZE = 30;
    private final float[] cpuTempHistory = new float[CPU_HISTORY_SIZE];
    private int cpuHistoryCount = 0, cpuHistoryIndex = 0;

    public SystemViewModel(@NonNull Application app) { super(app); }

    public LiveData<BenchState> bench() { return bench; }

    public boolean isBenchRunning() {
        BenchState s = bench.getValue();
        return s != null && s.running;
    }

    /** Starts the 4-phase benchmark, or cancels it if one is already running (U5). */
    public void toggleBenchmark() {
        if (isBenchRunning()) {
            benchCancelled = true;
            return;
        }
        benchCancelled = false;
        if (executor != null) executor.shutdown();
        executor = NamedThreads.singleThread("Bench"); // Z1
        bench.setValue(new BenchState(true, str(R.string.bench_phase1), false));
        executor.execute(this::runBenchmark);
    }

    private void runBenchmark() {
        Benchmark.Result r = new Benchmark(() -> benchCancelled).run(phase -> bench.postValue(
                new BenchState(true, str(phase == 2 ? R.string.bench_phase2
                        : phase == 3 ? R.string.bench_phase3 : R.string.bench_phase4), false)));
        if (r == null) { postCancelled(); return; }
        String rating = str(Benchmark.ratingLabel(r.score));
        String res = String.format(Locale.US,
                str(R.string.bench_complete_format).replace("\\n", "\n"),
                r.score, rating, r.intMs, r.floatMs, r.memMs, r.multiMs, r.cores);
        long speed = Benchmark.writeMbPerSec(getApplication().getCacheDir());
        if (speed >= 0) res += "\n" + getApplication().getString(R.string.bench_storage, speed);
        res += "\n" + str(R.string.bench_note);
        AppPrefs.appendBenchHistory(getApplication(), r.score, rating); // Y2
        bench.postValue(new BenchState(false, res, true));
    }

    private void postCancelled() {
        bench.postValue(new BenchState(false, str(R.string.bench_cancelled), false));
    }

    // ── CPU temperature history ───────────────────────────────────────────

    /** Invalid (<=0) readings are skipped rather than plotted as a spurious zero. */
    public void pushCpuTemp(float celsius) {
        if (celsius <= 0) return;
        cpuTempHistory[cpuHistoryIndex] = celsius;
        cpuHistoryIndex = (cpuHistoryIndex + 1) % CPU_HISTORY_SIZE;
        if (cpuHistoryCount < CPU_HISTORY_SIZE) cpuHistoryCount++;
    }

    /** Oldest-first copy for the sparkline (left → right). */
    public float[] cpuHistory() {
        float[] out = new float[cpuHistoryCount];
        int start = (cpuHistoryCount < CPU_HISTORY_SIZE) ? 0 : cpuHistoryIndex;
        for (int i = 0; i < cpuHistoryCount; i++) out[i] = cpuTempHistory[(start + i) % CPU_HISTORY_SIZE];
        return out;
    }

    @Override protected void onCleared() {
        benchCancelled = true;
        if (executor != null) executor.shutdownNow();
    }

    private String str(int res) { return getApplication().getString(res); }
}
