package com.myfamily.famapp.models;

import java.util.HashMap;
import java.util.Map;

/**
 * Model class for per-user state of a message or family post.
 * Controls personal visibility and protection from auto-deletion.
 */
public class UserItemState {
    private String deletePolicy;
    private long personalExpiryTime;
    private boolean isSaved;
    private boolean isHiddenForUser;
    private long savedAt;

    private String itemId;
    private String chatId;
    private String chatType;

    public UserItemState() {
        // Default constructor for Firebase
    }

    public UserItemState(String deletePolicy, long personalExpiryTime) {
        this.deletePolicy = deletePolicy;
        this.personalExpiryTime = personalExpiryTime;
        this.isSaved = false;
        this.isHiddenForUser = false;
        this.savedAt = 0;
    }

    // Getters and Setters
    public String getDeletePolicy() {
        return deletePolicy;
    }

    public void setDeletePolicy(String deletePolicy) {
        this.deletePolicy = deletePolicy;
    }

    public long getPersonalExpiryTime() {
        return personalExpiryTime;
    }

    public void setPersonalExpiryTime(long personalExpiryTime) {
        this.personalExpiryTime = personalExpiryTime;
    }

    public boolean isSaved() {
        return isSaved;
    }

    public void setSaved(boolean saved) {
        isSaved = saved;
    }

    public boolean isHiddenForUser() {
        return isHiddenForUser;
    }

    public void setHiddenForUser(boolean hiddenForUser) {
        isHiddenForUser = hiddenForUser;
    }

    public long getSavedAt() {
        return savedAt;
    }

    public void setSavedAt(long savedAt) {
        this.savedAt = savedAt;
    }

    public String getItemId() {
        return itemId;
    }

    public void setItemId(String itemId) {
        this.itemId = itemId;
    }

    public String getChatId() {
        return chatId;
    }

    public void setChatId(String chatId) {
        this.chatId = chatId;
    }

    public String getChatType() {
        return chatType;
    }

    public void setChatType(String chatType) {
        this.chatType = chatType;
    }

    /**
     * Convert to Map for Firebase updates
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("deletePolicy", deletePolicy);
        map.put("personalExpiryTime", personalExpiryTime);
        map.put("isSaved", isSaved);
        map.put("isHiddenForUser", isHiddenForUser);
        map.put("savedAt", savedAt);
        return map;
    }
}
