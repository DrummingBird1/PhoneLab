package com.sensolab.devicemonitor;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.location.GnssStatus;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.nfc.NfcAdapter;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.Settings;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.view.KeyEvent;
import android.view.View;
import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;

import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.sensolab.devicemonitor.DiagnosticsStore.Result;
import com.sensolab.devicemonitor.databinding.ActivityDiagTestBinding;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Runs one {@link DiagTest} and returns its result. Manual tests ask the user to confirm
 * (heard the tone? felt the vibration?); measurable ones decide on their own (every touch
 * cell covered, both volume keys pressed, proximity covered/uncovered, sensors reporting).
 * The result is saved to {@link DiagnosticsStore} and returned via {@link #EXTRA_RESULT}.
 */
public class DiagnosticTestActivity extends AppCompatActivity implements SensorEventListener {

    public static final String EXTRA_TEST = "test";
    public static final String EXTRA_RESULT = "result";

    private static final int[] DISPLAY_COLORS = {
            Color.RED, Color.GREEN, Color.BLUE, Color.WHITE, Color.BLACK, Color.GRAY};
    private static final float MIC_PASS_RANGE_DB = 15f;
    private static final long SENSOR_CHECK_MS = 3000L;

    private ActivityDiagTestBinding binding;
    private DiagTest test;
    private final Handler main = new Handler(Looper.getMainLooper());
    private boolean finished = false;

    // Test-specific state
    private SensorManager sm;
    private SoundMeter soundMeter;
    private float micMin = Float.NaN, micMax = Float.NaN;
    private boolean volUp, volDown;
    private boolean proximityWasNear, proximityPassed;
    private int displayIndex = -1;
    private int multitouchMax = 0;
    private String torchCameraId;
    private AudioTrack toneTrack;
    private final List<Sensor> sensorsToCheck = new ArrayList<>();
    private final List<Integer> sensorsReported = new ArrayList<>();

    private final ActivityResultLauncher<String> micPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            granted -> { if (granted) startMicrophone(); else finishWith(Result.SKIPPED, getString(R.string.diag_note_no_permission)); });

    private AudioDeviceInfo earpiece;
    private LocationListener gpsListener;
    private GnssStatus.Callback gnss;
    private int satellites;
    private boolean askedPermission;
    private final ActivityResultLauncher<String[]> locationPermission = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (locationGranted()) startGps();
                else finishWith(Result.SKIPPED, getString(R.string.diag_note_no_permission));
            });

    private static final String EXTRA_IN_SEQUENCE = "in_sequence";

    public static Intent intent(Context ctx, DiagTest test) {
        return new Intent(ctx, DiagnosticTestActivity.class).putExtra(EXTRA_TEST, test.name());
    }

    /** A test that is part of a full run, so the user can stop the whole run from it. */
    public static Intent sequenceIntent(Context ctx, DiagTest test) {
        return intent(ctx, test).putExtra(EXTRA_IN_SEQUENCE, true);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        String name = getIntent().getStringExtra(EXTRA_TEST);
        try { test = DiagTest.valueOf(name == null ? "" : name); }
        catch (IllegalArgumentException e) { test = DiagTest.TOUCH; }
        super.onCreate(savedInstanceState);
        // Rotating mid-test would rebuild the screen and lose the progress.
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LOCKED);
        EdgeToEdge.enable(this); // after super.onCreate() — see MainActivity
        binding = ActivityDiagTestBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        sm = (SensorManager) getSystemService(Context.SENSOR_SERVICE);

        if (test.fullscreen) {
            WindowInsetsControllerCompat c = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
            c.hide(WindowInsetsCompat.Type.systemBars());
            c.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        } else {
            ViewCompat.setOnApplyWindowInsetsListener(binding.diagRoot, (v, insets) -> {
                Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
                v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                return WindowInsetsCompat.CONSUMED;
            });
        }

        binding.tvDiagTitle.setText(test.title);
        binding.btnDiagPass.setOnClickListener(v -> finishWith(Result.PASS, passNote()));
        binding.btnDiagFail.setOnClickListener(v -> finishWith(Result.FAIL, passNote()));
        binding.btnDiagSkip.setOnClickListener(v -> finishWith(Result.SKIPPED, null));
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() { askOnBack(); }
        });
        setUpTest();
    }

    @Override protected void onPause() {
        super.onPause();
        // Leaving mid-test (home button, call) must not leave the torch, mic or tone running.
        if (!isChangingConfigurations()) releaseHardware();
    }

    @Override protected void onResume() {
        super.onResume();
        if (finished) return;
        if (test == DiagTest.PROXIMITY || test == DiagTest.SENSORS) registerTestSensors();
        if (test == DiagTest.MICROPHONE) maybeStartMicrophone();
        if (test == DiagTest.CHARGING) main.post(chargingTick);
        if (test == DiagTest.GPS) startGps();
        if (test == DiagTest.NFC) startNfc();
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        releaseHardware();
        main.removeCallbacksAndMessages(null);
    }

    // ── Per-test setup ────────────────────────────────────────────────────
    private void setUpTest() {
        switch (test) {
            case TOUCH:      setUpTouch(); break;
            case MULTITOUCH: setUpMultitouch(); break;
            case DISPLAY:    setUpDisplay(); break;
            case SPEAKER:    setUpManual(R.string.diag_speaker_instructions, R.string.diag_action_play, this::playTone, true); break;
            case MICROPHONE: setUpMicrophone(); break;
            case VIBRATION:  setUpManual(R.string.diag_vibration_instructions, R.string.diag_action_vibrate, this::vibrate, true); break;
            case BUTTONS:    setUpButtons(); break;
            case PROXIMITY:  setUpProximity(); break;
            case FLASHLIGHT: setUpFlashlight(); break;
            case SENSORS:    setUpSensors(); break;
            case BATTERY:    runBatteryCheck(); break;
            case EARPIECE:   setUpEarpiece(); break;
            case STEREO:     setUpManual(R.string.diag_stereo_instructions, R.string.diag_action_play, this::playStereo, true); break;
            case CAMERA:     setUpManual(R.string.diag_camera_instructions, R.string.diag_action_camera, this::openCamera, false); break;
            case CHARGING:   setUpCharging(); break;
            case GPS:        setUpGps(); break;
            case NFC:        setUpNfc(); break;
            case BIOMETRIC:  setUpBiometric(); break;
        }
    }

    private void setUpTouch() {
        TouchGridView grid = new TouchGridView(this);
        binding.testArea.addView(grid);
        binding.tvDiagInstructions.setText(R.string.diag_touch_instructions);
        binding.btnDiagPass.setVisibility(View.GONE);
        grid.setListener(new TouchGridView.Listener() {
            @Override public void onProgress(int touched, int total) {
                // The panel hides itself after the first touch so it doesn't cover cells.
                if (touched > 0) binding.panel.setVisibility(View.GONE);
            }
            @Override public void onComplete() {
                finishWith(Result.PASS, null);
            }
        });
    }

    private void setUpMultitouch() {
        MultiTouchView view = new MultiTouchView(this);
        binding.testArea.addView(view);
        binding.tvDiagInstructions.setText(R.string.diag_multitouch_instructions);
        showStatus(getString(R.string.diag_multitouch_status, 0));
        view.setListener((current, max) -> {
            multitouchMax = max;
            showStatus(getString(R.string.diag_multitouch_status, max));
        });
    }

    private void setUpDisplay() {
        View colorPanel = new View(this);
        // Screen-reader users need something to focus and activate, or they are stuck here.
        colorPanel.setContentDescription(getString(R.string.diag_display_next));
        binding.testArea.addView(colorPanel);
        binding.tvDiagInstructions.setText(R.string.diag_display_instructions);
        binding.btnDiagPass.setVisibility(View.GONE);
        binding.btnDiagFail.setVisibility(View.GONE);
        binding.btnDiagAction.setVisibility(View.VISIBLE);
        binding.btnDiagAction.setText(R.string.diag_action_start);
        binding.btnDiagAction.setOnClickListener(v -> {
            binding.panel.setVisibility(View.GONE);
            advanceDisplayColor(colorPanel);
        });
        colorPanel.setOnClickListener(v -> advanceDisplayColor(colorPanel));
    }

    private void advanceDisplayColor(View panel) {
        displayIndex++;
        if (displayIndex < DISPLAY_COLORS.length) {
            panel.setBackgroundColor(DISPLAY_COLORS[displayIndex]);
            return;
        }
        // All colors shown — ask the question.
        panel.setBackgroundColor(Color.TRANSPARENT);
        panel.setOnClickListener(null);
        binding.panel.setVisibility(View.VISIBLE);
        binding.btnDiagAction.setVisibility(View.GONE);
        binding.tvDiagInstructions.setText(R.string.diag_display_question);
        binding.btnDiagPass.setText(R.string.diag_display_no_defects);
        binding.btnDiagFail.setText(R.string.diag_display_has_defects);
        binding.btnDiagPass.setVisibility(View.VISIBLE);
        binding.btnDiagFail.setVisibility(View.VISIBLE);
    }

    private void setUpManual(int instructionsRes, int actionRes, Runnable action, boolean runNow) {
        binding.tvDiagInstructions.setText(instructionsRes);
        binding.btnDiagAction.setVisibility(View.VISIBLE);
        binding.btnDiagAction.setText(actionRes);
        binding.btnDiagAction.setOnClickListener(v -> action.run());
        if (runNow) main.postDelayed(action, 400);
    }

    private void setUpMicrophone() {
        binding.tvDiagInstructions.setText(R.string.diag_mic_instructions);
        binding.btnDiagPass.setVisibility(View.GONE);
        showStatus(getString(R.string.value_placeholder));
        soundMeter = new SoundMeter(new SoundMeter.Listener() {
            @Override public void onLevel(double db) {
                float d = (float) db;
                micMin = Float.isNaN(micMin) ? d : Math.min(micMin, d);
                micMax = Float.isNaN(micMax) ? d : Math.max(micMax, d);
                showStatus(String.format(Locale.US, "\u2066%.0f dB  (%.0f–%.0f)\u2069", db, micMin, micMax));
                if (micMax - micMin >= MIC_PASS_RANGE_DB) finishWith(Result.PASS, micNote());
            }
            @Override public void onError(String message) { finishWith(Result.FAIL, message); }
        });
    }

    private void maybeStartMicrophone() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startMicrophone();
        } else {
            micPermission.launch(Manifest.permission.RECORD_AUDIO);
        }
    }

    private void startMicrophone() {
        if (soundMeter != null && ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {
            soundMeter.start();
        }
    }

    private void setUpButtons() {
        binding.tvDiagInstructions.setText(R.string.diag_buttons_instructions);
        binding.btnDiagPass.setVisibility(View.GONE);
        showButtonsStatus();
    }

    private void showButtonsStatus() {
        showStatus((volUp ? "✓ " : "○ ") + getString(R.string.diag_buttons_vol_up) + "    "
                + (volDown ? "✓ " : "○ ") + getString(R.string.diag_buttons_vol_down));
    }

    @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (test == DiagTest.BUTTONS && !finished
                && (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)) {
            if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) volUp = true; else volDown = true;
            showButtonsStatus();
            if (volUp && volDown) main.postDelayed(() -> finishWith(Result.PASS, null), 500);
            return true; // consume — don't change the volume during the test
        }
        return super.onKeyDown(keyCode, event);
    }

    private void setUpProximity() {
        if (sm.getDefaultSensor(Sensor.TYPE_PROXIMITY) == null) {
            finishWith(Result.SKIPPED, getString(R.string.diag_note_no_sensor));
            return;
        }
        binding.tvDiagInstructions.setText(R.string.diag_proximity_instructions);
        binding.btnDiagPass.setVisibility(View.GONE);
        showStatus(getString(R.string.proximity_far_word));
    }

    private void setUpFlashlight() {
        CameraManager cm = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
        try {
            for (String id : cm.getCameraIdList()) {
                Boolean flash = cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                if (Boolean.TRUE.equals(flash)) { torchCameraId = id; break; }
            }
        } catch (CameraAccessException | RuntimeException ignored) {}
        if (torchCameraId == null) {
            finishWith(Result.SKIPPED, getString(R.string.diag_note_no_flash));
            return;
        }
        setUpManual(R.string.diag_flashlight_instructions, R.string.diag_action_flash, this::flashTorch, true);
    }

    private void setUpSensors() {
        binding.tvDiagInstructions.setText(R.string.diag_sensors_instructions);
        binding.btnDiagPass.setVisibility(View.GONE);
        binding.btnDiagFail.setVisibility(View.GONE);
        int[] types = {Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_GYROSCOPE, Sensor.TYPE_MAGNETIC_FIELD,
                       Sensor.TYPE_LIGHT, Sensor.TYPE_PRESSURE};
        for (int t : types) {
            Sensor s = sm.getDefaultSensor(t);
            if (s != null) sensorsToCheck.add(s);
        }
        showStatus(getString(R.string.status_waiting));
        main.postDelayed(this::finishSensorCheck, SENSOR_CHECK_MS);
    }

    private void finishSensorCheck() {
        if (finished) return;
        StringBuilder note = new StringBuilder();
        boolean allReported = true;
        for (Sensor s : sensorsToCheck) {
            boolean ok = sensorsReported.contains(s.getType());
            allReported &= ok;
            note.append(ok ? "✓ " : "✗ ").append(s.getName()).append("\n");
        }
        if (sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) == null) allReported = false;
        finishWith(allReported ? Result.PASS : Result.FAIL, note.toString().trim());
    }

    private void runBatteryCheck() {
        BatteryInfo b = BatteryInfo.read(this);
        finishWith(b.isHealthy() ? Result.PASS : Result.FAIL, DiagnosticsReport.batteryNote(this, b));
    }

    // ── Audio outputs ─────────────────────────────────────────────────────
    private void setUpEarpiece() {
        AudioManager audio = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        for (AudioDeviceInfo device : audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
            if (device.getType() == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE) earpiece = device;
        }
        if (earpiece == null) {
            finishWith(Result.SKIPPED, getString(R.string.diag_note_no_hardware));
            return;
        }
        setUpManual(R.string.diag_earpiece_instructions, R.string.diag_action_play, this::playEarpiece, true);
    }

    private void playEarpiece() {
        short[] pcm = sine(TONE_RATE);
        playPcm(pcm, AudioFormat.CHANNEL_OUT_MONO, AudioAttributes.USAGE_VOICE_COMMUNICATION, earpiece);
    }

    /** One second on the left channel only, then one second on the right. */
    private void playStereo() {
        short[] tone = sine(TONE_RATE);
        short[] pcm = new short[tone.length * 4];
        for (int i = 0; i < tone.length; i++) {
            pcm[2 * i] = tone[i];
            pcm[2 * (tone.length + i) + 1] = tone[i];
        }
        playPcm(pcm, AudioFormat.CHANNEL_OUT_STEREO, AudioAttributes.USAGE_MEDIA, null);
        showStatus(getString(R.string.diag_stereo_left));
        main.postDelayed(() -> showStatus(getString(R.string.diag_stereo_right)), 1000);
    }

    // ── Camera: handled by the phone's own camera app, so no camera permission ──
    private void openCamera() {
        try {
            startActivity(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA));
        } catch (ActivityNotFoundException | SecurityException e) {
            finishWith(Result.SKIPPED, getString(R.string.diag_note_no_hardware));
        }
    }

    // ── Charging ──────────────────────────────────────────────────────────
    private final Runnable chargingTick = new Runnable() {
        @Override public void run() {
            if (finished) return;
            BatteryInfo b = BatteryInfo.read(DiagnosticTestActivity.this);
            if (b.plugged != 0) {
                finishWith(Result.PASS, DiagnosticsReport.batteryNote(DiagnosticTestActivity.this, b));
                return;
            }
            main.postDelayed(this, 1000);
        }
    };

    private void setUpCharging() {
        binding.tvDiagInstructions.setText(R.string.diag_charging_instructions);
        binding.btnDiagPass.setVisibility(View.GONE);
        showStatus(getString(R.string.status_waiting));
    }

    // ── GPS ───────────────────────────────────────────────────────────────
    private void setUpGps() {
        if (!getPackageManager().hasSystemFeature(PackageManager.FEATURE_LOCATION_GPS)) {
            finishWith(Result.SKIPPED, getString(R.string.diag_note_no_hardware));
            return;
        }
        binding.tvDiagInstructions.setText(R.string.diag_gps_instructions);
        binding.btnDiagPass.setVisibility(View.GONE);
        showStatus(getString(R.string.status_waiting));
    }

    private boolean locationGranted() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void startGps() {
        if (!locationGranted()) {
            if (!askedPermission) {
                askedPermission = true;
                locationPermission.launch(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION});
            }
            return;
        }
        LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (!lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            showStatus(getString(R.string.status_gps_disabled));
            return;
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            gpsListener = location -> finishWith(Result.PASS, getString(R.string.diag_gps_note,
                    satellites, location.getAccuracy()));
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, gpsListener, Looper.getMainLooper());
            gnss = new GnssStatus.Callback() {
                @Override public void onSatelliteStatusChanged(GnssStatus status) {
                    satellites = status.getSatelliteCount();
                    showStatus(getString(R.string.diag_gps_status, satellites));
                }
            };
            lm.registerGnssStatusCallback(gnss, main);
        }
    }

    private void stopGps() {
        LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (gpsListener != null) lm.removeUpdates(gpsListener);
        if (gnss != null) lm.unregisterGnssStatusCallback(gnss);
        gpsListener = null;
        gnss = null;
    }

    // ── NFC ───────────────────────────────────────────────────────────────
    private void setUpNfc() {
        if (NfcAdapter.getDefaultAdapter(this) == null) {
            finishWith(Result.SKIPPED, getString(R.string.diag_note_no_hardware));
            return;
        }
        binding.tvDiagInstructions.setText(R.string.diag_nfc_instructions);
        binding.btnDiagPass.setVisibility(View.GONE);
    }

    private boolean nfcReading;

    private void startNfc() {
        NfcAdapter nfc = NfcAdapter.getDefaultAdapter(this);
        if (nfc == null || finished) return;
        if (!nfc.isEnabled()) {
            showStatus(getString(R.string.diag_nfc_off));
            binding.btnDiagAction.setVisibility(View.VISIBLE);
            binding.btnDiagAction.setText(R.string.diag_action_settings);
            binding.btnDiagAction.setOnClickListener(v -> {
                try { startActivity(new Intent(Settings.ACTION_NFC_SETTINGS)); }
                catch (ActivityNotFoundException ignored) {}
            });
            return;
        }
        binding.btnDiagAction.setVisibility(View.GONE);
        showStatus(getString(R.string.status_waiting));
        nfcReading = true;
        nfc.enableReaderMode(this, tag -> runOnUiThread(() -> finishWith(Result.PASS, null)),
                NfcAdapter.FLAG_READER_NFC_A | NfcAdapter.FLAG_READER_NFC_B
                        | NfcAdapter.FLAG_READER_NFC_F | NfcAdapter.FLAG_READER_NFC_V, null);
    }

    private void stopNfc() {
        // Android throws if reader mode is turned off on a destroyed activity, and
        // releaseHardware() runs again from onDestroy.
        if (!nfcReading) return;
        nfcReading = false;
        NfcAdapter nfc = NfcAdapter.getDefaultAdapter(this);
        if (nfc != null) nfc.disableReaderMode(this);
    }

    // ── Fingerprint / face ────────────────────────────────────────────────
    private void setUpBiometric() {
        int allowed = BiometricManager.Authenticators.BIOMETRIC_WEAK;
        if (BiometricManager.from(this).canAuthenticate(allowed) != BiometricManager.BIOMETRIC_SUCCESS) {
            finishWith(Result.SKIPPED, getString(R.string.diag_note_no_biometric));
            return;
        }
        setUpManual(R.string.diag_biometric_instructions, R.string.diag_action_start, this::askBiometric, true);
        binding.btnDiagPass.setVisibility(View.GONE);
    }

    private void askBiometric() {
        if (finished || isFinishing()) return;
        new BiometricPrompt(this, ContextCompat.getMainExecutor(this), new BiometricPrompt.AuthenticationCallback() {
            @Override public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                finishWith(Result.PASS, null);
            }
        }).authenticate(new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.diag_biometric_title))
                .setNegativeButtonText(getString(android.R.string.cancel))
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
                .build());
    }

    // ── Sensors (proximity + sensor presence check) ──────────────────────
    private void registerTestSensors() {
        if (test == DiagTest.PROXIMITY) {
            Sensor p = sm.getDefaultSensor(Sensor.TYPE_PROXIMITY);
            if (p != null) sm.registerListener(this, p, SensorManager.SENSOR_DELAY_NORMAL);
        } else {
            for (Sensor s : sensorsToCheck) sm.registerListener(this, s, SensorManager.SENSOR_DELAY_NORMAL);
        }
    }

    @Override public void onSensorChanged(SensorEvent ev) {
        if (finished) return;
        if (test == DiagTest.PROXIMITY) {
            boolean near = ev.values[0] < ev.sensor.getMaximumRange() * 0.5f || ev.values[0] == 0f;
            showStatus(getString(near ? R.string.proximity_near_word : R.string.proximity_far_word));
            if (near) proximityWasNear = true;
            else if (proximityWasNear && !proximityPassed) {
                proximityPassed = true;
                finishWith(Result.PASS, null);
            }
        } else if (!sensorsReported.contains(ev.sensor.getType())) {
            sensorsReported.add(ev.sensor.getType());
            showStatus(sensorsReported.size() + " / " + sensorsToCheck.size());
            if (sensorsReported.size() == sensorsToCheck.size()) {
                main.removeCallbacksAndMessages(null);
                finishSensorCheck();
            }
        }
    }

    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    // ── Actions: tone / vibration / torch ─────────────────────────────────
    private static final int TONE_RATE = 44100;

    /** One second of 1 kHz with 20 ms fades, so it doesn't click. */
    private static short[] sine(int rate) {
        short[] pcm = new short[rate];
        for (int i = 0; i < rate; i++) {
            double env = Math.min(1.0, Math.min(i, rate - i) / (rate * 0.02));
            pcm[i] = (short) (Math.sin(2 * Math.PI * 1000 * i / rate) * 0.8 * env * Short.MAX_VALUE);
        }
        return pcm;
    }

    private void playTone() {
        playPcm(sine(TONE_RATE), AudioFormat.CHANNEL_OUT_MONO, AudioAttributes.USAGE_MEDIA, null);
    }

    private void playPcm(short[] pcm, int channels, int usage, @Nullable AudioDeviceInfo device) {
        stopTone();
        toneTrack = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(usage)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(new AudioFormat.Builder()
                        .setSampleRate(TONE_RATE)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(channels).build())
                .setBufferSizeInBytes(pcm.length * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build();
        if (device != null) toneTrack.setPreferredDevice(device);
        toneTrack.write(pcm, 0, pcm.length);
        toneTrack.play();
    }

    private void stopTone() {
        if (toneTrack != null) {
            try { toneTrack.stop(); } catch (IllegalStateException ignored) {}
            toneTrack.release();
            toneTrack = null;
        }
    }

    private void vibrate() {
        Vibrator v;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibratorManager vm = (VibratorManager) getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            v = vm == null ? null : vm.getDefaultVibrator();
        } else {
            v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        }
        if (v == null || !v.hasVibrator()) {
            finishWith(Result.SKIPPED, getString(R.string.diag_note_no_vibrator));
            return;
        }
        v.vibrate(VibrationEffect.createWaveform(new long[]{0, 400, 200, 400, 200, 400}, -1));
    }

    private void flashTorch() {
        CameraManager cm = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
        try {
            cm.setTorchMode(torchCameraId, true);
            main.postDelayed(this::torchOff, 1500);
        } catch (CameraAccessException | RuntimeException e) {
            finishWith(Result.FAIL, String.valueOf(e.getMessage()));
        }
    }

    private void torchOff() {
        if (torchCameraId == null) return;
        try {
            ((CameraManager) getSystemService(Context.CAMERA_SERVICE)).setTorchMode(torchCameraId, false);
        } catch (CameraAccessException | RuntimeException ignored) {}
    }

    private void releaseHardware() {
        if (sm != null) sm.unregisterListener(this);
        if (soundMeter != null) soundMeter.stop();
        main.removeCallbacks(chargingTick);
        stopGps();
        stopNfc();
        stopTone();
        torchOff();
    }

    // ── Finishing ─────────────────────────────────────────────────────────
    @Nullable private String passNote() {
        if (test == DiagTest.MULTITOUCH) return getString(R.string.diag_multitouch_status, multitouchMax);
        if (test == DiagTest.MICROPHONE) return micNote();
        return null;
    }

    @Nullable private String micNote() {
        if (Float.isNaN(micMin)) return null;
        return String.format(Locale.US, "\u2066%.0f–%.0f dB\u2069", micMin, micMax);
    }

    private void showStatus(String text) {
        binding.tvDiagStatus.setVisibility(View.VISIBLE);
        binding.tvDiagStatus.setText(text);
    }

    private void askOnBack() {
        if (finished) { finish(); return; }
        binding.panel.setVisibility(View.VISIBLE);
        MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(test.title)
                .setMessage(R.string.diag_back_question)
                .setPositiveButton(R.string.diag_btn_fail, (d, w) -> finishWith(Result.FAIL, passNote()))
                .setNegativeButton(R.string.diag_btn_skip, (d, w) -> finishWith(Result.SKIPPED, null));
        if (getIntent().getBooleanExtra(EXTRA_IN_SEQUENCE, false)) {
            dialog.setNeutralButton(R.string.diag_btn_stop_run, (d, w) -> {
                finished = true;
                releaseHardware();
                setResult(RESULT_CANCELED);
                finish();
            });
        } else {
            dialog.setNeutralButton(R.string.diag_btn_continue, null);
        }
        dialog.show();
    }

    private void finishWith(Result result, @Nullable String note) {
        if (finished) return;
        finished = true;
        releaseHardware();
        DiagnosticsStore.save(this, test, result, note);
        setResult(RESULT_OK, new Intent().putExtra(EXTRA_TEST, test.name()).putExtra(EXTRA_RESULT, result.name()));
        finish();
    }
}
