package com.wevlo.studio.network;

import java.util.List;
import java.util.Map;
import retrofit2.Call;
import retrofit2.http.*;

public interface GitHubApi {
    @GET("user")
    Call<Map<String, Object>> getMe(@Header("Authorization") String auth);

    @GET("user/repos?sort=updated&per_page=50")
    Call<List<Map<String, Object>>> getMyRepos(@Header("Authorization") String auth);

    @POST("user/repos")
    Call<Map<String, Object>> createRepo(@Header("Authorization") String auth, @Body Map<String, Object> body);

    @GET("repos/{owner}/{repo}/git/ref/heads/{branch}")
    Call<Map<String, Object>> getBranchRef(@Header("Authorization") String auth, @Path("owner") String owner, @Path("repo") String repo, @Path("branch") String branch);

    @GET("repos/{owner}/{repo}/git/commits/{sha}")
    Call<Map<String, Object>> getCommit(@Header("Authorization") String auth, @Path("owner") String owner, @Path("repo") String repo, @Path("sha") String sha);

    @GET("repos/{owner}/{repo}/git/trees/{sha}?recursive=1")
    Call<Map<String, Object>> getTree(@Header("Authorization") String auth, @Path("owner") String owner, @Path("repo") String repo, @Path("sha") String sha);

    @POST("repos/{owner}/{repo}/git/blobs")
    Call<Map<String, Object>> createBlob(@Header("Authorization") String auth, @Path("owner") String owner, @Path("repo") String repo, @Body Map<String, String> body);

    @POST("repos/{owner}/{repo}/git/trees")
    Call<Map<String, Object>> createTree(@Header("Authorization") String auth, @Path("owner") String owner, @Path("repo") String repo, @Body Map<String, Object> body);

    @POST("repos/{owner}/{repo}/git/commits")
    Call<Map<String, Object>> createCommit(@Header("Authorization") String auth, @Path("owner") String owner, @Path("repo") String repo, @Body Map<String, Object> body);

    @PATCH("repos/{owner}/{repo}/git/refs/heads/{branch}")
    Call<Map<String, Object>> updateBranchRef(@Header("Authorization") String auth, @Path("owner") String owner, @Path("repo") String repo, @Path("branch") String branch, @Body Map<String, Object> body);

    @GET("repos/{owner}/{repo}/contents/{path}")
    Call<Map<String, Object>> getFile(@Header("Authorization") String auth, @Path("owner") String owner, @Path("repo") String repo, @Path(value = "path", encoded = true) String path, @Query("ref") String branch);

    @PUT("repos/{owner}/{repo}/contents/{path}")
    Call<Map<String, Object>> putFile(@Header("Authorization") String auth, @Path("owner") String owner, @Path("repo") String repo, @Path(value = "path", encoded = true) String path, @Body Map<String, Object> body);

    @HTTP(method = "DELETE", path = "repos/{owner}/{repo}/contents/{path}", hasBody = true)
    Call<Map<String, Object>> deleteFile(@Header("Authorization") String auth, @Path("owner") String owner, @Path("repo") String repo, @Path(value = "path", encoded = true) String path, @Body Map<String, Object> body);

    @POST("repos/{owner}/{repo}/actions/workflows/{wf}/dispatches")
    Call<Void> dispatchWorkflow(@Header("Authorization") String auth, @Path("owner") String owner, @Path("repo") String repo, @Path("wf") String workflowFile, @Body Map<String, Object> body);

    @GET("repos/{owner}/{repo}/actions/runs?per_page=1")
    Call<Map<String, Object>> getLatestRun(@Header("Authorization") String auth, @Path("owner") String owner, @Path("repo") String repo);

    @GET("repos/{owner}/{repo}/actions/runs/{runId}/jobs")
    Call<Map<String, Object>> getRunJobs(@Header("Authorization") String auth, @Path("owner") String owner, @Path("repo") String repo, @Path("runId") long runId);
}
