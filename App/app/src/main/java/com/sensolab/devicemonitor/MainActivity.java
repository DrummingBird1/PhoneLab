package com.sensolab.devicemonitor;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.pm.ShortcutInfoCompat;
import androidx.core.content.pm.ShortcutManagerCompat;
import androidx.core.graphics.Insets;
import androidx.core.graphics.drawable.IconCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.navigation.NavigationBarView;
import com.google.android.material.navigationrail.NavigationRailView;
import com.sensolab.devicemonitor.databinding.ActivityMainBinding;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;

public class MainActivity extends AppCompatActivity {

    /** Which destination a launcher shortcut or notification should open. */
    public static final String EXTRA_SCREEN = "screen";
    /** Tab index used by shortcuts pinned with version 1.x. */
    private static final String EXTRA_LEGACY_TAB = "start_tab";

    public static final String SCREEN_MEASURE = "measure", SCREEN_CHECK = "check",
            SCREEN_RECORD = "record", SCREEN_MONITOR = "monitor", SCREEN_DEVICE = "device",
            SCREEN_TOOLS = "tools", SCREEN_SETTINGS = "settings";

    /** Version 1.x tab order. */
    private static final String[] LEGACY_TABS = {
            SCREEN_MEASURE, SCREEN_DEVICE, SCREEN_MONITOR, SCREEN_TOOLS, SCREEN_CHECK, null, SCREEN_SETTINGS};

    private static final String STATE_DESTINATION = "destination";

    private ActivityMainBinding binding;

    private static final long SENSOR_ALERT_INTERVAL_MS = 60_000L;
    private final Handler alertHandler = new Handler(Looper.getMainLooper());
    private ExecutorService alertExecutor;
    /** Sensor rules can't fire from the background worker, so check them while on screen. */
    private final Runnable alertTick = new Runnable() {
        @Override public void run() {
            Context app = getApplicationContext();
            if (alertExecutor != null) alertExecutor.execute(() -> AlertEngine.checkAll(app));
            alertHandler.postDelayed(this, SENSOR_ALERT_INTERVAL_MS);
        }
    };

    @Override protected void onStart() {
        super.onStart();
        alertExecutor = NamedThreads.singleThread("AlertForeground");
        if (AlertRules.anyEnabled(this)) alertHandler.post(alertTick);
        else alertHandler.postDelayed(alertTick, SENSOR_ALERT_INTERVAL_MS);
    }

    @Override protected void onStop() {
        alertHandler.removeCallbacks(alertTick);
        alertExecutor.shutdown();
        alertExecutor = null;
        super.onStop();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        applyTheme();
        super.onCreate(savedInstanceState);
        // targetSdk 35+ draws edge-to-edge on Android 15+ regardless; opting in explicitly
        // gives the same look on older versions and transparent, contrast-aware bars.
        // Must run after super.onCreate(): only then has AppCompat applied the app's own
        // night mode, which EdgeToEdge reads to pick light or dark status-bar icons.
        EdgeToEdge.enable(this);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        applyWindowInsets();
        ThermalAlerts.ensureChannel(this);
        AlertNotifier.ensureChannel(this);
        // Permissions are requested contextually per feature, never blasted at launch.
        setupNavigation(savedInstanceState);
        setupShortcuts();
        if (savedInstanceState == null) showWelcomeOnce();
        // Idempotent — re-syncs the periodic background check (thermal / alert rules /
        // battery history / widget) with current settings on every launch.
        ThermalCheckWorker.reschedule(this);
        ChargeWatch.ensure(this);
    }

    /** Edge-to-edge: the toolbar sits below the status bar; the navigation bar pads itself. */
    private void applyWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            boolean rail = nav() instanceof NavigationRailView;
            v.setPadding(bars.left, bars.top, bars.right, rail ? bars.bottom : 0);
            if (!rail) nav().setPadding(0, 0, 0, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    private static int itemFor(String screen) {
        switch (screen) {
            case SCREEN_CHECK: return R.id.nav_check;
            case SCREEN_RECORD: return R.id.nav_record;
            case SCREEN_MONITOR: return R.id.nav_monitor;
            case SCREEN_DEVICE: return R.id.nav_device;
            default: return R.id.nav_measure;
        }
    }

    /** A bottom bar on phones, a side rail on wide screens. */
    private NavigationBarView nav() {
        return (NavigationBarView) findViewById(R.id.nav);
    }

    private void showWelcomeOnce() {
        if (AppPrefs.get(this).getBoolean("welcomed_2", false)) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.welcome_title)
                .setMessage(R.string.welcome_body)
                .setPositiveButton(R.string.welcome_ok, null)
                .setOnDismissListener(d -> AppPrefs.get(this).edit().putBoolean("welcomed_2", true).apply())
                .show();
    }

