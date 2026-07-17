package com.myfamily.famapp.models;

import com.google.firebase.database.ServerValue;
import com.myfamily.famapp.utils.ExpiryUtils;

import java.util.HashMap;
import java.util.Map;

/**
 * Model for Family Posts / Important Messages
 */
public class FamilyPostModel {
    
    private String postId;
    private String familyId;
    private String authorId;
    private String authorName;
    private String text;
    private String type;
    private String mediaUrl;
    private String mediaThumbnailUrl;
    private String publicId;
    private String resourceType;
    private boolean isImportant;
    private long createdAt;
    private long likeCount;
    private long saveCount;
    private long commentCount;
    private java.util.List<FamilyPostCommentModel> commentsList;
    private String storageProvider; // "cloudinary" or "supabase"
    
    // Expiry fields
    private String deleteOption;
    private long expiryTime;
    private java.util.List<String> deletedForUsers;
    
    // UI state fields (not stored in Firebase)
    private boolean isLikedByCurrentUser;
    private boolean isSavedByCurrentUser;
    private boolean isSavedByAnyUser; // For protection logic
    private transient boolean isProcessingLike;
    private transient boolean isProcessingSave;
    
    public FamilyPostModel() {
        // Default constructor for Firebase
        this.type = "text";
        this.isImportant = true;
        this.likeCount = 0;
        this.saveCount = 0;
        this.commentCount = 0;
        this.commentsList = new java.util.ArrayList<>();
        this.createdAt = System.currentTimeMillis();
        this.deleteOption = ExpiryUtils.DEFAULT_FAMILY_POST_DELETE_OPTION;
        this.expiryTime = ExpiryUtils.computeExpiryTime(this.deleteOption, this.createdAt);
    }
    
    public FamilyPostModel(String postId, String familyId, String authorId, String authorName, String text, String type, String mediaUrl, String mediaThumbnailUrl, String publicId, String resourceType, String storageProvider, boolean isImportant, long createdAt, long likeCount, long saveCount, long commentCount, java.util.List<FamilyPostCommentModel> commentsList, String deleteOption, long expiryTime, boolean isLikedByCurrentUser, boolean isSavedByCurrentUser) {
        this();
        this.postId = postId;
        this.familyId = familyId;
        this.authorId = authorId;
        this.authorName = authorName;
        this.text = text;
        this.type = type;
        this.mediaUrl = mediaUrl;
        this.mediaThumbnailUrl = mediaThumbnailUrl;
        this.publicId = publicId;
        this.resourceType = resourceType;
        this.storageProvider = storageProvider;
        this.isImportant = isImportant;
        this.createdAt = createdAt;
        this.likeCount = likeCount;
        this.saveCount = saveCount;
        this.commentCount = commentCount;
        this.commentsList = commentsList;
        this.deleteOption = deleteOption;
        this.expiryTime = expiryTime;
        this.isLikedByCurrentUser = isLikedByCurrentUser;
        this.isSavedByCurrentUser = isSavedByCurrentUser;
    }
    
    public FamilyPostModel(String postId, String familyId, String authorId, String authorName, String text, String deleteOption) {
        this(); // Call default constructor
        this.postId = postId;
        this.familyId = familyId;
        this.authorId = authorId;
        this.authorName = authorName;
        this.text = text;
        this.deleteOption = deleteOption != null ? deleteOption : ExpiryUtils.DEFAULT_FAMILY_POST_DELETE_OPTION;
        this.expiryTime = ExpiryUtils.computeExpiryTime(this.deleteOption, this.createdAt);
    }
    
    // Getters
    public String getPostId() {
        return postId;
    }
    
    public String getFamilyId() {
        return familyId;
    }
    
    public String getAuthorId() {
        return authorId;
    }
    
    public String getAuthorName() {
        return authorName;
    }
    
    public String getText() {
        return text;
    }
    
    public String getType() {
        return type;
    }
    
    public String getMediaUrl() {
        return mediaUrl;
    }
    
    public void setMediaUrl(String mediaUrl) {
        this.mediaUrl = mediaUrl;
    }
    
    public String getMediaThumbnailUrl() {
        return mediaThumbnailUrl;
    }
    
    public void setMediaThumbnailUrl(String mediaThumbnailUrl) {
        this.mediaThumbnailUrl = mediaThumbnailUrl;
    }
    
    public String getPublicId() {
        return publicId;
    }

    public void setPublicId(String publicId) {
        this.publicId = publicId;
    }

    public String getResourceType() {
        return resourceType;
    }

    public void setResourceType(String resourceType) {
        this.resourceType = resourceType;
    }

    public String getStorageProvider() {
        return storageProvider;
    }

    public void setStorageProvider(String storageProvider) {
        this.storageProvider = storageProvider;
    }

    public boolean isImportant() {
        return isImportant;
    }
    
    public long getCreatedAt() {
        return createdAt;
    }
    
    public long getLikeCount() {
        return likeCount;
    }
    
    public long getSaveCount() {
        return saveCount;
    }
    
    public boolean isLikedByCurrentUser() {
        return isLikedByCurrentUser;
    }
    
    public boolean isSavedByCurrentUser() {
        return isSavedByCurrentUser;
    }
    
