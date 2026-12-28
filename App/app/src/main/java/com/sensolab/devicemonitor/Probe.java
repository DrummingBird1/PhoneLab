package com.sensolab.devicemonitor;

import android.hardware.Sensor;
import android.os.Build;
import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

/**
 * Everything the app can measure, described once. The Measure screen, the detail graph,
 * the recorder's sensor picker and the history all read this list.
 */
public enum Probe {
    ACCELEROMETER("accel", Sensor.TYPE_ACCELEROMETER, R.string.sensor_accelerometer, R.drawable.ic_motion, Group.MOTION),
    LINEAR_ACCEL("linaccel", Sensor.TYPE_LINEAR_ACCELERATION, R.string.sensor_linear_accel, R.drawable.ic_motion, Group.MOTION),
    GRAVITY("gravity", Sensor.TYPE_GRAVITY, R.string.sensor_gravity, R.drawable.ic_gravity, Group.MOTION),
    GYROSCOPE("gyro", Sensor.TYPE_GYROSCOPE, R.string.sensor_gyroscope, R.drawable.ic_rotation, Group.MOTION),
    MAGNETOMETER("mag", Sensor.TYPE_MAGNETIC_FIELD, R.string.sensor_magnetometer, R.drawable.ic_compass, Group.ORIENTATION),
    ROTATION("rotation", Sensor.TYPE_ROTATION_VECTOR, R.string.sensor_rotation_vector, R.drawable.ic_rotation, Group.ORIENTATION),
    GAME_ROTATION("gamerotation", Sensor.TYPE_GAME_ROTATION_VECTOR, R.string.sensor_game_rotation, R.drawable.ic_rotation, Group.ORIENTATION),
    GEOMAG_ROTATION("geomag", Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR, R.string.sensor_geomag_rotation, R.drawable.ic_compass, Group.ORIENTATION),
    PROXIMITY("proximity", Sensor.TYPE_PROXIMITY, R.string.sensor_proximity, R.drawable.ic_proximity, Group.ENVIRONMENT),
    LIGHT("light", Sensor.TYPE_LIGHT, R.string.sensor_light, R.drawable.ic_light, Group.ENVIRONMENT),
    PRESSURE("pressure", Sensor.TYPE_PRESSURE, R.string.sensor_barometer, R.drawable.ic_pressure, Group.ENVIRONMENT),
    HUMIDITY("humidity", Sensor.TYPE_RELATIVE_HUMIDITY, R.string.sensor_humidity, R.drawable.ic_humidity, Group.ENVIRONMENT),
    AMBIENT_TEMP("ambient", Sensor.TYPE_AMBIENT_TEMPERATURE, R.string.sensor_ambient_temp, R.drawable.ic_thermometer, Group.ENVIRONMENT),
    SOUND("sound", Probe.VIRTUAL, R.string.sensor_sound_level, R.drawable.ic_mic, Group.ENVIRONMENT),
    SPEED("speed", Probe.VIRTUAL, R.string.sensor_gps_speed, R.drawable.ic_speed, Group.LOCATION),
    ALTITUDE("altitude", Probe.VIRTUAL, R.string.sensor_gps_altitude, R.drawable.ic_altitude, Group.LOCATION),
    BARO_ALTITUDE("baroalt", Probe.VIRTUAL, R.string.sensor_baro_altitude, R.drawable.ic_altitude, Group.LOCATION),
    STEP_COUNTER("steps", Sensor.TYPE_STEP_COUNTER, R.string.sensor_step_counter, R.drawable.ic_steps, Group.BODY),
    STEP_DETECTOR("stepdet", Sensor.TYPE_STEP_DETECTOR, R.string.sensor_step_detector, R.drawable.ic_steps, Group.BODY),
    HEART_RATE("heart", Sensor.TYPE_HEART_RATE, R.string.sensor_heart_rate, R.drawable.ic_heart, Group.BODY),
    HINGE("hinge", 36 /* Sensor.TYPE_HINGE_ANGLE, API 30 */, R.string.sensor_hinge_angle, R.drawable.ic_hinge, Group.OTHER),
    TILT("tilt", 22 /* TYPE_TILT_DETECTOR has no public constant */, R.string.sensor_tilt_detector, R.drawable.ic_ruler, Group.OTHER),
    STATIONARY("stationary", Sensor.TYPE_STATIONARY_DETECT, R.string.sensor_stationary, R.drawable.ic_device, Group.OTHER),
    MOTION_DETECT("motion", Sensor.TYPE_MOTION_DETECT, R.string.sensor_motion_detect, R.drawable.ic_motion, Group.OTHER),
    SIGNIFICANT_MOTION("sigmotion", Sensor.TYPE_SIGNIFICANT_MOTION, R.string.sig_motion_label, R.drawable.ic_motion, Group.OTHER),
    ACCEL_UNCAL("acceluncal", Sensor.TYPE_ACCELEROMETER_UNCALIBRATED, R.string.sensor_accel_uncal, R.drawable.ic_motion, Group.RAW),
    GYRO_UNCAL("gyrouncal", Sensor.TYPE_GYROSCOPE_UNCALIBRATED, R.string.sensor_gyro_uncal, R.drawable.ic_rotation, Group.RAW),
    MAG_UNCAL("maguncal", Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED, R.string.sensor_mag_uncal, R.drawable.ic_magnet, Group.RAW);

    /** Marker for values that don't come from a SensorManager sensor. */
    public static final int VIRTUAL = -1;

    public enum Group {
        MOTION(R.string.group_motion), ORIENTATION(R.string.group_orientation),
        ENVIRONMENT(R.string.group_environment), LOCATION(R.string.group_location),
        BODY(R.string.group_body), OTHER(R.string.group_other), RAW(R.string.group_raw);

        @StringRes public final int label;
        Group(int label) { this.label = label; }
    }

    /** Stable id, used in preferences. */
    public final String key;
    public final int sensorType;
    @StringRes public final int title;
    @DrawableRes public final int icon;
    public final Group group;

    Probe(String key, int sensorType, int title, int icon, Group group) {
        this.key = key;
        this.sensorType = sensorType;
        this.title = title;
        this.icon = icon;
        this.group = group;
    }

    /** Runtime permission this value needs on this Android version, or null. */
    @Nullable public String permission() {
        switch (this) {
            case SOUND: return android.Manifest.permission.RECORD_AUDIO;
            case SPEED:
            case ALTITUDE: return android.Manifest.permission.ACCESS_FINE_LOCATION;
            case STEP_COUNTER:
            case STEP_DETECTOR:
                return Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                        ? android.Manifest.permission.ACTIVITY_RECOGNITION : null;
            case HEART_RATE:
                return Build.VERSION.SDK_INT >= 36
                        ? "android.permission.health.READ_HEART_RATE"
                        : android.Manifest.permission.BODY_SENSORS;
            default: return null;
        }
    }

    public boolean isTrigger() {
        return this == STATIONARY || this == MOTION_DETECT || this == SIGNIFICANT_MOTION;
    }

    @Nullable public static Probe byKey(@Nullable String key) {
        for (Probe p : values()) if (p.key.equals(key)) return p;
        return null;
    }
}
