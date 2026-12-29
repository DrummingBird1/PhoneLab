package com.sensolab.devicemonitor;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.snackbar.Snackbar;
import com.sensolab.devicemonitor.databinding.FragmentMeasureBinding;
import com.sensolab.devicemonitor.databinding.ItemGroupBinding;
import com.sensolab.devicemonitor.databinding.ItemProbeBinding;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Every live value the phone offers, as cards the user can search, reorder and hide. */
public class MeasureFragment extends Fragment implements ProbeHub.Listener {

    private static final String KEY_ORDER = "measure_order";
    private static final String KEY_HIDDEN = "measure_hidden";

    private static final class Card {
        ProbeHub.State state = ProbeHub.State.WAITING;
        SensorReadouts.Readout reading;
    }

    private FragmentMeasureBinding binding;
    private ProbeHub hub;
    private final Map<Probe, Card> cards = new EnumMap<>(Probe.class);
    /** Rows of the grid: a {@link Probe.Group} header or a {@link Probe}. */
    private final List<Object> rows = new ArrayList<>();
    private final Adapter adapter = new Adapter();
    /** Readings arrive per sensor many times a second; the screen redraws them together. */
    private static final long REDRAW_MS = 250L;
    private final Set<Probe> changed = EnumSet.noneOf(Probe.class);
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable redraw = this::redrawChanged;
    private boolean redrawPending;
    private String query = "";

