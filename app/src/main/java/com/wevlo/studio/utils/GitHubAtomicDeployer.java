package com.wevlo.studio.utils;

import android.content.Context;
import android.net.Uri;
import android.util.Base64;
import com.wevlo.studio.network.GitHubApi;
import com.wevlo.studio.network.GitHubClient;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import retrofit2.Response;

public class GitHubAtomicDeployer {

    public interface DeployCallback {
        void onProgress(String log);
        void onSuccess(String message);
        void onError(String err);
    }

    public static Map<String, byte[]> readZipEntries(Context ctx, Uri zipUri) throws Exception {
        Map<String, byte[]> map = new LinkedHashMap<>();
        try (InputStream is = ctx.getContentResolver().openInputStream(zipUri);
             java.util.zip.ZipInputStream zis = new java.util.zip.ZipInputStream(is)) {
            java.util.zip.ZipEntry entry;
            byte[] buf = new byte[4096];
            while ((entry = zis.getNextEntry()) != null) {
                if (!entry.isDirectory() && !entry.getName().startsWith("__MACOSX") && !entry.getName().startsWith(".git/")) {
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    int r;
                    while ((r = zis.read(buf)) != -1) baos.write(buf, 0, r);
                    map.put(entry.getName(), baos.toByteArray());
                }
                zis.closeEntry();
            }
        }
        return map;
    }

    public static void deployAtomic(
            String token, String owner, String repo, String branch,
            Map<String, byte[]> newFiles, boolean cleanWipe,
            int verCode, String verName, String customKeystoreB64, DeployCallback cb
    ) {
        new Thread(() -> {
            try {
                String auth = "Bearer " + token;
                GitHubApi api = GitHubClient.getApi();

                cb.onProgress("Connecting to " + owner + "/" + repo + " (" + branch + ")...");
                Response<Map<String, Object>> refRes = api.getBranchRef(auth, owner, repo, branch).execute();
                if (!refRes.isSuccessful() || refRes.body() == null) {
                    cb.onError("Branch ref failed (HTTP " + refRes.code() + "). Check repo & token.");
                    return;
                }

                Map<?, ?> objMap = (Map<?, ?>) refRes.body().get("object");
                String parentCommitSha = String.valueOf(objMap.get("sha"));

                Response<Map<String, Object>> commitRes = api.getCommit(auth, owner, repo, parentCommitSha).execute();
                Map<?, ?> treeMap = (Map<?, ?>) commitRes.body().get("tree");
                String baseTreeSha = String.valueOf(treeMap.get("sha"));

                String versionJson = "{\n  \"versionCode\": " + verCode + ",\n  \"versionName\": \"" + verName + "\",\n  \"apkUrl\": \"https://github.com/" + owner + "/" + repo + "/releases/latest/download/app-release.apk\"\n}";
                newFiles.put("version.json", versionJson.getBytes(StandardCharsets.UTF_8));

                if (customKeystoreB64 != null && !customKeystoreB64.isEmpty()) {
                    newFiles.put("keystore/wevlo_release.jks", Base64.decode(customKeystoreB64, Base64.DEFAULT));
                }

                List<Map<String, String>> treeEntries = new ArrayList<>();
                Set<String> uploadedPaths = new HashSet<>();

                int count = 0;
                for (Map.Entry<String, byte[]> entry : newFiles.entrySet()) {
                    count++;
                    String cleanPath = entry.getKey().replaceAll("^/+", "");
                    cb.onProgress("Uploading (" + count + "/" + newFiles.size() + "): " + cleanPath);

                    Map<String, String> blobReq = new HashMap<>();
                    blobReq.put("content", Base64.encodeToString(entry.getValue(), Base64.NO_WRAP));
                    blobReq.put("encoding", "base64");

                    Response<Map<String, Object>> blobRes = api.createBlob(auth, owner, repo, blobReq).execute();
                    if (blobRes.isSuccessful() && blobRes.body() != null) {
                        Map<String, String> te = new HashMap<>();
                        te.put("path", cleanPath);
                        te.put("mode", "100644");
                        te.put("type", "blob");
                        te.put("sha", String.valueOf(blobRes.body().get("sha")));
                        treeEntries.add(te);
                        uploadedPaths.add(cleanPath);
                    }
                }

                if (cleanWipe) {
                    cb.onProgress("Cleaning old files (preserving .github/ & keystore/wevlo_release.jks)...");
                    Response<Map<String, Object>> oldTreeRes = api.getTree(auth, owner, repo, baseTreeSha).execute();
                    if (oldTreeRes.isSuccessful() && oldTreeRes.body() != null && oldTreeRes.body().get("tree") instanceof List) {
                        for (Object itemObj : (List<?>) oldTreeRes.body().get("tree")) {
                            Map<?, ?> item = (Map<?, ?>) itemObj;
                            String p = String.valueOf(item.get("path"));
                            if ("blob".equals(String.valueOf(item.get("type"))) && !uploadedPaths.contains(p)
                                    && (p.startsWith(".github/") || p.startsWith("keystore/"))) {
                                Map<String, String> keep = new HashMap<>();
                                keep.put("path", p);
                                keep.put("mode", "100644");
                                keep.put("type", "blob");
                                keep.put("sha", String.valueOf(item.get("sha")));
                                treeEntries.add(keep);
                            }
                        }
                    }
                }

                Map<String, Object> createTreeReq = new HashMap<>();
                if (!cleanWipe) createTreeReq.put("base_tree", baseTreeSha);
                createTreeReq.put("tree", treeEntries);

                Response<Map<String, Object>> newTreeRes = api.createTree(auth, owner, repo, createTreeReq).execute();
                String newTreeSha = String.valueOf(newTreeRes.body().get("sha"));

                Map<String, Object> commitReq = new HashMap<>();
                commitReq.put("message", cleanWipe ? "Clean Fresh Push v" + verName : "In-Place App Update v" + verName + " (#" + verCode + ")");
                commitReq.put("tree", newTreeSha);
                commitReq.put("parents", Collections.singletonList(parentCommitSha));

                Response<Map<String, Object>> newCommitRes = api.createCommit(auth, owner, repo, commitReq).execute();
                String newCommitSha = String.valueOf(newCommitRes.body().get("sha"));

                Map<String, Object> patchRef = new HashMap<>();
                patchRef.put("sha", newCommitSha);
                api.updateBranchRef(auth, owner, repo, branch, patchRef).execute();

                cb.onSuccess("Deployed v" + verName + " (#" + verCode + ")! Cloud APK Build started.");
            } catch (Exception e) {
                cb.onError("Deploy error: " + e.getMessage());
            }
        }).start();
    }
}
