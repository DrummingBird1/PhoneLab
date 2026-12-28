package com.sensolab.devicemonitor;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.sensolab.devicemonitor.databinding.ActivityProbeBinding;
import java.util.EnumSet;
import java.util.Locale;

/** One probe full screen: live value, zoomable graph, min / average / max. */
public class ProbeActivity extends AppCompatActivity implements ProbeHub.Listener {

    private static final String EXTRA_PROBE = "probe";
    private static final String STATE_FROZEN = "frozen";

    private ActivityProbeBinding binding;
    private Probe probe;
    private ProbeHub hub;
    private boolean frozen;

    public static Intent intent(Context c, Probe p) {
        return new Intent(c, ProbeActivity.class).putExtra(EXTRA_PROBE, p.key);
    }

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        probe = Probe.byKey(getIntent().getStringExtra(EXTRA_PROBE));
        if (probe == null) {
            finish();
            return;
        }
        binding = ActivityProbeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Screens.edgeToEdge(this, binding.root);
        setTitle(probe.title);
        binding.toolbar.setTitle(probe.title);
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        frozen = state != null && state.getBoolean(STATE_FROZEN);
        binding.btnFreeze.setOnClickListener(v -> {
            frozen = !frozen;
            render();
        });
        binding.btnReset.setOnClickListener(v -> {
            ProbeHub.history(probe).reset();
            render();
        });
        hub = new ProbeHub(this, this);
    }

    @Override protected void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putBoolean(STATE_FROZEN, frozen);
    }

    @Override protected void onResume() {
        super.onResume();
        if (hub == null) return;
        hub.start(EnumSet.of(probe));
        render();
    }

    @Override protected void onPause() {
        if (hub != null) hub.stop();
        super.onPause();
    }

    private void render() {
        binding.btnFreeze.setText(frozen ? R.string.detail_resume : R.string.detail_freeze);
        Series s = ProbeHub.history(probe);
        binding.graph.setData(s.values());
        binding.stats.setText(s.count() == 0 ? getString(R.string.graph_empty)
                : String.format(Locale.US, "%s %.2f\n%s %.2f\n%s %.2f",
                        getString(R.string.stat_min), s.min(),
                        getString(R.string.stat_avg), s.average(),
                        getString(R.string.stat_max), s.max()));
    }

    @Override public void onState(@NonNull Probe p, @NonNull ProbeHub.State state) {
        if (state == ProbeHub.State.LIVE) return;
        binding.value.setText(R.string.value_placeholder);
        binding.unit.setText("");
        binding.detail.setText(ProbeText.of(state));
    }

    @Override public void onReading(@NonNull Probe p, @NonNull SensorReadouts.Readout r) {
        if (frozen) return;
        binding.value.setText(r.value);
        binding.unit.setText(r.unit == null ? "" : r.unit);
        binding.detail.setText(ProbeText.detail(r));
        render();
    }
}
