package com.sensolab.devicemonitor;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import java.util.Locale;

/** Battery level and temperature; refreshed by the same periodic check as the CPU widget. */
public class BatteryWidgetProvider extends AppWidgetProvider {

    @Override public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) {
        for (int id : ids) update(ctx, mgr, id);
        ThermalCheckWorker.reschedule(ctx);
    }

    @Override public void onDeleted(Context ctx, int[] ids) {
        ThermalCheckWorker.reschedule(ctx);
    }

    static int[] ids(Context ctx) {
        return AppWidgetManager.getInstance(ctx)
                .getAppWidgetIds(new ComponentName(ctx, BatteryWidgetProvider.class));
    }

    static void updateAll(Context ctx) {
        for (int id : ids(ctx)) update(ctx, AppWidgetManager.getInstance(ctx), id);
    }

    private static void update(Context ctx, AppWidgetManager mgr, int id) {
        BatteryInfo b = BatteryInfo.read(ctx);
        RemoteViews views = new RemoteViews(ctx.getPackageName(), R.layout.widget_battery);
        String text = b.levelPct < 0 ? "--" : b.levelPct + "%";
        if (!Float.isNaN(b.tempC)) {
            text += String.format(Locale.US, " · %.0f%s", AppPrefs.temp(b.tempC, ctx), AppPrefs.tempUnit(ctx));
        }
        views.setTextViewText(R.id.widget_temp_value, text);
        views.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(ctx, 1,
                new Intent(ctx, MainActivity.class).putExtra(MainActivity.EXTRA_SCREEN, MainActivity.SCREEN_MONITOR),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        mgr.updateAppWidget(id, views);
    }
}
