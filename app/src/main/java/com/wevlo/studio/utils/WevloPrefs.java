package com.wevlo.studio.utils;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.appcompat.app.AppCompatDelegate;

public class WevloPrefs {
    private final SharedPreferences prefs;

    public WevloPrefs(Context ctx) {
        prefs = ctx.getSharedPreferences("wevlo_studio_prefs", Context.MODE_PRIVATE);
    }

    public String getGhToken() { return prefs.getString("wevlo_gh_token", ""); }
    public void setGhToken(String t) { prefs.edit().putString("wevlo_gh_token", t).apply(); }

    public String getGhUser() { return prefs.getString("wevlo_gh_user", ""); }
    public void setGhUser(String u) { prefs.edit().putString("wevlo_gh_user", u).apply(); }

    public String getActiveRepo() { return prefs.getString("wevlo_active_repo", "wevlo-android-app"); }
    public void setActiveRepo(String r) { prefs.edit().putString("wevlo_active_repo", r).apply(); }

    public String getBranch() { return prefs.getString("wevlo_branch", "main"); }
    public void setBranch(String b) { prefs.edit().putString("wevlo_branch", b).apply(); }

    public int getVersionCode() { return prefs.getInt("wevlo_ver_code", 2); }
    public void setVersionCode(int c) { prefs.edit().putInt("wevlo_ver_code", c).apply(); }

    public String getVersionName() { return prefs.getString("wevlo_ver_name", "1.0.1"); }
    public void setVersionName(String n) { prefs.edit().putString("wevlo_ver_name", n).apply(); }

    public String getCustomKeystoreB64() { return prefs.getString("wevlo_ks_b64", ""); }
    public void setCustomKeystoreB64(String b64) { prefs.edit().putString("wevlo_ks_b64", b64).apply(); }

    // Default Light Mode like index.html (<html lang="en" data-theme="light">)
    public boolean isDarkTheme() { return prefs.getBoolean("wevlo_dark", false); }
    public void setDarkTheme(boolean dark) {
        prefs.edit().putBoolean("wevlo_dark", dark).apply();
        AppCompatDelegate.setDefaultNightMode(dark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
    }

    public void bumpVersionForInPlaceUpdate() {
        int nextCode = getVersionCode() + 1;
        String[] parts = getVersionName().split("\\.");
        String nextName = (parts.length >= 3)
                ? parts[0] + "." + parts[1] + "." + (Integer.parseInt(parts[2]) + 1)
                : "1.0." + nextCode;
        setVersionCode(nextCode);
        setVersionName(nextName);
    }
}
