package com.sensolab.devicemonitor;

import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.media.MediaDrm;
import android.os.Build;
import android.os.Bundle;
import android.util.Size;
import android.view.Display;
import android.view.WindowManager;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.sensolab.devicemonitor.databinding.ActivityDetailsBinding;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ExecutorService;

/** Everything the system reports about sensors, cameras, display, codecs and DRM, as text. */
public class DeviceDetailsActivity extends AppCompatActivity {

    private static final UUID WIDEVINE = new UUID(0xedef8ba979d64aceL, 0xa3c827dcd51d21edL);

    @Override protected void onCreate(@Nullable Bundle s) {
        super.onCreate(s);
        ActivityDetailsBinding binding = ActivityDetailsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Screens.edgeToEdge(this, binding.root);
        binding.toolbar.setTitle(R.string.details_title);
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.tvDetails.setText(R.string.status_waiting);
        binding.tvDetails.setTextDirection(android.view.View.TEXT_DIRECTION_LTR);
        binding.btnShareDetails.setOnClickListener(v -> startActivity(Intent.createChooser(
                new Intent(Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, binding.tvDetails.getText().toString()),
                getString(R.string.details_share))));
        Display display = ((WindowManager) getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay();
        ExecutorService io = NamedThreads.singleThread("Details");
        io.execute(() -> {
            String text = describe(display);
            runOnUiThread(() -> {
                if (!isDestroyed()) binding.tvDetails.setText(text);
            });
        });
        io.shutdown();
    }

    /** Technical names are left in English, as in the exported specs. */
    private String describe(Display display) {
        StringBuilder sb = new StringBuilder();
        sb.append(Build.MANUFACTURER).append(' ').append(Build.MODEL)
          .append("\nAndroid ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(")\n");

        sb.append("\n== DISPLAY ==\n");
        for (Display.Mode m : display.getSupportedModes()) {
            sb.append(String.format(Locale.US, "%dx%d @ %.0f Hz\n",
                    m.getPhysicalWidth(), m.getPhysicalHeight(), m.getRefreshRate()));
        }
        Display.HdrCapabilities hdr = display.getHdrCapabilities();
        StringBuilder types = new StringBuilder();
        if (hdr != null) {
            for (int t : hdr.getSupportedHdrTypes()) {
                types.append(t == 1 ? "Dolby Vision " : t == 2 ? "HDR10 " : t == 3 ? "HLG " : t == 4 ? "HDR10+ " : "");
            }
        }
        sb.append("HDR: ").append(types.length() == 0 ? "none" : types.toString().trim()).append('\n');

        sb.append("\n== DRM ==\n");
        try {
            MediaDrm drm = new MediaDrm(WIDEVINE);
            sb.append("Widevine ").append(drm.getPropertyString("securityLevel")).append('\n');
            if (Build.VERSION.SDK_INT >= 28) drm.close(); else drm.release();
        } catch (Exception e) {
            sb.append("Widevine: unavailable\n");
        }

        sb.append("\n== CAMERAS ==\n");
        try {
            CameraManager cm = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
            for (String id : cm.getCameraIdList()) {
                CameraCharacteristics c = cm.getCameraCharacteristics(id);
                Integer facing = c.get(CameraCharacteristics.LENS_FACING);
                Size pixels = c.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE);
                float[] focal = c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS);
                float[] aperture = c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES);
                sb.append('#').append(id).append(' ')
                  .append(facing == null ? "?" : facing == 0 ? "front" : facing == 1 ? "back" : "external");
                if (pixels != null) {
                    sb.append(String.format(Locale.US, ", %.1f MP (%dx%d)",
                            pixels.getWidth() * (double) pixels.getHeight() / 1e6, pixels.getWidth(), pixels.getHeight()));
                }
                if (focal != null && focal.length > 0) sb.append(String.format(Locale.US, ", %.1f mm", focal[0]));
                if (aperture != null && aperture.length > 0) sb.append(String.format(Locale.US, ", f/%.1f", aperture[0]));
                sb.append('\n');
            }
        } catch (Exception e) {
            sb.append("unavailable\n");
        }

        SensorManager sm = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        sb.append("\n== SENSORS (").append(sm.getSensorList(Sensor.TYPE_ALL).size()).append(") ==\n");
        for (Sensor sensor : sm.getSensorList(Sensor.TYPE_ALL)) {
            sb.append(sensor.getName()).append("\n    ").append(sensor.getVendor())
              .append(String.format(Locale.US, " · %.2f mA", sensor.getPower())).append('\n');
        }

        sb.append("\n== CODECS ==\n");
        for (MediaCodecInfo info : new MediaCodecList(MediaCodecList.REGULAR_CODECS).getCodecInfos()) {
            sb.append(info.isEncoder() ? "enc " : "dec ").append(info.getName()).append('\n');
        }
        return sb.toString();
    }
}
