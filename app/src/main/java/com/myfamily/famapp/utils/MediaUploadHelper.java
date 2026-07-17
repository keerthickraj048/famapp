package com.myfamily.famapp.utils;

import android.content.Context;
import android.net.Uri;
import android.util.Log;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;

import java.util.UUID;

/**
 * Helper class for uploading media files to Firebase Storage
 */
public class MediaUploadHelper {
    
    private static final String TAG = "MediaUploadHelper";
    
    /**
     * Upload media file to Firebase Storage
     */
    public static void uploadMediaFile(Context context, Uri mediaUri, String familyId, String postId, String mediaType, MediaUploadCallback callback) {
        try {
            FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
            if (currentUser == null) {
                Toast.makeText(context, "Please login to upload media", Toast.LENGTH_SHORT).show();
                callback.onUploadFailed("User not logged in");
                return;
            }
            
            // Create storage reference using default instance
            FirebaseStorage storage = FirebaseStorage.getInstance();
            StorageReference storageRef = storage.getReference();
            
            // Determine file extension based on media type
            String fileExtension = getFileExtension(mediaType);
            String fileName = mediaType + "." + fileExtension;
            
            // Create file path
            StorageReference fileRef = storageRef
                    .child("family_posts_media")
                    .child(familyId)
                    .child(postId)
                    .child(fileName);
            
            Log.d(TAG, "Uploading media: " + fileName + " to path: " + fileRef.getPath());
            
            // Upload file
            UploadTask uploadTask = fileRef.putFile(mediaUri);
            
            uploadTask.addOnSuccessListener(taskSnapshot -> {
                // Get download URL
                fileRef.getDownloadUrl().addOnSuccessListener(downloadUri -> {
                    if (downloadUri != null) {
                        String downloadUrl = downloadUri.toString();
                        Log.d(TAG, "Media uploaded successfully: " + downloadUrl);
                        callback.onUploadSuccess(downloadUrl);
                    } else {
                        Log.e(TAG, "Failed to get download URL");
                        callback.onUploadFailed("Failed to get download URL");
                    }
                }).addOnFailureListener(e -> {
                    Log.e(TAG, "Error getting download URL: " + e.getMessage());
                    callback.onUploadFailed("Error getting download URL: " + e.getMessage());
                });
            }).addOnFailureListener(e -> {
                Log.e(TAG, "Error uploading media: " + e.getMessage());
                callback.onUploadFailed("Upload failed: " + e.getMessage());
            });
            
        } catch (Exception e) {
            Log.e(TAG, "Error in media upload: " + e.getMessage(), e);
            callback.onUploadFailed("Upload error: " + e.getMessage());
        }
    }
    
    /**
     * Get file extension based on media type
     */
    private static String getFileExtension(String mediaType) {
        switch (mediaType) {
            case "image":
                return "jpg";
            case "video":
                return "mp4";
            case "voice":
                return "m4a";
            default:
                return "jpg"; // Default to image
        }
    }
    
    /**
     * Callback interface for media upload
     */
    public interface MediaUploadCallback {
        void onUploadSuccess(String downloadUrl);
        void onUploadFailed(String errorMessage);
    }
}
