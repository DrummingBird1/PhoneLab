package com.sensolab.devicemonitor;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.hardware.GeomagneticField;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.AudioManager;
import android.location.Location;
import android.location.LocationManager;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import com.sensolab.devicemonitor.databinding.FragmentToolsBinding;
import java.util.Arrays;
import java.util.Locale;

/**
 * Sensor-powered tools: bubble level, compass, magnetometer metal detector, a vibration
 * seismograph with FFT and more. Only the selected tool registers its sensors, and only while
 * the screen is resumed; the display stays on meanwhile.
 */
public class ToolsFragment extends Fragment implements SensorEventListener {

    private static final int TOOL_LEVEL = 0, TOOL_COMPASS = 1, TOOL_METAL = 2, TOOL_VIBRATION = 3,
            TOOL_INCLINE = 4, TOOL_RULER = 5, TOOL_LIGHT = 6, TOOL_SPECTRUM = 7;
    private static final String KEY_RULER = "ruler_correction";
    private float luxMin = Float.NaN, luxMax = Float.NaN;
    private SoundMeter spectrumMeter;
    private final ActivityResultLauncher<String> micPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> { if (granted && isResumed()) startTool(); });
    private static final String STATE_TOOL = "tool";
    private static final String KEY_LEVEL_ROLL = "level_zero_roll", KEY_LEVEL_PITCH = "level_zero_pitch";

    private static final float METAL_GAUGE_MAX = 200f;   // µT above baseline
    private static final float METAL_BEEP_DELTA = 30f;
    private static final long METAL_BEEP_GAP_MS = 350L;
    private static final int FFT_SIZE = 256;
    private static final long STATS_INTERVAL_MS = 250L;

    private FragmentToolsBinding binding;
    private SensorManager sm;
    private int tool = TOOL_LEVEL;

    // Compass
    private final float[] gravityNow = new float[3], fieldNow = new float[3];
    private boolean haveGravity, usesRotationVector;
    private float heading = Float.NaN;
    private float declination = Float.NaN;
    // Level
    private float rawRoll, rawPitch;
    // Metal detector
    private float metalBaseline = Float.NaN;
    private ToneGenerator tone;
    private long lastBeepMs;
    // Vibration
    private final float[] vibSamples = new float[FFT_SIZE];
    private final long[] vibTimes = new long[FFT_SIZE];
    private int vibCount = 0, vibHead = 0;
    private float vibPeak = 0f;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Runnable statsTick = new Runnable() {
        @Override public void run() {
            updateVibrationStats();
            ui.postDelayed(this, STATS_INTERVAL_MS);
        }
    };

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inf, @Nullable ViewGroup c, @Nullable Bundle s) {
        binding = FragmentToolsBinding.inflate(inf, c, false);
        sm = (SensorManager) requireContext().getSystemService(Context.SENSOR_SERVICE);
        if (s != null) tool = s.getInt(STATE_TOOL, TOOL_LEVEL);
        binding.toolChips.check(chipFor(tool));
        binding.toolChips.setOnCheckedStateChangeListener((group, ids) -> {
            if (ids.isEmpty()) return;
            selectTool(toolFor(ids.get(0)));
        });
        binding.btnLevelZero.setOnClickListener(v -> saveLevelZero(rawRoll, rawPitch));
        binding.btnLevelReset.setOnClickListener(v -> saveLevelZero(0f, 0f));
        binding.btnMetalZero.setOnClickListener(v -> metalBaseline = Float.NaN);
        binding.btnVibReset.setOnClickListener(v -> resetVibration());
        float correction = Math.max(0.8f, Math.min(1.2f,
                AppPrefs.get(requireContext()).getFloat(KEY_RULER, 1f)));
        binding.sliderRuler.setValue(correction);
        binding.ruler.setCorrection(correction);
        binding.sliderRuler.addOnChangeListener((slider, value, fromUser) -> {
            binding.ruler.setCorrection(value);
            AppPrefs.get(requireContext()).edit().putFloat(KEY_RULER, value).apply();
        });
        binding.btnSpectrumPermission.setOnClickListener(v ->
                micPermission.launch(android.Manifest.permission.RECORD_AUDIO));
        binding.gaugeMetal.setRange(0f, METAL_GAUGE_MAX);
        binding.gaugeMetal.setBands(METAL_BEEP_DELTA, 80f);
        showPanel(tool);
        return binding.getRoot();
    }

    @Override public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt(STATE_TOOL, tool);
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override public void onResume() {
        super.onResume();
        // A tool is something to watch without touching the screen.
        binding.getRoot().setKeepScreenOn(true);
        startTool();
    }

    @Override public void onPause() {
        super.onPause();
        stopTool();
        if (binding != null) binding.getRoot().setKeepScreenOn(false);
    }

    private void selectTool(int newTool) {
        if (newTool == tool) return;
        stopTool();
        tool = newTool;
        showPanel(tool);
        if (isResumed()) startTool();
    }

    private void showPanel(int t) {
        binding.panelLevel.setVisibility(t == TOOL_LEVEL ? View.VISIBLE : View.GONE);
        binding.panelCompass.setVisibility(t == TOOL_COMPASS ? View.VISIBLE : View.GONE);
        binding.panelMetal.setVisibility(t == TOOL_METAL ? View.VISIBLE : View.GONE);
        binding.panelVibration.setVisibility(t == TOOL_VIBRATION ? View.VISIBLE : View.GONE);
        binding.panelIncline.setVisibility(t == TOOL_INCLINE ? View.VISIBLE : View.GONE);
        binding.panelRuler.setVisibility(t == TOOL_RULER ? View.VISIBLE : View.GONE);
        binding.panelLight.setVisibility(t == TOOL_LIGHT ? View.VISIBLE : View.GONE);
        binding.panelSpectrum.setVisibility(t == TOOL_SPECTRUM ? View.VISIBLE : View.GONE);
        binding.tvToolMissing.setVisibility(View.GONE);
    }

    private void startTool() {
        Sensor s;
        int rate = SensorManager.SENSOR_DELAY_UI;
        if (tool == TOOL_RULER) return;
        if (tool == TOOL_SPECTRUM) {
            startSpectrum();
            return;
        }
        switch (tool) {
            case TOOL_LIGHT:
                luxMin = luxMax = Float.NaN;
                s = sm.getDefaultSensor(Sensor.TYPE_LIGHT);
                break;
            case TOOL_INCLINE:
            case TOOL_LEVEL:
                s = sm.getDefaultSensor(Sensor.TYPE_GRAVITY);
                if (s == null) s = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
                break;
            case TOOL_COMPASS:
            case TOOL_METAL:
                s = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
                rate = SensorManager.SENSOR_DELAY_GAME;
                break;
            default:
                s = sm.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION);
                if (s == null) s = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
                rate = SensorManager.SENSOR_DELAY_FASTEST;
                break;
        }
        if (s == null) {
            binding.tvToolMissing.setText(R.string.tool_sensor_missing);
            binding.tvToolMissing.setVisibility(View.VISIBLE);
            return;
        }
        sm.registerListener(this, s, rate);
        if (tool == TOOL_METAL && tone == null) {
            try { tone = new ToneGenerator(AudioManager.STREAM_NOTIFICATION, 60); }
            catch (RuntimeException ignored) { tone = null; } // no audio routing available
        }
        if (tool == TOOL_VIBRATION) ui.post(statsTick);
        if (tool == TOOL_COMPASS) startCompass();
    }

    private void stopTool() {
        if (sm != null) sm.unregisterListener(this);
        if (spectrumMeter != null) spectrumMeter.stop();
        ui.removeCallbacks(statsTick);
        if (tone != null) { tone.release(); tone = null; }
    }

    /** The fused rotation sensor gives a steady heading; without it, gravity and field do. */
    private void startCompass() {
        heading = Float.NaN;
        haveGravity = false;
        declination = declinationHere();
        Sensor rotation = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        usesRotationVector = rotation != null;
        if (usesRotationVector) {
            sm.registerListener(this, rotation, SensorManager.SENSOR_DELAY_GAME);
        } else {
            Sensor accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if (accel != null) sm.registerListener(this, accel, SensorManager.SENSOR_DELAY_GAME);
        }
    }

    /**
     * Degrees between magnetic and true north at the last known position, or NaN. Uses only a
     * permission already given: the compass itself never asks for location.
     */
    @SuppressWarnings("MissingPermission")
    private float declinationHere() {
        Context c = requireContext();
        if (ContextCompat.checkSelfPermission(c, android.Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) return Float.NaN;
        LocationManager lm = (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) return Float.NaN;
        for (String provider : lm.getProviders(true)) {
            Location at = lm.getLastKnownLocation(provider);
            if (at != null) {
                return new GeomagneticField((float) at.getLatitude(), (float) at.getLongitude(),
                        (float) at.getAltitude(), System.currentTimeMillis()).getDeclination();
            }
        }
        return Float.NaN;
    }

    private void showHeading(float degrees) {
        if (Float.isNaN(degrees)) return;
        if (Float.isNaN(heading)) heading = degrees;
        else heading = (heading + 0.2f * ((degrees - heading + 540f) % 360f - 180f) + 360f) % 360f;
        binding.compassDial.setHeading(heading);
        int shown = Math.round(heading) % 360;
        binding.tvHeading.setText(String.format(Locale.US, "%d° %s", shown, SensorReadouts.compassLabel(shown)));
        if (!Float.isNaN(declination)) {
            binding.tvTrueHeading.setVisibility(View.VISIBLE);
            binding.tvTrueHeading.setText(getString(R.string.compass_true_heading,
                    Math.round(heading + declination + 360f) % 360));
        }
    }

    // ── Sensor events ─────────────────────────────────────────────────────
    @Override public void onSensorChanged(SensorEvent ev) {
        if (binding == null || ev.values == null) return;
        if (tool == TOOL_LIGHT && ev.values.length > 0) {
            onLight(ev.values[0]);
            return;
        }
        if (ev.values.length < 3) return;
        if (tool == TOOL_COMPASS) {
            int type = ev.sensor.getType();
            if (type == Sensor.TYPE_ROTATION_VECTOR) {
                float[] matrix = new float[9], angles = new float[3];
                SensorManager.getRotationMatrixFromVector(matrix, ev.values);
                SensorManager.getOrientation(matrix, angles);
                showHeading((float) ((Math.toDegrees(angles[0]) + 360) % 360));
            } else if (type == Sensor.TYPE_ACCELEROMETER) {
                System.arraycopy(ev.values, 0, gravityNow, 0, 3);
                haveGravity = true;
            } else {
                System.arraycopy(ev.values, 0, fieldNow, 0, 3);
                onCompass(ev.values, ev.accuracy);
                if (!usesRotationVector && haveGravity) {
                    showHeading(SensorReadouts.heading(gravityNow, fieldNow));
                }
            }
            return;
        }
        switch (tool) {
            case TOOL_INCLINE:   onIncline(ev.values); break;
            case TOOL_LEVEL:     onLevel(ev.values); break;
            case TOOL_METAL:     onMetal(ev.values); break;
            case TOOL_VIBRATION: onVibration(ev); break;
            default: break;
        }
    }

    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {
        if (tool == TOOL_COMPASS && binding != null && sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
            showAccuracy(accuracy);
        }
    }

    /** How far each edge of the phone is from horizontal. */
    private void onIncline(float[] g) {
        float norm = SensorReadouts.mag3(g[0], g[1], g[2]);
        if (norm < 1f) return;
        double longEdge = Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, g[1] / norm))));
        double shortEdge = Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, g[0] / norm))));
        // Whichever edge is closer to horizontal is the one resting on the surface.
        double angle = Math.min(Math.abs(longEdge), Math.abs(shortEdge));
        binding.tvIncline.setText(String.format(Locale.US, "%.1f°", angle));
        binding.tvInclineDetail.setText(getString(R.string.incline_detail,
                Math.tan(Math.toRadians(angle)) * 100, Math.abs(longEdge), Math.abs(shortEdge)));
    }

    private void onLight(float lux) {
        luxMin = Float.isNaN(luxMin) ? lux : Math.min(luxMin, lux);
        luxMax = Float.isNaN(luxMax) ? lux : Math.max(luxMax, lux);
        binding.tvLux.setText(String.format(Locale.US, "%.0f lx", lux));
        // Exposure value at ISO 100 for an incident-light reading.
        String ev = lux > 0 ? String.format(Locale.US, "%.1f", Math.log(lux / 2.5) / Math.log(2)) : "--";
        binding.tvLuxDetail.setText(getString(R.string.light_meter_detail, ev, luxMin, luxMax));
    }

    private void startSpectrum() {
        boolean granted = ContextCompat.checkSelfPermission(requireContext(), android.Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;
        binding.btnSpectrumPermission.setVisibility(granted ? View.GONE : View.VISIBLE);
        if (!granted) return;
        if (spectrumMeter == null) {
            spectrumMeter = new SoundMeter(new SoundMeter.Listener() {
                private double level;
                @Override public void onLevel(double db) { level = db; }
                @Override public void onError(String message) {
                    if (binding != null) binding.tvSpectrum.setText(R.string.status_not_available);
                }
                @Override public boolean wantsWindow() { return true; }
                @Override public void onWindow(float[] samples, int sampleRate) {
                    if (binding == null) return;
                    float[] magnitude = Fft.magnitudes(samples, SoundMeter.WINDOW);
                    // Speech and most everyday sounds sit below 5.5 kHz: show that quarter.
                    binding.graphSpectrum.setData(Arrays.copyOf(magnitude, magnitude.length / 4));
                    binding.tvSpectrum.setText(getString(R.string.spectrum_info,
                            Fft.peakBin(magnitude) * sampleRate / (float) SoundMeter.WINDOW,
                            level + AppPrefs.soundOffset(requireContext())));
                }
            });
        }
        if (ContextCompat.checkSelfPermission(requireContext(), android.Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {
            spectrumMeter.start();
        }
    }

    private void onLevel(float[] g) {
        // At rest the accelerometer reads "up" in device axes; right edge down → x < 0.
        rawRoll  = (float) Math.toDegrees(Math.atan2(-g[0], g[2]));
        rawPitch = (float) Math.toDegrees(Math.atan2(-g[1], g[2]));
        SharedPreferences sp = AppPrefs.get(requireContext());
        float roll  = rawRoll  - sp.getFloat(KEY_LEVEL_ROLL, 0f);
        float pitch = rawPitch - sp.getFloat(KEY_LEVEL_PITCH, 0f);
        binding.levelView.setTilt(roll, pitch);
        String angles = String.format(Locale.US, "Roll %+.1f°  Pitch %+.1f°", roll, pitch);
        if (Math.abs(roll) <= 1f && Math.abs(pitch) <= 1f) angles += "  ✓";
        binding.tvLevelAngles.setText(angles);
    }

    private void saveLevelZero(float roll, float pitch) {
        AppPrefs.get(requireContext()).edit()
                .putFloat(KEY_LEVEL_ROLL, roll)
                .putFloat(KEY_LEVEL_PITCH, pitch)
                .apply();
    }

    private void onCompass(float[] b, int accuracy) {
        showAccuracy(accuracy);
        float mag = SensorReadouts.mag3(b[0], b[1], b[2]);
        // Earth's field is roughly 25–65 µT; anything outside means nearby metal/magnets.
        boolean normal = mag >= 25f && mag <= 65f;
        binding.tvCompassField.setText(getString(R.string.compass_field_fmt,
                String.format(Locale.US, "%.1f", mag),
                getString(normal ? R.string.compass_field_normal : R.string.compass_field_interference)));
    }

    private void showAccuracy(int accuracy) {
        int textRes, colorRes;
        switch (accuracy) {
            case SensorManager.SENSOR_STATUS_ACCURACY_HIGH:   textRes = R.string.compass_acc_high;   colorRes = R.color.gauge_ok;   break;
            case SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM: textRes = R.string.compass_acc_medium; colorRes = R.color.gauge_warn; break;
            case SensorManager.SENSOR_STATUS_ACCURACY_LOW:    textRes = R.string.compass_acc_low;    colorRes = R.color.gauge_hot;  break;
            default:                                          textRes = R.string.compass_acc_unreliable; colorRes = R.color.gauge_hot; break;
        }
        binding.tvCompassAccuracy.setText(textRes);
        binding.tvCompassAccuracy.setTextColor(ContextCompat.getColor(requireContext(), colorRes));
        boolean calibrated = accuracy == SensorManager.SENSOR_STATUS_ACCURACY_HIGH;
        binding.figureEight.setAnimating(!calibrated);
        // The figure-eight instructions matter only while the sensor asks for them.
        binding.figureEight.setVisibility(calibrated ? View.GONE : View.VISIBLE);
        binding.tvCompassCalHint.setVisibility(calibrated ? View.GONE : View.VISIBLE);
    }

    private void onMetal(float[] b) {
        float mag = SensorReadouts.mag3(b[0], b[1], b[2]);
        if (Float.isNaN(metalBaseline)) metalBaseline = mag;
        float delta = Math.max(0f, mag - metalBaseline);
        binding.gaugeMetal.setReading(delta, String.format(Locale.US, "%.0f", delta), "µT");
        binding.tvMetalField.setText(getString(R.string.metal_field_fmt,
                String.format(Locale.US, "%.1f", mag), String.format(Locale.US, "%.1f", metalBaseline)));
        if (tone != null && binding.switchMetalBeep.isChecked() && delta >= METAL_BEEP_DELTA) {
            long now = SystemClock.uptimeMillis();
            // Beep faster the stronger the signal, like a real detector.
            long gap = (long) (METAL_BEEP_GAP_MS * Math.max(0.25f, 1f - delta / METAL_GAUGE_MAX));
            if (now - lastBeepMs >= gap) {
                tone.startTone(ToneGenerator.TONE_PROP_BEEP, 60);
                lastBeepMs = now;
            }
        }
    }

    private void onVibration(SensorEvent ev) {
        float[] v = ev.values;
        float sample = ev.sensor.getType() == Sensor.TYPE_LINEAR_ACCELERATION
                ? SensorReadouts.mag3(v[0], v[1], v[2])
                : SensorReadouts.mag3(v[0], v[1], v[2]) - SensorManager.GRAVITY_EARTH;
        vibSamples[vibHead] = sample;
        vibTimes[vibHead] = ev.timestamp;
        vibHead = (vibHead + 1) % FFT_SIZE;
        if (vibCount < FFT_SIZE) vibCount++;
        vibPeak = Math.max(vibPeak, Math.abs(sample));
        binding.seismograph.push(sample);
        binding.seismograph.invalidate();
    }

    private void updateVibrationStats() {
        if (binding == null) return;
        binding.cardVibPeak.setReading(String.format(Locale.US, "%.2f", vibPeak), null, "m/s²");
        if (vibCount < 16) {
            binding.cardVibRms.setValue(getString(R.string.value_placeholder), null);
            binding.cardVibFreq.setValue(getString(R.string.value_placeholder), null);
            return;
        }
        int start = (vibCount < FFT_SIZE) ? 0 : vibHead;
        double sumSq = 0;
        for (int i = 0; i < vibCount; i++) {
            float s = vibSamples[(start + i) % FFT_SIZE];
            sumSq += s * s;
        }
        binding.cardVibRms.setReading(String.format(Locale.US, "%.2f", Math.sqrt(sumSq / vibCount)), null, "m/s²");
        if (vibCount == FFT_SIZE) {
            long spanNs = vibTimes[(start + FFT_SIZE - 1) % FFT_SIZE] - vibTimes[start];
            if (spanNs > 0) {
                float rateHz = (FFT_SIZE - 1) / (spanNs / 1e9f);
                float[] ordered = new float[FFT_SIZE];
                for (int i = 0; i < FFT_SIZE; i++) ordered[i] = vibSamples[(start + i) % FFT_SIZE];
                float hz = Fft.dominantFrequency(ordered, rateHz);
                binding.cardVibFreq.setValue(String.format(Locale.US, "%.1f", hz), "Hz");
                binding.cardVibFreq.setDetail(String.format(Locale.US, "%.0f Hz sampling", rateHz));
            }
        }
    }

    private void resetVibration() {
        vibCount = 0;
        vibHead = 0;
        vibPeak = 0f;
        binding.seismograph.clear();
    }

    // ── Chip ↔ tool mapping ───────────────────────────────────────────────
    private static int chipFor(int t) {
        switch (t) {
            case TOOL_COMPASS:   return R.id.chip_compass;
            case TOOL_METAL:     return R.id.chip_metal;
            case TOOL_VIBRATION: return R.id.chip_vibration;
            case TOOL_INCLINE:   return R.id.chip_incline;
            case TOOL_RULER:     return R.id.chip_ruler;
            case TOOL_LIGHT:     return R.id.chip_light;
            case TOOL_SPECTRUM:  return R.id.chip_spectrum;
            default:             return R.id.chip_level;
        }
    }

    private static int toolFor(int chipId) {
        if (chipId == R.id.chip_compass)   return TOOL_COMPASS;
        if (chipId == R.id.chip_metal)     return TOOL_METAL;
        if (chipId == R.id.chip_vibration) return TOOL_VIBRATION;
        if (chipId == R.id.chip_incline)   return TOOL_INCLINE;
        if (chipId == R.id.chip_ruler)     return TOOL_RULER;
        if (chipId == R.id.chip_light)     return TOOL_LIGHT;
        if (chipId == R.id.chip_spectrum)  return TOOL_SPECTRUM;
        return TOOL_LEVEL;
    }
}
