package com.myfamily.famapp.ui.auth;

import androidx.appcompat.app.AppCompatActivity;
import android.content.Intent;
import androidx.annotation.NonNull;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import android.util.Log;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.myfamily.famapp.R;
import com.myfamily.famapp.utils.NavigationHelper;

/**
 * LoginActivity: Handles user login with email/password using Firebase Auth.
 * Provides validation and navigation to Register and Home screens.
 */
public class LoginActivity extends AppCompatActivity {
    private static final String TAG = "LoginActivity";

    // UI Components
    private TextInputEditText emailEditText;
    private TextInputEditText passwordEditText;
    private MaterialButton loginButton;
    private TextView registerTextView;
    private TextView forgotPasswordTextView;

    // Firebase Auth instance
    private FirebaseAuth firebaseAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Initialize Firebase Auth
        firebaseAuth = FirebaseAuth.getInstance();

        // Initialize views by finding them in the layout
        initializeViews();

        // Set up click listeners for buttons
        setupClickListeners();
    }

    /**
     * Finds all views from the layout and assigns them to variables.
     * Uses findViewById to connect XML elements to Java code.
     */
    private void initializeViews() {
        // Find email and password input fields
        emailEditText = findViewById(R.id.emailEditText);
        passwordEditText = findViewById(R.id.passwordEditText);

        // Find login button
        loginButton = findViewById(R.id.loginButton);

        // Find register text link
        registerTextView = findViewById(R.id.registerTextView);
        
        // Find forgot password link
        forgotPasswordTextView = findViewById(R.id.forgotPasswordTextView);
    }

    /**
     * Sets up click listeners for interactive elements.
     * Handles navigation between screens and login functionality.
     */
    private void setupClickListeners() {
        // Login button click
        loginButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Attempt to login with validation
                attemptLogin();
            }
        });

        // Register link click - navigate to Register screen
        registerTextView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Create intent to open RegisterActivity
                Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
                startActivity(intent);
            }
        });

        // Forgot password click
        forgotPasswordTextView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handleForgotPassword();
            }
        });
    }

    /**
     * Validates input fields and attempts Firebase login.
     */
    private void attemptLogin() {
        // Get input values and trim whitespace
        String email = emailEditText.getText().toString().trim();
        String password = passwordEditText.getText().toString().trim();

        // Validate email
        if (TextUtils.isEmpty(email)) {
            emailEditText.setError("Email is required");
            emailEditText.requestFocus();
            return;
        }

        // Validate email format
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailEditText.setError("Please enter a valid email");
            emailEditText.requestFocus();
            return;
        }

        // Validate password
        if (TextUtils.isEmpty(password)) {
            passwordEditText.setError("Password is required");
            passwordEditText.requestFocus();
            return;
        }

        // All validations passed, attempt Firebase login
        performFirebaseLogin(email, password);
    }

    /**
     * Performs Firebase Authentication login with email and password.
     * @param email User's email
     * @param password User's password
     */
    private void performFirebaseLogin(String email, String password) {
        // Show loading indicator or disable button (optional)
        loginButton.setEnabled(false);

        firebaseAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(Task<AuthResult> task) {
                        // Re-enable login button
                        loginButton.setEnabled(true);

                        if (task.isSuccessful()) {
                            // Login successful
                            FirebaseUser user = firebaseAuth.getCurrentUser();
                            if (user != null) {
                                // Check email verification status
                                user.reload().addOnCompleteListener(new OnCompleteListener<Void>() {
                                    @Override
                                    public void onComplete(Task<Void> reloadTask) {
                                        if (reloadTask.isSuccessful()) {
                                            if (user.isEmailVerified()) {
                                                // Email verified - allow login
                                                Toast.makeText(LoginActivity.this, 
                                                        "Login successful", Toast.LENGTH_SHORT).show();
                                                Log.d(TAG, "Email verified - login allowed");
                                                
                                                // Initialize ZEGO Call Service
                                                com.myfamily.famapp.utils.ZegoCallManager.getInstance().init(
                                                    getApplication(), 
                                                    user.getUid(), 
                                                    user.getDisplayName() != null ? user.getDisplayName() : user.getUid()
                                                );

                                                // Update last seen and navigate to main app
                                                NavigationHelper.checkFamilyStatusAndNavigate(LoginActivity.this, null);
                                                finish();
                                            } else {
                                                // Email not verified - redirect to verification screen
                                                Log.w(TAG, "Email not verified - redirecting to verification");
                                                Toast.makeText(LoginActivity.this, 
                                                        "Please verify your email before using the app. Check your inbox.", 
                                                        Toast.LENGTH_LONG).show();
                                                
                                                // Navigate to EmailVerificationActivity
                                                Intent intent = new Intent(LoginActivity.this, EmailVerificationActivity.class);
                                                intent.putExtra("email", user.getEmail());
                                                startActivity(intent);
                                                finish();
                                            }
                                        } else {
                                            Log.e(TAG, "Failed to reload user");
                                            Toast.makeText(LoginActivity.this, 
                                                    "Failed to verify email status. Please try again.", 
                                                    Toast.LENGTH_LONG).show();
                                        }
                                    }
                                });
                            } else {
                                Log.e(TAG, "Login successful but user is null");
                                Toast.makeText(LoginActivity.this, 
                                        "Login successful but user data unavailable", Toast.LENGTH_SHORT).show();
                                NavigationHelper.checkFamilyStatusAndNavigate(LoginActivity.this, null);
                                finish();
                            }
                        } else {
                            // Login failed
                            String errorMessage = task.getException() != null ? 
                                    task.getException().getMessage() : "Login failed";
                            Toast.makeText(LoginActivity.this, 
                                    "Error: " + errorMessage, Toast.LENGTH_LONG).show();
                        }
                    }
                });
    }

    /**
     * Handles the password reset process by sending a reset email to the user.
     */
    private void handleForgotPassword() {
        String email = emailEditText.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            emailEditText.setError("Please enter your email to reset password");
            emailEditText.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailEditText.setError("Please enter a valid email");
            emailEditText.requestFocus();
            return;
        }

        // Show loading state
        forgotPasswordTextView.setEnabled(false);
        Toast.makeText(this, "Sending reset email...", Toast.LENGTH_SHORT).show();

        firebaseAuth.sendPasswordResetEmail(email)
                .addOnCompleteListener(new OnCompleteListener<Void>() {
                    @Override
                    public void onComplete(@NonNull Task<Void> task) {
                        forgotPasswordTextView.setEnabled(true);
                        if (task.isSuccessful()) {
                            Toast.makeText(LoginActivity.this, 
                                    "Password reset email sent. Please check your inbox.", 
                                    Toast.LENGTH_LONG).show();
                        } else {
                            String error = task.getException() != null ? 
                                    task.getException().getMessage() : "Failed to send reset email";
                            Toast.makeText(LoginActivity.this, 
                                    "Error: " + error, Toast.LENGTH_LONG).show();
                        }
                    }
                });
    }
}
