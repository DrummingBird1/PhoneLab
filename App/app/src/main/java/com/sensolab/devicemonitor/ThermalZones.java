package com.sensolab.devicemonitor;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Reads a device's thermal zones directly from /sys/class/thermal/thermal_zone*, matching
 * by keyword against each zone's "type" file. OEMs name zones differently ("soc_thermal",
 * "mtktscpu", "tsens_tz_sensor0", ...) — when a zone reports N/A on a specific device, the
 * fix is almost always adding another keyword to the right call, not changing this logic.
 *
 * Extracted out of SystemFragment so it can also be reused by the background thermal-check
 * worker and the Quick Settings Tile / widget, none of which should duplicate this matching.
 */
public final class ThermalZones {
    private ThermalZones() {}

    /**
     * Average temperature (°C) across all thermal zones whose "type" file contains any of
     * the given keywords (case-insensitive substring match). Returns -1 if no matching zone
     * is found or /sys/class/thermal is unavailable.
     */
    public static float zone(String... keywords) {
        List<Float> hits = new ArrayList<>();
        for (Zone z : zones()) {
            if (!typeMatches(z.type, keywords)) continue;
            try {
                float c = normalize(Float.parseFloat(readLine(z.temp).trim()));
                if (isPlausible(c)) hits.add(c);
            } catch (Exception ignored) {}
        }
        if (hits.isEmpty()) return -1;
        float sum = 0;
        for (float f : hits) sum += f;
        return sum / hits.size();
    }

    private static final class Zone {
        final String type;
        final File temp;
        Zone(String type, File temp) { this.type = type; this.temp = temp; }
    }

    private static volatile List<Zone> cached;

    /** Zone names don't change while the device is up, so list and read them once. */
    private static List<Zone> zones() {
        List<Zone> known = cached;
        if (known != null) return known;
        List<Zone> found = new ArrayList<>();
        File[] files = new File("/sys/class/thermal").listFiles();
        if (files != null) {
            for (File f : files) {
                if (!f.getName().startsWith("thermal_zone")) continue;
                try {
                    found.add(new Zone(readLine(new File(f, "type")), new File(f, "temp")));
                } catch (Exception ignored) {}
            }
        }
        cached = found;
        return found;
    }

    /** CPU-zone keyword list, shared by the System tab's live poll, the background thermal
     *  worker, and the Quick Settings Tile / widget. */
    public static float cpu() {
        return zone("cpu", "cpu0", "soc_thermal", "mtktscpu", "cpu_thermal", "tsens_tz_sensor0", "cpu_0");
    }

    public static float gpu() {
        return zone("gpu", "gpu0", "mtktsgpu", "gpu_thermal", "tsens_tz_sensor10", "kgsl_therm");
    }

    /** Device surface ("skin") temperature — what the user actually feels in the hand. */
    public static float skin() {
        return zone("skin", "skin_therm", "quiet_therm", "back_therm", "bd_therm", "xo_therm");
    }

    public static float modem()   { return zone("mdm", "modem", "pa", "lte_pa", "5g_pa", "mmw_pa", "nr_pa"); }
    public static float wifi()    { return zone("wifi", "wlan", "wlan_therm", "bt_therm", "wcn", "wcnss"); }
    public static float charger() { return zone("charger", "chg", "usb", "usb_therm", "bms", "bq_bms"); }
    public static float npu()     { return zone("npu", "apu", "ipa", "nsp", "cdsp", "hexagon", "adsp"); }

    // ── Pure logic (no file I/O) — kept separate so it's unit-testable without a real
    //    /sys/class/thermal, same rationale as AppPrefs's Context-free converters. ──

    /** Case-insensitive substring match of any keyword against a zone's "type" file content. */
    static boolean typeMatches(String type, String... keywords) {
        String lower = type.toLowerCase(Locale.US);
        for (String k : keywords) {
            if (lower.contains(k.toLowerCase(Locale.US))) return true;
        }
        return false;
    }

    /** Some OEMs report milli-degrees (e.g. 45000 = 45.0°C) instead of whole degrees. */
    static float normalize(float raw) {
        return raw > 1000 ? raw / 1000f : raw;
    }

    /** Reject obviously-bogus readings (0 = unread sysfs node, 200+ = implausible for a phone). */
    static boolean isPlausible(float celsius) {
        return celsius > 0 && celsius < 200;
    }

    private static String readLine(File f) throws IOException {
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String s = br.readLine();
            return s != null ? s.trim() : "";
        }
    }
}
