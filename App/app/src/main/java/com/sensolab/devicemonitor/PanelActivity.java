package com.sensolab.devicemonitor;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.sensolab.devicemonitor.databinding.ActivityPanelBinding;

/** A screen with a back arrow around one of the app's fragments (tools, settings, about…). */
public class PanelActivity extends AppCompatActivity {

    public enum Panel {
        TOOLS(R.string.tab_tools), SETTINGS(R.string.tab_settings), ABOUT(R.string.tab_about);

        final int title;
        Panel(int title) { this.title = title; }

        Fragment create() {
            switch (this) {
                case TOOLS: return new ToolsFragment();
                case SETTINGS: return new SettingsFragment();
                default: return new AboutFragment();
            }
        }
    }

    private static final String EXTRA_PANEL = "panel";

    public static Intent intent(Context c, Panel panel) {
        return new Intent(c, PanelActivity.class).putExtra(EXTRA_PANEL, panel.name());
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityPanelBinding binding = ActivityPanelBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Screens.edgeToEdge(this, binding.root);
        Panel panel;
        try {
            panel = Panel.valueOf(String.valueOf(getIntent().getStringExtra(EXTRA_PANEL)));
        } catch (IllegalArgumentException e) {
            panel = Panel.ABOUT;
        }
        setTitle(panel.title);
        binding.toolbar.setTitle(panel.title);
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction().add(R.id.content, panel.create()).commit();
        }
    }
}
