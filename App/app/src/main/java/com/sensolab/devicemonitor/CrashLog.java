package com.sensolab.devicemonitor;

import android.content.Context;
import android.os.Build;
import androidx.annotation.Nullable;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Keeps the last crash in a private file so the user can attach it to a bug report. It is
 * never sent anywhere; only the user's own share action moves it.
 */
final class CrashLog {
    private CrashLog() {}

    private static final int MAX_BYTES = 32 * 1024;

    private static File file(Context c) { return new File(c.getFilesDir(), "last_crash.txt"); }

    static void install(Context app) {
        Thread.UncaughtExceptionHandler next = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            try (PrintWriter out = new PrintWriter(new FileOutputStream(file(app)), false)) {
                out.println("Senstrument " + BuildConfig.VERSION_NAME + " · " + Build.MANUFACTURER + " "
                        + Build.MODEL + " · Android " + Build.VERSION.RELEASE);
                out.println(new Date() + " · " + thread.getName());
                error.printStackTrace(out);
            } catch (IOException | RuntimeException ignored) {
                // Nothing useful can be done while crashing.
            }
            if (next != null) next.uncaughtException(thread, error);
        });
    }

    @Nullable static String read(Context c) {
        try (RandomAccessFile in = new RandomAccessFile(file(c), "r")) {
            byte[] bytes = new byte[(int) Math.min(in.length(), MAX_BYTES)];
            in.readFully(bytes);
            return new String(bytes, StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }
}
