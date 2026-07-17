package com.myfamily.famapp.ui.home;

import androidx.appcompat.app.AppCompatActivity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.myfamily.famapp.R;
import com.myfamily.famapp.ui.auth.LoginActivity;
import com.myfamily.famapp.ui.chat.UsersListActivity;

/**
 * HomeActivity: Main dashboard showing welcome message and logout option.
 * Simple screen to verify successful login.
 */
public class HomeActivity extends AppCompatActivity {

    // UI Components
    private MaterialButton usersListButton;
    private MaterialButton savedMemoriesButton;
    private MaterialButton logoutButton;

    // Firebase Auth instance
    private FirebaseAuth firebaseAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        // Initialize Firebase Auth
        firebaseAuth = FirebaseAuth.getInstance();

        // Initialize views
        initializeViews();

        // Set up click listeners
        setupClickListeners();
    }

    /**
     * Finds all views from the layout and assigns them to variables.
     */
    private void initializeViews() {
        // Find buttons
        usersListButton = findViewById(R.id.usersListButton);
        savedMemoriesButton = findViewById(R.id.savedMemoriesButton);
        logoutButton = findViewById(R.id.logoutButton);
    }

    /**
     * Sets up click listeners for interactive elements.
     */
    private void setupClickListeners() {
        // Users List button click
        usersListButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Open UsersListActivity
                Intent intent = new Intent(HomeActivity.this, UsersListActivity.class);
                startActivity(intent);
            }
        });

        // Saved Memories button click
        if (savedMemoriesButton != null) {
            savedMemoriesButton.setOnClickListener(v -> {
                Intent intent = new Intent(HomeActivity.this, com.myfamily.famapp.ui.profile.SavedMemoriesActivity.class);
                startActivity(intent);
            });
        }

        // Logout button click
        logoutButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Sign out from Firebase
                firebaseAuth.signOut();

                // Show logout success message
                Toast.makeText(HomeActivity.this, "Logged out successfully", Toast.LENGTH_SHORT).show();

                // Navigate to LoginActivity
                Intent intent = new Intent(HomeActivity.this, LoginActivity.class);
                startActivity(intent);

                // Finish HomeActivity so user can't go back
                finish();
            }
        });
    }
}
