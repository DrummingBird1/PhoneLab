package com.sensolab.devicemonitor;

import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.os.Bundle;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.ArrayList;
import java.util.List;

/** Asks which sensor a new widget shows. */
public class ProbeWidgetConfigActivity extends AppCompatActivity {

    @Override protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        int id = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID);
        // Leaving without a choice removes the widget.
        setResult(RESULT_CANCELED);
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish();
            return;
        }
        List<Probe> probes = new ArrayList<>();
        for (Probe p : Probe.values()) if (ProbeWidgetProvider.offers(this, p)) probes.add(p);
        CharSequence[] names = new CharSequence[probes.size()];
        for (int i = 0; i < names.length; i++) names[i] = getString(probes.get(i).title);
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.widget_probe_choose)
                .setItems(names, (d, which) -> {
                    ProbeWidgetProvider.assign(this, id, probes.get(which));
                    setResult(RESULT_OK, new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id));
                    // A first reading now, so the new widget does not sit empty until tapped.
                    startActivity(new Intent(this, ProbeWidgetRefreshActivity.class)
                            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id));
                    finish();
                })
                .setOnCancelListener(d -> finish())
                .show();
    }
}
