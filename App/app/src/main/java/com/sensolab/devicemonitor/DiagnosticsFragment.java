package com.sensolab.devicemonitor;

import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import java.util.concurrent.ExecutorService;
import android.util.Log;
import android.os.Looper;
import android.os.Handler;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.sensolab.devicemonitor.databinding.FragmentDiagnosticsBinding;
import com.sensolab.devicemonitor.databinding.ItemDiagTestBinding;
import java.io.File;
import java.io.IOException;
import java.text.DateFormat;
import java.util.Date;
import java.util.List;

/**
 * "Check this phone" mode: guided hardware tests (touch, display, speaker, mic, vibration,
 * buttons, proximity, flashlight, sensors, battery) with a shareable pass/fail report —
 * aimed at people buying or selling a used phone.
 */
public class DiagnosticsFragment extends Fragment {

    private static final String STATE_SEQUENCE = "sequence_index";

    private FragmentDiagnosticsBinding binding;
    /** Index of the next test in a "Start full check" run, or -1 when not running a sequence. */
    private int sequenceIndex = -1;
    private DiagTrack track = DiagTrack.FULL;
    private static final String STATE_TRACK = "sequence_track";
    private static final String STATE_USED = "used_check";
    /** The run is a used-phone check: measure the phone after the tests and share one PDF. */
    private boolean usedCheck;
    private volatile boolean leaving;

