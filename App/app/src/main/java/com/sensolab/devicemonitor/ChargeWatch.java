package com.sensolab.devicemonitor;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import androidx.core.app.NotificationCompat;
import androidx.work.Constraints;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import java.util.concurrent.TimeUnit;

/**
 * "Tell me when charging reaches X%", also with the app closed. A one-off job waits for the
 * charger, then looks again every few minutes until the level is there; no service, no
 * permanent notification. A charging phone is not in Doze, so the timing holds.
 */
final class ChargeWatch {
    private ChargeWatch() {}

    private static final String WORK = "sensolab_charge_watch";
    private static final String CHANNEL = "sensolab_charge";
    private static final int NOTIFICATION_ID = 2101;
    private static final String KEY_ON = "charge_alert_on";
    private static final String KEY_TARGET = "charge_alert_target";
    private static final String KEY_NOTIFIED = "charge_alert_notified";

    static boolean enabled(Context c) { return AppPrefs.get(c).getBoolean(KEY_ON, false); }

    static int target(Context c) { return AppPrefs.get(c).getInt(KEY_TARGET, 80); }

    static boolean notified(Context c) { return AppPrefs.get(c).getBoolean(KEY_NOTIFIED, false); }

    static void setNotified(Context c, boolean value) {
        AppPrefs.get(c).edit().putBoolean(KEY_NOTIFIED, value).apply();
    }

    static void configure(Context c, boolean on, int target) {
        AppPrefs.get(c).edit().putBoolean(KEY_ON, on).putInt(KEY_TARGET, target)
                .putBoolean(KEY_NOTIFIED, false).apply();
        if (on) schedule(c, 0, false, ExistingWorkPolicy.REPLACE);
        else WorkManager.getInstance(c).cancelUniqueWork(WORK);
    }

    /** Restarts the watch if something stopped it. */
    static void ensure(Context c) {
        if (enabled(c)) schedule(c, 0, false, ExistingWorkPolicy.KEEP);
    }

    static void schedule(Context c, int delayMinutes, boolean onlyWhenCharging, ExistingWorkPolicy policy) {
        OneTimeWorkRequest.Builder request = new OneTimeWorkRequest.Builder(ChargeWatchWorker.class)
                .setInitialDelay(delayMinutes, TimeUnit.MINUTES);
        if (onlyWhenCharging) {
            request.setConstraints(new Constraints.Builder().setRequiresCharging(true).build());
        }
        WorkManager.getInstance(c).enqueueUniqueWork(WORK, policy, request.build());
    }

    static void notifyReached(Context c, int level) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        nm.createNotificationChannel(new NotificationChannel(CHANNEL,
                c.getString(R.string.charge_channel), NotificationManager.IMPORTANCE_HIGH));
        PendingIntent open = PendingIntent.getActivity(c, 3, new Intent(c, BatteryLabActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        try {
            nm.notify(NOTIFICATION_ID, new NotificationCompat.Builder(c, CHANNEL)
                    .setSmallIcon(R.drawable.ic_battery)
                    .setContentTitle(c.getString(R.string.charge_reached_title, level))
                    .setContentText(c.getString(R.string.charge_reached_text))
                    .setContentIntent(open)
                    .setAutoCancel(true)
                    .build());
        } catch (SecurityException ignored) {
            // Notifications were turned off after the alert was set.
        }
    }
}
