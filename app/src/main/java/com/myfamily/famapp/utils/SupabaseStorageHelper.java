package com.myfamily.famapp.utils;

import android.util.Log;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * Helper class for Supabase Storage operations
 */
public class SupabaseStorageHelper {
    private static final String TAG = "SupabaseStorageHelper";
    private static final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build();

    public interface UploadCallback {
        void onSuccess(String publicUrl, String filePath);
        void onError(String error);
    }

    /**
     * Upload a video file to Supabase Storage
     */
    public static void uploadVideo(File file, String chatType, String chatId, UploadCallback callback) {
        String fileName = System.currentTimeMillis() + "_" + file.getName();
        String filePath = chatType + "/" + chatId + "/" + fileName;
        String url = SupabaseConfig.getStorageBaseUrl() + "/" + filePath;

        RequestBody requestBody = RequestBody.create(file, MediaType.parse("video/mp4"));

        Request request = new Request.Builder()
                .url(url)
                .post(requestBody)
                .addHeader("Authorization", "Bearer " + SupabaseConfig.SUPABASE_ANON_KEY)
                .addHeader("apikey", SupabaseConfig.SUPABASE_ANON_KEY)
                .addHeader("Content-Type", "video/mp4")
                .build();

        client.newCall(request).enqueue(new okhttp3.Callback() {
            @Override
            public void onFailure(okhttp3.Call call, IOException e) {
                Log.e(TAG, "Upload failed: " + e.getMessage());
                callback.onError(e.getMessage());
            }

            @Override
            public void onResponse(okhttp3.Call call, Response response) throws IOException {
                if (response.isSuccessful()) {
                    String publicUrl = SupabaseConfig.getPublicUrl(filePath);
                    Log.d(TAG, "Upload successful: " + publicUrl);
                    callback.onSuccess(publicUrl, filePath);
                } else {
                    String errorBody = response.body() != null ? response.body().string() : "Unknown error";
                    Log.e(TAG, "Upload failed with code " + response.code() + ": " + errorBody);
                    callback.onError("Upload failed: " + response.code());
                }
                response.close();
            }
        });
    }
}
