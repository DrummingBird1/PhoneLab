package com.sensolab.devicemonitor;

import android.content.Context;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.text.format.Formatter;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.PopupMenu;
import androidx.fragment.app.Fragment;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.sensolab.devicemonitor.databinding.FragmentRecordingsBinding;
import com.sensolab.devicemonitor.databinding.ItemRecordingBinding;
import java.io.File;
import java.util.ArrayList;
import java.util.Date;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Set up and run a recording, and manage the saved files. */
public class RecordingsFragment extends Fragment implements RecordingController.Ui {

    private static final int[] RATE_LABELS = {R.string.rec_rate_slow, R.string.rec_rate_normal, R.string.rec_rate_fast};

    private FragmentRecordingsBinding binding;
    private RecordingController controller;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inf, @Nullable ViewGroup parent, @Nullable Bundle state) {
        binding = FragmentRecordingsBinding.inflate(inf, parent, false);
        Context ctx = requireContext();
        controller = new RecordingController(ctx, this);
        binding.btnRecord.setOnClickListener(v -> controller.toggle());
        binding.btnMark.setOnClickListener(v -> {
            controller.mark();
            Snackbar.make(v, R.string.rec_marked, Snackbar.LENGTH_SHORT).show();
        });
        binding.btnSensors.setOnClickListener(v -> chooseSensors());
        binding.btnRate.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.rec_rate)
                .setSingleChoiceItems(rateLabels(), RecordingSetup.rate(requireContext()), (d, which) -> {
                    RecordingSetup.setRate(requireContext(), which);
                    renderSetup();
                    d.dismiss();
                })
                .show());
        binding.btnLimit.setOnClickListener(v -> {
            int[] limits = RecordingSetup.LIMITS;
            CharSequence[] names = new CharSequence[limits.length];
            int chosen = 0;
            for (int i = 0; i < limits.length; i++) {
                names[i] = limitLabel(limits[i]);
                if (limits[i] == RecordingSetup.limitMinutes(requireContext())) chosen = i;
            }
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.rec_limit)
                    .setSingleChoiceItems(names, chosen, (d, which) -> {
                        RecordingSetup.setLimitMinutes(requireContext(), limits[which]);
                        renderSetup();
                        d.dismiss();
                    })
                    .show();
        });
        binding.switchMotion.setChecked(RecordingSetup.waitsForMotion(ctx));
        binding.switchMotion.setOnCheckedChangeListener((b, on) ->
                RecordingSetup.setWaitsForMotion(requireContext(), on));
        return binding.getRoot();
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override public void onResume() {
        super.onResume();
        renderSetup();
        renderList();
        controller.attach();
    }

    @Override public void onPause() {
        super.onPause();
        controller.detach(); // the recording itself keeps running in its foreground service
    }

    private CharSequence[] rateLabels() {
        CharSequence[] out = new CharSequence[RATE_LABELS.length];
        for (int i = 0; i < out.length; i++) out[i] = getString(RATE_LABELS[i]);
        return out;
    }

    private String limitLabel(int minutes) {
        return minutes == 0 ? getString(R.string.rec_limit_none) : getString(R.string.rec_limit_minutes, minutes);
    }

    private void renderSetup() {
        Context ctx = requireContext();
        binding.btnSensors.setText(getString(R.string.rec_sensors_count, RecordingSetup.probes(ctx).size()));
        binding.btnRate.setText(getString(R.string.rec_rate_now, getString(RATE_LABELS[RecordingSetup.rate(ctx)])));
        binding.btnLimit.setText(getString(R.string.rec_limit_now, limitLabel(RecordingSetup.limitMinutes(ctx))));
    }

    private void chooseSensors() {
        Context ctx = requireContext();
        List<Probe> options = new ArrayList<>();
        for (Probe p : Probe.values()) {
            if (RecordingSetup.recordable(p) && ProbeHub.isPresent(ctx, p)) options.add(p);
        }
        Set<Probe> chosen = RecordingSetup.probes(ctx);
        CharSequence[] names = new CharSequence[options.size()];
        boolean[] checked = new boolean[options.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = getString(options.get(i).title);
            checked[i] = chosen.contains(options.get(i));
        }
        new MaterialAlertDialogBuilder(ctx)
                .setTitle(R.string.rec_sensors)
                .setMultiChoiceItems(names, checked, (d, which, on) -> checked[which] = on)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    Set<Probe> out = EnumSet.noneOf(Probe.class);
                    for (int i = 0; i < checked.length; i++) if (checked[i]) out.add(options.get(i));
                    RecordingSetup.setProbes(requireContext(), out);
                    renderSetup();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void renderList() {
        if (binding == null) return;
        Context ctx = requireContext();
        List<File> files = Recordings.list(ctx);
        binding.tvEmpty.setVisibility(files.isEmpty() ? View.VISIBLE : View.GONE);
        binding.list.removeAllViews();
        LayoutInflater inf = LayoutInflater.from(ctx);
        for (File file : files) {
            ItemRecordingBinding row = ItemRecordingBinding.inflate(inf, binding.list, false);
            row.name.setText(file.getName());
            row.info.setText(DateFormat.getMediumDateFormat(ctx).format(new Date(file.lastModified()))
                    + " " + DateFormat.getTimeFormat(ctx).format(new Date(file.lastModified()))
                    + " · " + Formatter.formatShortFileSize(ctx, file.length()));
            row.getRoot().setOnClickListener(v -> startActivity(RecordingViewActivity.intent(ctx, file)));
            row.btnMenu.setOnClickListener(v -> menu(v, file));
            binding.list.addView(row.getRoot());
        }
    }

    private void menu(View anchor, File file) {
        PopupMenu menu = new PopupMenu(anchor.getContext(), anchor);
        menu.getMenu().add(0, 1, 0, R.string.rec_share);
        menu.getMenu().add(0, 2, 1, R.string.rec_rename);
        menu.getMenu().add(0, 3, 2, R.string.rec_compare);
        menu.getMenu().add(0, 4, 3, R.string.rec_delete);
        menu.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1: startActivity(CsvRecorder.shareIntent(requireContext(), file)); break;
                case 2: rename(file); break;
                case 3: compare(file); break;
                default: delete(file); break;
            }
            return true;
        });
        menu.show();
    }

    private void rename(File file) {
        EditText input = new EditText(requireContext());
        input.setText(file.getName());
        input.setSingleLine();
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.rec_rename)
                .setView(input)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    String name = Recordings.cleanName(input.getText().toString());
                    // cleanName() already guarantees this; checked again where the path is built.
                    File target = null;
                    if (name != null && !name.contains("..") && !name.contains("/") && !name.contains("\\")) {
                        target = new File(file.getParentFile(), name);
                    }
                    // Never overwrite another recording.
                    if (target == null || target.exists() || !file.renameTo(target)) {
                        if (getView() != null) {
                            Snackbar.make(getView(), R.string.rec_rename_failed, Snackbar.LENGTH_LONG).show();
                        }
                    }
                    renderList();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void compare(File file) {
        List<File> others = Recordings.list(requireContext());
        others.remove(file);
        if (others.isEmpty()) {
            if (getView() != null) Snackbar.make(getView(), R.string.rec_compare_none, Snackbar.LENGTH_LONG).show();
            return;
        }
        CharSequence[] names = new CharSequence[others.size()];
        for (int i = 0; i < names.length; i++) names[i] = others.get(i).getName();
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.rec_compare)
                .setItems(names, (d, which) -> startActivity(
                        RecordingViewActivity.intent(requireContext(), file, others.get(which))))
                .show();
    }

    private void delete(File file) {
        new MaterialAlertDialogBuilder(requireContext())
                .setMessage(getString(R.string.rec_delete_confirm, file.getName()))
                .setPositiveButton(R.string.rec_delete, (d, w) -> {
                    if (!file.delete() && getView() != null) {
                        Snackbar.make(getView(), R.string.rec_delete_failed, Snackbar.LENGTH_LONG).show();
                    }
                    renderList();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    @Override public void showIdle() {
        if (binding == null) return;
        binding.btnRecord.setText(R.string.rec_btn_start);
        binding.tvStatus.setText(R.string.rec_status_idle);
        binding.btnMark.setVisibility(View.GONE);
    }

    @Override public void showRecording(String elapsed, int samples) {
        if (binding == null || !isAdded()) return;
        binding.btnRecord.setText(getString(R.string.rec_btn_stop, elapsed, samples));
        binding.tvStatus.setText(controller.isWaitingForMotion()
                ? getString(R.string.rec_waiting_motion)
                : getString(R.string.rec_status_active, elapsed, samples));
        binding.btnMark.setVisibility(View.VISIBLE);
    }

    @Override public void showSaved(String fileName, int samples) {
        if (binding == null || !isAdded()) return;
        binding.btnRecord.setText(R.string.rec_btn_start);
        binding.tvStatus.setText(getString(R.string.rec_status_saved, fileName, samples));
        binding.btnMark.setVisibility(View.GONE);
        renderList();
    }
}
