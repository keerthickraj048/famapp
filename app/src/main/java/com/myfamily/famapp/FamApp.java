package com.myfamily.famapp;

import android.app.Application;
import android.util.Log;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.myfamily.famapp.utils.ZegoCallManager;

/**
 * Custom Application class for global initialization.
 * Initializes Firebase and ZEGO Call Service early to ensure call invitations work
 * even when the app is in the background or was recently killed.
 */
public class FamApp extends Application {

    private static final String TAG = "FamApp";

    @Override
    public void onCreate() {
        super.onCreate();

        // 1. Initialize Firebase
        FirebaseApp.initializeApp(this);
        Log.d(TAG, "Firebase initialized in FamApp");

        // 2. Initialize ZEGO if user is already logged in
        // This is CRITICAL for receiving calls when the app is backgrounded/killed
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            String userID = currentUser.getUid();
            String userName = currentUser.getDisplayName();
            if (userName == null || userName.isEmpty()) {
                userName = userID;
            }
            
            Log.d(TAG, "Autologin detected: Initializing ZEGO for " + userID);
            ZegoCallManager.getInstance().init(this, userID, userName);
        } else {
            Log.d(TAG, "No user logged in, ZEGO will be initialized after login");
        }
    }
}
