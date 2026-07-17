package com.myfamily.famapp.models;

/**
 * Model class for User data from Firebase Realtime Database
 */
public class UserModel {
    private String uid;
    private String fullName;
    private String email;
    private String emailLowercase;
    private long createdAt;
    private long updatedAt;
    private String familyId;
    private String role;
    private String about;
    private String profileImage;
    
    // New fields for REDESIGNED registration flow
    private String country;
    private String countryCode;
    private String phoneNumber;
    private String phoneNumberNormalized;
    private boolean phoneVerified;
    private boolean emailVerified;
    private String accountStatus; // "ACTIVE", "INACTIVE", "DISABLED"
    private String authProvider;  // "PHONE", "EMAIL_PASSWORD"
    private String password;      // Stored as part of profile per user request

    // Empty constructor for Firebase
    public UserModel() {
    }

    // Full constructor
    public UserModel(String uid, String fullName, String email, long createdAt, String familyId, String role, String about) {
        this.uid = uid;
        this.fullName = fullName;
        this.email = email;
        this.emailLowercase = email != null ? email.toLowerCase() : "";
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
        this.familyId = familyId;
        this.role = role;
        this.about = about;
        this.phoneVerified = false;
        this.emailVerified = false;
        this.accountStatus = "ACTIVE";
        this.authProvider = "EMAIL_PASSWORD";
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
        this.emailLowercase = email != null ? email.toLowerCase() : "";
    }

    public String getEmailLowercase() {
        return emailLowercase;
    }

    public void setEmailLowercase(String emailLowercase) {
        this.emailLowercase = emailLowercase;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getFamilyId() {
        return familyId;
    }

    public void setFamilyId(String familyId) {
        this.familyId = familyId;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getAbout() {
        return about;
    }

    public void setAbout(String about) {
        this.about = about;
    }

    public String getProfileImage() {
        return profileImage;
    }

    public void setProfileImage(String profileImage) {
        this.profileImage = profileImage;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public String getCountryCode() {
        return countryCode;
    }

    public void setCountryCode(String countryCode) {
        this.countryCode = countryCode;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getPhoneNumberNormalized() {
        return phoneNumberNormalized;
    }

    public void setPhoneNumberNormalized(String phoneNumberNormalized) {
        this.phoneNumberNormalized = phoneNumberNormalized;
    }

    public boolean isPhoneVerified() {
        return phoneVerified;
    }

    public void setPhoneVerified(boolean phoneVerified) {
        this.phoneVerified = phoneVerified;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public void setEmailVerified(boolean emailVerified) {
        this.emailVerified = emailVerified;
    }

    public String getAccountStatus() {
        return accountStatus;
    }

    public void setAccountStatus(String accountStatus) {
        this.accountStatus = accountStatus;
    }

    public String getAuthProvider() {
        return authProvider;
    }

    public void setAuthProvider(String authProvider) {
        this.authProvider = authProvider;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    // Helper method to get display name safely
    public String getDisplayName() {
        return fullName != null && !fullName.trim().isEmpty() ? fullName : "Unknown User";
    }

    // Helper method to get first letter for avatar
    public String getFirstLetter() {
        String name = getDisplayName();
        return name.length() > 0 ? name.substring(0, 1).toUpperCase() : "?";
    }
}
