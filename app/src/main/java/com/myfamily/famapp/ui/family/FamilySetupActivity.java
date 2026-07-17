package com.myfamily.famapp.ui.family;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;
import com.myfamily.famapp.R;
import com.myfamily.famapp.models.FamilyMemberModel;
import com.myfamily.famapp.models.FamilyModel;
import com.myfamily.famapp.models.UserModel;
import com.myfamily.famapp.ui.auth.LoginActivity;
import com.myfamily.famapp.ui.chat.ChatsActivity;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Activity for Family Setup - Create or Join a Family (Multi-Family Compatible)
 */
public class FamilySetupActivity extends AppCompatActivity {

    private static final String TAG = "FamilySetupActivity";

    // UI Components
    private TextInputEditText familyNameEditText;
    private TextInputEditText inviteCodeEditText;
    private Button createFamilyButton;
    private Button joinFamilyButton;
    private ProgressBar progressBar;
    private TextView infoTextView;
    private View createFamilyCard;
    private View joinFamilyCard;

    // Firebase
    private FirebaseAuth firebaseAuth;
    private DatabaseReference databaseReference;
    private DatabaseReference familiesReference;
    private DatabaseReference usersReference;
    private DatabaseReference familyMembersReference;
    private DatabaseReference userFamiliesReference;

    // Current User
    private FirebaseUser currentUser;
    
