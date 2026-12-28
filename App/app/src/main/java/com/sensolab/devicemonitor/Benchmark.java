package com.sensolab.devicemonitor;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Random;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;

/** The measuring itself, shared by the Device screen and the used-phone check. Plain Java. */
final class Benchmark {

    // A4: named constants instead of magic numbers
    private static final long BENCH_INT_ITERATIONS   = 60_000_000L;
    private static final int  BENCH_FLOAT_ITERATIONS = 6_000_000;
    private static final int  BENCH_MEM_BYTES        = 16 * 1024 * 1024;
    private static final long BENCH_CORE_ITERATIONS  = 25_000_000L;
    private static final int  BENCH_MEM_PASSES       = 4;
    private static final int  BENCH_MAX_RUNS         = 8;

    static final class Result {
        final long intMs, floatMs, memMs, multiMs, score;
        final int cores;
        Result(long intMs, long floatMs, long memMs, long multiMs, int cores) {
            this.intMs = intMs;
            this.floatMs = floatMs;
            this.memMs = memMs;
            this.multiMs = multiMs;
            this.cores = cores;
            this.score = BenchScore.score(intMs, floatMs, memMs, multiMs, cores);
        }
    }

    private final BooleanSupplier cancelled;
    /** Every phase writes its result here and it is read back, so R8 and ART must do the work. */
    private volatile long sink;

    Benchmark(BooleanSupplier cancelled) { this.cancelled = cancelled; }

    /**
     * Runs the four phases; {@code starting} gets 2, 3 and 4 as the later ones begin.
     *
     * @return null when cancelled
     */
    Result run(IntConsumer starting) {
        long intT = best(this::intWork);
        if (cancelled.getAsBoolean()) return null;
        starting.accept(2);
        long floatT = best(this::floatWork);
        if (cancelled.getAsBoolean()) return null;
        starting.accept(3);
        byte[] buf = new byte[BENCH_MEM_BYTES];
        long memT = best(() -> memoryWork(buf));
        if (cancelled.getAsBoolean()) return null;
        starting.accept(4);
        int cores = Runtime.getRuntime().availableProcessors();
        long multiT = best(() -> multiCoreWork(cores));
        if (cancelled.getAsBoolean()) return null;
        if (sink == 0) sink = 1; // the read that keeps sink alive
        return new Result(intT, floatT, memT, multiT, cores);
    }

    static int ratingLabel(long score) {
        switch (BenchScore.tier(score)) {
            case FLAGSHIP:  return R.string.bench_rating_flagship;
            case HIGH_END:  return R.string.bench_rating_highend;
            case MID_RANGE: return R.string.bench_rating_midrange;
            case BUDGET:    return R.string.bench_rating_budget;
            default:        return R.string.bench_rating_entry;
        }
    }

    /**
     * Storage write speed in MB/s, or -1. Writing only: a read right after writing would be
     * served from RAM, not storage.
     */
    static long writeMbPerSec(File dir) {
        File file = new File(dir, "bench.tmp");
        byte[] block = new byte[1024 * 1024];
        new Random(1).nextBytes(block);
        final int blocks = 64;
        try {
            long t = now();
            try (FileOutputStream out = new FileOutputStream(file)) {
                for (int i = 0; i < blocks; i++) out.write(block);
                out.getFD().sync();
            }
            return blocks * 1000 / Math.max(1, now() - t);
        } catch (IOException e) {
            return -1;
        } finally {
            file.delete();
        }
    }

    /**
     * The fastest of several runs, in milliseconds. The first runs are slow while ART compiles
     * the loop and the CPU clocks up, so a phase repeats until two runs in a row bring no real
     * gain.
     */
    private long best(java.util.function.LongSupplier work) {
        long best = Long.MAX_VALUE;
        int stale = 0;
        for (int run = 0; run < BENCH_MAX_RUNS && stale < 2 && !cancelled.getAsBoolean(); run++) {
            long t = now();
            sink += work.getAsLong();
            long ms = Math.max(1, now() - t);
            stale = ms < best - best / 20 ? 0 : stale + 1;
            best = Math.min(best, ms);
        }
        return best;
    }

    private long intWork() {
        long s = 0;
        for (long i = 0; i < BENCH_INT_ITERATIONS; i++) {
            s ^= i * 2654435761L;
            if ((i & 0xFFFFFFL) == 0 && cancelled.getAsBoolean()) break;
        }
        return s;
    }

    private long floatWork() {
        double d = 0;
        for (int i = 1; i < BENCH_FLOAT_ITERATIONS; i++) {
            d += Math.sqrt(i) * Math.sin(i * 0.001);
            if ((i & 0x7FFFF) == 0 && cancelled.getAsBoolean()) break;
        }
        return Double.doubleToLongBits(d);
    }

    private long memoryWork(byte[] buf) {
        long sum = 0;
        for (int pass = 0; pass < BENCH_MEM_PASSES && !cancelled.getAsBoolean(); pass++) {
            for (int i = 0; i < buf.length; i++) buf[i] = (byte) (i + pass);
            for (byte b : buf) sum += b;
        }
        return sum;
    }

    private long multiCoreWork(int cores) {
        Thread[] threads = new Thread[cores];
        long[] sums = new long[cores];
        for (int c = 0; c < cores; c++) {
            final int core = c;
            threads[c] = new Thread(() -> sums[core] = coreWork());
            threads[c].start();
        }
        for (Thread th : threads) {
            try { th.join(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }
        long total = 0;
        for (long x : sums) total += x;
        return total;
    }

    private long coreWork() {
        double x = 0;
        for (long i = 0; i < BENCH_CORE_ITERATIONS; i++) {
            x += Math.sqrt(i);
            if ((i & 0x3FFFFFL) == 0 && cancelled.getAsBoolean()) break;
        }
        return Double.doubleToLongBits(x);
    }

    private static long now() { return System.nanoTime() / 1_000_000L; }
}
