package com.wevlo.studio.ui.fragments;

import android.os.Bundle;
import android.view.*;
import androidx.annotation.*;
import androidx.fragment.app.Fragment;
import com.wevlo.studio.MainActivity;
import com.wevlo.studio.R;
import com.wevlo.studio.databinding.FragmentDashboardBinding;
import com.wevlo.studio.utils.WevloPrefs;

public class DashboardFragment extends Fragment {
    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        FragmentDashboardBinding b = FragmentDashboardBinding.inflate(i, c, false);
        WevloPrefs prefs = new WevloPrefs(requireContext());

        String owner = prefs.getGhUser().isEmpty() ? "mohirkhan1020-hub" : prefs.getGhUser();
        b.tvDashRepo.setText(owner + "/" + prefs.getActiveRepo());
        b.tvDashVer.setText("v" + prefs.getVersionName() + " (#" + prefs.getVersionCode() + ")");

        View.OnClickListener goIde = v -> ((MainActivity) requireActivity()).switchTab(R.id.nav_github_build);
        b.btnHeroCreate.setOnClickListener(goIde);
        b.btnHeroZip.setOnClickListener(goIde);
        b.btnLangJava.setOnClickListener(goIde);
        b.btnLangKotlin.setOnClickListener(goIde);
        b.btnLangFlutter.setOnClickListener(goIde);
        b.btnLangPython.setOnClickListener(goIde);
        return b.getRoot();
    }
}