    private void setupNavigation(Bundle state) {
        binding.toolbar.inflateMenu(R.menu.main_toolbar);
        binding.toolbar.setOnMenuItemClickListener(item -> {
            startActivity(PanelActivity.intent(this, item.getItemId() == R.id.menu_settings
                    ? PanelActivity.Panel.SETTINGS : PanelActivity.Panel.ABOUT));
            return true;
        });
        nav().setOnItemSelectedListener(item -> {
            show(item.getItemId());
            return true;
        });
        String screen = requestedScreen(getIntent());
        if (state != null) {
            nav().setSelectedItemId(state.getInt(STATE_DESTINATION, R.id.nav_measure));
        } else {
            open(screen == null ? SCREEN_MEASURE : screen);
        }
    }

    private void open(String screen) {
        int item = itemFor(screen);
        nav().setSelectedItemId(item);
        show(item);
        if (SCREEN_TOOLS.equals(screen)) {
            startActivity(PanelActivity.intent(this, PanelActivity.Panel.TOOLS));
        } else if (SCREEN_SETTINGS.equals(screen)) {
            startActivity(PanelActivity.intent(this, PanelActivity.Panel.SETTINGS));
        }
    }

    private static String requestedScreen(Intent intent) {
        String screen = intent.getStringExtra(EXTRA_SCREEN);
        if (screen != null) return screen;
        int legacy = intent.getIntExtra(EXTRA_LEGACY_TAB, -1);
        return legacy >= 0 && legacy < LEGACY_TABS.length ? LEGACY_TABS[legacy] : null;
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        String screen = requestedScreen(intent);
        if (screen != null) open(screen);
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt(STATE_DESTINATION, nav().getSelectedItemId());
    }

    /** One destination is attached at a time, so hidden screens can't keep sensors running. */
    private void show(int item) {
        String tag = "dest" + item;
        FragmentManager fm = getSupportFragmentManager();
        Fragment current = fm.findFragmentById(R.id.content);
        if (current != null && tag.equals(current.getTag())) return;
        Fragment next;
        int title;
        if (item == R.id.nav_check) {
            next = new DiagnosticsFragment();
            title = R.string.tab_check;
        } else if (item == R.id.nav_record) {
            next = new RecordingsFragment();
            title = R.string.tab_record;
        } else if (item == R.id.nav_monitor) {
            next = new HardwareFragment();
            title = R.string.tab_monitor;
        } else if (item == R.id.nav_device) {
            next = new SystemFragment();
            title = R.string.tab_device;
        } else {
            next = new MeasureFragment();
            title = R.string.tab_measure;
        }
        binding.toolbar.setTitle(title);
        fm.beginTransaction().replace(R.id.content, next, tag).commitNow();
    }

    /** Built from MainActivity.class so they resolve under both application ids. */
    private void setupShortcuts() {
        ShortcutInfoCompat record = buildShortcut("record",
                R.string.shortcut_record_short, R.string.shortcut_record_long, R.drawable.ic_shortcut_record, SCREEN_RECORD);
        ShortcutInfoCompat benchmark = buildShortcut("benchmark",
                R.string.shortcut_benchmark_short, R.string.shortcut_benchmark_long, R.drawable.ic_shortcut_benchmark, SCREEN_DEVICE);
        ShortcutInfoCompat diagnostics = buildShortcut("diagnostics",
                R.string.shortcut_diagnostics_short, R.string.shortcut_diagnostics_long,
                R.drawable.ic_shortcut_diagnostics, SCREEN_CHECK);
        ShortcutInfoCompat tools = buildShortcut("tools",
                R.string.shortcut_tools_short, R.string.shortcut_tools_long, R.drawable.ic_shortcut_tools, SCREEN_TOOLS);
        ShortcutManagerCompat.setDynamicShortcuts(this, Arrays.asList(record, benchmark, diagnostics, tools));
    }

    private ShortcutInfoCompat buildShortcut(String id, int shortLabelRes, int longLabelRes, int iconRes, String screen) {
        Intent intent = new Intent(Intent.ACTION_VIEW, null, this, MainActivity.class)
                .putExtra(EXTRA_SCREEN, screen);
        return new ShortcutInfoCompat.Builder(this, id)
                .setShortLabel(getString(shortLabelRes))
                .setLongLabel(getString(longLabelRes))
                .setIcon(IconCompat.createWithResource(this, iconRes))
                .setIntent(intent)
                .build();
    }

    private void applyTheme() {
        // 3-way theme (dark / light / follow system)
        AppCompatDelegate.setDefaultNightMode(AppPrefs.getNightMode(this));
    }
}
