package com.sensolab.devicemonitor;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Binder;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.PowerManager;
import android.os.IBinder;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;
import androidx.core.content.ContextCompat;

import java.io.File;
import java.io.IOException;

/**
 * Foreground service that owns CSV sensor recording end-to-end, independent of
 * SensorsFragment's lifecycle — recording now continues correctly whether the Sensors
 * tab is visible, another tab is open, or the app is fully backgrounded. Replaces the
 * old behaviour where leaving the Sensors tab silently stopped an active recording.
 *
 * <p>v1 scope: independently registers the "core" continuous motion/environmental
 * sensors plus GPS. It does NOT register the one-shot trigger sensors (Stationary /
 * Motion / Significant-Motion Detect) or the permission-gated ones (Heart Rate, Step
 * Detector/Counter) — duplicating {@link SensorsFragment}'s full 23-sensor registration
 * here was judged out of scope alongside the deferred SensorsFragment split. Trigger
 * events are instead forwarded into an active recording by SensorsFragment itself via
 * {@link #appendTrigger} whenever it happens to be bound — so those specific events are
 * only captured while the Sensors tab is visible, a natural and honest limitation
 * rather than a silent gap.
 */
public class CsvRecordingService extends Service implements SensorEventListener, LocationListener {

    private static final String CHANNEL_ID = "sensolab_recording";
    private static final int NOTIFICATION_ID = 2001;
    private static final String ACTION_STOP = "com.sensolab.devicemonitor.STOP_RECORDING";

    private final IBinder binder = new LocalBinder();
    private SensorManager sm;
    private LocationManager lm;
    private CsvRecorder recorder;
    private long startedAtMs;
    /** Rows are formatted and written here, not on the main thread. */
    private HandlerThread ioThread;
    private PowerManager.WakeLock wakeLock;
    private static final long MAX_WAKE_MS = 6L * 60L * 60L * 1000L;
    private static final int SAVED_NOTIFICATION_ID = 2002;

    public class LocalBinder extends Binder {
        CsvRecordingService getService() { return CsvRecordingService.this; }
    }

    /** Starts the service and begins a new recording (no-op if one is already active). */
    public static void start(Context ctx) {
        ContextCompat.startForegroundService(ctx, new Intent(ctx, CsvRecordingService.class));
    }

