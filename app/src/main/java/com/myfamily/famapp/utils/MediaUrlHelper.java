package com.myfamily.famapp.utils;

/**
 * Helper utility for generating optimized Cloudinary media URLs
 * Provides optimized playback URLs for videos and thumbnail URLs
 */
public class MediaUrlHelper {
    
    private static final String CLOUD_NAME = "dqv4cj9pl";
    private static final String CLOUDINARY_BASE_URL = "https://res.cloudinary.com/" + CLOUD_NAME;
    
    /**
     * Generate optimized video playback URL from Cloudinary public ID
     * Uses MP4 format with auto quality and video codec optimization
     * 
     * @param publicId Cloudinary public ID of the video
     * @param fallbackUrl Raw media URL as fallback
     * @return Optimized video URL for playback
     */
    public static String getOptimizedVideoUrl(String publicId, String fallbackUrl) {
        if (publicId != null && !publicId.isEmpty()) {
            // Construct optimized Cloudinary video URL
            // Format: https://res.cloudinary.com/<cloud_name>/video/upload/f_mp4,q_auto:good,vc_auto/<publicId>
            return CLOUDINARY_BASE_URL + "/video/upload/f_mp4,q_auto:good,vc_auto/" + publicId;
        }
        
        // Fallback to raw URL if publicId is not available
        return fallbackUrl != null ? fallbackUrl : "";
    }
    
    /**
     * Generate thumbnail URL from video public ID
     * Extracts first frame of video as JPEG thumbnail
     * 
     * @param publicId Cloudinary public ID of the video
     * @return Thumbnail URL for video preview
     */
    public static String getVideoThumbnailUrl(String publicId) {
        if (publicId != null && !publicId.isEmpty()) {
            // Extract first frame as thumbnail
            // Format: https://res.cloudinary.com/<cloud_name>/video/upload/so_0/<publicId>.jpg
            return CLOUDINARY_BASE_URL + "/video/upload/so_0/" + publicId + ".jpg";
        }
        
        return null;
    }
    
    /**
     * Check if a URL is a Cloudinary URL
     * 
     * @param URL to check
     * @return true if URL is from Cloudinary
     */
    public static boolean isCloudinaryUrl(String url) {
        return url != null && url.contains("cloudinary.com") && url.contains(CLOUD_NAME);
    }
    
    /**
     * Extract public ID from a Cloudinary URL
     * Works with both raw and optimized URLs
     * 
     * @param cloudinaryUrl Cloudinary URL
     * @return Public ID if found, null otherwise
     */
    public static String extractPublicId(String cloudinaryUrl) {
        if (cloudinaryUrl == null || !isCloudinaryUrl(cloudinaryUrl)) {
            return null;
        }
        
        try {
            // Look for pattern after /upload/ and before any transformation parameters
            String[] parts = cloudinaryUrl.split("/upload/");
            if (parts.length >= 2) {
                String afterUpload = parts[1];
                
                // Remove transformation parameters if present
                String[] transformParts = afterUpload.split("/");
                for (String part : transformParts) {
                    // Skip transformation parameters (those with underscores)
                    if (!part.contains("_") && !part.contains(".")) {
                        return part; // This should be the public ID
                    }
                }
                
                // If no transformations found, the first part after /upload/ is the public ID
                if (transformParts.length > 0) {
                    String firstPart = transformParts[0];
                    // Remove file extension if present
                    if (firstPart.contains(".")) {
                        firstPart = firstPart.substring(0, firstPart.lastIndexOf('.'));
                    }
                    return firstPart;
                }
            }
        } catch (Exception e) {
            // If parsing fails, return null
        }
        
        return null;
    }
}