    // Store family details for navigation
    private String createdFamilyId;
    private String createdFamilyName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_family_setup);

        try {
            // Initialize Firebase
            initializeFirebase();

            // Initialize views
            initializeViews();

            // Setup click listeners
            setupClickListeners();

            Log.d(TAG, "FamilySetupActivity initialized successfully");
        } catch (Exception e) {
            Log.e(TAG, "Error initializing FamilySetupActivity: " + e.getMessage(), e);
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
        familiesReference = databaseReference.child("families");
        usersReference = databaseReference.child("users");
        familyMembersReference = databaseReference.child("family_members");
        userFamiliesReference = databaseReference.child("user_families");

        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user == null) {
            Log.w(TAG, "User not authenticated, redirecting to login");
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        currentUser = user;
        Log.d(TAG, "Current user: " + currentUser.getEmail());
    }

    /**
     * Initialize all views from layout
     */
    private void initializeViews() {
        familyNameEditText = findViewById(R.id.familyNameEditText);
        inviteCodeEditText = findViewById(R.id.inviteCodeEditText);
        createFamilyButton = findViewById(R.id.createFamilyButton);
        joinFamilyButton = findViewById(R.id.joinFamilyButton);
        progressBar = findViewById(R.id.progressBar);
        infoTextView = findViewById(R.id.infoTextView);
        createFamilyCard = findViewById(R.id.createFamilyCard);
        joinFamilyCard = findViewById(R.id.joinFamilyCard);

        String setupAction = getIntent().getStringExtra("setup_action");
        if ("create".equals(setupAction)) {
            if (joinFamilyCard != null) joinFamilyCard.setVisibility(View.GONE);
            if (infoTextView != null) infoTextView.setText("Create a new family group");
        } else if ("join".equals(setupAction)) {
            if (createFamilyCard != null) createFamilyCard.setVisibility(View.GONE);
            if (infoTextView != null) infoTextView.setText("Join an existing family group with an invite code");
        }

        Log.d(TAG, "All views initialized successfully");
    }

    /**
     * Setup click listeners
     */
    private void setupClickListeners() {
        createFamilyButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Log.d(TAG, "Create Family button clicked");
                attemptCreateFamily();
            }
        });

        joinFamilyButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Log.d(TAG, "Join Family button clicked");
                attemptJoinFamily();
            }
        });

        // Add text watchers for real-time validation
        familyNameEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                validateFamilyName();
            }
        });

        inviteCodeEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                validateInviteCode();
            }
        });
    }

    /**
     * Validate family name input
     */
    private void validateFamilyName() {
        String familyName = familyNameEditText.getText().toString().trim();
        if (familyName.isEmpty()) {
            familyNameEditText.setError("Family name is required");
        } else if (familyName.length() < 2) {
            familyNameEditText.setError("Family name must be at least 2 characters");
        } else {
            familyNameEditText.setError(null);
        }
    }

    /**
     * Validate invite code input
     */
    private void validateInviteCode() {
        String inviteCode = inviteCodeEditText.getText().toString().trim();
        if (inviteCode.isEmpty()) {
            inviteCodeEditText.setError("Invite code is required");
        } else if (inviteCode.length() < 4) {
            inviteCodeEditText.setError("Invalid invite code format");
        } else {
            inviteCodeEditText.setError(null);
        }
    }

    /**
     * Attempt to create a new family
     */
    private void attemptCreateFamily() {
        String familyName = normalizeFamilyName(familyNameEditText.getText().toString().trim());

        // Validate family name
        if (TextUtils.isEmpty(familyName)) {
            familyNameEditText.setError("Family name is required");
            familyNameEditText.requestFocus();
            return;
        }

        if (familyName.length() < 2) {
            familyNameEditText.setError("Family name must be at least 2 characters");
            familyNameEditText.requestFocus();
            return;
        }

        // Disable buttons to prevent double submission
        showProgress(true);

        // Check if family name already exists
        checkFamilyNameExists(familyName);
    }

    /**
     * Check if family name already exists
     */
    private void checkFamilyNameExists(String familyName) {
        Log.d(TAG, "Checking if family name exists: " + familyName);
        
        Query query = familiesReference.orderByChild("familyName").equalTo(familyName);
        query.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    Log.w(TAG, "Family name already exists: " + familyName);
                    showProgress(false);
                    familyNameEditText.setError("Family name already exists");
                    familyNameEditText.requestFocus();
                    Toast.makeText(FamilySetupActivity.this, "Family name already exists", Toast.LENGTH_SHORT).show();
                } else {
                    Log.d(TAG, "Family name is available: " + familyName);
                    // Generate unique family ID and invite code
                    String familyId = "family_" + System.currentTimeMillis();
                    String inviteCode = generateUniqueFamilyCode();

                    Log.d(TAG, "=== CREATE FAMILY ===");
                    Log.d(TAG, "Family Name: " + familyName);
                    Log.d(TAG, "Family ID: " + familyId);
                    Log.d(TAG, "Generated Invite Code: " + inviteCode);

                    // Store family details for navigation
                    createdFamilyId = familyId;
                    createdFamilyName = familyName;

                    // Create family with multi-family support
                    createMultiFamilyFamily(familyId, familyName, inviteCode);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Error checking family name: " + databaseError.getMessage());
                showProgress(false);
                Toast.makeText(FamilySetupActivity.this, "Failed to check family name", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Create family with multi-family support
     */
    private void createMultiFamilyFamily(String familyId, String familyName, String inviteCode) {
        long currentTime = System.currentTimeMillis();
        
        // Create family model
        FamilyModel family = new FamilyModel(familyId, familyName, inviteCode, currentUser.getUid(), "", "", currentTime);

        // Save family to database
        familiesReference.child(familyId).setValue(family)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Family saved successfully to database");
                    
                    // Add creator to family members
                    addCreatorToFamilyMembers(familyId, familyName, inviteCode, currentTime);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to save family: " + e.getMessage());
                    showProgress(false);
                    Toast.makeText(FamilySetupActivity.this, "Failed to create family", Toast.LENGTH_SHORT).show();
                });
    }

    /**
     * Add creator to family members with Admin role
     */
    private void addCreatorToFamilyMembers(String familyId, String familyName, String inviteCode, long currentTime) {
        FamilyMemberModel familyMember = new FamilyMemberModel(
                currentUser.getUid(),
                getSafeDisplayName(),
                currentUser.getEmail(),
                "Admin", // Creator is Admin
                currentTime
        );

        // Add to family_members
        familyMembersReference.child(familyId).child(currentUser.getUid()).setValue(familyMember)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Added creator to family_members successfully");
                    
                    // Add to user_families for multi-family support
                    addUserToUserFamilies(familyId, familyName, inviteCode, "Admin", currentTime);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to add family member: " + e.getMessage());
                    showProgress(false);
                    Toast.makeText(FamilySetupActivity.this, "Failed to create family", Toast.LENGTH_SHORT).show();
                });
    }

    /**
     * Add family to user_families for multi-family support
     */
    private void addUserToUserFamilies(String familyId, String familyName, String inviteCode, String role, long currentTime) {
        Map<String, Object> userFamilyData = new HashMap<>();
        userFamilyData.put("familyId", familyId);
        userFamilyData.put("familyName", familyName);
        userFamilyData.put("familyCode", inviteCode);
        userFamilyData.put("role", role);
        userFamilyData.put("joinedAt", currentTime);

        userFamiliesReference.child(currentUser.getUid()).child(familyId).setValue(userFamilyData)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Added to user_families successfully");
                    
                    // Update base user profile if needed
                    createOrUpdateBaseUserProfile();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to add to user_families: " + e.getMessage());
                    showProgress(false);
                    Toast.makeText(FamilySetupActivity.this, "Failed to create family", Toast.LENGTH_SHORT).show();
                });
    }

    /**
     * Create or update base user profile if needed
     */
    private void createOrUpdateBaseUserProfile() {
        Map<String, Object> userProfile = new HashMap<>();
        
        // Only update base fields, don't set single familyId
        if (currentUser.getDisplayName() != null) {
            userProfile.put("fullName", currentUser.getDisplayName());
        }
        if (currentUser.getEmail() != null) {
            userProfile.put("email", currentUser.getEmail());
        }

        usersReference.child(currentUser.getUid()).updateChildren(userProfile)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Base user profile updated successfully");
                    showProgress(false);
                    
                    // Show success message and redirect to family chat
                    Toast.makeText(FamilySetupActivity.this, "Family created successfully!", Toast.LENGTH_SHORT).show();
                    
                    // Navigate directly to family group chat using stored family details
                    navigateToFamilyGroupChat();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to update base user profile: " + e.getMessage());
                    showProgress(false);
                    Toast.makeText(FamilySetupActivity.this, "Failed to create family", Toast.LENGTH_SHORT).show();
                });
    }

    /**
     * Navigate to family group chat
     */
    private void navigateToFamilyGroupChat() {
        Log.d(TAG, "=== NAVIGATE TO FAMILY GROUP CHAT START ===");
        Log.d(TAG, "Using stored family details - ID: " + createdFamilyId + ", Name: " + createdFamilyName);
        
        if (createdFamilyId != null) {
            try {
                // Navigate to FamilyGroupChatActivity
                Intent intent = new Intent(FamilySetupActivity.this, com.myfamily.famapp.ui.chat.FamilyGroupChatActivity.class);
                intent.putExtra("familyId", createdFamilyId);
                if (createdFamilyName != null) {
                    intent.putExtra("familyName", createdFamilyName);
                }
                
                Log.d(TAG, "Starting FamilyGroupChatActivity with familyId: " + createdFamilyId);
                startActivity(intent);
                finish();
            } catch (Exception e) {
                Log.e(TAG, "Error starting FamilyGroupChatActivity: " + e.getMessage(), e);
                // Fallback: navigate to ChatsActivity
                navigateToChats();
            }
        } else {
            Log.w(TAG, "No family ID stored, navigating to chats");
            navigateToChats();
        }
    }

    /**
     * Navigate to chats
     */
    private void navigateToChats() {
        Log.d(TAG, "=== NAVIGATE TO CHATS ACTIVITY ===");
        try {
            Intent intent = new Intent(FamilySetupActivity.this, ChatsActivity.class);
            Log.d(TAG, "Starting ChatsActivity");
            startActivity(intent);
            finish();
        } catch (Exception e) {
            Log.e(TAG, "Error navigating to ChatsActivity: " + e.getMessage(), e);
        }
    }

    /**
     * Attempt to join an existing family
     */
    private void attemptJoinFamily() {
        String inviteCode = normalizeFamilyCode(inviteCodeEditText.getText().toString().trim());
        
        Log.d(TAG, "=== ATTEMPT JOIN FAMILY ===");
        Log.d(TAG, "Input invite code: '" + inviteCode + "'");
        Log.d(TAG, "Input invite code length: " + inviteCode.length());

        // Validate invite code
        if (TextUtils.isEmpty(inviteCode)) {
            Log.w(TAG, "Invite code is empty");
            inviteCodeEditText.setError("Invite code is required");
            inviteCodeEditText.requestFocus();
            return;
        }

        if (inviteCode.length() < 4) {
            Log.w(TAG, "Invite code too short");
            inviteCodeEditText.setError("Invalid invite code format");
            inviteCodeEditText.requestFocus();
            return;
        }

        // Show progress
        showProgress(true);

        // Find family by invite code
        Log.d(TAG, "Searching for family with invite code: " + inviteCode);
        Query query = familiesReference.orderByChild("inviteCode").equalTo(inviteCode);
        query.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                showProgress(false);
                
                Log.d(TAG, "=== DATABASE RESPONSE ===");
                Log.d(TAG, "DataSnapshot exists: " + dataSnapshot.exists());
                Log.d(TAG, "DataSnapshot children count: " + dataSnapshot.getChildrenCount());
                
                if (!dataSnapshot.exists()) {
                    Log.w(TAG, "No family found with invite code: " + inviteCode);
                    Toast.makeText(FamilySetupActivity.this, "Invalid family code", Toast.LENGTH_SHORT).show();
                    return;
                }

                // Get family data
                DataSnapshot familySnapshot = dataSnapshot.getChildren().iterator().next();
                String familyId = familySnapshot.getKey();
                String familyName = familySnapshot.child("familyName").getValue(String.class);
                String createdBy = familySnapshot.child("createdBy").getValue(String.class);

                Log.d(TAG, "Found family - ID: " + familyId);
                Log.d(TAG, "Found family - Name: " + familyName);

                // Check if already a member of this family
                checkExistingMembershipAndJoin(familyId, familyName, inviteCode, createdBy);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Database error: " + databaseError.getMessage());
                showProgress(false);
                Toast.makeText(FamilySetupActivity.this, "Failed to search family", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Check existing membership and join family if not already member
     */
    private void checkExistingMembershipAndJoin(String familyId, String familyName, String inviteCode, String createdBy) {
        // Check if already a member of this family
        familyMembersReference.child(familyId).child(currentUser.getUid()).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    Log.w(TAG, "User already a member of this family");
                    Toast.makeText(FamilySetupActivity.this, "You are already a member of this family", Toast.LENGTH_SHORT).show();
                    return;
                }

                // Not a member, allow joining
                joinMultiFamilyFamily(familyId, familyName, inviteCode, createdBy);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Error checking membership: " + databaseError.getMessage());
                showProgress(false);
                Toast.makeText(FamilySetupActivity.this, "Failed to join family", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Join family with multi-family support
     */
    private void joinMultiFamilyFamily(String familyId, String familyName, String inviteCode, String createdBy) {
        long currentTime = System.currentTimeMillis();

        // Determine role (Admin if creator, else Parent)
        String role = currentUser.getUid().equals(createdBy) ? "Admin" : "Parent";

        // Create family member
        FamilyMemberModel familyMember = new FamilyMemberModel(
                currentUser.getUid(),
                getSafeDisplayName(),
                currentUser.getEmail(),
                role,
                currentTime
        );

        // Add to family_members
        familyMembersReference.child(familyId).child(currentUser.getUid()).setValue(familyMember)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Added to family_members successfully");
                    
                    // Add to user_families for multi-family support
                    addUserToUserFamiliesForJoin(familyId, familyName, inviteCode, role, currentTime);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to join family: " + e.getMessage());
                    showProgress(false);
                    Toast.makeText(FamilySetupActivity.this, "Failed to join family", Toast.LENGTH_SHORT).show();
                });
    }

    /**
     * Add family to user_families for multi-family support (for joining)
     */
    private void addUserToUserFamiliesForJoin(String familyId, String familyName, String inviteCode, String role, long currentTime) {
        Map<String, Object> userFamilyData = new HashMap<>();
        userFamilyData.put("familyId", familyId);
        userFamilyData.put("familyName", familyName);
        userFamilyData.put("familyCode", inviteCode);
        userFamilyData.put("role", role);
        userFamilyData.put("joinedAt", currentTime);

        userFamiliesReference.child(currentUser.getUid()).child(familyId).setValue(userFamilyData)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Added to user_families successfully");
                    
                    // Update base user profile if needed
                    createOrUpdateBaseUserProfileForJoin(familyId, familyName);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to add to user_families: " + e.getMessage());
                    showProgress(false);
                    Toast.makeText(FamilySetupActivity.this, "Failed to join family", Toast.LENGTH_SHORT).show();
                });
    }

    /**
     * Create or update base user profile if needed (for joining)
     */
    private void createOrUpdateBaseUserProfileForJoin(String familyId, String familyName) {
        Map<String, Object> userProfile = new HashMap<>();
        
        // Only update base fields, don't set single familyId
        if (currentUser.getDisplayName() != null) {
            userProfile.put("fullName", currentUser.getDisplayName());
        }
        if (currentUser.getEmail() != null) {
            userProfile.put("email", currentUser.getEmail());
        }

        usersReference.child(currentUser.getUid()).updateChildren(userProfile)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Base user profile updated successfully");
                    showProgress(false);
                    
                    // Show success message and redirect to family chat
                    Toast.makeText(FamilySetupActivity.this, "Family joined successfully!", Toast.LENGTH_SHORT).show();
                    
                    // Navigate directly to family group chat
                    navigateToSpecificFamilyGroupChat(familyId, familyName);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to update base user profile: " + e.getMessage());
                    showProgress(false);
                    Toast.makeText(FamilySetupActivity.this, "Failed to join family", Toast.LENGTH_SHORT).show();
                });
    }

    /**
     * Navigate to specific family group chat
     */
    private void navigateToSpecificFamilyGroupChat(String familyId, String familyName) {
        Log.d(TAG, "Navigating to family group chat: " + familyId);
        
        try {
            // Navigate to FamilyGroupChatActivity
            Intent intent = new Intent(FamilySetupActivity.this, com.myfamily.famapp.ui.chat.FamilyGroupChatActivity.class);
            intent.putExtra("familyId", familyId);
            if (familyName != null) {
                intent.putExtra("familyName", familyName);
            }
            startActivity(intent);
            finish();
        } catch (Exception e) {
            Log.e(TAG, "Error navigating to FamilyGroupChatActivity: " + e.getMessage(), e);
            // Fallback: navigate to ChatsActivity
            navigateToChats();
        }
    }

    /**
     * Generate unique family code
     */
    private String generateUniqueFamilyCode() {
        Random random = new Random();
        StringBuilder code = new StringBuilder("FAM");
        
        // Add 4 random characters (digits and uppercase letters)
        for (int i = 0; i < 4; i++) {
            int type = random.nextInt(2);
            if (type == 0) {
                // Add digit
                code.append(random.nextInt(10));
            } else {
                // Add uppercase letter
                code.append((char) ('A' + random.nextInt(26)));
            }
        }
        
        String generatedCode = code.toString();
        Log.d(TAG, "Generated invite code: " + generatedCode);
        return generatedCode;
    }

    /**
     * Normalize family name
     */
    private String normalizeFamilyName(String familyName) {
        if (familyName == null) return "";
        return familyName.trim().replaceAll("\\s+", " ");
    }

    /**
     * Normalize family code
     */
    private String normalizeFamilyCode(String code) {
        if (code == null) return "";
        return code.trim().toUpperCase().replaceAll("[^A-Z0-9]", "");
    }

    /**
     * Get safe display name
     */
    private String getSafeDisplayName() {
        if (currentUser.getDisplayName() != null && !currentUser.getDisplayName().trim().isEmpty()) {
            return currentUser.getDisplayName();
        } else if (currentUser.getEmail() != null) {
            return getEmailUsernameFallback(currentUser.getEmail());
        } else {
            return "Family Member";
        }
    }

    /**
     * Get email username fallback
     */
    private String getEmailUsernameFallback(String email) {
        if (email == null || !email.contains("@")) return "User";
        return email.substring(0, email.indexOf("@"));
    }

    /**
     * Show/hide progress indicator
     */
    private void showProgress(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        createFamilyButton.setEnabled(!show);
        joinFamilyButton.setEnabled(!show);
        familyNameEditText.setEnabled(!show);
        inviteCodeEditText.setEnabled(!show);
    }
}
