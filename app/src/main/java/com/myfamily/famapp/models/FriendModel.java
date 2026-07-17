package com.myfamily.famapp.models;

/**
 * Model for an accepted friend in Firebase
 * Path: /friends/{uid}/{friendUid}
 */
public class FriendModel {
    private String friendUid;
    private String friendName;
    private String friendEmail;
    private String friendPhone;
    private String profileImage;
    private String status; // "accepted"
    private long createdAt;

    public FriendModel() {
    }

    public FriendModel(String friendUid, String friendName, String friendEmail, String friendPhone, String profileImage, String status, long createdAt) {
        this.friendUid = friendUid;
        this.friendName = friendName;
        this.friendEmail = friendEmail;
        this.friendPhone = friendPhone;
        this.profileImage = profileImage;
        this.status = status;
        this.createdAt = createdAt;
    }

    public String getFriendUid() {
        return friendUid;
    }

    public void setFriendUid(String friendUid) {
        this.friendUid = friendUid;
    }

    public String getFriendName() {
        return friendName;
    }

    public void setFriendName(String friendName) {
        this.friendName = friendName;
    }

    public String getFriendEmail() {
        return friendEmail;
    }

    public void setFriendEmail(String friendEmail) {
        this.friendEmail = friendEmail;
    }

    public String getFriendPhone() {
        return friendPhone;
    }

    public void setFriendPhone(String friendPhone) {
        this.friendPhone = friendPhone;
    }

    public String getProfileImage() {
        return profileImage;
    }

    public void setProfileImage(String profileImage) {
        this.profileImage = profileImage;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }
}
