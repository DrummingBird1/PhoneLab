package com.sensolab.devicemonitor;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.sensolab.devicemonitor.databinding.ActivityRecordingBinding;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;

/** Graph of one saved recording, optionally with a second one laid over it. */
public class RecordingViewActivity extends AppCompatActivity {

    private static final String EXTRA_FILE = "file";
    private static final String EXTRA_OTHER = "other";
    private static final String STATE_TRACK = "track";
    private static final String STATE_COLUMN = "column";
    /** Points kept per sensor; longer recordings are thinned, never cut. */
    private static final int MAX_POINTS = 50_000;
    private static final int FFT_SIZE = 1024;

    private ActivityRecordingBinding binding;
    private RecordingData data, other;
    private int track, column = -1;

    public static Intent intent(Context c, File file) {
        return new Intent(c, RecordingViewActivity.class).putExtra(EXTRA_FILE, file.getName());
    }

    public static Intent intent(Context c, File file, File compareWith) {
        return intent(c, file).putExtra(EXTRA_OTHER, compareWith.getName());
    }

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        binding = ActivityRecordingBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Screens.edgeToEdge(this, binding.root);
        String name = getIntent().getStringExtra(EXTRA_FILE);
        String second = getIntent().getStringExtra(EXTRA_OTHER);
        binding.toolbar.setTitle(second == null ? name : name + " / " + second);
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        if (state != null) {
            track = state.getInt(STATE_TRACK);
            column = state.getInt(STATE_COLUMN, -1);
        }
        binding.summary.setText(R.string.status_waiting);
        binding.btnTrack.setOnClickListener(v -> chooseTrack());
        binding.btnColumn.setOnClickListener(v -> chooseColumn());

        ExecutorService io = NamedThreads.singleThread("RecordingRead");
        io.execute(() -> {
            RecordingData a = load(name);
            RecordingData b = second == null ? null : load(second);
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                data = a;
                other = b;
                if (state == null && a != null) track = busiestTrack(a);
                render();
            });
        });
        io.shutdown();
    }

    @Override protected void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt(STATE_TRACK, track);
        out.putInt(STATE_COLUMN, column);
    }

    /** Only files inside the recordings folder are read, whatever the intent says. */
    @Nullable private RecordingData load(@Nullable String name) {
        if (name == null || !name.equals(new File(name).getName())) return null;
        File file = new File(Recordings.dir(this), name);
        try (Reader r = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
            return RecordingData.read(r, MAX_POINTS);
        } catch (IOException e) {
            return null;
        }
    }

    /** The sensor with the most rows is the one worth opening on. */
    private static int busiestTrack(RecordingData d) {
        int best = 0;
        for (int i = 1; i < d.tracks().size(); i++) {
            if (d.tracks().get(i).size() > d.tracks().get(best).size()) best = i;
        }
        return best;
    }

    private void render() {
        if (data == null || data.tracks().isEmpty()) {
            binding.summary.setText(R.string.rec_empty_file);
            binding.btnTrack.setVisibility(View.GONE);
            binding.btnColumn.setVisibility(View.GONE);
            return;
        }
        List<RecordingData.Track> tracks = data.tracks();
        track = Math.min(track, tracks.size() - 1);
        RecordingData.Track t = tracks.get(track);
        if (column >= t.columns()) column = -1;
        binding.summary.setText(getString(R.string.rec_summary, Formatters.duration(data.durationSeconds()),
                t.size(), t.sampleRateHz(), data.markers()));
        binding.btnTrack.setText(t.name);
        binding.btnColumn.setText(columnName(t, column));
        float[] values = t.column(column);
        RecordingData.Track match = other == null ? null : other.track(t.name);
        binding.graph.setData(values, match == null ? null : match.column(column));
        binding.graph.setTimeline(t.durationSeconds(), t.positions(data.markerStamps()));
        double[] s = t.stats(column);
        binding.stats.setText(s == null ? "" : String.format(Locale.US, "%s \u2068%.2f\u2069   %s \u2068%.2f\u2069\n%s \u2068%.2f\u2069   RMS %.2f",
                getString(R.string.stat_min), s[0], getString(R.string.stat_max), s[2],
                getString(R.string.stat_avg), s[1], s[3]));
        binding.route.setVisibility(t.isGps() ? View.VISIBLE : View.GONE);
        if (t.isGps()) binding.route.setRoute(t.column(0), t.column(1));
        // A spectrum of positions means nothing.
        renderSpectrum(t.isGps() ? new float[0] : t.headColumn(column), t.sampleRateHz());
    }

    private void renderSpectrum(float[] values, float rate) {
        boolean enough = values.length >= FFT_SIZE && rate > 0;
        int visibility = enough ? View.VISIBLE : View.GONE;
        binding.spectrumTitle.setVisibility(visibility);
        binding.spectrum.setVisibility(visibility);
        binding.spectrumInfo.setVisibility(visibility);
        if (!enough) return;
        float[] magnitude = Fft.magnitudes(values, FFT_SIZE);
        binding.spectrum.setData(magnitude);
        binding.spectrumInfo.setText(getString(R.string.rec_spectrum_info,
                Fft.peakBin(magnitude) * rate / FFT_SIZE, rate / 2f));
    }

    private String columnName(RecordingData.Track t, int c) {
        if (t.isGps()) {
            int[] names = {R.string.rec_gps_distance, R.string.rec_gps_north,
                    R.string.rec_gps_east, R.string.rec_gps_altitude};
            if (c + 1 < names.length) return getString(names[c + 1]);
        }
        return c < 0 ? getString(R.string.rec_magnitude) : String.format(Locale.US, "v%d", c + 1);
    }

    private void chooseTrack() {
        if (data == null) return;
        List<RecordingData.Track> tracks = data.tracks();
        CharSequence[] names = new CharSequence[tracks.size()];
        for (int i = 0; i < names.length; i++) names[i] = tracks.get(i).name;
        new MaterialAlertDialogBuilder(this).setItems(names, (d, which) -> {
            track = which;
            column = -1;
            render();
        }).show();
    }

    private void chooseColumn() {
        if (data == null || data.tracks().isEmpty()) return;
        RecordingData.Track t = data.tracks().get(track);
        int n = t.columns();
        CharSequence[] names = new CharSequence[n + 1];
        for (int i = 0; i <= n; i++) names[i] = columnName(t, i - 1);
        new MaterialAlertDialogBuilder(this).setItems(names, (d, which) -> {
            column = which - 1;
            render();
        }).show();
    }
}
