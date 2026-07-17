package com.myfamily.famapp.utils;

import java.util.concurrent.TimeUnit;

/**
 * Utility class for handling expiry time calculations and validation
 */
public class ExpiryUtils {

    // Delete option constants
    public static final String DELETE_OPTION_1_HOUR = "1_HOUR";
    public static final String DELETE_OPTION_6_HOURS = "6_HOURS";
    public static final String DELETE_OPTION_12_HOURS = "12_HOURS";
    public static final String DELETE_OPTION_24_HOURS = "24_HOURS";
    public static final String DELETE_OPTION_3_DAYS = "3_DAYS";
    public static final String DELETE_OPTION_7_DAYS = "7_DAYS";
    public static final String DELETE_OPTION_30_DAYS = "30_DAYS";
    public static final String DELETE_OPTION_6_MONTHS = "6_MONTHS";
    public static final String DELETE_OPTION_1_YEAR = "1_YEAR";
    public static final String DELETE_OPTION_NEVER = "NEVER";

    // Default delete options
    public static final String DEFAULT_FAMILY_POST_DELETE_OPTION = DELETE_OPTION_NEVER;
    public static final String DEFAULT_GROUP_CHAT_DELETE_OPTION = DELETE_OPTION_30_DAYS;
    public static final String DEFAULT_PRIVATE_CHAT_DELETE_OPTION = DELETE_OPTION_30_DAYS;

    // Special value for never expiring
    public static final long NEVER_EXPIRE_TIME = Long.MAX_VALUE;

    /**
     * Compute expiry time based on delete option and creation time
     * @param deleteOption The delete option string
     * @param createdAt The creation timestamp
     * @return Expiry timestamp (NEVER_EXPIRE_TIME for never)
     */
    public static long computeExpiryTime(String deleteOption, long createdAt) {
        if (deleteOption == null || DELETE_OPTION_NEVER.equals(deleteOption)) {
            return NEVER_EXPIRE_TIME;
        }

        switch (deleteOption) {
            case DELETE_OPTION_1_HOUR:
                return createdAt + TimeUnit.HOURS.toMillis(1);
            case DELETE_OPTION_6_HOURS:
                return createdAt + TimeUnit.HOURS.toMillis(6);
            case DELETE_OPTION_12_HOURS:
                return createdAt + TimeUnit.HOURS.toMillis(12);
            case DELETE_OPTION_24_HOURS:
                return createdAt + TimeUnit.HOURS.toMillis(24);
            case DELETE_OPTION_3_DAYS:
                return createdAt + TimeUnit.DAYS.toMillis(3);
            case DELETE_OPTION_7_DAYS:
                return createdAt + TimeUnit.DAYS.toMillis(7);
            case DELETE_OPTION_30_DAYS:
                return createdAt + TimeUnit.DAYS.toMillis(30);
            case DELETE_OPTION_6_MONTHS:
                return createdAt + TimeUnit.DAYS.toMillis(180); // 6 months = 180 days
            case DELETE_OPTION_1_YEAR:
                return createdAt + TimeUnit.DAYS.toMillis(365); // 1 year = 365 days
            default:
                // Default to never expire for unknown options
                return NEVER_EXPIRE_TIME;
        }
    }

    /**
     * Check if an item is expired based on expiry time
     * @param expiryTime The expiry timestamp
     * @return true if expired, false otherwise
     */
    public static boolean isExpired(long expiryTime) {
        if (expiryTime == NEVER_EXPIRE_TIME || expiryTime == -1) {
            return false;
        }
        return System.currentTimeMillis() >= expiryTime;
    }

    /**
     * Check if an item should never be deleted
     * @param deleteOption The delete option string
     * @param expiryTime The expiry timestamp
     * @return true if never delete, false otherwise
     */
    public static boolean isNeverDelete(String deleteOption, long expiryTime) {
        return DELETE_OPTION_NEVER.equals(deleteOption) || expiryTime == NEVER_EXPIRE_TIME || expiryTime == -1;
    }

