package com.wevlo.studio;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.fragment.app.Fragment;
import com.wevlo.studio.databinding.ActivityMainBinding;
import com.wevlo.studio.ui.fragments.*;
import com.wevlo.studio.utils.WevloPrefs;

public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding b;
    private WevloPrefs prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        prefs = new WevloPrefs(this);
        prefs.setDarkTheme(prefs.isDarkTheme());
        super.onCreate(savedInstanceState);

        b = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        b.toolbar.setNavigationOnClickListener(v -> b.drawerLayout.openDrawer(GravityCompat.START));
        b.btnTopTheme.setText(prefs.isDarkTheme() ? "🌙 Dark" : "☀ Light");
        b.btnTopTheme.setOnClickListener(v -> {
            prefs.setDarkTheme(!prefs.isDarkTheme());
            recreate();
        });
        b.btnTopBuild.setOnClickListener(v -> switchTab(R.id.nav_github_build));

        if (savedInstanceState == null) {
            loadFragment(new DashboardFragment());
        }

        b.bottomNav.setOnItemSelectedListener(item -> {
            routeTo(item.getItemId());
            return true;
        });

        b.navDrawer.setNavigationItemSelectedListener(item -> {
            routeTo(item.getItemId());
            b.drawerLayout.closeDrawer(GravityCompat.START);
            return true;
        });
    }

    private void routeTo(int id) {
        if (id == R.id.nav_home) loadFragment(new DashboardFragment());
        else if (id == R.id.nav_github_build) loadFragment(new GitHubIdeFragment());
        else if (id == R.id.nav_projects || id == R.id.nav_web_editor) loadFragment(new WebEditorFragment());
        else if (id == R.id.nav_secure_converter) loadFragment(new SecureConverterFragment());
        else if (id == R.id.nav_settings) loadFragment(new SettingsFragment());
    }

    public void switchTab(int menuId) {
        b.bottomNav.setSelectedItemId(menuId);
    }

    private void loadFragment(Fragment f) {
        getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container, f).commit();
    }
}
