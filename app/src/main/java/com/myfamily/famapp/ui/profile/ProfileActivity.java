package com.myfamily.famapp.ui.profile;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.appbar.AppBarLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.myfamily.famapp.R;
import com.myfamily.famapp.models.UserModel;
import com.myfamily.famapp.ui.auth.LoginActivity;

/**
 * ProfileActivity: Displays user account details and provides logout functionality.
 */
public class ProfileActivity extends AppCompatActivity {

    private static final String TAG = "ProfileActivity";

    // UI Components
    private TextView avatarTextView;
    private TextView nameTextView;
    private TextView emailTextView;
    private TextView logoutButton;

    // Firebase
    private FirebaseAuth firebaseAuth;
    private DatabaseReference databaseReference;
    private FirebaseUser currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        try {
            // Initialize Firebase
            initializeFirebase();

            // Initialize views
            initializeViews();

            // Setup toolbar
            setupToolbar();

            // Load user profile
            loadUserProfile();

            // Setup click listeners
            setupClickListeners();

            Log.d(TAG, "ProfileActivity initialized successfully");
        } catch (Exception e) {
            Log.e(TAG, "Error initializing ProfileActivity: " + e.getMessage(), e);
            Toast.makeText(this, "Initialization failed", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    /**
     * Initialize Firebase references
     */
    private void initializeFirebase() {
        firebaseAuth = FirebaseAuth.getInstance();
        databaseReference = FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference();
        
        currentUser = firebaseAuth.getCurrentUser();
        if (currentUser == null) {
            Log.w(TAG, "User not authenticated, redirecting to login");
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        
        Log.d(TAG, "Current user: " + currentUser.getEmail());
    }

    /**
     * Initialize all views from layout
     */
    private void initializeViews() {
        avatarTextView = findViewById(R.id.avatarTextView);
        nameTextView = findViewById(R.id.nameTextView);
        emailTextView = findViewById(R.id.emailTextView);
        logoutButton = findViewById(R.id.logoutButton);

        Log.d(TAG, "All views initialized successfully");
    }

    /**
     * Setup toolbar with back navigation
     */
    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            setSupportActionBar(toolbar);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setDisplayHomeAsUpEnabled(true);
                getSupportActionBar().setDisplayShowHomeEnabled(true);
            }
            
            toolbar.setNavigationOnClickListener(v -> {
                onBackPressed();
            });
        }
    }

    /**
     * Setup click listeners
     */
    private void setupClickListeners() {
        logoutButton.setOnClickListener(v -> {
            Log.d(TAG, "Logout button clicked");
            showLogoutConfirmationDialog();
        });
    }

    /**
     * Load user profile from Firebase
     */
    private void loadUserProfile() {
        Log.d(TAG, "Loading user profile for: " + currentUser.getUid());
        
        // Show loading state
        nameTextView.setText("Loading...");
        emailTextView.setText("Loading...");
        
        // Load from users collection
        databaseReference.child("users").child(currentUser.getUid()).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                try {
                    UserModel user = dataSnapshot.getValue(UserModel.class);
                    
                    if (user != null) {
                        // Set user details
                        String fullName = user.getFullName();
                        String email = user.getEmail();
                        
                        // Set name
                        if (fullName != null && !fullName.trim().isEmpty()) {
                            nameTextView.setText(fullName);
                            // Set avatar with first letter of name
                            avatarTextView.setText(String.valueOf(fullName.charAt(0)).toUpperCase());
                        } else if (email != null && email.contains("@")) {
                            // Fallback to email username
                            String emailUsername = email.substring(0, email.indexOf("@"));
                            nameTextView.setText(emailUsername);
                            avatarTextView.setText(String.valueOf(emailUsername.charAt(0)).toUpperCase());
                        } else {
                            nameTextView.setText("User");
                            avatarTextView.setText("U");
                        }
                        
                        // Set email
                        if (email != null && !email.trim().isEmpty()) {
                            emailTextView.setText(email);
                        } else {
                            emailTextView.setText("No email available");
                        }
                        
                        Log.d(TAG, "User profile loaded successfully");
                    } else {
                        // Use Firebase Auth user data as fallback
                        loadUserFromFirebaseAuth();
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error loading user profile: " + e.getMessage(), e);
                    loadUserFromFirebaseAuth();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Database error loading user profile: " + databaseError.getMessage());
                loadUserFromFirebaseAuth();
            }
        });
    }

    /**
     * Load user data from Firebase Auth as fallback
     */
    private void loadUserFromFirebaseAuth() {
        try {
            String displayName = currentUser.getDisplayName();
            String email = currentUser.getEmail();
            
            // Set name
            if (displayName != null && !displayName.trim().isEmpty()) {
                nameTextView.setText(displayName);
                avatarTextView.setText(String.valueOf(displayName.charAt(0)).toUpperCase());
            } else if (email != null && email.contains("@")) {
                String emailUsername = email.substring(0, email.indexOf("@"));
                nameTextView.setText(emailUsername);
                avatarTextView.setText(String.valueOf(emailUsername.charAt(0)).toUpperCase());
            } else {
                nameTextView.setText("User");
                avatarTextView.setText("U");
            }
            
            // Set email
            if (email != null && !email.trim().isEmpty()) {
                emailTextView.setText(email);
            } else {
                emailTextView.setText("No email available");
            }
            
            Log.d(TAG, "User profile loaded from Firebase Auth");
        } catch (Exception e) {
            Log.e(TAG, "Error loading from Firebase Auth: " + e.getMessage(), e);
            nameTextView.setText("User");
            emailTextView.setText("No email available");
            avatarTextView.setText("U");
        }
    }

    /**
     * Show logout confirmation dialog
     */
    private void showLogoutConfirmationDialog() {
        try {
            Log.d(TAG, "Showing logout confirmation dialog");
            
            new AlertDialog.Builder(this)
                    .setTitle("Logout")
                    .setMessage("Are you sure you want to logout from your account?")
                    .setPositiveButton("Logout", (dialog, which) -> {
                        performLogout();
                    })
                    .setNegativeButton("Cancel", (dialog, which) -> {
                        dialog.dismiss();
                    })
                    .setCancelable(true)
                    .show();
                    
        } catch (Exception e) {
            Log.e(TAG, "Error showing logout dialog: " + e.getMessage(), e);
            Toast.makeText(this, "Failed to show logout dialog", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Perform logout operation
     */
    private void performLogout() {
        try {
            Log.d(TAG, "Performing logout");
            
            // Show loading state
            logoutButton.setText("Logging out...");
            logoutButton.setEnabled(false);
            
            // Sign out from Firebase
            firebaseAuth.signOut();
            
            // Navigate to LoginActivity and clear activity stack
            Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            
            Log.d(TAG, "Logout completed successfully");
            
        } catch (Exception e) {
            Log.e(TAG, "Error during logout: " + e.getMessage(), e);
            Toast.makeText(this, "Failed to logout", Toast.LENGTH_SHORT).show();
            
            // Reset button state
            logoutButton.setText("Logout");
            logoutButton.setEnabled(true);
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