    /**
     * Get display text for delete option
     * @param deleteOption The delete option string
     * @return Human readable text
     */
    public static String getDeleteOptionDisplayText(String deleteOption) {
        if (deleteOption == null) {
            return "Never";
        }

        switch (deleteOption) {
            case DELETE_OPTION_1_HOUR:
                return "1 hour";
            case DELETE_OPTION_6_HOURS:
                return "6 hours";
            case DELETE_OPTION_12_HOURS:
                return "12 hours";
            case DELETE_OPTION_24_HOURS:
                return "1 day";
            case DELETE_OPTION_3_DAYS:
                return "3 days";
            case DELETE_OPTION_7_DAYS:
                return "7 days";
            case DELETE_OPTION_30_DAYS:
                return "30 days";
            case DELETE_OPTION_6_MONTHS:
                return "6 months";
            case DELETE_OPTION_1_YEAR:
                return "1 year";
            case DELETE_OPTION_NEVER:
                return "Never";
            default:
                return "Never";
        }
    }

    /**
     * Get all available delete options as array
     * @return Array of delete option strings
     */
    public static String[] getAllDeleteOptions() {
        return new String[]{
            DELETE_OPTION_1_HOUR,
            DELETE_OPTION_6_HOURS,
            DELETE_OPTION_12_HOURS,
            DELETE_OPTION_24_HOURS,
            DELETE_OPTION_3_DAYS,
            DELETE_OPTION_7_DAYS,
            DELETE_OPTION_30_DAYS,
            DELETE_OPTION_6_MONTHS,
            DELETE_OPTION_1_YEAR,
            DELETE_OPTION_NEVER
        };
    }

    /**
     * Get display texts for all delete options
     * @return Array of human readable texts
     */
    public static String[] getAllDeleteOptionDisplayTexts() {
        return new String[]{
            "1 hour",
            "6 hours",
            "12 hours",
            "1 day",
            "3 days",
            "7 days",
            "30 days",
            "6 months",
            "1 year",
            "Never"
        };
    }
    
    /**
     * Get the index of a specific delete option in the options array
     * @param deleteOption The delete option to find
     * @return Index in the array, or -1 if not found
     */
    public static int getDeleteOptionIndex(String deleteOption) {
        String[] options = getAllDeleteOptions();
        for (int i = 0; i < options.length; i++) {
            if (deleteOption.equals(options[i])) {
                return i;
            }
        }
        return -1; // Not found
    }

    /**
     * Check if a Family Post is protected from deletion (saved by any user)
     * @param isExpired Whether the post is expired
     * @param isSavedByAnyUser Whether any user has saved this post
     * @return true if protected (should not be deleted), false otherwise
     */
    public static boolean isFamilyPostProtected(boolean isExpired, boolean isSavedByAnyUser) {
        if (!isExpired) {
            return true; // Not expired, so it's protected
        }
        return isSavedByAnyUser; // Expired but saved by someone = protected
    }

    /**
     * Handle backward compatibility for old items without expiry fields
     * @param deleteOption The delete option (may be null)
     * @param expiryTime The expiry time (may be null or invalid)
     * @return Safe default values for old items
     */
    public static ExpiryInfo handleBackwardCompatibility(String deleteOption, Long expiryTime, Long createdAt) {
        if (deleteOption == null && expiryTime == null) {
            // Old item without expiry metadata - treat as never expiring
            return new ExpiryInfo(DELETE_OPTION_NEVER, NEVER_EXPIRE_TIME, false);
        }
        
        // Use provided values or safe defaults
        String safeDeleteOption = deleteOption != null ? deleteOption : DELETE_OPTION_NEVER;
        long safeCreatedAt = createdAt != null ? createdAt : System.currentTimeMillis();
        long safeExpiryTime = expiryTime != null ? expiryTime : computeExpiryTime(safeDeleteOption, safeCreatedAt);
        boolean isExpired = isExpired(safeExpiryTime);
        
        return new ExpiryInfo(safeDeleteOption, safeExpiryTime, isExpired);
    }

    /**
     * Helper class to hold expiry information
     */
    public static class ExpiryInfo {
        public String deleteOption;
        public long expiryTime;
        public boolean isExpired;

        public ExpiryInfo(String deleteOption, long expiryTime, boolean isExpired) {
            this.deleteOption = deleteOption;
            this.expiryTime = expiryTime;
            this.isExpired = isExpired;
        }
    }
}
