package com.sensolab.devicemonitor;

import android.content.Context;
import android.os.Environment;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** The CSV files the recorder has saved. */
final class Recordings {
    private Recordings() {}

    static File dir(Context c) {
        File dir = c.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
        return dir != null ? dir : new File(c.getCacheDir(), "PhoneLab_exports");
    }

    /** Newest first. */
    static List<File> list(Context c) {
        File[] files = dir(c).listFiles((d, name) -> name.endsWith(".csv"));
        List<File> out = new ArrayList<>(files == null ? Collections.emptyList() : Arrays.asList(files));
        out.sort((a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        return out;
    }

    /** A safe file name from what the user typed, or null if nothing usable is left. */
    static String cleanName(String typed) {
        String s = typed == null ? "" : typed.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "").trim();
        s = s.replaceAll("\\.{2,}", ".");
        while (s.startsWith(".")) s = s.substring(1);
        if (s.length() > 80) s = s.substring(0, 80);
        while (s.endsWith(".")) s = s.substring(0, s.length() - 1); // no "walk..csv"
        if (s.isEmpty()) return null;
        return s.toLowerCase(java.util.Locale.US).endsWith(".csv") ? s : s + ".csv";
    }
}
