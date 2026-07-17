package com.myfamily.famapp.remote;

import android.util.Log;

import androidx.annotation.NonNull;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import com.myfamily.famapp.utils.ZegoCallManager;
import com.zegocloud.uikit.prebuilt.call.invite.ZegoUIKitPrebuiltCallInvitationService;

/**
 * Handles incoming Firebase Cloud Messages and passes them to ZEGO for offline call invitations.
 */
public class MyFirebaseMessagingService extends FirebaseMessagingService {

    private static final String TAG = "MyFirebaseMessaging";

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        Log.d(TAG, "New FCM Token: " + token);
        
        // Register token with ZEGO so it can send invitations to this device
        ZegoCallManager.getInstance().setFCMToken(token);
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);
        
        Log.d(TAG, "FCM Message Received: " + remoteMessage.getData().toString());

        // ZEGO SDK handles incoming call data messages automatically.
        // You only need to handle your own app-specific notifications here.
    }
}
