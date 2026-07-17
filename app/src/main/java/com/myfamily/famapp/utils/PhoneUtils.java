package com.myfamily.famapp.utils;

import java.util.ArrayList;
import java.util.List;

public class PhoneUtils {

    /**
     * Normalizes a phone number by removing non-numeric characters.
     * Keeps the leading '+' if present.
     *
     * @param phone The raw phone number string
     * @return Normalized phone number (e.g., +919876543210 or 9876543210)
     */
    public static String normalizePhone(String phone) {
        if (phone == null) return "";
        
        // Remove all non-digit characters except '+'
        String normalized = phone.replaceAll("[^\\d+]", "");
        
        // Handle cases where number might have leading 0s instead of country code
        // and standardizes it if necessary. For now, simple cleaning is enough 
        // as we match exactly what's in the database.
        
        return normalized;
    }

    /**
     * Generates possible variants of a phone number to increase match probability.
     * Useful if some users store numbers with/without country codes.
     */
    public static List<String> generatePossibleVariants(String phone) {
        List<String> variants = new ArrayList<>();
        String normalized = normalizePhone(phone);
        
        if (normalized.isEmpty()) return variants;
        
        variants.add(normalized);
        
        // If it starts with +, add variant without +
        if (normalized.startsWith("+")) {
            variants.add(normalized.substring(1));
            
            // If it's +91, add variant without 91
            if (normalized.startsWith("+91") && normalized.length() > 3) {
                variants.add(normalized.substring(3));
            }
        } else {
            // If no +, but starts with 91 (India), add variant with +
            if (normalized.startsWith("91") && normalized.length() > 10) {
                variants.add("+" + normalized);
            }
        }
        
        return variants;
    }
}
