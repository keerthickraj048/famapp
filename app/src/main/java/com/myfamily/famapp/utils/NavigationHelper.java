package com.myfamily.famapp.utils;

import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.annotation.NonNull;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.myfamily.famapp.models.UserModel;
import com.myfamily.famapp.ui.auth.LoginActivity;
import com.myfamily.famapp.ui.chat.ChatsActivity;
import com.myfamily.famapp.ui.family.FamilySetupActivity;

/**
 * Helper class for navigation decisions - Family setup is now optional
 */
public class NavigationHelper {

    private static final String TAG = "NavigationHelper";

    /**
     * Navigate to ChatsActivity for all authenticated users (family setup is optional)
     * @param context Current context
     * @param onComplete Callback when navigation decision is made
     */
    public static void checkFamilyStatusAndNavigate(Context context, NavigationCallback onComplete) {
        FirebaseAuth firebaseAuth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = firebaseAuth.getCurrentUser();

        if (currentUser == null) {
            Log.d(TAG, "No current user, navigating to LoginActivity");
            Intent intent = new Intent(context, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            context.startActivity(intent);
            if (onComplete != null) onComplete.onNavigationComplete();
            return;
        }

        // For all authenticated users, go directly to ChatsActivity
        // Family setup is now optional and accessible from ChatsActivity
        Log.d(TAG, "User is authenticated, navigating to ChatsActivity (family setup optional)");
        
        // Initialize ZEGO Call Service
        com.myfamily.famapp.utils.ZegoCallManager.getInstance().init(
            (android.app.Application) context.getApplicationContext(), 
            currentUser.getUid(), 
            currentUser.getDisplayName() != null ? currentUser.getDisplayName() : currentUser.getUid()
        );

        Intent intent = new Intent(context, ChatsActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        context.startActivity(intent);
        
        if (onComplete != null) onComplete.onNavigationComplete();
    }

    /**
     * Interface for navigation completion callback
     */
    public interface NavigationCallback {
        void onNavigationComplete();
    }
}
