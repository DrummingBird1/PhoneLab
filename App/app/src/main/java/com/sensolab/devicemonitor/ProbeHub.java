package com.sensolab.devicemonitor;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.hardware.TriggerEvent;
import android.hardware.TriggerEventListener;
import android.location.Location;
import android.os.SystemClock;
import androidx.annotation.MainThread;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.sensolab.devicemonitor.SensorReadouts.Readout;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * The one place that turns hardware (sensors, GPS, microphone) into readings. A screen
 * asks for the probes it shows; history is shared by all screens for the life of the app.
 */
public final class ProbeHub implements SensorEventListener {

    public enum State { WAITING, LIVE, NEEDS_PERMISSION, UNAVAILABLE, LOCATION_OFF }

    public interface Listener {
        void onState(@NonNull Probe probe, @NonNull State state);
        void onReading(@NonNull Probe probe, @NonNull Readout readout);
    }

    private static final int HISTORY_SIZE = 600;
    private static final long MIN_INTERVAL_MS = 100L;

    private static final Map<Probe, Series> HISTORY = new EnumMap<>(Probe.class);
    private static final Map<Probe, String> UNITS = new EnumMap<>(Probe.class);

    /** History of one probe; values are in the readout's canonical gauge unit. */
    @MainThread
    public static Series history(Probe p) {
        Series s = HISTORY.get(p);
        if (s == null) {
            s = new Series(HISTORY_SIZE);
            HISTORY.put(p, s);
        }
        return s;
    }

    private final Context ctx;
    private final SensorManager sm;
    private final Listener listener;
    private final Set<Probe> active = EnumSet.noneOf(Probe.class);
    private final Map<Probe, Long> lastUpdate = new EnumMap<>(Probe.class);
    private final Map<Probe, Integer> counts = new EnumMap<>(Probe.class);
    private final Map<Probe, TriggerEventListener> triggers = new EnumMap<>(Probe.class);
    private float[] lastAccel = {0f, 0f, 9.8f};
    private boolean magLowAccuracy;
    private long stepBase = -1L;
    private int stepDetected;
    private SoundMeter soundMeter;
    private GpsTracker gps;

    public ProbeHub(Context context, Listener listener) {
        this.ctx = context;
        this.sm = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        this.listener = listener;
    }

    public static boolean isPresent(Context c, Probe p) {
        SensorManager sm = (SensorManager) c.getSystemService(Context.SENSOR_SERVICE);
        PackageManager pm = c.getPackageManager();
        switch (p) {
            case SOUND: return pm.hasSystemFeature(PackageManager.FEATURE_MICROPHONE);
            case SPEED:
            case ALTITUDE: return pm.hasSystemFeature(PackageManager.FEATURE_LOCATION);
            case BARO_ALTITUDE: return sm.getDefaultSensor(Sensor.TYPE_PRESSURE) != null;
            default: return sm.getDefaultSensor(p.sensorType) != null;
        }
    }

    private boolean granted(String permission) {
        return ContextCompat.checkSelfPermission(ctx, permission) == PackageManager.PERMISSION_GRANTED;
    }

    /** Starts the given probes, stopping anything started earlier. */
    public void start(Set<Probe> wanted) {
        stop();
        for (Probe p : wanted) {
            if (!isPresent(ctx, p)) {
                listener.onState(p, State.UNAVAILABLE);
                continue;
            }
            String permission = p.permission();
            if (permission != null && !granted(permission)) {
                listener.onState(p, State.NEEDS_PERMISSION);
                continue;
            }
            active.add(p);
            listener.onState(p, State.WAITING);
        }
        for (Probe p : active) {
            if (p.sensorType != Probe.VIRTUAL) register(p);
        }
        // The compass heading needs gravity even when the accelerometer card is hidden.
        if (active.contains(Probe.MAGNETOMETER) && !active.contains(Probe.ACCELEROMETER)) {
            registerType(Sensor.TYPE_ACCELEROMETER);
        }
        if (active.contains(Probe.BARO_ALTITUDE) && !active.contains(Probe.PRESSURE)) {
            registerType(Sensor.TYPE_PRESSURE);
        }
        startSound();
        startGps();
    }

