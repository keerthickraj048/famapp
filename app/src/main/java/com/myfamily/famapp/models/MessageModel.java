package com.myfamily.famapp.models;

import com.myfamily.famapp.utils.ExpiryUtils;
import com.google.firebase.database.Exclude;

/**
 * Model class for Message data from Firebase Realtime Database
 */
public class MessageModel {
    private String senderId;
    private String receiverId;
    private String text;
    private long timestamp;
    private String messageType;
    
    // Media fields for Cloudinary uploads
    private String mediaUrl;
    private String publicId;
    private Long fileSizeBytes;
    private String fileName;
    private String thumbnailUrl;
    private String storageProvider; // "cloudinary" or "supabase"
    private String filePath; // For Supabase video storage path
    private String mimeType;
    private boolean expired;
    private boolean videoMessage;
    private boolean audioMessage;
    private boolean imageMessage;
    
    // Expiry fields
    private String deleteOption;
    private long expiryTime;
    private String messageId;
    private boolean isSaved;
    private java.util.List<String> deletedForUsers;

    // Empty constructor for Firebase
    public MessageModel() {
        this.deleteOption = ExpiryUtils.DEFAULT_PRIVATE_CHAT_DELETE_OPTION;
        this.expiryTime = ExpiryUtils.computeExpiryTime(this.deleteOption, System.currentTimeMillis());
    }

    // Full constructor
    public MessageModel(String senderId, String receiverId, String text, long timestamp, String messageType) {
        this.senderId = senderId;
        this.receiverId = receiverId;
        this.text = text;
        this.timestamp = timestamp;
        this.messageType = messageType;
        this.deleteOption = ExpiryUtils.DEFAULT_PRIVATE_CHAT_DELETE_OPTION;
        this.expiryTime = ExpiryUtils.computeExpiryTime(this.deleteOption, timestamp);
    }
    
    // Full constructor with media support
    public MessageModel(String senderId, String receiverId, String text, long timestamp, String messageType, 
                       String mediaUrl, String publicId, Long fileSizeBytes, String fileName, String thumbnailUrl,
                       String storageProvider, String filePath, String mimeType) {
        this(senderId, receiverId, text, timestamp, messageType);
        this.mediaUrl = mediaUrl;
        this.publicId = publicId;
        this.fileSizeBytes = fileSizeBytes;
        this.fileName = fileName;
        this.thumbnailUrl = thumbnailUrl;
        this.storageProvider = storageProvider;
        this.filePath = filePath;
        this.mimeType = mimeType;
    }
    
    // Full constructor with delete option
    public MessageModel(String senderId, String receiverId, String text, long timestamp, String messageType, String deleteOption) {
        this(senderId, receiverId, text, timestamp, messageType);
        this.deleteOption = deleteOption != null ? deleteOption : ExpiryUtils.DEFAULT_PRIVATE_CHAT_DELETE_OPTION;
        this.expiryTime = ExpiryUtils.computeExpiryTime(this.deleteOption, timestamp);
    }

    // Getters and Setters
    public String getSenderId() {
        return senderId;
    }

    public void setSenderId(String senderId) {
        this.senderId = senderId;
    }

    public String getReceiverId() {
        return receiverId;
    }

    public void setReceiverId(String receiverId) {
        this.receiverId = receiverId;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public String getMessageType() {
        return messageType;
    }

    public void setMessageType(String messageType) {
        this.messageType = messageType;
    }
    
    // Expiry field getters and setters
    public String getDeleteOption() {
        return deleteOption;
    }
    
    public void setDeleteOption(String deleteOption) {
        this.deleteOption = deleteOption;
    }
    
    public void setExpiryTime(long expiryTime) {
        this.expiryTime = expiryTime;
    }

    public void setMimeType(String mimeType) {
        this.mimeType = mimeType;
    }

    public boolean getExpired() {
        return expired;
    }

    public void setExpired(boolean expired) {
        this.expired = expired;
    }

    public String getMessageId() {
        return messageId;
    }

    public void setMessageId(String messageId) {
        this.messageId = messageId;
    }

    public boolean isSaved() {
        return isSaved;
    }

    public void setSaved(boolean saved) {
        isSaved = saved;
    }

    public java.util.List<String> getDeletedForUsers() {
        return deletedForUsers;
    }

    public void setDeletedForUsers(java.util.List<String> deletedForUsers) {
        this.deletedForUsers = deletedForUsers;
    }

    public boolean isDeletedByUser(String userId) {
        return deletedForUsers != null && deletedForUsers.contains(userId);
    }

    public boolean getVideoMessage() {
        return videoMessage;
    }

    public void setVideoMessage(boolean videoMessage) {
        this.videoMessage = videoMessage;
    }

    public boolean getAudioMessage() {
        return audioMessage;
    }

    public void setAudioMessage(boolean audioMessage) {
        this.audioMessage = audioMessage;
    }

    public boolean getImageMessage() {
        return imageMessage;
    }

    public void setImageMessage(boolean imageMessage) {
        this.imageMessage = imageMessage;
    }

    // Helper method to check if message is from current user
    public boolean isFromCurrentUser(String currentUserId) {
        return senderId != null && senderId.equals(currentUserId);
    }
    
    // Media field getters and setters
    public String getMediaUrl() {
        return mediaUrl;
    }
    
    public void setMediaUrl(String mediaUrl) {
        this.mediaUrl = mediaUrl;
    }
    
    public String getPublicId() {
        return publicId;
    }
    
    public void setPublicId(String publicId) {
        this.publicId = publicId;
    }
    
    public Long getFileSizeBytes() {
        return fileSizeBytes;
    }
    
    public void setFileSizeBytes(Long fileSizeBytes) {
        this.fileSizeBytes = fileSizeBytes;
    }
    
    public String getFileName() {
        return fileName;
    }
    
    public void setFileName(String fileName) {
        this.fileName = fileName;
    }
    
    public String getThumbnailUrl() {
        return thumbnailUrl;
    }
    
    public void setThumbnailUrl(String thumbnailUrl) {
        this.thumbnailUrl = thumbnailUrl;
    }

    public String getStorageProvider() {
        return storageProvider;
    }

    public void setStorageProvider(String storageProvider) {
        this.storageProvider = storageProvider;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public String getMimeType() {
        return mimeType;
    }
    
    /**
     * Check if this message has media content
     * @return true if message has media, false otherwise
     */
    public boolean hasMedia() {
        return mediaUrl != null && !mediaUrl.isEmpty();
    }
    
    /**
     * Check if this message is a video message (legacy/calculated)
     */
    @Exclude
    public boolean isVideoMessage() {
        return "video".equals(messageType) || videoMessage;
    }
    
    /**
     * Check if this message is an image message (legacy/calculated)
     */
    @Exclude
    public boolean isImageMessage() {
        return "image".equals(messageType) || imageMessage;
    }
    
    /**
     * Check if this message is an audio message (legacy/calculated)
     */
    @Exclude
    public boolean isAudioMessage() {
        return "audio".equals(messageType) || "voice".equals(messageType) || audioMessage;
    }
    
    /**
     * Check if this message is expired (legacy/calculated)
     */
    @Exclude
    public boolean isExpired() {
        return ExpiryUtils.isExpired(expiryTime) || expired;
    }
}
