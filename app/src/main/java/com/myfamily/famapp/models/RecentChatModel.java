package com.myfamily.famapp.models;

/**
 * Model class for recent chat items
 */
public class RecentChatModel implements android.os.Parcelable {

    private String roomId;
    private String otherUserId;
    private String fullName;
    private String email;
    private String lastMessage;
    private long lastMessageTime;
    private String type; // "family_group" or "individual"
    private String profileImageUrl; // URL to profile image

    /**
     * Empty constructor required for Firebase
     */
    public RecentChatModel() {
    }

    /**
     * Full constructor
     */
    public RecentChatModel(String roomId, String otherUserId, String fullName, String email, String lastMessage, long lastMessageTime, String type, String profileImageUrl) {
        this.roomId = roomId;
        this.otherUserId = otherUserId;
        this.fullName = fullName;
        this.email = email;
        this.lastMessage = lastMessage;
        this.lastMessageTime = lastMessageTime;
        this.type = type;
        this.profileImageUrl = profileImageUrl;
    }

    // Getters and Setters
    public String getRoomId() {
        return roomId;
    }

    public void setRoomId(String roomId) {
        this.roomId = roomId;
    }

    public String getOtherUserId() {
        return otherUserId;
    }

    public void setOtherUserId(String otherUserId) {
        this.otherUserId = otherUserId;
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

    public String getLastMessage() {
        return lastMessage;
    }

    public void setLastMessage(String lastMessage) {
        this.lastMessage = lastMessage;
    }

    public long getLastMessageTime() {
        return lastMessageTime;
    }

    public void setLastMessageTime(long lastMessageTime) {
        this.lastMessageTime = lastMessageTime;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    /**
     * Get the first letter of the full name for avatar
     */
    public String getFirstLetter() {
        if (fullName != null && !fullName.isEmpty()) {
            return String.valueOf(fullName.charAt(0)).toUpperCase();
        }
        return "?";
    }

    /**
     * Get profile image URL
     */
    public String getProfileImageUrl() {
        return profileImageUrl;
    }

    /**
     * Set profile image URL
     */
    public void setProfileImageUrl(String profileImageUrl) {
        this.profileImageUrl = profileImageUrl;
    }

    /**
     * Get display name (fallback to "Unknown User")
     */
    public String getDisplayName() {
        if (fullName != null && !fullName.trim().isEmpty()) {
            return fullName;
        }
        return "Unknown User";
    }

    // Parcelable implementation
    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(android.os.Parcel dest, int flags) {
        dest.writeString(roomId);
        dest.writeString(otherUserId);
        dest.writeString(fullName);
        dest.writeString(email);
        dest.writeString(lastMessage);
        dest.writeLong(lastMessageTime);
        dest.writeString(type);
        dest.writeString(profileImageUrl);
    }

    public static final android.os.Parcelable.Creator<RecentChatModel> CREATOR = new android.os.Parcelable.Creator<RecentChatModel>() {
        public RecentChatModel createFromParcel(android.os.Parcel in) {
            return new RecentChatModel(in);
        }

        public RecentChatModel[] newArray(int size) {
            return new RecentChatModel[size];
        }
    };

    // Parcelable constructor
    protected RecentChatModel(android.os.Parcel in) {
        roomId = in.readString();
        otherUserId = in.readString();
        fullName = in.readString();
        email = in.readString();
        lastMessage = in.readString();
        lastMessageTime = in.readLong();
        type = in.readString();
        profileImageUrl = in.readString();
    }
}
