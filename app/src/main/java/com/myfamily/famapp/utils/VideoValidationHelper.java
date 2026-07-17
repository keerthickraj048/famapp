package com.myfamily.famapp.utils;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.webkit.MimeTypeMap;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;

/**
 * Utility class for video validation and file operations
 * Supports format checking, size validation, and file information extraction
 */
public class VideoValidationHelper {
    
    // Maximum video file size in bytes (50 MB)
    public static final long MAX_VIDEO_SIZE_BYTES = 50 * 1024 * 1024; // 50 MB
    public static final int MAX_VIDEO_SIZE_MB = 50;
    
    // Supported video formats
    private static final Set<String> SUPPORTED_VIDEO_FORMATS = new HashSet<String>() {{
        add("mp4");
        add("mov");
        add("m4v");
        add("3gp");
        add("webm");
    }};
    
    // Supported MIME types
    private static final Set<String> SUPPORTED_VIDEO_MIME_TYPES = new HashSet<String>() {{
        add("video/mp4");
        add("video/quicktime");
        add("video/x-m4v");
        add("video/3gpp");
        add("video/webm");
    }};
    
    public interface ValidationCallback {
        void onValid(File file);
        void onInvalid(String error);
    }

    /**
     * Validate video format and size
     */
    public static void validateVideo(Context context, Uri videoUri, ValidationCallback callback) {
        try {
            VideoFileInfo fileInfo = getVideoFileInfo(context, videoUri);
            if (fileInfo == null) {
                callback.onInvalid("Unable to read video file information");
                return;
            }

            // Check file format
            if (!isSupportedVideoFormat(fileInfo.extension)) {
                callback.onInvalid("Unsupported video format. Please select an MP4 video.");
                return;
            }

            // Check file size
            if (fileInfo.sizeBytes > MAX_VIDEO_SIZE_BYTES) {
                callback.onInvalid("Video too large. Please select a video up to " + MAX_VIDEO_SIZE_MB + " MB.");
                return;
            }

            // Create temporary file for upload
            File tempFile = FileUtils.getFileFromUri(context, videoUri);
            if (tempFile != null && tempFile.exists()) {
                callback.onValid(tempFile);
            } else {
                callback.onInvalid("Failed to process video file.");
            }

        } catch (Exception e) {
            callback.onInvalid("Error validating video file: " + e.getMessage());
        }
    }
    
    /**
     * Check if video format is supported
     * @param extension File extension (without dot)
     * @return true if supported, false otherwise
     */
    public static boolean isSupportedVideoFormat(String extension) {
        if (extension == null) return false;
        return SUPPORTED_VIDEO_FORMATS.contains(extension.toLowerCase());
    }
    
    /**
     * Check if video MIME type is supported
     * @param mimeType MIME type string
     * @return true if supported, false otherwise
     */
    public static boolean isSupportedVideoMimeType(String mimeType) {
        if (mimeType == null) return false;
        return SUPPORTED_VIDEO_MIME_TYPES.contains(mimeType.toLowerCase());
    }
    
    /**
     * Get video file information from URI
     * @param context Application context
     * @param videoUri URI of the video file
     * @return VideoFileInfo with file details
     */
    public static VideoFileInfo getVideoFileInfo(Context context, Uri videoUri) throws IOException {
        String fileName = getFileName(context, videoUri);
        String mimeType = context.getContentResolver().getType(videoUri);
        long fileSize = getFileSize(context, videoUri);
        
        // Extract extension from file name or MIME type
        String extension = getFileExtension(fileName, mimeType);
        
        return new VideoFileInfo(fileName, extension, mimeType, fileSize, videoUri.toString());
    }
    
    /**
     * Get file name from URI
     */
    private static String getFileName(Context context, Uri uri) {
        String fileName = null;
        
        if (uri.getScheme().equals("content")) {
            try (Cursor cursor = context.getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (nameIndex != -1) {
                        fileName = cursor.getString(nameIndex);
                    }
                }
            } catch (Exception e) {
                // Ignore errors and use fallback
            }
        }
        
        if (fileName == null) {
            fileName = uri.getLastPathSegment();
            if (fileName != null) {
                int cut = fileName.lastIndexOf('/');
                if (cut != -1) {
                    fileName = fileName.substring(cut + 1);
                }
            }
        }
        
        return fileName != null ? fileName : "video";
    }
    
    /**
     * Get file size from URI
     */
    private static long getFileSize(Context context, Uri uri) throws IOException {
        try (Cursor cursor = context.getContentResolver().query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE);
                if (sizeIndex != -1) {
                    return cursor.getLong(sizeIndex);
                }
            }
        } catch (Exception e) {
            // Ignore errors and try alternative method
        }
        
        // Alternative method: read the file to get size
        try (InputStream inputStream = context.getContentResolver().openInputStream(uri)) {
            if (inputStream != null) {
                long size = 0;
                byte[] buffer = new byte[4096];
                int bytesRead;
                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    size += bytesRead;
                }
                return size;
            }
        }
        
        return 0;
    }
    
    /**
     * Extract file extension from file name or MIME type
     */
    private static String getFileExtension(String fileName, String mimeType) {
        if (fileName != null) {
            int dotIndex = fileName.lastIndexOf('.');
            if (dotIndex != -1 && dotIndex < fileName.length() - 1) {
                return fileName.substring(dotIndex + 1);
            }
        }
        
        if (mimeType != null) {
            String extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType);
            if (extension != null) {
                return extension;
            }
        }
        
        return "";
    }
    
    /**
     * Format file size to human readable string
     */
    public static String formatFileSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        } else if (bytes < 1024 * 1024) {
            return String.format("%.1f KB", bytes / 1024.0);
        } else if (bytes < 1024 * 1024 * 1024) {
            return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
        } else {
            return String.format("%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0));
        }
    }
    
    /**
     * Result of video validation
     */
    public static class ValidationResult {
        public boolean isValid;
        public String errorMessage;
        public VideoFileInfo fileInfo;
        
        private ValidationResult(boolean isValid, String errorMessage, VideoFileInfo fileInfo) {
            this.isValid = isValid;
            this.errorMessage = errorMessage;
            this.fileInfo = fileInfo;
        }
        
        public static ValidationResult success(VideoFileInfo fileInfo) {
            return new ValidationResult(true, null, fileInfo);
        }
        
        public static ValidationResult error(String errorMessage) {
            return new ValidationResult(false, errorMessage, null);
        }
    }
    
    /**
     * Video file information
     */
    public static class VideoFileInfo {
        public String fileName;
        public String extension;
        public String mimeType;
        public long sizeBytes;
        public String uri;
        
        public VideoFileInfo(String fileName, String extension, String mimeType, long sizeBytes, String uri) {
            this.fileName = fileName;
            this.extension = extension;
            this.mimeType = mimeType;
            this.sizeBytes = sizeBytes;
            this.uri = uri;
        }
        
        public String getFormattedSize() {
            return formatFileSize(sizeBytes);
        }
    }
}
