package com.myfamily.famapp.models;

import com.myfamily.famapp.utils.ExpiryUtils;

/**
 * Model class for Family Group Chat messages
 */
public class GroupMessageModel {

    private String messageId;
    private String senderId;
    private String senderName;
    private String message;
    private long timestamp;
    private String type;
    private String mediaUrl;
    private String storageProvider;
    private String publicId;
    private Long fileSizeBytes;
    private String fileName;
    private String filePath;
    private String mimeType;
    
    // Expiry fields
    private String deleteOption;
    private long expiryTime;
    private java.util.List<String> deletedForUsers;

    /**
     * Empty constructor required for Firebase
     */
    public GroupMessageModel() {
        this.deleteOption = ExpiryUtils.DEFAULT_GROUP_CHAT_DELETE_OPTION;
        this.expiryTime = ExpiryUtils.computeExpiryTime(this.deleteOption, System.currentTimeMillis());
    }

    /**
     * Full constructor
     */
    public GroupMessageModel(String messageId, String senderId, String senderName, String message, long timestamp, String type) {
        this.messageId = messageId;
        this.senderId = senderId;
        this.senderName = senderName;
        this.message = message;
        this.timestamp = timestamp;
        this.type = type;
        this.deleteOption = ExpiryUtils.DEFAULT_GROUP_CHAT_DELETE_OPTION;
        this.expiryTime = ExpiryUtils.computeExpiryTime(this.deleteOption, timestamp);
    }
    
    /**
     * Full constructor with delete option
     */
    public GroupMessageModel(String messageId, String senderId, String senderName, String message, long timestamp, String type, String deleteOption) {
        this(messageId, senderId, senderName, message, timestamp, type);
        this.deleteOption = deleteOption != null ? deleteOption : ExpiryUtils.DEFAULT_GROUP_CHAT_DELETE_OPTION;
        this.expiryTime = ExpiryUtils.computeExpiryTime(this.deleteOption, timestamp);
    }

    /**
     * Getters and Setters
     */
    public String getMessageId() {
        return messageId;
    }

    public String getMediaUrl() {
        return mediaUrl;
    }

    public void setMediaUrl(String mediaUrl) {
        this.mediaUrl = mediaUrl;
    }

    public String getStorageProvider() {
        return storageProvider;
    }

    public void setStorageProvider(String storageProvider) {
        this.storageProvider = storageProvider;
    }

    public String getPublicId() {
        return publicId;
    }

    public void setPublicId(String publicId) {
        this.publicId = publicId;
    }

    public void setMessageId(String messageId) {
        this.messageId = messageId;
    }

    public String getSenderId() {
        return senderId;
    }

    public void setSenderId(String senderId) {
        this.senderId = senderId;
    }

    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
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

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public String getMimeType() {
        return mimeType;
    }

    public void setMimeType(String mimeType) {
        this.mimeType = mimeType;
    }

    // Expiry field getters and setters
    public String getDeleteOption() {
        return deleteOption;
    }
    
    public void setDeleteOption(String deleteOption) {
        this.deleteOption = deleteOption;
    }
    
    public long getExpiryTime() {
        return expiryTime;
    }
    
    public void setExpiryTime(long expiryTime) {
        this.expiryTime = expiryTime;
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
    
    /**
     * Check if this message is expired
     * @return true if expired, false otherwise
     */
    public boolean isExpired() {
        return ExpiryUtils.isExpired(expiryTime);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        GroupMessageModel that = (GroupMessageModel) o;
        return messageId != null ? messageId.equals(that.messageId) : that.messageId == null;
    }

    @Override
    public int hashCode() {
        return messageId != null ? messageId.hashCode() : 0;
    }
}
