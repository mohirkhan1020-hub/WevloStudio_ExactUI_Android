package com.wevlo.studio.ui.fragments;

import android.os.Bundle;
import android.os.Environment;
import android.util.Base64;
import android.view.*;
import android.widget.*;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.*;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayout;
import com.wevlo.studio.databinding.FragmentGithubIdeBinding;
import com.wevlo.studio.network.GitHubClient;
import com.wevlo.studio.utils.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class GitHubIdeFragment extends Fragment {
    private FragmentGithubIdeBinding b;
    private WevloPrefs prefs;
    private final Map<String, String> workspaceFiles = new LinkedHashMap<>();
    private final List<String> filePaths = new ArrayList<>();
    private String activePath = "";
    private Map<String, byte[]> pendingZip;
    private RecyclerView.Adapter<RecyclerView.ViewHolder> fileAdapter;

    private final ActivityResultLauncher<String[]> zipPicker = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null) return;
                try {
                    pendingZip = GitHubAtomicDeployer.readZipEntries(requireContext(), uri);
                    showSmartZipDialog();
                } catch (Exception e) {
                    Toast.makeText(getContext(), "ZIP error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<String[]> ksPicker = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null) return;
                try (InputStream is = requireContext().getContentResolver().openInputStream(uri);
                     ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                    byte[] buf = new byte[4096];
                    int r;
                    while ((r = is.read(buf)) != -1) baos.write(buf, 0, r);
                    prefs.setCustomKeystoreB64(Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP));
                    appendTerminal("✓ Imported custom Keystore (.jks)! Protected & ready for next push.");
                } catch (Exception ignored) {}
            });

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        b = FragmentGithubIdeBinding.inflate(i, c, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle s) {
        prefs = new WevloPrefs(requireContext());
        b.tvIdeRepoTitle.setText(prefs.getActiveRepo());
        b.tvIdeFwSub.setText("☕ Java • " + prefs.getBranch());
        b.etCfgVername.setText(prefs.getVersionName());
        b.etCfgVercode.setText(String.valueOf(prefs.getVersionCode()));

        Map<String, String> starter = WevloFrameworkGenerator.buildStarterFiles("java", "Wevlo App", "com.wevlo.app", prefs.getVersionCode(), prefs.getVersionName());
        workspaceFiles.putAll(starter);
        filePaths.addAll(starter.keySet());
        activePath = filePaths.get(filePaths.size() - 2);
        b.tvEditorFileLabel.setText(activePath);
        b.etAideCode.setText(workspaceFiles.get(activePath));

        fileAdapter = new RecyclerView.Adapter<>() {
            @NonNull @Override
            public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup p, int vt) {
                TextView tv = new TextView(p.getContext());
                tv.setPadding(24, 24, 24, 24);
                tv.setTextColor(0xFFF1F5F9);
                tv.setTextSize(13f);
                return new RecyclerView.ViewHolder(tv) {};
            }
            @Override
            public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int pos) {
                String p = filePaths.get(pos);
                TextView tv = (TextView) h.itemView;
                tv.setText((p.endsWith(".java") ? "☕ " : (p.endsWith(".xml") ? "📄 " : "📁 ")) + p);
                tv.setBackgroundColor(p.equals(activePath) ? 0x337C3AED : 0x00000000);
                tv.setOnClickListener(click -> {
                    saveCurrentBuffer();
                    activePath = p;
                    b.tvEditorFileLabel.setText(p);
                    b.etAideCode.setText(workspaceFiles.get(p));
                    notifyDataSetChanged();
                    if (b.tabAideSections.getTabAt(1) != null) b.tabAideSections.getTabAt(1).select();
                });
            }
            @Override public int getItemCount() { return filePaths.size(); }
        };
        b.rvAideFiles.setLayoutManager(new LinearLayoutManager(getContext()));
        b.rvAideFiles.setAdapter(fileAdapter);

        // Symbol Shortcut Bar matching ide-editors.js
        for (String sym : new String[]{"Tab", "{ }", "( )", "[ ]", "\" \"", "< >", ";"}) {
            TextView tv = new TextView(requireContext());
            tv.setText(sym);
            tv.setTextColor(0xFFFFFFFF);
            tv.setPadding(24, 6, 24, 6);
            tv.setOnClickListener(click -> {
                String ins = "Tab".equals(sym) ? "  " : sym.replace(" ", "");
                int pos = Math.max(b.etAideCode.getSelectionStart(), 0);
                if (b.etAideCode.getText() != null) b.etAideCode.getText().insert(pos, ins);
            });
            b.aideSymbolBar.addView(tv);
        }

        // 4 Section Tabs: Files | Editor | Build | Output
        b.tabAideSections.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) {
                int pos = tab.getPosition();
                b.secFiles.setVisibility(pos == 0 ? View.VISIBLE : View.GONE);
                b.secEditor.setVisibility(pos == 1 ? View.VISIBLE : View.GONE);
                b.secBuild.setVisibility(pos == 2 ? View.VISIBLE : View.GONE);
                b.secOutput.setVisibility(pos == 3 ? View.VISIBLE : View.GONE);
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        // Visual XML Designer Preview (matching renderVisualXmlDesigner in aide-features.js)
        b.btnVisualXmlUi.setOnClickListener(x -> showVisualXmlDesignerModal());

        // Smart ZIP Import Modal (Update Existing App vs Clean Repo & Fresh Push)
        b.btnIdeZipDeploy.setOnClickListener(x -> zipPicker.launch(new String[]{"application/zip", "*/*"}));

        // Create New Multi-Language Repo
        b.btnIdeNewRepo.setOnClickListener(x -> showCreateNewRepoDialog());

        // Keystore Download & Import
        b.btnDlKeystore.setOnClickListener(x -> downloadKeystoreFromGitHub());
        b.btnImpKeystore.setOnClickListener(x -> ksPicker.launch(new String[]{"*/*"}));

        // Save & Push Workspace
        b.btnEditorSavePush.setOnClickListener(x -> pushWorkspaceToGitHub(false));
        b.btnTriggerCloudApk.setOnClickListener(x -> {
            prefs.setVersionName(b.etCfgVername.getText().toString().trim());
            try { prefs.setVersionCode(Integer.parseInt(b.etCfgVercode.getText().toString().trim())); } catch (Exception ignored) {}
            pushWorkspaceToGitHub(false);
        });
        b.btnIdePlayBuild.setOnClickListener(x -> pushWorkspaceToGitHub(false));
        b.btnRefreshCi.setOnClickListener(x -> checkLatestCiStatus());

        b.btnTreeAddFile.setOnClickListener(x -> {
            EditText et = new EditText(requireContext());
            et.setHint("e.g. app/src/main/res/layout/activity_second.xml");
            new MaterialAlertDialogBuilder(requireContext()).setTitle("New File").setView(et)
                    .setPositiveButton("Create", (d, w) -> {
                        String p = et.getText().toString().trim();
                        if (!p.isEmpty()) {
                            workspaceFiles.put(p, "// Created with Wevlo Studio\n");
                            filePaths.add(0, p);
                            fileAdapter.notifyDataSetChanged();
                        }
                    }).setNegativeButton("Cancel", null).show();
        });

        appendTerminal("[Wevlo Engine] Cloud Build Terminal ready.\n[Keystore] Real signing certificate preserved on GitHub.");
    }

    private void showSmartZipDialog() {
        String[] choices = {
                "Update Existing App (Recommended — keeps Keystore & bumps versionCode, no uninstall needed)",
                "Clean Repo & Fresh Push (Wipes old files while preserving .github/ & keystore/wevlo_release.jks)"
        };
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Import & Deploy Options (" + pendingZip.size() + " files)")
                .setItems(choices, (d, which) -> {
                    boolean clean = (which == 1);
                    if (!clean) prefs.bumpVersionForInPlaceUpdate();
                    if (b.tabAideSections.getTabAt(3) != null) b.tabAideSections.getTabAt(3).select();
                    GitHubAtomicDeployer.deployAtomic(
                            prefs.getGhToken(), prefs.getGhUser(), prefs.getActiveRepo(), prefs.getBranch(),
                            pendingZip, clean, prefs.getVersionCode(), prefs.getVersionName(), prefs.getCustomKeystoreB64(),
                            new GitHubAtomicDeployer.DeployCallback() {
                                @Override public void onProgress(String log) { if (isAdded()) requireActivity().runOnUiThread(() -> appendTerminal(log)); }
                                @Override public void onSuccess(String msg) { if (isAdded()) requireActivity().runOnUiThread(() -> appendTerminal("🎉 " + msg)); }
                                @Override public void onError(String err) { if (isAdded()) requireActivity().runOnUiThread(() -> appendTerminal("❌ " + err)); }
                            }
                    );
                }).show();
    }

    private void showVisualXmlDesignerModal() {
        String xml = b.etAideCode.getText() != null ? b.etAideCode.getText().toString() : "";
        LinearLayout phoneFrame = new LinearLayout(requireContext());
        phoneFrame.setOrientation(LinearLayout.VERTICAL);
        phoneFrame.setPadding(40, 40, 40, 40);
        phoneFrame.setBackgroundColor(0xFFF8F7FC);

        TextView bar = new TextView(requireContext());
        bar.setText("Android Layout Preview");
        bar.setBackgroundColor(0xFF6D28D9);
        bar.setTextColor(0xFFFFFFFF);
        bar.setPadding(24, 16, 24, 16);
        phoneFrame.addView(bar);

        if (xml.contains("TextView")) {
            TextView tv = new TextView(requireContext());
            tv.setText("Hello Wevlo App!");
            tv.setTextColor(0xFF0F172A);
            tv.setPadding(0, 24, 0, 16);
            phoneFrame.addView(tv);
        }
        if (xml.contains("Button")) {
            Button btn = new Button(requireContext());
            btn.setText("Get Started");
            btn.setBackgroundColor(0xFF6D28D9);
            btn.setTextColor(0xFFFFFFFF);
            phoneFrame.addView(btn);
        }

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("🎨 Visual XML Layout Designer")
                .setView(phoneFrame)
                .setPositiveButton("Close", null).show();
    }

    private void showCreateNewRepoDialog() {
        LinearLayout ll = new LinearLayout(requireContext());
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setPadding(40, 20, 40, 10);
        EditText nameEt = new EditText(requireContext()); nameEt.setHint("Repository name (e.g. my-wevlo-app)");
        Spinner fwSp = new Spinner(requireContext());
        fwSp.setAdapter(new ArrayAdapter<String>(requireContext(), android.R.layout.simple_spinner_dropdown_item, new String[]{"java", "kotlin", "flutter", "capacitor", "python"}));
        ll.addView(nameEt); ll.addView(fwSp);

        new MaterialAlertDialogBuilder(requireContext()).setTitle("New Project").setView(ll)
                .setPositiveButton("+ Create & Open", (d, w) -> {
                    String rName = nameEt.getText().toString().trim().replace(" ", "-");
                    String fw = fwSp.getSelectedItem().toString();
                    if (rName.isEmpty() || prefs.getGhToken().isEmpty()) return;
                    Map<String, Object> body = new HashMap<>();
                    body.put("name", rName);
                    body.put("auto_init", true);
                    GitHubClient.getApi().createRepo("Bearer " + prefs.getGhToken(), body).enqueue(new Callback<Map<String, Object>>() {
                        @Override public void onResponse(@NonNull Call<Map<String, Object>> c, @NonNull Response<Map<String, Object>> res) {
                            if (res.isSuccessful()) {
                                prefs.setActiveRepo(rName);
                                b.tvIdeRepoTitle.setText(rName);
                                b.tvIdeFwSub.setText(fw.toUpperCase() + " • main");
                                Map<String, String> st = WevloFrameworkGenerator.buildStarterFiles(fw, rName, "com.wevlo.app", 1, "1.0.0");
                                workspaceFiles.clear(); workspaceFiles.putAll(st);
                                filePaths.clear(); filePaths.addAll(st.keySet());
                                fileAdapter.notifyDataSetChanged();
                                pushWorkspaceToGitHub(false);
                            }
                        }
                        @Override public void onFailure(@NonNull Call<Map<String, Object>> c, @NonNull Throwable t) {}
                    });
                }).setNegativeButton("Cancel", null).show();
    }

    private void pushWorkspaceToGitHub(boolean cleanWipe) {
        saveCurrentBuffer();
        if (prefs.getGhToken().isEmpty() || prefs.getGhUser().isEmpty()) {
            Toast.makeText(getContext(), "Connect GitHub Token in Settings first!", Toast.LENGTH_SHORT).show();
            return;
        }
        if (b.tabAideSections.getTabAt(3) != null) b.tabAideSections.getTabAt(3).select();
        Map<String, byte[]> bytesMap = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : workspaceFiles.entrySet()) {
            bytesMap.put(e.getKey(), e.getValue().getBytes(StandardCharsets.UTF_8));
        }
        GitHubAtomicDeployer.deployAtomic(
                prefs.getGhToken(), prefs.getGhUser(), prefs.getActiveRepo(), prefs.getBranch(),
                bytesMap, cleanWipe, prefs.getVersionCode(), prefs.getVersionName(), prefs.getCustomKeystoreB64(),
                new GitHubAtomicDeployer.DeployCallback() {
                    @Override public void onProgress(String log) { if (isAdded()) requireActivity().runOnUiThread(() -> appendTerminal(log)); }
                    @Override public void onSuccess(String msg) { if (isAdded()) requireActivity().runOnUiThread(() -> appendTerminal("🎉 " + msg)); }
                    @Override public void onError(String err) { if (isAdded()) requireActivity().runOnUiThread(() -> appendTerminal("❌ " + err)); }
                }
        );
    }

    private void downloadKeystoreFromGitHub() {
        GitHubClient.getApi().getFile("Bearer " + prefs.getGhToken(), prefs.getGhUser(), prefs.getActiveRepo(), "keystore/wevlo_release.jks", prefs.getBranch())
                .enqueue(new Callback<Map<String, Object>>() {
                    @Override public void onResponse(@NonNull Call<Map<String, Object>> c, @NonNull Response<Map<String, Object>> res) {
                        if (res.isSuccessful() && res.body() != null) {
                            try {
                                String cleanB64 = String.valueOf(res.body().get("content")).replace("\n", "");
                                File out = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), prefs.getActiveRepo() + "-release-key.jks");
                                try (FileOutputStream fos = new FileOutputStream(out)) { fos.write(Base64.decode(cleanB64, Base64.DEFAULT)); }
                                Toast.makeText(getContext(), "Saved Keystore to Downloads!", Toast.LENGTH_LONG).show();
                            } catch (Exception ignored) {}
                        } else {
                            Toast.makeText(getContext(), "Run Build APK once to generate Keystore on GitHub.", Toast.LENGTH_SHORT).show();
                        }
                    }
                    @Override public void onFailure(@NonNull Call<Map<String, Object>> c, @NonNull Throwable t) {}
                });
    }

    private void checkLatestCiStatus() {
        GitHubClient.getApi().getLatestRun("Bearer " + prefs.getGhToken(), prefs.getGhUser(), prefs.getActiveRepo())
                .enqueue(new Callback<Map<String, Object>>() {
                    @Override public void onResponse(@NonNull Call<Map<String, Object>> c, @NonNull Response<Map<String, Object>> res) {
                        if (!isAdded() || !res.isSuccessful() || res.body() == null) return;
                        List<?> runs = (List<?>) res.body().get("workflow_runs");
                        if (runs != null && !runs.isEmpty()) {
                            Map<?, ?> run = (Map<?, ?>) runs.get(0);
                            appendTerminal("[CI] Status: " + run.get("status") + " | Result: " + run.get("conclusion"));
                        }
                    }
                    @Override public void onFailure(@NonNull Call<Map<String, Object>> c, @NonNull Throwable t) {}
                });
    }

    private void saveCurrentBuffer() {
        if (!activePath.isEmpty() && b.etAideCode.getText() != null) {
            workspaceFiles.put(activePath, b.etAideCode.getText().toString());
        }
    }

    private void appendTerminal(String line) {
        b.tvIdeTermOut.append(line + "\n");
        b.scrollIdeTerm.post(() -> b.scrollIdeTerm.fullScroll(View.FOCUS_DOWN));
    }
}
