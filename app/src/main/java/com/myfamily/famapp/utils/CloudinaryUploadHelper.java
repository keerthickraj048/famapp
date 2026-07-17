package com.myfamily.famapp.utils;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;
import android.util.Log;
import android.webkit.MimeTypeMap;

import androidx.annotation.NonNull;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Helper class for uploading media files to Cloudinary using unsigned upload preset
 */
public class CloudinaryUploadHelper {

    private static final String TAG = "CloudinaryUploadHelper";
    
    // Cloudinary configuration
    private static final String CLOUD_NAME = "dqv4cj9pl"; // REPLACE_WITH_MY_CLOUD_NAME
    private static final String UPLOAD_PRESET = "familychat_media";
    private static final String BASE_URL = "https://api.cloudinary.com/v1_1/" + CLOUD_NAME + "/auto/upload";

    private final OkHttpClient client;

    public interface UploadCallback {
        void onUploadSuccess(String secureUrl, String publicId, String resourceType);
        void onUploadFailed(String errorMessage);
    }

    public CloudinaryUploadHelper() {
        this.client = new OkHttpClient.Builder()
                .connectTimeout(120, TimeUnit.SECONDS) // Increased timeout for videos
                .writeTimeout(120, TimeUnit.SECONDS)
                .readTimeout(120, TimeUnit.SECONDS)
                .build();
    }

    /**
     * Upload media file to Cloudinary
     */
    public void uploadMedia(Context context, Uri fileUri, UploadCallback callback) {
        File file = getFileFromUri(context, fileUri);
        if (file == null) {
            callback.onUploadFailed("Failed to get file from Uri");
            return;
        }

        String mimeType = context.getContentResolver().getType(fileUri);
        if (mimeType == null) {
            mimeType = "application/octet-stream";
        }

        RequestBody fileBody = RequestBody.create(file, MediaType.parse(mimeType));
        
        MultipartBody requestBody = new MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", file.getName(), fileBody)
                .addFormDataPart("upload_preset", UPLOAD_PRESET)
                .build();

        Request request = new Request.Builder()
                .url(BASE_URL)
                .post(requestBody)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                Log.e(TAG, "Upload failed: " + e.getMessage());
                callback.onUploadFailed(e.getMessage());
                // Clean up temp file
                if (file.exists()) file.delete();
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                try {
                    String responseData = response.body().string();
                    if (response.isSuccessful()) {
                        JSONObject jsonObject = new JSONObject(responseData);
                        String secureUrl = jsonObject.getString("secure_url");
                        String publicId = jsonObject.getString("public_id");
                        String resourceType = jsonObject.getString("resource_type");
                        
                        Log.d(TAG, "Upload success: " + secureUrl);
                        callback.onUploadSuccess(secureUrl, publicId, resourceType);
                    } else {
                        Log.e(TAG, "Upload error: " + responseData);
                        callback.onUploadFailed("Cloudinary error: " + response.code());
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Parsing error: " + e.getMessage());
                    callback.onUploadFailed("Parsing error: " + e.getMessage());
                } finally {
                    // Clean up temp file
                    if (file.exists()) file.delete();
                }
            }
        });
    }

    /**
     * Upload video file to Cloudinary
     */
    public void uploadVideo(Context context, File videoFile, UploadCallback callback) {
        if (videoFile == null || !videoFile.exists()) {
            callback.onUploadFailed("Video file not found");
            return;
        }

        RequestBody fileBody = RequestBody.create(videoFile, MediaType.parse("video/mp4"));
        
        MultipartBody requestBody = new MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", videoFile.getName(), fileBody)
                .addFormDataPart("upload_preset", UPLOAD_PRESET)
                .addFormDataPart("resource_type", "video")
                .build();

        Request request = new Request.Builder()
                .url(BASE_URL.replace("/auto/upload", "/video/upload"))
                .post(requestBody)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                Log.e(TAG, "Video upload failed: " + e.getMessage());
                callback.onUploadFailed(e.getMessage());
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                try {
                    String responseData = response.body().string();
                    if (response.isSuccessful()) {
                        JSONObject jsonObject = new JSONObject(responseData);
                        String secureUrl = jsonObject.getString("secure_url");
                        String publicId = jsonObject.getString("public_id");
                        String resourceType = jsonObject.getString("resource_type");
                        
                        Log.d(TAG, "Video upload success: " + secureUrl);
                        callback.onUploadSuccess(secureUrl, publicId, resourceType);
                    } else {
                        Log.e(TAG, "Video upload error: " + responseData);
                        callback.onUploadFailed("Cloudinary error: " + response.code());
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Parsing error: " + e.getMessage());
                    callback.onUploadFailed("Parsing error: " + e.getMessage());
                }
            }
        });
    }

    private File getFileFromUri(Context context, Uri uri) {
        try {
            ContentResolver contentResolver = context.getContentResolver();
            String extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(contentResolver.getType(uri));
            File tempFile = File.createTempFile("upload_", "." + extension, context.getCacheDir());
            
            try (InputStream inputStream = contentResolver.openInputStream(uri);
                 FileOutputStream outputStream = new FileOutputStream(tempFile)) {
                
                if (inputStream == null) return null;
                
                byte[] buffer = new byte[8192];
                int read;
                while ((read = inputStream.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, read);
                }
                return tempFile;
            }
        } catch (IOException e) {
            Log.e(TAG, "Error creating temp file: " + e.getMessage());
            return null;
        }
    }
}
