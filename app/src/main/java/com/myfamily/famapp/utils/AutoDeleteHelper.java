package com.myfamily.famapp.utils;

import android.content.Context;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.myfamily.famapp.models.UserItemState;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

/**
 * Helper class for personal auto-delete ("Delete For Me") functionality.
 * Manages expiry calculations and per-user state records.
 */
public class AutoDeleteHelper {

    public static final String POLICY_7_DAYS = "7_days";
    public static final String POLICY_30_DAYS = "30_days";
    public static final String POLICY_6_MONTHS = "6_months";
    public static final String POLICY_1_YEAR = "1_year";
    public static final String POLICY_NEVER = "never";
    public static final String DEFAULT_POLICY = POLICY_30_DAYS;

    /**
     * Calculate personal expiry time based on policy string.
     */
    public static long calculateExpiryTime(String policy) {
        if (policy == null || policy.equals(POLICY_NEVER)) {
            return 0;
        }

        Calendar calendar = Calendar.getInstance();
        switch (policy) {
            case POLICY_7_DAYS:
                calendar.add(Calendar.DAY_OF_YEAR, 7);
                break;
            case POLICY_30_DAYS:
                calendar.add(Calendar.DAY_OF_YEAR, 30);
                break;
            case POLICY_6_MONTHS:
                calendar.add(Calendar.MONTH, 6);
                break;
            case POLICY_1_YEAR:
                calendar.add(Calendar.YEAR, 1);
                break;
            default:
                calendar.add(Calendar.DAY_OF_YEAR, 30);
                break;
        }
        return calendar.getTimeInMillis();
    }

    /**
     * Set personal auto-delete preference for a specific chat.
     */
    public static void saveUserChatSetting(String uid, String chatType, String chatId, String policy) {
        DatabaseReference settingsRef = FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("userChatSettings")
                .child(uid)
                .child(chatType)
                .child(chatId);
        
        Map<String, Object> data = new HashMap<>();
        data.put("deletePolicy", policy);
        settingsRef.setValue(data);
    }

    /**
     * Get preferred delete policy for a user in a chat or use default.
     */
    public interface PolicyCallback {
        void onPolicyReceived(String policy);
    }

    public static void getPreferredPolicy(String uid, String chatType, String chatId, PolicyCallback callback) {
        FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("userChatSettings")
                .child(uid)
                .child(chatType)
                .child(chatId)
                .child("deletePolicy")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        String policy = snapshot.getValue(String.class);
                        callback.onPolicyReceived(policy != null ? policy : DEFAULT_POLICY);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        callback.onPolicyReceived(DEFAULT_POLICY);
                    }
                });
    }

    /**
     * Create user state for a specific family post for a member.
     */
    public static void createFamilyPostUserState(String familyId, String postId, String memberUid) {
        getPreferredPolicy(memberUid, "family", familyId, policy -> {
            long expiryTime = calculateExpiryTime(policy);
            UserItemState state = new UserItemState(policy, expiryTime);
            
            FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/")
                    .getReference("familyPostUserState")
                    .child(familyId)
                    .child(postId)
                    .child(memberUid)
                    .setValue(state);
        });
    }

    /**
     * Create user state for a specific private message for sender and receiver.
     */
    public static void createPrivateMessageUserState(String chatId, String messageId, String uid) {
        getPreferredPolicy(uid, "private", chatId, policy -> {
            long expiryTime = calculateExpiryTime(policy);
            UserItemState state = new UserItemState(policy, expiryTime);
            
            FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/")
                    .getReference("privateMessageUserState")
                    .child(chatId)
                    .child(messageId)
                    .child(uid)
                    .setValue(state);
        });
    }

    /**
     * Specifically save a family post to memories (updates per-user state).
     */
    public static void saveFamilyPostToMemories(String familyId, String postId, String userId) {
        FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("familyPostUserState")
                .child(familyId)
                .child(postId)
                .child(userId)
                .child("isSaved")
                .setValue(true);
    }

    /**
     * Specifically save a private message to memories (updates per-user state).
     */
    public static void savePrivateMessageToMemories(String roomId, String messageId, String userId) {
        FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("privateMessageUserState")
                .child(roomId)
                .child(messageId)
                .child(userId)
                .child("isSaved")
                .setValue(true);
    }

    /**
     * Save/Protect an item from auto-deletion and add to Memories/Albums.
     */
    public static void saveItemToMemories(Context context, String uid, String chatType, String chatId, String itemId, String itemType, String mediaUrl, String publicId) {
        // 1. Update user state to mark as saved
        String statePath = (chatType.equals("family") ? "familyPostUserState" : "privateMessageUserState");
        DatabaseReference stateRef = FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference(statePath)
                .child(chatId)
                .child(itemId)
                .child(uid);

        Map<String, Object> updates = new HashMap<>();
        updates.put("isSaved", true);
        updates.put("isHiddenForUser", false);
        updates.put("savedAt", System.currentTimeMillis());

        stateRef.updateChildren(updates).addOnSuccessListener(aVoid -> {
            // 2. Based on media type, add to savedMedia (Albums) or savedMemories
            if (itemType.equals("photo") || itemType.equals("image") || itemType.equals("video")) {
                saveToAlbums(uid, chatType, chatId, itemId, itemType, mediaUrl, publicId);
            } else {
                saveToSavedMemories(uid, chatType, chatId, itemId);
            }
            Toast.makeText(context, "Saved to memories", Toast.LENGTH_SHORT).show();
        }).addOnFailureListener(e -> {
            Toast.makeText(context, "Failed to save item", Toast.LENGTH_SHORT).show();
        });
    }

    private static void saveToAlbums(String uid, String chatType, String chatId, String itemId, String mediaType, String mediaUrl, String publicId) {
        DatabaseReference albumRef = FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("users")
                .child(uid)
                .child("savedMedia")
                .child(itemId);

        Map<String, Object> media = new HashMap<>();
        media.put("sourceType", chatType + (chatType.equals("family") ? "Post" : "Message"));
        media.put("chatId", chatId);
        media.put("itemId", itemId);
        media.put("mediaType", mediaType);
        media.put("mediaUrl", mediaUrl);
        media.put("publicId", publicId);
        media.put("savedAt", System.currentTimeMillis());

        albumRef.setValue(media);
    }

    private static void saveToSavedMemories(String uid, String chatType, String chatId, String itemId) {
        DatabaseReference memoryRef = FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("users")
                .child(uid)
                .child("savedMemories")
                .child(itemId);

        Map<String, Object> memory = new HashMap<>();
        memory.put("sourceType", chatType + (chatType.equals("family") ? "Post" : "Message"));
        memory.put("chatId", chatId);
        memory.put("itemId", itemId);
        memory.put("savedAt", System.currentTimeMillis());

        memoryRef.setValue(memory);
    }
}
