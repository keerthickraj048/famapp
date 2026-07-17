package com.myfamily.famapp.utils;

/**
 * Configuration class for Supabase Storage
 */
public class SupabaseConfig {
    // Replace these with actual values from your Supabase dashboard
    public static final String SUPABASE_URL = "https://gfuliccveziuvdzrrasr.supabase.co";
    public static final String SUPABASE_ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImdmdWxpY2N2ZXppdXZkenJyYXNyIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NzQ0Mzk1MTQsImV4cCI6MjA5MDAxNTUxNH0.vi98IChqwrMyAeFLHeKgXav5U7VGovxJJmBl4AZrYp0";
    public static final String BUCKET_NAME = "chat-videos";

    /**
     * Build the base URL for storage API
     */
    public static String getStorageBaseUrl() {
        return SUPABASE_URL + "/storage/v1/object/" + BUCKET_NAME;
    }

    /**
     * Build the public URL for an uploaded file
     */
    public static String getPublicUrl(String filePath) {
        // Format: [SUPABASE_URL]/storage/v1/object/public/[BUCKET_NAME]/[FILE_PATH]
        return SUPABASE_URL + "/storage/v1/object/public/" + BUCKET_NAME + "/" + filePath;
    }
}
