package com.myfamily.famapp.utils;

import android.app.Application;
import android.content.Context;
import android.util.Log;

import com.zegocloud.uikit.prebuilt.call.ZegoUIKitPrebuiltCallService;
import com.zegocloud.uikit.prebuilt.call.invite.ZegoUIKitPrebuiltCallInvitationConfig;
import com.zegocloud.uikit.prebuilt.call.invite.ZegoUIKitPrebuiltCallInvitationService;
import com.zegocloud.uikit.prebuilt.call.invite.widget.ZegoSendCallInvitationButton;
import im.zego.zpns.ZPNsManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Collections;

/**
 * Helper class to manage ZEGOCloud Call Invitation Service.
 */
public class ZegoCallManager {

    private static final String TAG = "ZegoCallManager";
    
    // Replace with your actual AppID and AppSign if different, but using values provided
    public static final long APP_ID = 677387368L;
    public static final String APP_SIGN = "7b293255086a672e3732c46195f8171182eaff86cf7d8fe7fda1eee649ea05f1";
    
    // Replace with your actual ResourceID from ZEGO Console for offline push
    public static final String RESOURCE_ID = "family_chat_call"; 

    private static ZegoCallManager instance;

    private ZegoCallManager() {}

    public static synchronized ZegoCallManager getInstance() {
        if (instance == null) {
            instance = new ZegoCallManager();
        }
        return instance;
    }

    /**
     * Initializes the ZEGO Call Invitation service.
     * Call this after the user successfully logs into the app.
     *
     * @param application The Application context.
     * @param userID      The current user's unique ID (Firebase UID).
     * @param userName    The current user's display name.
     */
    public void init(Application application, String userID, String userName) {
        if (userID == null || userID.isEmpty()) {
            Log.e(TAG, "Cannot initialize ZEGO: userID is null or empty");
            return;
        }

        if (userName == null || userName.isEmpty()) {
            userName = userID; // Fallback to userID if name is missing
        }

        Log.d(TAG, "Initializing ZEGO for User: " + userID + " (" + userName + ")");

        ZegoUIKitPrebuiltCallInvitationConfig callInvitationConfig = new ZegoUIKitPrebuiltCallInvitationConfig();
        
        // --- OFFLINE PUSH CONFIGURATION ---
        // Note: In this SDK version, resourceID is handled on the sender's side (buttons).
        // Background support is enabled via setDeviceToken and Application-level init.

        // This is required for calls to work when the app is in background/killed
        ZegoUIKitPrebuiltCallInvitationService.init(application, APP_ID, APP_SIGN, userID, userName, callInvitationConfig);
        
        // Set the resource ID for offline push (Must match the one in ZEGO Console)
        // Note: Actual registration of FCM token happens via MyFirebaseMessagingService
    }

    /**
     * Updates ZEGO with the FCM token for offline push support.
     * @param token The FCM device token.
     */
    public void setFCMToken(String token) {
        if (token != null && !token.isEmpty()) {
            Log.d(TAG, "Setting FCM Token for ZEGO (via ZPNs): " + token);
            ZPNsManager.getInstance().setDeviceToken(token);
        }
    }

    /**
     * Uninitializes the ZEGO service.
     * Call this when the user logs out.
     */
    public void unInit() {
        Log.d(TAG, "Uninitializing ZEGO service");
        ZegoUIKitPrebuiltCallInvitationService.unInit();
    }
}
