package com.myfamily.famapp.ui.splash;

import androidx.appcompat.app.AppCompatActivity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.myfamily.famapp.R;
import com.myfamily.famapp.utils.NavigationHelper;

/**
 * SplashActivity: Displays app logo and navigates based on auth state after 2 seconds.
 * Uses NavigationHelper to check family status and navigate accordingly.
 */
public class SplashActivity extends AppCompatActivity {

    // Delay time in milliseconds (2 seconds)
    private static final long SPLASH_DELAY = 2000;

    // Firebase Auth instance
    private FirebaseAuth firebaseAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // Initialize Firebase App
        FirebaseApp.initializeApp(this);

        // Initialize Firebase Auth
        firebaseAuth = FirebaseAuth.getInstance();

        // Use Handler to delay navigation decision
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                // Check if user is already logged in
                checkAuthStateAndNavigate();
            }
        }, SPLASH_DELAY);
    }

    /**
     * Checks Firebase Auth state and navigates to appropriate screen.
     * Uses NavigationHelper to check family status and navigate accordingly.
     */
    private void checkAuthStateAndNavigate() {
        // Use NavigationHelper to check family status and navigate
        NavigationHelper.checkFamilyStatusAndNavigate(SplashActivity.this, new NavigationHelper.NavigationCallback() {
            @Override
            public void onNavigationComplete() {
                // Close SplashActivity so user can't go back to it
                finish();
            }
        });
    }
}