    private final ActivityResultLauncher<Intent> runTest = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), this::onTestFinished);

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inf, @Nullable ViewGroup c, @Nullable Bundle s) {
        binding = FragmentDiagnosticsBinding.inflate(inf, c, false);
        if (s != null) {
            sequenceIndex = s.getInt(STATE_SEQUENCE, -1);
            track = DiagTrack.values()[s.getInt(STATE_TRACK, DiagTrack.FULL.ordinal())];
            usedCheck = s.getBoolean(STATE_USED);
        }
        binding.btnDiagStart.setOnClickListener(v -> chooseTrack());
        binding.btnDiagUsed.setOnClickListener(v -> confirmAndRun(DiagTrack.BUYING, true));
        binding.btnDiagShare.setOnClickListener(v -> chooseReport());
        binding.btnDiagHistory.setOnClickListener(v -> showHistory());
        binding.btnDiagReset.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                .setMessage(R.string.diag_reset_confirm)
                .setPositiveButton(R.string.diag_btn_reset, (d, w) -> {
                    DiagnosticsStore.clear(requireContext());
                    render();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show());
        return binding.getRoot();
    }

    @Override public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt(STATE_SEQUENCE, sequenceIndex);
        out.putInt(STATE_TRACK, track.ordinal());
        out.putBoolean(STATE_USED, usedCheck);
    }

    @Override public void onResume() {
        super.onResume();
        render();
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        leaving = true; // nobody is waiting for the measurements any more
        binding = null;
    }

    private void render() {
        if (binding == null) return;
        Context ctx = requireContext();
        binding.diagList.removeAllViews();
        int pass = 0, fail = 0, skipped = 0, notRun = 0;
        LayoutInflater inf = LayoutInflater.from(ctx);
        for (DiagTest t : DiagTest.values()) {
            DiagnosticsStore.Result r = DiagnosticsStore.result(ctx, t);
            switch (r) {
                case PASS:    pass++; break;
                case FAIL:    fail++; break;
                case SKIPPED: skipped++; break;
                default:      notRun++; break;
            }
            ItemDiagTestBinding row = ItemDiagTestBinding.inflate(inf, binding.diagList, false);
            row.diagIcon.setImageResource(t.icon);
            row.diagTitle.setText(t.title);
            row.diagDesc.setText(t.description);
            row.diagResultIcon.setImageResource(r.icon);
            row.diagResultIcon.setContentDescription(getString(r.label));
            row.diagResultIcon.setColorFilter(ContextCompat.getColor(ctx, colorFor(r)));
            String note = DiagnosticsStore.note(ctx, t);
            if (!note.isEmpty()) {
                row.diagNote.setText(note);
                row.diagNote.setVisibility(View.VISIBLE);
            }
            row.getRoot().setOnClickListener(v -> {
                sequenceIndex = -1;
                runTest.launch(DiagnosticTestActivity.intent(ctx, t));
            });
            binding.diagList.addView(row.getRoot());
        }
        binding.tvDiagSummary.setText(getString(R.string.diag_summary, pass, fail, skipped, notRun));
    }

    private static int colorFor(DiagnosticsStore.Result r) {
        switch (r) {
            case PASS: return R.color.gauge_ok;
            case FAIL: return R.color.gauge_hot;
            case SKIPPED: return R.color.gauge_warn;
            default: return R.color.outline;
        }
    }

    private void onTestFinished(ActivityResult result) {
        if (sequenceIndex < 0) return;
        if (result.getResultCode() != android.app.Activity.RESULT_OK) {
            sequenceIndex = -1; // user backed out of the run entirely
            DiagnosticsStore.archive(requireContext()); // keep what was tested
            return;
        }
        sequenceIndex++;
        if (sequenceIndex >= track.size()) {
            sequenceIndex = -1;
            DiagnosticsStore.archive(requireContext());
            if (usedCheck) measureAndShare();
            return;
        }
        launchNext();
    }

    private void measureAndShare() {
        Context app = requireContext().getApplicationContext();
        setMeasuring(true);
        leaving = false;
        ExecutorService io = NamedThreads.singleThread("UsedCheck");
        io.execute(() -> {
            String summary = DeviceSummary.measure(app, () -> leaving);
            if (summary != null) DiagnosticsStore.setDeviceSummary(app, summary);
            new Handler(Looper.getMainLooper()).post(() -> {
                if (binding == null) return;
                setMeasuring(false);
                if (summary != null && isResumed()) shareFile(true);
            });
        });
        io.shutdown();
    }

    private void setMeasuring(boolean on) {
        binding.tvDiagMeasuring.setVisibility(on ? View.VISIBLE : View.GONE);
        binding.btnDiagUsed.setEnabled(!on);
        binding.btnDiagStart.setEnabled(!on);
        binding.getRoot().setKeepScreenOn(on);
    }

    private void launchNext() {
        if (sequenceIndex < 0 || sequenceIndex >= track.size()) return;
        runTest.launch(DiagnosticTestActivity.sequenceIntent(requireContext(), track.get(sequenceIndex)));
    }

    private void chooseTrack() {
        CharSequence[] names = new CharSequence[DiagTrack.values().length];
        for (DiagTrack t : DiagTrack.values()) {
            names[t.ordinal()] = getString(R.string.diag_track_item, getString(t.title), t.size());
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.diag_btn_start_all)
                .setItems(names, (d, which) -> confirmAndRun(DiagTrack.values()[which], false))
                .show();
    }

    /** A run starts from a clean sheet, so ask before erasing results that are there. */
    private void confirmAndRun(DiagTrack chosen, boolean used) {
        boolean any = false;
        for (DiagTest t : DiagTest.values()) {
            any |= DiagnosticsStore.result(requireContext(), t) != DiagnosticsStore.Result.NOT_RUN;
        }
        if (!any) {
            run(chosen, used);
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setMessage(R.string.diag_start_confirm)
                .setPositiveButton(android.R.string.ok, (d, w) -> run(chosen, used))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void run(DiagTrack chosen, boolean used) {
        usedCheck = used;
        DiagnosticsStore.clear(requireContext());
        render();
        track = chosen;
        sequenceIndex = 0;
        launchNext();
    }

    private void chooseReport() {
        CharSequence[] kinds = {getString(R.string.diag_report_image), getString(R.string.diag_report_pdf),
                getString(R.string.diag_report_text)};
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.diag_btn_share)
                .setItems(kinds, (d, which) -> {
                    if (which == 2) shareText();
                    else shareFile(which == 1);
                })
                .show();
    }

    private void shareFile(boolean pdf) {
        Context ctx = requireContext();
        ExecutorService io = NamedThreads.singleThread("Report");
        io.execute(() -> {
            File made = null;
            try {
                made = pdf ? ReportRenderer.pdf(ctx) : ReportRenderer.png(ctx);
            } catch (IOException e) {
                Log.w("Senstrument", "report", e);
            }
            File file = made;
            new Handler(Looper.getMainLooper()).post(() -> {
                if (isResumed()) send(file, pdf);
            });
        });
        io.shutdown();
    }

    private void send(@Nullable File file, boolean pdf) {
        Context ctx = requireContext();
        if (file == null) {
            Toast.makeText(ctx, R.string.diag_report_failed, Toast.LENGTH_LONG).show();
            return;
        }
        Uri uri = FileProvider.getUriForFile(ctx, ctx.getPackageName() + ".fileprovider", file);
        Intent send = new Intent(Intent.ACTION_SEND)
                .setType(pdf ? "application/pdf" : "image/png")
                .putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        send.setClipData(ClipData.newRawUri("", uri));
        startActivity(Intent.createChooser(send, getString(R.string.diag_btn_share)));
    }

    private void showHistory() {
        List<DiagHistory.Entry> history = DiagnosticsStore.history(requireContext());
        StringBuilder sb = new StringBuilder();
        DateFormat format = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
        for (int i = 0; i < history.size(); i++) {
            DiagHistory.Entry e = history.get(i);
            int pass = 0, fail = 0;
            for (String r : e.results.values()) {
                if (DiagnosticsStore.Result.PASS.name().equals(r)) pass++;
                else if (DiagnosticsStore.Result.FAIL.name().equals(r)) fail++;
            }
            sb.append(format.format(new Date(e.time))).append('\n')
              .append(getString(R.string.diag_score, Math.max(DiagHistory.score(pass, fail), 0), pass, pass + fail));
            if (i + 1 < history.size()) {
                for (String name : DiagHistory.changed(e, history.get(i + 1))) {
                    DiagTest test = testNamed(name);
                    if (test == null) continue;
                    DiagnosticsStore.Result now = DiagnosticsStore.Result.valueOf(e.results.get(name));
                    sb.append('\n').append(getString(R.string.diag_changed, getString(test.title), getString(now.label)));
                }
            }
            sb.append("\n\n");
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.diag_history)
                .setMessage(history.isEmpty() ? getString(R.string.diag_history_empty) : sb.toString().trim())
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    @Nullable private static DiagTest testNamed(String name) {
        for (DiagTest t : DiagTest.values()) if (t.name().equals(name)) return t;
        return null;
    }

    private void shareText() {
        Intent i = new Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_SUBJECT, getString(R.string.diag_report_title))
                .putExtra(Intent.EXTRA_TEXT, DiagnosticsReport.build(requireContext()));
        startActivity(Intent.createChooser(i, getString(R.string.diag_btn_share)));
    }
}
