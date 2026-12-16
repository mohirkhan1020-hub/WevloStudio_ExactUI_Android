package com.wevlo.studio.ui.fragments;

import android.os.Bundle;
import android.util.Base64;
import android.view.*;
import androidx.annotation.*;
import androidx.fragment.app.Fragment;
import com.wevlo.studio.databinding.FragmentSecureConverterBinding;
import java.nio.charset.StandardCharsets;

public class SecureConverterFragment extends Fragment {
    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        FragmentSecureConverterBinding b = FragmentSecureConverterBinding.inflate(i, c, false);
        b.etSecIn.setText("<h1>Protected App</h1>");
        b.btnSecConv.setOnClickListener(v -> {
            String b64 = Base64.encodeToString(b.etSecIn.getText().toString().getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
            b.etSecOut.setText("<!-- Protected by Wevlo -->\n<script>document.write(atob('" + b64 + "'));</script>");
        });
        return b.getRoot();
    }
}