    private final ActivityResultLauncher<String[]> permissions = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), this::onPermissionResult);
    @Nullable private String requested;

    private SharedPreferences prefs() { return AppPrefs.get(requireContext()); }

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inf, @Nullable ViewGroup parent, @Nullable Bundle state) {
        binding = FragmentMeasureBinding.inflate(inf, parent, false);
        Context ctx = requireContext();
        hub = new ProbeHub(ctx, this);
        int columns = getResources().getInteger(R.integer.grid_columns);
        GridLayoutManager layout = new GridLayoutManager(ctx, columns);
        layout.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override public int getSpanSize(int position) {
                return rows.get(position) instanceof Probe ? 1 : columns;
            }
        });
        binding.grid.setLayoutManager(layout);
        binding.grid.setAdapter(adapter);
        binding.grid.setItemAnimator(null); // live values would otherwise flicker
        binding.search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                query = s.toString().trim().toLowerCase(Locale.getDefault());
                rebuild();
            }
        });
        binding.btnTools.setOnClickListener(v ->
                startActivity(PanelActivity.intent(ctx, PanelActivity.Panel.TOOLS)));
        binding.btnHidden.setOnClickListener(v -> {
            prefs().edit().remove(KEY_HIDDEN).apply();
            rebuild();
            restart();
        });
        return binding.getRoot();
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override public void onResume() {
        super.onResume();
        rebuild();
        restart();
    }

    @Override public void onPause() {
        super.onPause();
        hub.stop();
        handler.removeCallbacks(redraw);
        redrawPending = false;
        changed.clear();
    }

    private Set<String> hidden() {
        return new HashSet<>(prefs().getStringSet(KEY_HIDDEN, new HashSet<>()));
    }

    private List<String> order() {
        List<String> defaults = new ArrayList<>();
        for (Probe p : Probe.values()) defaults.add(p.key);
        return ProbeLayout.order(defaults, prefs().getString(KEY_ORDER, null));
    }

    private void restart() {
        if (binding == null || !isResumed() && !isAdded()) return;
        Set<String> hidden = hidden();
        Set<Probe> wanted = EnumSet.noneOf(Probe.class);
        for (Probe p : Probe.values()) if (!hidden.contains(p.key)) wanted.add(p);
        hub.start(wanted);
    }

    @SuppressWarnings("NotifyDataSetChanged")
    private void rebuild() {
        if (binding == null) return;
        Set<String> hidden = hidden();
        rows.clear();
        List<String> order = order();
        for (Probe.Group group : Probe.Group.values()) {
            boolean headed = false;
            for (String key : order) {
                Probe p = Probe.byKey(key);
                if (p == null || p.group != group || hidden.contains(key)) continue;
                // Hardware this phone doesn't have is left out rather than shown as dead cards.
                if (!ProbeHub.isPresent(requireContext(), p)) continue;
                if (!query.isEmpty()
                        && !getString(p.title).toLowerCase(Locale.getDefault()).contains(query)) continue;
                if (!headed) {
                    rows.add(group);
                    headed = true;
                }
                rows.add(p);
            }
        }
        binding.btnHidden.setVisibility(hidden.isEmpty() ? View.GONE : View.VISIBLE);
        adapter.notifyDataSetChanged();
    }

    private Card card(Probe p) {
        Card c = cards.get(p);
        if (c == null) {
            c = new Card();
            cards.put(p, c);
        }
        return c;
    }

    private void refresh(Probe p) {
        changed.add(p);
        if (redrawPending) return;
        redrawPending = true;
        handler.postDelayed(redraw, REDRAW_MS);
    }

    private void redrawChanged() {
        redrawPending = false;
        if (binding == null) return;
        for (Probe p : changed) {
            int i = rows.indexOf(p);
            if (i < 0) continue;
            RecyclerView.ViewHolder h = binding.grid.findViewHolderForAdapterPosition(i);
            // A card that is scrolled away is bound with current values when it comes back.
            if (h != null) adapter.showReading(((Holder) h).probe, p);
            else adapter.notifyItemChanged(i);
        }
        changed.clear();
    }

    @Override public void onState(@NonNull Probe p, @NonNull ProbeHub.State state) {
        Card c = card(p);
        c.state = state;
        c.reading = null;
        refresh(p);
    }

    @Override public void onReading(@NonNull Probe p, @NonNull SensorReadouts.Readout reading) {
        Card c = card(p);
        c.state = ProbeHub.State.LIVE;
        c.reading = reading;
        refresh(p);
    }

    private void showMenu(View anchor, Probe p) {
        PopupMenu menu = new PopupMenu(anchor.getContext(), anchor);
        menu.getMenu().add(0, 1, 0, R.string.card_move_up);
        menu.getMenu().add(0, 2, 1, R.string.card_move_down);
        menu.getMenu().add(0, 3, 2, R.string.card_hide);
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 3) {
                Set<String> hidden = hidden();
                hidden.add(p.key);
                prefs().edit().putStringSet(KEY_HIDDEN, hidden).apply();
                restart();
            } else {
                List<String> keys = ProbeLayout.move(order(), p.key, item.getItemId() == 1 ? -1 : 1);
                prefs().edit().putString(KEY_ORDER, String.join(",", keys)).apply();
            }
            rebuild();
            return true;
        });
        menu.show();
    }

    private void open(Probe p) {
        String permission = p.permission();
        if (card(p).state == ProbeHub.State.NEEDS_PERMISSION && permission != null) {
            // Explain first when the system says so (the user already refused once).
            if (shouldShowRequestPermissionRationale(permission)) {
                Snackbar.make(binding.getRoot(), rationale(permission), Snackbar.LENGTH_LONG)
                        .setAction(R.string.perm_rationale_continue, v -> ask(permission))
                        .show();
            } else {
                ask(permission);
            }
        } else {
            startActivity(ProbeActivity.intent(requireContext(), p));
        }
    }

    private void ask(String permission) {
        requested = permission;
        // Android 12+ may ignore a fine-location request that doesn't also ask for coarse.
        permissions.launch(android.Manifest.permission.ACCESS_FINE_LOCATION.equals(permission)
                ? new String[]{permission, android.Manifest.permission.ACCESS_COARSE_LOCATION}
                : new String[]{permission});
    }

    /** A refusal the system will not ask about again can only be undone in its settings. */
    private void onPermissionResult(Map<String, Boolean> result) {
        restart();
        if (binding == null || requested == null || Boolean.TRUE.equals(result.get(requested))
                || shouldShowRequestPermissionRationale(requested)) return;
        Snackbar.make(binding.getRoot(), R.string.perm_denied_open_settings, Snackbar.LENGTH_LONG)
                .setAction(R.string.perm_action_settings, v -> startActivity(new android.content.Intent(
                        android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.fromParts("package", requireContext().getPackageName(), null))))
                .show();
    }

    private static int rationale(String permission) {
        if (android.Manifest.permission.RECORD_AUDIO.equals(permission)) return R.string.perm_rationale_audio;
        if (android.Manifest.permission.ACCESS_FINE_LOCATION.equals(permission)) return R.string.perm_rationale_location;
        if (android.Manifest.permission.ACTIVITY_RECOGNITION.equals(permission)) {
            return R.string.perm_rationale_activity_recognition;
        }
        return R.string.perm_rationale_body_sensors;
    }

    private static final class Holder extends RecyclerView.ViewHolder {
        final ItemProbeBinding probe;
        final ItemGroupBinding group;
        Holder(ItemProbeBinding b) { super(b.getRoot()); probe = b; group = null; }
        Holder(ItemGroupBinding b) { super(b.getRoot()); group = b; probe = null; }
    }

    private final class Adapter extends RecyclerView.Adapter<Holder> {
        @Override public int getItemCount() { return rows.size(); }

        @Override public int getItemViewType(int position) {
            return rows.get(position) instanceof Probe ? 1 : 0;
        }

        @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            LayoutInflater inf = LayoutInflater.from(parent.getContext());
            return type == 1 ? new Holder(ItemProbeBinding.inflate(inf, parent, false))
                    : new Holder(ItemGroupBinding.inflate(inf, parent, false));
        }

        private void showReading(ItemProbeBinding b, Probe p) {
            Card c = card(p);
            GaugeRange range = AppPrefs.isGaugeView(requireContext()) ? GaugeRange.of(p) : null;
            int plain = range == null ? View.VISIBLE : View.GONE;
            b.valueRow.setVisibility(plain);
            b.spark.setVisibility(plain);
            b.gauge.setVisibility(range == null ? View.GONE : View.VISIBLE);
            if (range != null) {
                showGauge(b, range, c);
                return;
            }
            b.detail.setVisibility(View.VISIBLE);
            if (c.reading == null) {
                setIfChanged(b.value, getString(R.string.value_placeholder));
                setIfChanged(b.unit, "");
                setIfChanged(b.detail, getString(ProbeText.of(c.state)));
            } else {
                setIfChanged(b.value, c.reading.value);
                setIfChanged(b.unit, c.reading.unit == null ? "" : c.reading.unit);
                setIfChanged(b.detail, ProbeText.detail(c.reading));
            }
            b.spark.setValues(ProbeHub.history(p).values());
        }

        /** A dial and, under it, a word for the state: no axes or other raw numbers. */
        private void showGauge(ItemProbeBinding b, GaugeRange range, Card c) {
            b.gauge.capForCard();
            b.gauge.setRange(range.min, range.max);
            b.gauge.setBands(range.warn, range.hot);
            String word;
            if (c.reading == null) {
                b.gauge.clearReading(getString(R.string.value_placeholder));
                word = getString(ProbeText.of(c.state));
            } else {
                b.gauge.setReading(c.reading.gauge, c.reading.value, c.reading.unit);
                // A word-valued reading (proximity) already says it inside the dial.
                word = TextUtils.equals(c.reading.caption, c.reading.value) ? null : c.reading.caption;
            }
            setIfChanged(b.detail, word == null ? "" : word);
            b.detail.setVisibility(TextUtils.isEmpty(word) ? View.GONE : View.VISIBLE);
        }

        private void setIfChanged(TextView view, CharSequence text) {
            if (!TextUtils.equals(view.getText(), text)) view.setText(text);
        }

        @Override public void onBindViewHolder(@NonNull Holder h, int position) {
            Object row = rows.get(position);
            if (row instanceof Probe.Group) {
                h.group.getRoot().setText(((Probe.Group) row).label);
                return;
            }
            Probe p = (Probe) row;
            ItemProbeBinding b = h.probe;
            b.icon.setImageResource(p.icon);
            b.title.setText(p.title);
            showReading(b, p);
            b.getRoot().setOnClickListener(v -> open(p));
            b.getRoot().setOnLongClickListener(v -> {
                showMenu(v, p);
                return true;
            });
            // TalkBack users can't long-press reliably; offer the same actions by name.
            ViewCompat.replaceAccessibilityAction(b.getRoot(),
                    androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_LONG_CLICK,
                    getString(R.string.card_hide), (v, args) -> {
                        showMenu(v, p);
                        return true;
                    });
        }
    }
}