    @Override public void onCreate() {
        super.onCreate();
        ensureChannel();
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            doStop();
        } else if (recorder == null) {
            beginRecording();
        }
        // Not sticky: a recording can't survive its process (the open writer and its buffered
        // rows die with it), so a sticky restart could only start a new CSV nobody asked for,
        // from the background, where Android 12+ may refuse startForeground() and crash the
        // app. Rows already flushed stay in the file; the Sensors tab comes back idle.
        return START_NOT_STICKY;
    }

    @Nullable @Override public IBinder onBind(Intent intent) { return binder; }

    @Override public void onDestroy() {
        super.onDestroy();
        // Safety net — normally doStop() already got here via the notification/UI action.
        if (recorder != null) doStop();
    }

    /** Android 15+: dataSync foreground services get ~6 h per day. When the system says
     *  time is up we must stop within seconds or the app is killed — save what we have. */
    @Override public void onTimeout(int startId, int fgsType) {
        doStop();
    }

    // ── Recording lifecycle ──────────────────────────────────────────────

    private void beginRecording() {
        // A service started with startForegroundService() must call startForeground() even
        // when it is about to give up, or Android crashes the app.
        enterForeground();
        try {
            recorder = CsvRecorder.start(this);
        } catch (IOException e) {
            stopForeground(true);
            stopSelf();
            return;
        }
        active = true;
        startedAtMs = System.currentTimeMillis();
        ioThread = new HandlerThread("PhoneLab-Csv");
        ioThread.start();
        acquireWakeLock();
        registerSensorsInternal();
        registerGpsInternal();
    }

    /** Android 10+ only delivers while-in-use location to a backgrounded app through a
     *  foreground service of type location, so a dataSync-only service stops getting GPS
     *  fixes as soon as the user leaves the app. Add the location type whenever GPS rows
     *  will be recorded; without fine location, dataSync alone covers the sensors. */
    @SuppressLint("InlinedApi") // ServiceCompat drops the type below API 29
    private void enterForeground() {
        Notification n = buildNotification();
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            try {
                ServiceCompat.startForeground(this, NOTIFICATION_ID, n,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                                | ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
                return;
            } catch (SecurityException e) {
                // Android 14+ refuses a location service while the app is in the background
                // (e.g. a start redelivered after the process died). Fall back to dataSync and
                // record without GPS.
            }
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, n,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
    }

    /** Stops recording, shares the file (matches the previous explicit-Stop behaviour),
     *  and shuts the service down. Reachable both from the notification's Stop action
     *  and from the bound Fragment's Stop button — factored into one path so both agree.
     *  Captures the final filename/count into lastFileName/lastSampleCount BEFORE nulling
     *  recorder, so a same-process caller (the Fragment, via the binder) can still read
     *  them immediately after calling {@link #stopRecording()}. */
    private void doStop() {
        doStop(true);
    }

    /** @param notify post a "saved" notification; false when the UI offers the share sheet itself. */
    private void doStop(boolean notify) {
        if (sm != null) sm.unregisterListener(this);
        if (lm != null) {
            try { lm.removeUpdates(this); } catch (SecurityException ignored) {}
        }
        if (recorder != null) {
            lastFileName = recorder.file().getName();
            lastFile = recorder.file();
            lastSampleCount = recorder.stop();
            recorder = null;
            active = false;
            if (notify) postSavedNotification(lastFile);
        }
        if (ioThread != null) {
            ioThread.quitSafely();
            ioThread = null;
        }
        releaseWakeLock();
        stopForeground(true);
        stopSelf();
    }

    /** Called by the bound Fragment's Stop button. */
    public void stopRecording() { doStop(false); }

    public int     getSampleCount()   { return recorder != null ? recorder.sampleCount() : 0; }
    public long    getStartedAtMs()   { return startedAtMs; }

    // Static so RecordingController can read them without a binding: a recording stopped from
    // the notification or by onTimeout while the Sensors tab was away leaves no service to bind
    // to. Process death clears them, which matches the service: nothing restarts a recording.
    // Main thread only.
    private static boolean active;
    private static String  lastFileName;
    private static int     lastSampleCount;
    private static File    lastFile;

    public static boolean isRecording()       { return active; }
    /** The most recent recording saved in this process; set before {@link #stopRecording()} returns. */
    public static String  getLastFileName()   { return lastFileName; }
    public static int     getLastSampleCount(){ return lastSampleCount; }
    static File           getLastFile()       { return lastFile; }

    /** Without this the CPU sleeps with the screen off and the recording gets holes. */
    private void acquireWakeLock() {
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        if (pm == null) return;
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PhoneLab:recording");
        wakeLock.setReferenceCounted(false);
        wakeLock.acquire(MAX_WAKE_MS);
    }

    private void releaseWakeLock() {
        if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
        wakeLock = null;
    }

    /** A service may not open the share sheet on Android 10+, so offer it from a notification. */
    private void postSavedNotification(File file) {
        PendingIntent share = PendingIntent.getActivity(this, 1,
                CsvRecorder.shareIntent(this, file),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm == null) return;
        try {
            nm.notify(SAVED_NOTIFICATION_ID, new NotificationCompat.Builder(this, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_recording)
                    .setContentTitle(getString(R.string.rec_saved_title))
                    .setContentText(file.getName())
                    .setContentIntent(share)
                    .setAutoCancel(true)
                    .build());
        } catch (SecurityException ignored) {
            // Notifications not allowed — the file is still on disk and listed in the app.
        }
    }

    /** Forwarded by SensorsFragment for the trigger sensors it owns (see class doc). */
    public void appendTrigger(String sensorName, long timestampNs) {
        if (recorder != null) recorder.appendTrigger(sensorName, timestampNs);
    }

    // ── Sensors (core continuous set — see class doc for what's excluded) ──

    private void registerSensorsInternal() {
        sm = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        int ui = SensorManager.SENSOR_DELAY_UI, normal = SensorManager.SENSOR_DELAY_NORMAL;
        regIfPresent(Sensor.TYPE_ACCELEROMETER, ui);
        regIfPresent(Sensor.TYPE_MAGNETIC_FIELD, ui);
        regIfPresent(Sensor.TYPE_GYROSCOPE, ui);
        regIfPresent(Sensor.TYPE_LIGHT, ui);
        regIfPresent(Sensor.TYPE_PRESSURE, ui);
        regIfPresent(Sensor.TYPE_GRAVITY, ui);
        regIfPresent(Sensor.TYPE_LINEAR_ACCELERATION, ui);
        regIfPresent(Sensor.TYPE_ROTATION_VECTOR, ui);
        regIfPresent(Sensor.TYPE_GAME_ROTATION_VECTOR, ui);
        regIfPresent(Sensor.TYPE_GYROSCOPE_UNCALIBRATED, ui);
        regIfPresent(Sensor.TYPE_ACCELEROMETER_UNCALIBRATED, ui);
        regIfPresent(Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED, ui);
        regIfPresent(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR, ui);
        regIfPresent(Sensor.TYPE_PROXIMITY, normal);
        regIfPresent(Sensor.TYPE_RELATIVE_HUMIDITY, normal);
        regIfPresent(Sensor.TYPE_AMBIENT_TEMPERATURE, normal);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            regIfPresent(Sensor.TYPE_HINGE_ANGLE, normal);
        }
    }

    private void regIfPresent(int type, int delay) {
        Sensor s = sm.getDefaultSensor(type);
        if (s != null) sm.registerListener(this, s, delay, new Handler(ioThread.getLooper()));
    }

    @Override public void onSensorChanged(SensorEvent ev) {
        if (recorder != null) recorder.append(ev);
    }

    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) { /* not needed here */ }

    // ── GPS ───────────────────────────────────────────────────────────────

    private void registerGpsInternal() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            return; // no permission — recording still proceeds for the sensors above
        }
        lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        try {
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000, 5f, this, ioThread.getLooper());
        } catch (Exception ignored) {
            // Provider unavailable on this device — recording proceeds without GPS rows.
        }
    }

    @Override public void onLocationChanged(@NonNull Location loc) {
        if (recorder != null) {
            recorder.appendLocation(loc.getLatitude(), loc.getLongitude(),
                    loc.hasAltitude() ? loc.getAltitude() : Double.NaN,
                    loc.getElapsedRealtimeNanos());
        }
    }
    @Override public void onProviderDisabled(@NonNull String p) {}
    @Override public void onProviderEnabled(@NonNull String p) {}
    @Override public void onStatusChanged(String p, int s, Bundle e) {}

    // ── Notification ──────────────────────────────────────────────────────

    private void ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm == null || nm.getNotificationChannel(CHANNEL_ID) != null) return;
        NotificationChannel ch = new NotificationChannel(
                CHANNEL_ID, getString(R.string.rec_notif_channel_name), NotificationManager.IMPORTANCE_LOW);
        ch.setDescription(getString(R.string.rec_notif_channel_desc));
        nm.createNotificationChannel(ch);
    }

    private Notification buildNotification() {
        Intent stopIntent = new Intent(this, CsvRecordingService.class).setAction(ACTION_STOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        PendingIntent stopPi = PendingIntent.getService(this, 0, stopIntent, flags);

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_recording)
                .setContentTitle(getString(R.string.rec_notif_title))
                .setContentText(getString(R.string.rec_notif_text))
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .addAction(0, getString(R.string.rec_notif_stop), stopPi)
                .build();
    }
}
