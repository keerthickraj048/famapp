package com.myfamily.famapp.models;

import java.util.Map;
import java.util.HashMap;

/**
 * Model for Family Post Comments
 */
public class FamilyPostCommentModel {
    
    private String commentId;
    private String postId;
    private String authorId;
    private String authorName;
    private String text;
    private long createdAt;
    private long likeCount;
    
    // UI state fields (not stored in Firebase)
    private boolean isLikedByCurrentUser;
    
    public FamilyPostCommentModel() {
        // Default constructor for Firebase
        this.likeCount = 0;
        this.createdAt = System.currentTimeMillis();
    }
    
    public FamilyPostCommentModel(String commentId, String postId, String authorId, String authorName, String text, long createdAt, long likeCount, boolean isLikedByCurrentUser) {
        this();
        this.commentId = commentId;
        this.postId = postId;
        this.authorId = authorId;
        this.authorName = authorName;
        this.text = text;
        this.createdAt = createdAt;
        this.likeCount = likeCount;
        this.isLikedByCurrentUser = isLikedByCurrentUser;
    }
    
    // Getters
    public String getCommentId() {
        return commentId;
    }
    
    public String getPostId() {
        return postId;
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
    
    public long getCreatedAt() {
        return createdAt;
    }
    
    public long getLikeCount() {
        return likeCount;
    }
    
    public boolean isLikedByCurrentUser() {
        return isLikedByCurrentUser;
    }
    
    // Setters
    public void setCommentId(String commentId) {
        this.commentId = commentId;
    }
    
    public void setPostId(String postId) {
        this.postId = postId;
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
    
    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }
    
    public void setLikeCount(long likeCount) {
        this.likeCount = likeCount;
    }
    
    public void setLikedByCurrentUser(boolean likedByCurrentUser) {
        isLikedByCurrentUser = likedByCurrentUser;
    }
    
    /**
     * Get map representation for Firebase
     */
    public Map<String, Object> toMap() {
        Map<String, Object> commentMap = new HashMap<>();
        commentMap.put("commentId", commentId);
        commentMap.put("postId", postId);
        commentMap.put("authorId", authorId);
        commentMap.put("authorName", authorName);
        commentMap.put("text", text);
        commentMap.put("createdAt", createdAt);
        commentMap.put("likeCount", likeCount);
        return commentMap;
    }
}
