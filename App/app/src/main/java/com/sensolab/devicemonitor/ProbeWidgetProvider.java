package com.sensolab.devicemonitor;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.SystemClock;
import android.text.format.DateFormat;
import android.widget.RemoteViews;
import java.util.Date;
import java.util.EnumMap;
import java.util.Map;

/**
 * Home-screen widget for one sensor the user picks. Android gives background apps no sensor
 * events, so it shows the last value the app read and when: a tap reads again through a
 * see-through activity, and any screen that reads the sensor updates it too.
 */
public class ProbeWidgetProvider extends AppWidgetProvider {

    private static final String PREFS = "phonelab_probe_widgets";
    private static final long MIN_UPDATE_MS = 5_000L;
    private static final Map<Probe, Long> LAST_UPDATE = new EnumMap<>(Probe.class);

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** Sensors a widget can offer: present, free of permissions, and with a value to show. */
    static boolean offers(Context c, Probe p) {
        return p.permission() == null && !p.isTrigger()
                && (p.sensorType != Probe.VIRTUAL || p == Probe.BARO_ALTITUDE)
                && ProbeHub.isPresent(c, p);
    }

    static void assign(Context c, int widgetId, Probe p) {
        prefs(c).edit().putString("w_" + widgetId, p.key).apply();
        LAST_UPDATE.remove(p); // a reading a moment ago must not swallow this widget's first one
        update(c, AppWidgetManager.getInstance(c), widgetId);
    }

    static Probe probeOf(Context c, int widgetId) {
        return Probe.byKey(prefs(c).getString("w_" + widgetId, null));
    }

    private static int[] ids(Context c) {
        return AppWidgetManager.getInstance(c)
                .getAppWidgetIds(new ComponentName(c, ProbeWidgetProvider.class));
    }

    /** Called for every reading the app takes; cheap unless a widget shows that sensor. */
    static void record(Context c, Probe p, SensorReadouts.Readout r) {
        SharedPreferences sp = prefs(c);
        if (sp.getAll().isEmpty()) return;
        long now = SystemClock.elapsedRealtime();
        Long last = LAST_UPDATE.get(p);
        if (last != null && now - last < MIN_UPDATE_MS) return;
        LAST_UPDATE.put(p, now);
        boolean shown = false;
        for (Object value : sp.getAll().values()) shown |= p.key.equals(value);
        if (!shown) return;
        sp.edit().putString("v_" + p.key, r.unit == null ? r.value : r.value + " " + r.unit)
                .putLong("t_" + p.key, System.currentTimeMillis())
                .apply();
        AppWidgetManager mgr = AppWidgetManager.getInstance(c);
        for (int id : ids(c)) if (probeOf(c, id) == p) update(c, mgr, id);
    }

    @Override public void onUpdate(Context c, AppWidgetManager mgr, int[] ids) {
        for (int id : ids) update(c, mgr, id);
    }

    @Override public void onDeleted(Context c, int[] ids) {
        SharedPreferences.Editor edit = prefs(c).edit();
        for (int id : ids) edit.remove("w_" + id);
        edit.apply();
    }

    private static void update(Context c, AppWidgetManager mgr, int id) {
        Probe p = probeOf(c, id);
        if (p == null) return;
        SharedPreferences sp = prefs(c);
        RemoteViews views = new RemoteViews(c.getPackageName(), R.layout.widget_probe);
        views.setTextViewText(R.id.widget_probe_title, c.getString(p.title));
        views.setTextViewText(R.id.widget_probe_value,
                sp.getString("v_" + p.key, c.getString(R.string.value_placeholder)));
        long at = sp.getLong("t_" + p.key, 0L);
        views.setTextViewText(R.id.widget_probe_time, at == 0 ? c.getString(R.string.widget_probe_tap)
                : DateFormat.getTimeFormat(c).format(new Date(at)));

        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        Intent read = new Intent(c, ProbeWidgetRefreshActivity.class)
                .setData(Uri.parse("senstrument://widget/" + id))
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        views.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(c, id, read, flags));
        Intent open = ProbeActivity.intent(c, p)
                .setData(Uri.parse("senstrument://probe/" + p.key))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        views.setOnClickPendingIntent(R.id.widget_probe_title, PendingIntent.getActivity(c, id, open, flags));
        mgr.updateAppWidget(id, views);
    }
}
