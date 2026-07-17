package com.myfamily.famapp.models;

/**
 * Model class for Family Member data
 */
public class FamilyMemberModel {

    private String uid;
    private String fullName;
    private String email;
    private String role;
    private long joinedAt;

    /**
     * Empty constructor required for Firebase
     */
    public FamilyMemberModel() {
    }

    /**
     * Full constructor
     */
    public FamilyMemberModel(String uid, String fullName, String email, String role, long joinedAt) {
        this.uid = uid;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.joinedAt = joinedAt;
    }

    // Getters and Setters
    public String getUid() {
        return uid;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public long getJoinedAt() {
        return joinedAt;
    }

    public void setJoinedAt(long joinedAt) {
        this.joinedAt = joinedAt;
    }
}
