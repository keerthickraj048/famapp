package com.myfamily.famapp.models;

/**
 * Model for friend requests in Firebase
 * Path: /friend_requests/{receiverUid}/{senderUid}
 */
public class FriendRequestModel {
    private String senderUid;
    private String receiverUid;
    private String senderName;
    private String senderEmail;
    private String senderPhone;
    private String status; // "pending", "accepted", "rejected"
    private long createdAt;

    public FriendRequestModel() {
    }

    public FriendRequestModel(String senderUid, String receiverUid, String senderName, String senderEmail, String senderPhone, String status, long createdAt) {
        this.senderUid = senderUid;
        this.receiverUid = receiverUid;
        this.senderName = senderName;
        this.senderEmail = senderEmail;
        this.senderPhone = senderPhone;
        this.status = status;
        this.createdAt = createdAt;
    }

    public String getSenderUid() {
        return senderUid;
    }

    public void setSenderUid(String senderUid) {
        this.senderUid = senderUid;
    }

    public String getReceiverUid() {
        return receiverUid;
    }

    public void setReceiverUid(String receiverUid) {
        this.receiverUid = receiverUid;
    }

    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public String getSenderEmail() {
        return senderEmail;
    }

    public void setSenderEmail(String senderEmail) {
        this.senderEmail = senderEmail;
    }

    public String getSenderPhone() {
        return senderPhone;
    }

    public void setSenderPhone(String senderPhone) {
        this.senderPhone = senderPhone;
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
