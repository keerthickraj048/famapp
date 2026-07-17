package com.myfamily.famapp.ui.chat;

import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.myfamily.famapp.R;
import com.myfamily.famapp.utils.ZegoCallManager;
import com.google.firebase.firestore.FirebaseFirestore;
import com.zegocloud.uikit.ZegoUIKit;
import com.zegocloud.uikit.prebuilt.call.ZegoUIKitPrebuiltCallConfig;
import com.zegocloud.uikit.prebuilt.call.ZegoUIKitPrebuiltCallFragment;
import com.zegocloud.uikit.prebuilt.call.ZegoUIKitPrebuiltCallService;

/**
 * Activity for Family Group Voice and Video Calls.
 * Uses familyId as the Room ID and Firestore for state management.
 */
public class FamilyGroupCallActivity extends AppCompatActivity {

    private static final String TAG = "FamilyGroupCallActivity";
    private String familyId;
    private String familyName;
    private String currentUserId;
    private String currentUserName;
    private boolean isVideoCall;
    private boolean isAdmin;
    
    private FirebaseFirestore firestore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_family_group_call);

        // Get data from intent
        familyId = getIntent().getStringExtra("familyId");
        familyName = getIntent().getStringExtra("familyName");
        currentUserId = getIntent().getStringExtra("userId");
        currentUserName = getIntent().getStringExtra("userName");
        isVideoCall = getIntent().getBooleanExtra("isVideoCall", false);
        isAdmin = getIntent().getBooleanExtra("isAdmin", false);

        firestore = FirebaseFirestore.getInstance();

        if (familyId == null || currentUserId == null) {
            Log.e(TAG, "Missing required info for group call");
            Toast.makeText(this, "Failed to join call: missing info", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        addCallFragment();
    }

    private void addCallFragment() {
        long appID = ZegoCallManager.APP_ID;
        String appSign = ZegoCallManager.APP_SIGN;
        String userID = currentUserId;
        String userName = currentUserName != null ? currentUserName : currentUserId;
        String roomID = familyId; // Using familyId as Room ID

        ZegoUIKitPrebuiltCallConfig config;
        if (isVideoCall) {
            config = ZegoUIKitPrebuiltCallConfig.groupVideoCall();
        } else {
            config = ZegoUIKitPrebuiltCallConfig.groupVoiceCall();
        }

        // Configure hang-up behavior
        config.leaveCallListener = () -> {
            handleCallEnding();
            finish();
        };

        ZegoUIKitPrebuiltCallFragment fragment = ZegoUIKitPrebuiltCallFragment.newInstance(
                appID, appSign, userID, userName, roomID, config);

        getSupportFragmentManager().beginTransaction()
                .replace(R.id.call_container, fragment)
                .commitNow();
    }

    /**
     * Logic to handle Firestore state when leaving the call
     */
    private void handleCallEnding() {
        if (familyId == null) return;

        // If Admin ends call, or if last person leaves
        if (isAdmin) {
            resetFirestoreCallState();
        } else {
            // Check if others are still in the call room
            // ZEGO SDK provides list of users in the room
            if (ZegoUIKit.getAllUsers().size() <= 1) {
                // If I am the only one or it's empty, reset state
                resetFirestoreCallState();
            }
        }
    }

    private void resetFirestoreCallState() {
        Log.d(TAG, "Resetting Firestore call state for family: " + familyId);
        firestore.collection("families").document(familyId)
                .update("activeCall.isCallActive", false)
                .addOnSuccessListener(aVoid -> Log.d(TAG, "Call state reset successfully"))
                .addOnFailureListener(e -> Log.e(TAG, "Failed to reset call state", e));
    }

    @Override
    public void onBackPressed() {
        // Prevent accidental exit, let the ZEGO UI handle hangup
        super.onBackPressed();
    }
}