    // Setters
    public void setPostId(String postId) {
        this.postId = postId;
    }
    
    public void setFamilyId(String familyId) {
        this.familyId = familyId;
    }
    
    public void setAuthorId(String authorId) {
        this.authorId = authorId;
    }
    
    public void setAuthorName(String authorName) {
        this.authorName = authorName;
    }
    
    public void setText(String text) {
        this.text = text;
    }
    
    public void setType(String type) {
        this.type = type;
    }
    
    public void setImportant(boolean important) {
        isImportant = important;
    }
    
    public void setIsImportant(boolean important) {
        isImportant = important;
    }
    
    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }
    
    public void setLikeCount(long likeCount) {
        this.likeCount = likeCount;
    }
    
    public void setSaveCount(long saveCount) {
        this.saveCount = saveCount;
    }
    
    public long getCommentCount() {
        return commentCount;
    }
    
    public void setCommentCount(long commentCount) {
        this.commentCount = commentCount;
    }
    
    public java.util.List<FamilyPostCommentModel> getCommentsList() {
        return commentsList;
    }
    
    public void setCommentsList(java.util.List<FamilyPostCommentModel> commentsList) {
        this.commentsList = commentsList;
    }
    
    public void setLikedByCurrentUser(boolean likedByCurrentUser) {
        isLikedByCurrentUser = likedByCurrentUser;
    }
    
    public void setSavedByCurrentUser(boolean savedByCurrentUser) {
        isSavedByCurrentUser = savedByCurrentUser;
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
    
    public boolean isSavedByAnyUser() {
        return isSavedByAnyUser;
    }
    
    public void setSavedByAnyUser(boolean savedByAnyUser) {
        isSavedByAnyUser = savedByAnyUser;
    }
    
    public boolean isProcessingLike() {
        return isProcessingLike;
    }

    public void setProcessingLike(boolean processingLike) {
        isProcessingLike = processingLike;
    }

    public boolean isProcessingSave() {
        return isProcessingSave;
    }

    public void setProcessingSave(boolean processingSave) {
        isProcessingSave = processingSave;
    }
    
    /**
     * Check if this post is expired
     * @return true if expired, false otherwise
     */
    public boolean isExpired() {
        return ExpiryUtils.isExpired(expiryTime);
    }
    
    /**
     * Check if this post is protected from deletion
     * @return true if protected, false otherwise
     */
    public boolean isProtected() {
        return ExpiryUtils.isFamilyPostProtected(isExpired(), isSavedByAnyUser);
    }
    
    /**
     * Get map representation for Firebase
     */
    public Map<String, Object> toMap() {
        Map<String, Object> postMap = new HashMap<>();
        postMap.put("postId", postId);
        postMap.put("familyId", familyId);
        postMap.put("authorId", authorId);
        postMap.put("authorName", authorName);
        postMap.put("text", text);
        postMap.put("type", type);
        postMap.put("mediaUrl", mediaUrl);
        postMap.put("mediaThumbnailUrl", mediaThumbnailUrl);
        postMap.put("publicId", publicId);
        postMap.put("resourceType", resourceType);
        postMap.put("storageProvider", storageProvider);
        postMap.put("isImportant", isImportant);
        postMap.put("likeCount", likeCount);
        postMap.put("saveCount", saveCount);
        postMap.put("commentCount", commentCount);
        postMap.put("createdAt", createdAt);
        postMap.put("deleteOption", deleteOption);
        postMap.put("expiryTime", expiryTime);
        postMap.put("deletedForUsers", deletedForUsers);
        return postMap;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        FamilyPostModel that = (FamilyPostModel) o;
        if (postId != null ? !postId.equals(that.postId) : that.postId != null) return false;
        if (likeCount != that.likeCount) return false;
        if (saveCount != that.saveCount) return false;
        if (commentCount != that.commentCount) return false;
        if (isLikedByCurrentUser != that.isLikedByCurrentUser) return false;
        if (isSavedByCurrentUser != that.isSavedByCurrentUser) return false;
        if (isSavedByAnyUser != that.isSavedByAnyUser) return false;
        if (isProcessingLike != that.isProcessingLike) return false;
        if (isProcessingSave != that.isProcessingSave) return false;
        if (isImportant != that.isImportant) return false;
        if (text != null ? !text.equals(that.text) : that.text != null) return false;
        if (mediaUrl != null ? !mediaUrl.equals(that.mediaUrl) : that.mediaUrl != null) return false;
        return true;
    }

    @Override
    public int hashCode() {
        int result = postId != null ? postId.hashCode() : 0;
        result = 31 * result + (int) (likeCount ^ (likeCount >>> 32));
        result = 31 * result + (int) (saveCount ^ (saveCount >>> 32));
        result = 31 * result + (int) (commentCount ^ (commentCount >>> 32));
        result = 31 * result + (isLikedByCurrentUser ? 1 : 0);
        result = 31 * result + (isSavedByCurrentUser ? 1 : 0);
        result = 31 * result + (isSavedByAnyUser ? 1 : 0);
        result = 31 * result + (isProcessingLike ? 1 : 0);
        result = 31 * result + (isProcessingSave ? 1 : 0);
        result = 31 * result + (isImportant ? 1 : 0);
        return result;
    }
}
