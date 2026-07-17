package com.myfamily.famapp.models;

/**
 * Unified model for chat list items (both private and group chats)
 */
public class UnifiedChatItem {

    public static final int TYPE_PRIVATE = 1;
    public static final int TYPE_GROUP = 2;

    // Common fields
    private String id;
    private int type; // TYPE_PRIVATE or TYPE_GROUP
    private String title;
    private String lastMessage;
    private long timestamp;
    private int unreadCount;
    private String avatarText;
    private String profileImageUrl;

    // Private chat specific
    private String otherUserId;
    private String otherUserEmail;

    // Group chat specific
    private String familyId;
    private String familyCode;
    private String role;

    /**
     * Constructor for private chat
     */
    public UnifiedChatItem(String id, String title, String lastMessage, long timestamp, 
                        String otherUserId, String otherUserEmail) {
        this.id = id;
        this.type = TYPE_PRIVATE;
        this.title = title;
        this.lastMessage = lastMessage;
        this.timestamp = timestamp;
        this.otherUserId = otherUserId;
        this.otherUserEmail = otherUserEmail;
        this.unreadCount = 0; // Default, can be updated later
        this.avatarText = title != null && !title.isEmpty() ? String.valueOf(title.charAt(0)).toUpperCase() : "?";
    }

    /**
     * Constructor for group chat
     */
    public UnifiedChatItem(String id, String title, String lastMessage, long timestamp,
                       String familyId, String familyCode, String role) {
        this.id = id;
        this.type = TYPE_GROUP;
        this.title = title;
        this.lastMessage = lastMessage;
        this.timestamp = timestamp;
        this.familyId = familyId;
        this.familyCode = familyCode;
        this.role = role;
        this.unreadCount = 0; // Default, can be updated later
        this.avatarText = title != null && !title.isEmpty() ? String.valueOf(title.charAt(0)).toUpperCase() : "?";
    }

    // Empty constructor for Firebase
    public UnifiedChatItem() {
    }

    // Getters and Setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public int getType() {
        return type;
    }

    public void setType(int type) {
        this.type = type;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getLastMessage() {
        return lastMessage;
    }

    public void setLastMessage(String lastMessage) {
        this.lastMessage = lastMessage;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public long getTimestampLong() {
        return timestamp; // Helper method to avoid confusion
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public int getUnreadCount() {
        return unreadCount;
    }

    public void setUnreadCount(int unreadCount) {
        this.unreadCount = unreadCount;
    }

    public String getAvatarText() {
        return avatarText;
    }

    public void setAvatarText(String avatarText) {
        this.avatarText = avatarText;
    }

    public String getOtherUserId() {
        return otherUserId;
    }

    public void setOtherUserId(String otherUserId) {
        this.otherUserId = otherUserId;
    }

    public String getOtherUserEmail() {
        return otherUserEmail;
    }

    public void setOtherUserEmail(String otherUserEmail) {
        this.otherUserEmail = otherUserEmail;
    }

    public String getProfileImageUrl() {
        return profileImageUrl;
    }

    public void setProfileImageUrl(String profileImageUrl) {
        this.profileImageUrl = profileImageUrl;
    }

    public String getFamilyId() {
        return familyId;
    }

    public String getChatId() {
        return familyId != null ? familyId : id;
    }

    public void setFamilyId(String familyId) {
        this.familyId = familyId;
    }

    public String getFamilyCode() {
        return familyCode;
    }

    public void setFamilyCode(String familyCode) {
        this.familyCode = familyCode;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    /**
     * Check if this is a private chat
     */
    public boolean isPrivateChat() {
        return type == TYPE_PRIVATE;
    }

    /**
     * Check if this is a group chat
     */
    public boolean isGroupChat() {
        return type == TYPE_GROUP;
    }
}
