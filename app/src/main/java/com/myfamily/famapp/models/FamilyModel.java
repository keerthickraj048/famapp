package com.myfamily.famapp.models;

/**
 * Model class for Family data
 */
public class FamilyModel {

    private String familyId;
    private String familyName;
    private String inviteCode;
    private String createdBy;
    private String familyImage;
    private String familyAbout;
    private long createdAt;

    /**
     * Empty constructor required for Firebase
     */
    public FamilyModel() {
    }

    /**
     * Full constructor
     */
    public FamilyModel(String familyId, String familyName, String inviteCode, String createdBy, String familyImage, String familyAbout, long createdAt) {
        this.familyId = familyId;
        this.familyName = familyName;
        this.inviteCode = inviteCode;
        this.createdBy = createdBy;
        this.familyImage = familyImage;
        this.familyAbout = familyAbout;
        this.createdAt = createdAt;
    }

    // Getters and Setters
    public String getFamilyId() {
        return familyId;
    }

    public void setFamilyId(String familyId) {
        this.familyId = familyId;
    }

    public String getFamilyName() {
        return familyName;
    }

    public void setFamilyName(String familyName) {
        this.familyName = familyName;
    }

    public String getInviteCode() {
        return inviteCode;
    }

    public void setInviteCode(String inviteCode) {
        this.inviteCode = inviteCode;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public String getFamilyImage() {
        return familyImage;
    }

    public void setFamilyImage(String familyImage) {
        this.familyImage = familyImage;
    }

    public String getFamilyAbout() {
        return familyAbout;
    }

    public void setFamilyAbout(String familyAbout) {
        this.familyAbout = familyAbout;
    }
}
