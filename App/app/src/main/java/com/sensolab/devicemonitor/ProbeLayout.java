package com.sensolab.devicemonitor;

import java.util.ArrayList;
import java.util.List;

/** The user's card order, as plain list logic so it can be unit-tested. */
public final class ProbeLayout {
    private ProbeLayout() {}

    /** Saved keys first (unknown ones dropped), then anything new in its default place. */
    public static List<String> order(List<String> defaults, String saved) {
        List<String> out = new ArrayList<>();
        if (saved != null) {
            for (String k : saved.split(",")) {
                if (defaults.contains(k) && !out.contains(k)) out.add(k);
            }
        }
        for (String k : defaults) if (!out.contains(k)) out.add(k);
        return out;
    }

    /** Moves {@code key} by {@code delta} places, staying inside the list. */
    public static List<String> move(List<String> keys, String key, int delta) {
        List<String> out = new ArrayList<>(keys);
        int from = out.indexOf(key);
        if (from < 0) return out;
        int to = Math.max(0, Math.min(out.size() - 1, from + delta));
        out.remove(from);
        out.add(to, key);
        return out;
    }
}
