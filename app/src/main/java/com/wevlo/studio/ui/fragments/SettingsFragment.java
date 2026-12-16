package com.wevlo.studio.ui.fragments;

import android.os.Bundle;
import android.view.*;
import android.widget.Toast;
import androidx.annotation.*;
import androidx.fragment.app.Fragment;
import com.wevlo.studio.databinding.FragmentSettingsBinding;
import com.wevlo.studio.utils.WevloPrefs;

public class SettingsFragment extends Fragment {
    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        FragmentSettingsBinding b = FragmentSettingsBinding.inflate(i, c, false);
        WevloPrefs prefs = new WevloPrefs(requireContext());

        b.etSetGhToken.setText(prefs.getGhToken());
        b.etSetGhUser.setText(prefs.getGhUser());
        b.etSetGhRepo.setText(prefs.getActiveRepo());

        b.btnSetSave.setOnClickListener(v -> {
            prefs.setGhToken(b.etSetGhToken.getText().toString().trim());
            prefs.setGhUser(b.etSetGhUser.getText().toString().trim());
            prefs.setActiveRepo(b.etSetGhRepo.getText().toString().trim());
            Toast.makeText(getContext(), "✓ Settings updated successfully!", Toast.LENGTH_SHORT).show();
        });
        return b.getRoot();
    }
}