    public void stop() {
        sm.unregisterListener(this);
        for (Map.Entry<Probe, TriggerEventListener> e : triggers.entrySet()) {
            sm.cancelTriggerSensor(e.getValue(), sm.getDefaultSensor(e.getKey().sensorType));
        }
        triggers.clear();
        if (soundMeter != null) soundMeter.stop();
        if (gps != null) gps.stop();
        active.clear();
        lastUpdate.clear();
    }

    private void registerType(int type) {
        Sensor s = sm.getDefaultSensor(type);
        if (s != null) sm.registerListener(this, s, SensorManager.SENSOR_DELAY_UI);
    }

    private void register(Probe p) {
        Sensor s = sm.getDefaultSensor(p.sensorType);
        if (s == null) return;
        if (p.isTrigger()) {
            TriggerEventListener t = new TriggerEventListener() {
                @Override public void onTrigger(TriggerEvent event) {
                    count(p);
                    if (triggers.containsKey(p)) sm.requestTriggerSensor(this, s);
                }
            };
            triggers.put(p, t);
            sm.requestTriggerSensor(t, s);
            emitCount(p, counts.containsKey(p) ? counts.get(p) : 0);
            return;
        }
        registerType(p.sensorType);
    }

    private void count(Probe p) {
        Integer n = counts.get(p);
        int next = n == null ? 1 : n + 1;
        counts.put(p, next);
        history(p).add(next);
        emitCount(p, next);
    }

    private void emitCount(Probe p, int n) {
        listener.onReading(p, new Readout(String.valueOf(n), null,
                ctx.getString(R.string.trigger_events_detected), null, n));
    }

    private void emit(Probe p, @Nullable Readout r) {
        if (r == null || !active.contains(p)) return;
        // Graph what the user reads, in the unit shown; changing units starts a new history.
        String unit = r.unit == null ? "" : r.unit;
        String before = UNITS.put(p, unit);
        if (before != null && !before.equals(unit)) history(p).reset();
        history(p).add(Formatters.leadingNumber(r.value, r.gauge));
        ProbeWidgetProvider.record(ctx, p, r);
        listener.onReading(p, r);
    }

    private void startSound() {
        if (!active.contains(Probe.SOUND) || !granted(Manifest.permission.RECORD_AUDIO)) return;
        if (soundMeter == null) {
            soundMeter = new SoundMeter(new SoundMeter.Listener() {
                @Override public void onLevel(double db) { emit(Probe.SOUND, SensorReadouts.sound(ctx, db)); }
                @Override public void onError(String message) { listener.onState(Probe.SOUND, State.UNAVAILABLE); }
            });
        }
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {
            soundMeter.start();
        }
    }

