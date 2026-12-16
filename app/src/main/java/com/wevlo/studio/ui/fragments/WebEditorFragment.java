package com.wevlo.studio.ui.fragments;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.*;
import androidx.annotation.*;
import androidx.fragment.app.Fragment;
import com.wevlo.studio.databinding.FragmentWebEditorBinding;

public class WebEditorFragment extends Fragment {
    @SuppressLint("SetJavaScriptEnabled")
    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        FragmentWebEditorBinding b = FragmentWebEditorBinding.inflate(i, c, false);
        String starter = "<!DOCTYPE html><html><body style='font-family:sans-serif;padding:24px;'><h2 style='color:#7c3aed'>Wevlo Web Studio</h2><p>Edit HTML/CSS/JS and preview live.</p></body></html>";
        b.etWebCode.setText(starter);
        b.wvPreview.getSettings().setJavaScriptEnabled(true);
        b.wvPreview.loadDataWithBaseURL(null, starter, "text/html", "UTF-8", null);
        b.btnWebRun.setOnClickListener(v -> b.wvPreview.loadDataWithBaseURL(null, b.etWebCode.getText().toString(), "text/html", "UTF-8", null));
        return b.getRoot();
    }
}
