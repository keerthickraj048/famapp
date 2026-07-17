package com.myfamily.famapp.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.myfamily.famapp.R;
import com.myfamily.famapp.utils.NavigationHelper;

import java.util.HashMap;
import java.util.Map;

/**
 * EmailVerificationActivity: Handles email verification screen.
 * Users can check their verification status, resend verification email, or logout.
 */
public class EmailVerificationActivity extends AppCompatActivity {

    // UI Components
    private TextView emailTextView;
    private TextView messageTextView;
    private Button verifyButton;
    private Button resendButton;
    private Button cancelButton;

    // Firebase instances
    private FirebaseAuth firebaseAuth;
    private DatabaseReference databaseReference;

    // User data
    private String userEmail;

    // UI state
    private boolean isResending = false;
    private static final String TAG = "EmailVerificationActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_email_verification);

        // Initialize Firebase
        firebaseAuth = FirebaseAuth.getInstance();
        databaseReference = FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference();

        // Get user email from intent
        userEmail = getIntent().getStringExtra("email");
        if (userEmail == null) {
            userEmail = "";
        }

        // Initialize views
        initializeViews();

        // Set up click listeners
        setupClickListeners();
    }

    /**
     * Initialize all views from layout.
     */
    private void initializeViews() {
        emailTextView = findViewById(R.id.emailTextView);
        messageTextView = findViewById(R.id.messageTextView);
        verifyButton = findViewById(R.id.verifyButton);
        resendButton = findViewById(R.id.resendButton);
        cancelButton = findViewById(R.id.cancelButton);

        // Set user email
        emailTextView.setText("Verification email sent to: " + userEmail);
    }

    /**
     * Set up click listeners for all buttons.
     */
    private void setupClickListeners() {
        // Verify button click
        verifyButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                checkEmailVerificationStatus();
            }
        });

        // Resend button click
        resendButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!isResending) {
                    resendVerificationEmail();
                }
            }
        });

        // Cancel/Logout button click
        cancelButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                logoutAndReturnToLogin();
            }
        });
    }

    /**
     * Check email verification status by reloading current user.
     */
    private void checkEmailVerificationStatus() {
        FirebaseUser currentUser = firebaseAuth.getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "No active session. Please login again.", Toast.LENGTH_SHORT).show();
            logoutAndReturnToLogin();
            return;
        }

        // Show loading state
        verifyButton.setEnabled(false);
        verifyButton.setText("Checking verification status...");

        // Reload user to get latest email verification status
        currentUser.reload().addOnCompleteListener(new OnCompleteListener<Void>() {
            @Override
            public void onComplete(Task<Void> task) {
                // Re-enable button
                verifyButton.setEnabled(true);
                verifyButton.setText("I Have Verified");

                if (task.isSuccessful()) {
                    if (currentUser.isEmailVerified()) {
                        // Email is verified
                        onEmailVerified();
                    } else {
                        // Email is still not verified
                        onEmailNotVerified();
                    }
                } else {
                    Toast.makeText(EmailVerificationActivity.this, 
                            "Failed to check verification status. Please try again.", 
                            Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    /**
     * Handle successful email verification.
     */
    private void onEmailVerified() {
        // Update database to mark email as verified
        FirebaseUser currentUser = firebaseAuth.getCurrentUser();
        if (currentUser != null) {
            String uid = currentUser.getUid();
            updateUserVerificationStatus(uid, true, "ACTIVE");
        }

        Toast.makeText(this, "Email verified successfully. Welcome!", Toast.LENGTH_LONG).show();
        Log.d(TAG, "Email verification successful for user: " + userEmail);

        // Navigate to main app
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                NavigationHelper.checkFamilyStatusAndNavigate(EmailVerificationActivity.this, null);
                finish();
            }
        }, 2000);
    }

    /**
     * Handle case where email is still not verified.
     */
    private void onEmailNotVerified() {
        Toast.makeText(this, 
                "Your email is not verified yet. Please check your inbox and click the verification link.", 
                Toast.LENGTH_LONG).show();
        Log.w(TAG, "Email not verified for user: " + userEmail);
    }

    /**
     * Resend verification email to the user.
     */
    private void resendVerificationEmail() {
        FirebaseUser currentUser = firebaseAuth.getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "No active session. Please login again.", Toast.LENGTH_SHORT).show();
            logoutAndReturnToLogin();
            return;
        }

        // Prevent spam clicking
        isResending = true;
        resendButton.setEnabled(false);
        resendButton.setText("Sending...");

        currentUser.sendEmailVerification()
                .addOnCompleteListener(new OnCompleteListener<Void>() {
                    @Override
                    public void onComplete(Task<Void> task) {
                        // Re-enable button after delay
                        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                            @Override
                            public void run() {
                                isResending = false;
                                resendButton.setEnabled(true);
                                resendButton.setText("Resend Verification Email");
                            }
                        }, 30000); // 30 second cooldown

                        if (task.isSuccessful()) {
                            Toast.makeText(EmailVerificationActivity.this, 
                                    "Verification email sent again. Please check your inbox and spam folder.", 
                                    Toast.LENGTH_LONG).show();
                            Log.d(TAG, "Verification email resent to: " + userEmail);
                        } else {
                            Toast.makeText(EmailVerificationActivity.this, 
                                    "Failed to resend verification email. Please try again.", 
                                    Toast.LENGTH_LONG).show();
                            Log.e(TAG, "Failed to resend verification email");
                        }
                    }
                });
    }

    /**
     * Logout user and return to login screen.
     */
    private void logoutAndReturnToLogin() {
        firebaseAuth.signOut();
        Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show();
        
        Intent intent = new Intent(EmailVerificationActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    /**
     * Update user's email verification status in database.
     * @param uid User ID
     * @param emailVerified Email verification status
     * @param accountStatus Account status (PENDING_VERIFICATION or ACTIVE)
     */
    private void updateUserVerificationStatus(String uid, boolean emailVerified, String accountStatus) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("emailVerified", emailVerified);
        updates.put("accountStatus", accountStatus);
        updates.put("updatedAt", System.currentTimeMillis());

        databaseReference.child("users").child(uid).updateChildren(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "User verification status updated successfully");
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to update user verification status: " + e.getMessage());
                });
    }
}
