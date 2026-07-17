package com.myfamily.famapp.utils;

import android.content.Context;
import android.net.Uri;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Utility for file operations like creating temporary files from URIs
 */
public class FileUtils {
    /**
     * Get a File object from a Uri.
     * This creates a temporary file in the app's cache directory.
     */
    public static File getFileFromUri(Context context, Uri uri) throws IOException {
        String fileName = "temp_video_" + System.currentTimeMillis();
        File tempFile = new File(context.getCacheDir(), fileName);
        
        try (InputStream inputStream = context.getContentResolver().openInputStream(uri);
             FileOutputStream outputStream = new FileOutputStream(tempFile)) {
            
            if (inputStream == null) return null;
            
            byte[] buffer = new byte[4096];
            int length;
            while ((length = inputStream.read(buffer)) > 0) {
                outputStream.write(buffer, 0, length);
            }
            outputStream.flush();
        }
        return tempFile;
    }

    /**
     * Formats file size in bytes into a human-readable string (KB, MB, GB, etc.)
     */
    public static String formatFileSize(Long sizeInBytes) {
        if (sizeInBytes == null || sizeInBytes <= 0) return "";
        final String[] units = new String[]{"B", "KB", "MB", "GB", "TB"};
        int digitGroups = (int) (Math.log10(sizeInBytes) / Math.log10(1024));
        return new java.text.DecimalFormat("#,##0.#").format(sizeInBytes / Math.pow(1024, digitGroups)) + " " + units[digitGroups];
    }
}