    private void startGps() {
        boolean wanted = active.contains(Probe.SPEED) || active.contains(Probe.ALTITUDE);
        if (!wanted || !granted(Manifest.permission.ACCESS_FINE_LOCATION)) return;
        if (gps == null) {
            gps = new GpsTracker(ctx, new GpsTracker.Listener() {
                @Override public void onLocation(@NonNull Location loc) {
                    emit(Probe.SPEED, SensorReadouts.speed(ctx, loc));
                    emit(Probe.ALTITUDE, SensorReadouts.altitude(ctx, loc));
                }
                @Override public void onGpsDisabled() {
                    if (active.contains(Probe.SPEED)) listener.onState(Probe.SPEED, State.LOCATION_OFF);
                    if (active.contains(Probe.ALTITUDE)) listener.onState(Probe.ALTITUDE, State.LOCATION_OFF);
                }
            });
        }
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            gps.start();
        }
    }

    @Override public void onSensorChanged(SensorEvent ev) {
        if (ev == null || ev.values == null || ev.values.length == 0) return;
        int type = ev.sensor.getType();
        float[] v = ev.values;
        if (type == Sensor.TYPE_ACCELEROMETER) lastAccel = v.clone();
        if (type == Sensor.TYPE_PRESSURE && allow(Probe.BARO_ALTITUDE)) {
            emit(Probe.BARO_ALTITUDE, SensorReadouts.baroAltitude(ctx, v[0]));
        }
        for (Probe p : active) {
            if (p.sensorType != type) continue;
            // State-like sensors are never skipped: their last event is the state.
            if (ev.sensor.getReportingMode() == Sensor.REPORTING_MODE_CONTINUOUS && !allow(p)) continue;
            emit(p, readout(p, ev, v));
        }
    }

    private boolean allow(Probe p) {
        long now = SystemClock.uptimeMillis();
        Long last = lastUpdate.get(p);
        if (last != null && now - last < MIN_INTERVAL_MS) return false;
        lastUpdate.put(p, now);
        return true;
    }

    @Nullable private Readout readout(Probe p, SensorEvent ev, float[] v) {
        switch (p) {
            case ACCELEROMETER: return SensorReadouts.accelerometer(ctx, v);
            case LINEAR_ACCEL:  return SensorReadouts.linearAccel(ctx, v);
            case GRAVITY:       return SensorReadouts.gravity(ctx, v);
            case GYROSCOPE:     return SensorReadouts.gyroscope(ctx, v);
            case MAGNETOMETER: {
                float h = SensorReadouts.heading(lastAccel, v);
                String compass = Float.isNaN(h) ? "--"
                        : SensorReadouts.compassLabel((int) h) + " " + (int) h + "°";
                return SensorReadouts.magnetometer(ctx, v, compass, magLowAccuracy);
            }
            case ROTATION:       return SensorReadouts.rotation(v, null);
            case GAME_ROTATION:  return SensorReadouts.rotation(v, ctx.getString(R.string.game_rotation_detail));
            case GEOMAG_ROTATION:return SensorReadouts.rotation(v, ctx.getString(R.string.geomag_detail));
            case PROXIMITY:      return SensorReadouts.proximity(ctx, v[0], ev.sensor.getMaximumRange());
            case LIGHT:          return SensorReadouts.light(ctx, v[0]);
            case PRESSURE:       return SensorReadouts.pressure(ctx, v[0]);
            case HUMIDITY:       return SensorReadouts.humidity(ctx, v[0]);
            case AMBIENT_TEMP:   return SensorReadouts.ambientTemp(ctx, v[0]);
            case HEART_RATE: {
                Readout heart = SensorReadouts.heartRate(ctx, (int) v[0], ev.accuracy);
                // No skin contact: say what to do, and keep the graph free of placeholders.
                if (heart == null && active.contains(Probe.HEART_RATE)) {
                    listener.onReading(Probe.HEART_RATE, new Readout(ctx.getString(R.string.value_placeholder),
                            null, ctx.getString(R.string.hr_place_finger), null, 0f));
                }
                return heart;
            }
            case HINGE:          return SensorReadouts.hinge(ctx, v[0]);
            case ACCEL_UNCAL:    return SensorReadouts.accelUncalibrated(v);
            case GYRO_UNCAL:     return SensorReadouts.gyroUncalibrated(v);
            case MAG_UNCAL:      return SensorReadouts.magUncalibrated(v);
            case STEP_COUNTER: {
                long total = (long) v[0];
                if (stepBase < 0 || total < SensorsSession.stepBase) SensorsSession.stepBase = total;
                stepBase = SensorsSession.stepBase;
                long session = total - stepBase;
                return new Readout(String.valueOf(session), null,
                        ctx.getString(R.string.step_counter_format, session, total), null, session);
            }
            case STEP_DETECTOR:
                stepDetected++;
                return new Readout(String.valueOf(stepDetected), null,
                        ctx.getString(R.string.steps_this_session), null, stepDetected);
            case TILT: {
                Integer n = counts.get(p);
                int next = n == null ? 1 : n + 1;
                counts.put(p, next);
                return new Readout(String.valueOf(next), null,
                        ctx.getString(R.string.trigger_events_detected), null, next);
            }
            default: return null;
        }
    }

    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {
        if (sensor == null || sensor.getType() != Sensor.TYPE_MAGNETIC_FIELD) return;
        magLowAccuracy = accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE
                || accuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW;
    }

    /** Process-wide step baseline, so "this session" means since the app was started. */
    static final class SensorsSession {
        static long stepBase = -1L;
    }
}
