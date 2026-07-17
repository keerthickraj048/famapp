package com.myfamily.famapp.utils;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.abedelazizshe.lightcompressorlibrary.CompressionListener;
import com.abedelazizshe.lightcompressorlibrary.VideoCompressor;
import com.abedelazizshe.lightcompressorlibrary.VideoQuality;
import com.abedelazizshe.lightcompressorlibrary.config.AppSpecificStorageConfiguration;
import com.abedelazizshe.lightcompressorlibrary.config.Configuration;
import java.io.File;
import java.util.Collections;

/**
 * Helper class for video compression using LightCompressor.
 * Java-compatible wrapper for the Kotlin-based library.
 */
public class VideoCompressionHelper {

    private static final String TAG = "VideoCompressionHelper";

    public interface CompressionCallback {
        void onCompressionSuccess(File compressedFile);
        void onCompressionFailed(String error);
        void onCompressionProgress(float percent);
    }

    /**
     * Compress video asynchronously
     * @param context Application context
     * @param inputUri Source video Uri
     * @param isFamilyPost true for higher quality/limit, false for private chat
     * @param callback Result callback
     */
    public static void compressVideo(Context context, Uri inputUri, boolean isFamilyPost, CompressionCallback callback) {
        // Generate output file in app-specific cache directory
        String fileName = "VID_" + System.currentTimeMillis() + ".mp4";
        
        VideoQuality quality = isFamilyPost ? VideoQuality.MEDIUM : VideoQuality.LOW;
        
        Configuration configuration = new Configuration(
                quality,
                true, // isMinbitrateCheckEnabled
                null, // videoBitrateInMbps
                false, // disableAudio
                false, // keepOriginalResolution
                null, // videoHeight
                null, // videoWidth
                null  // videoNames
        );

        VideoCompressor.start(
                context,
                Collections.singletonList(inputUri),
                false, // isStreamable
                null, // SharedStorageConfiguration (null to use app-specific)
                new AppSpecificStorageConfiguration("compressed_videos"), // Store in cache/compressed_videos
                configuration,
                new CompressionListener() {
                    @Override
                    public void onStart(int index) {
                        Log.d(TAG, "Compression started for index: " + index);
                    }

                    @Override
                    public void onSuccess(int index, long size, String path) {
                        Log.d(TAG, "Compression success: " + path + " (Size: " + size + ")");
                        new Handler(Looper.getMainLooper()).post(() -> {
                            File file = new File(path);
                            if (file.exists()) {
                                callback.onCompressionSuccess(file);
                            } else {
                                callback.onCompressionFailed("Compressed file not found at path: " + path);
                            }
                        });
                    }

                    @Override
                    public void onFailure(int index, String failureMessage) {
                        Log.e(TAG, "Compression failed: " + failureMessage);
                        new Handler(Looper.getMainLooper()).post(() -> callback.onCompressionFailed(failureMessage));
                    }

                    @Override
                    public void onProgress(int index, float percent) {
                        new Handler(Looper.getMainLooper()).post(() -> callback.onCompressionProgress(percent));
                    }

                    @Override
                    public void onCancelled(int index) {
                        Log.d(TAG, "Compression cancelled");
                        new Handler(Looper.getMainLooper()).post(() -> callback.onCompressionFailed("Compression cancelled"));
                    }
                }
        );
    }

    /**
     * Clean up all compressed files in cache
     */
    public static void cleanCache(Context context) {
        File cacheDir = new File(context.getCacheDir(), "compressed_videos");
        if (cacheDir.exists() && cacheDir.isDirectory()) {
            File[] files = cacheDir.listFiles();
            if (files != null) {
                for (File file : files) {
                    file.delete();
                }
            }
        }
    }
}
