package com.sensolab.devicemonitor;

import android.app.Application;
import android.util.Log;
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

    private static final String TAG = "PhoneLab.System";

    // A4: named constants instead of magic numbers
    private static final long BENCH_INT_ITERATIONS   = 60_000_000L;
    private static final int  BENCH_FLOAT_ITERATIONS = 6_000_000;
    private static final int  BENCH_MEM_BYTES        = 16 * 1024 * 1024;
    private static final long BENCH_CORE_ITERATIONS  = 25_000_000L;
    private static final int  BENCH_MEM_PASSES       = 4;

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

    /** Every phase writes its result here and it is read back, so R8 and ART must do the work. */
    private volatile long sink;

    private void runBenchmark() {
        long t = now();
        long s = 0;
        for (long i = 0; i < BENCH_INT_ITERATIONS; i++) {
            s ^= i * 2654435761L;
            if ((i & 0xFFFFFFL) == 0 && benchCancelled) { postCancelled(); return; }
        }
        sink = s;
        long intT = now() - t;
        bench.postValue(new BenchState(true, str(R.string.bench_phase2), false));

        t = now();
        double d = 0;
        for (int i = 1; i < BENCH_FLOAT_ITERATIONS; i++) {
            d += Math.sqrt(i) * Math.sin(i * 0.001);
            if ((i & 0x7FFFF) == 0 && benchCancelled) { postCancelled(); return; }
        }
        sink += Double.doubleToLongBits(d);
        long floatT = now() - t;
        if (benchCancelled) { postCancelled(); return; }
        bench.postValue(new BenchState(true, str(R.string.bench_phase3), false));

        t = now();
        byte[] buf = new byte[BENCH_MEM_BYTES];
        long chk = 0;
        for (int pass = 0; pass < BENCH_MEM_PASSES; pass++) {
            for (int i = 0; i < buf.length; i++) buf[i] = (byte) (i + pass);
            for (byte b : buf) chk += b;
            if (benchCancelled) { postCancelled(); return; }
        }
        sink += chk;
        long memT = now() - t;
        bench.postValue(new BenchState(true, str(R.string.bench_phase4), false));

        int cores = Runtime.getRuntime().availableProcessors();
        Thread[] threads = new Thread[cores];
        double[] sums = new double[cores];
        t = now();
        for (int c = 0; c < cores; c++) {
            final int core = c;
            threads[c] = new Thread(() -> {
                double x = 0;
                for (long i = 0; i < BENCH_CORE_ITERATIONS; i++) {
                    x += Math.sqrt(i);
                    if ((i & 0x3FFFFFL) == 0 && benchCancelled) return;
                }
                sums[core] = x;
            });
            threads[c].start();
        }
        for (Thread th : threads) {
            try { th.join(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }
        for (double x : sums) sink += Double.doubleToLongBits(x);
        long multiT = now() - t;
        if (benchCancelled) { postCancelled(); return; }
        if (sink == 0) Log.w(TAG, "benchmark accumulator is zero"); // the read that keeps sink alive

        long score = BenchScore.score(intT, floatT, memT, multiT, cores);
        String rating = str(ratingLabel(BenchScore.tier(score)));

        String res = String.format(Locale.US,
                str(R.string.bench_complete_format).replace("\\n", "\n"),
                score, rating, intT, floatT, memT, multiT, cores);

        res += "\n" + storageSpeed();

        AppPrefs.appendBenchHistory(getApplication(), score, rating); // Y2
        bench.postValue(new BenchState(false, res, true));
    }

    private static int ratingLabel(BenchScore.Tier tier) {
        switch (tier) {
            case FLAGSHIP:  return R.string.bench_rating_flagship;
            case HIGH_END:  return R.string.bench_rating_highend;
            case MID_RANGE: return R.string.bench_rating_midrange;
            case BUDGET:    return R.string.bench_rating_budget;
            default:        return R.string.bench_rating_entry;
        }
    }

    /** Write speed only: a read right after writing would be served from RAM, not storage. */
    private String storageSpeed() {
        java.io.File file = new java.io.File(getApplication().getCacheDir(), "bench.tmp");
        byte[] block = new byte[1024 * 1024];
        new java.util.Random(1).nextBytes(block);
        final int blocks = 64;
        try {
            long t = now();
            try (java.io.FileOutputStream out = new java.io.FileOutputStream(file)) {
                for (int i = 0; i < blocks; i++) out.write(block);
                out.getFD().sync();
            }
            long writeMs = Math.max(1, now() - t);
            return getApplication().getString(R.string.bench_storage, blocks * 1000 / writeMs);
        } catch (java.io.IOException e) {
            return "";
        } finally {
            file.delete();
        }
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
    private static long now() { return System.nanoTime() / 1_000_000L; }
}
