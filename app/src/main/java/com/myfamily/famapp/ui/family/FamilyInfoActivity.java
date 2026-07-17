package com.myfamily.famapp.ui.family;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.myfamily.famapp.R;
import com.myfamily.famapp.adapters.FamilyMembersAdapter;
import com.myfamily.famapp.models.FamilyMemberModel;
import com.myfamily.famapp.models.FamilyModel;
import com.myfamily.famapp.models.UserModel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Activity for displaying Family Information and Members
 */
public class FamilyInfoActivity extends AppCompatActivity {

    private static final String TAG = "FamilyInfoActivity";

    // UI Components
    private Toolbar toolbar;
    private TextView familyNameTextView;
    private TextView familyCodeTextView;
    private TextView memberCountTextView;
    private TextView adminNameTextView;
    private RecyclerView membersRecyclerView;
    private TextView emptyStateTextView;
    private ProgressBar progressBar;
    private ImageButton copyCodeButton;
    private ImageButton copyCodeButton2;

    // Firebase
    private FirebaseAuth firebaseAuth;
    private DatabaseReference databaseReference;
    private DatabaseReference familiesReference;
    private DatabaseReference usersReference;

    // Data
    private String currentUserId;
    private String familyId;
    private String familyName;
    private String familyCode;
    private String createdBy;
    private List<FamilyMemberModel> membersList;
    private FamilyMembersAdapter membersAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_family_info);

        try {
            // Get family ID from intent
            Intent intent = getIntent();
            if (intent == null || intent.getStringExtra("familyId") == null) {
                Toast.makeText(this, "Invalid family", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }

            familyId = intent.getStringExtra("familyId");
            familyName = intent.getStringExtra("familyName"); // Optional, may be null
            Log.d(TAG, "Family ID from intent: " + familyId);
            Log.d(TAG, "Family Name from intent: " + familyName);

            // Initialize Firebase
            initializeFirebase();

            // Initialize views
            initializeViews();

            // Setup toolbar
            setupToolbar();

            // Load family data
            loadFamilyInfo();

        } catch (Exception e) {
            Log.e(TAG, "Error in onCreate: " + e.getMessage(), e);
            Toast.makeText(this, "Failed to load family info", Toast.LENGTH_SHORT).show();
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

        FirebaseUser currentUser = firebaseAuth.getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        currentUserId = currentUser.getUid();
        Log.d(TAG, "Current user ID: " + currentUserId);
    }

    /**
     * Initialize all views from layout
     */
    private void initializeViews() {
        toolbar = findViewById(R.id.toolbar);
        familyNameTextView = findViewById(R.id.familyNameTextView);
        familyCodeTextView = findViewById(R.id.familyCodeTextView);
        memberCountTextView = findViewById(R.id.memberCountTextView);
        adminNameTextView = findViewById(R.id.adminNameTextView);
        membersRecyclerView = findViewById(R.id.membersRecyclerView);
        emptyStateTextView = findViewById(R.id.emptyStateTextView);
        progressBar = findViewById(R.id.progressBar);
        copyCodeButton = findViewById(R.id.copyCodeButton);
        copyCodeButton2 = findViewById(R.id.copyCodeButton2);

        // Setup RecyclerView
        membersRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        membersList = new ArrayList<>();
        membersAdapter = new FamilyMembersAdapter(membersList, currentUserId);
        membersRecyclerView.setAdapter(membersAdapter);

        // Setup copy button click listeners
        setupCopyButtons();

        Log.d(TAG, "All views initialized successfully");
    }

    /**
     * Setup copy buttons with admin permission check
     */
    private void setupCopyButtons() {
        View.OnClickListener copyClickListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                copyFamilyCode();
            }
        };

        if (copyCodeButton != null) {
            copyCodeButton.setOnClickListener(copyClickListener);
        }

        if (copyCodeButton2 != null) {
            copyCodeButton2.setOnClickListener(copyClickListener);
        }
    }

    /**
     * Check if current user is admin and show/hide copy buttons accordingly
     */
    private void updateCopyButtonVisibility() {
        boolean isAdmin = currentUserId != null && createdBy != null && currentUserId.equals(createdBy);
        
        if (copyCodeButton != null) {
            copyCodeButton.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
        }
        
        if (copyCodeButton2 != null) {
            copyCodeButton2.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
        }
        
        Log.d(TAG, "Copy button visibility updated. Is admin: " + isAdmin);
    }

    /**
     * Copy family code to clipboard
     */
    private void copyFamilyCode() {
        if (familyCode == null || familyCode.trim().isEmpty()) {
            Toast.makeText(this, "Family code not available", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText("Family Code", familyCode);
            clipboard.setPrimaryClip(clip);
            
            Toast.makeText(this, "Family code copied to clipboard!", Toast.LENGTH_SHORT).show();
            Log.d(TAG, "Family code copied: " + familyCode);
        } catch (Exception e) {
            Log.e(TAG, "Error copying family code: " + e.getMessage(), e);
            Toast.makeText(this, "Failed to copy family code", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Setup toolbar with back button
     */
    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
            getSupportActionBar().setTitle("Family Info");
        }
    }

    /**
     * Load family information from Firebase
     */
    private void loadFamilyInfo() {
        showLoading(true);

        familiesReference.child(familyId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                try {
                    FamilyModel family = dataSnapshot.getValue(FamilyModel.class);
                    if (family == null) {
                        Log.w(TAG, "Family not found");
                        Toast.makeText(FamilyInfoActivity.this, "Family not found", Toast.LENGTH_SHORT).show();
                        finish();
                        return;
                    }

                    // Update family info
                    familyName = family.getFamilyName();
                    familyCode = family.getInviteCode();
                    createdBy = family.getCreatedBy();

                    // Update UI with family info
                    updateFamilyInfoUI();

                    // Load family members
                    loadFamilyMembers();

                } catch (Exception e) {
                    Log.e(TAG, "Error processing family data: " + e.getMessage(), e);
                    Toast.makeText(FamilyInfoActivity.this, "Failed to load family info", Toast.LENGTH_SHORT).show();
                    showLoading(false);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Database error: " + databaseError.getMessage());
                Toast.makeText(FamilyInfoActivity.this, "Failed to load family", Toast.LENGTH_SHORT).show();
                showLoading(false);
            }
        });
    }

    /**
     * Update UI with family information
     */
    private void updateFamilyInfoUI() {
        familyNameTextView.setText(familyName != null ? familyName : "Unknown Family");
        familyCodeTextView.setText(familyCode != null ? familyCode : "N/A");

        // Update copy button visibility based on admin status
        updateCopyButtonVisibility();

        // Load admin name
        if (createdBy != null) {
            loadAdminName(createdBy);
        } else {
            adminNameTextView.setText("Unknown Admin");
        }
    }

    /**
     * Load admin name from users collection
     */
    private void loadAdminName(String adminUid) {
        usersReference.child(adminUid).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                try {
                    UserModel admin = dataSnapshot.getValue(UserModel.class);
                    if (admin != null && admin.getFullName() != null) {
                        adminNameTextView.setText(admin.getFullName());
                    } else {
                        adminNameTextView.setText("Admin");
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error loading admin name: " + e.getMessage());
                    adminNameTextView.setText("Admin");
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Database error loading admin: " + databaseError.getMessage());
                adminNameTextView.setText("Admin");
            }
        });
    }

    /**
     * Load family members from Firebase
     */
    private void loadFamilyMembers() {
        // Try to load from family_members first, then fallback to families/{familyId}/members
        DatabaseReference membersRef = databaseReference.child("family_members").child(familyId);
        
        membersRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                try {
                    membersList.clear();

                    if (dataSnapshot.exists()) {
                        // Load from family_members structure
                        for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                            FamilyMemberModel member = snapshot.getValue(FamilyMemberModel.class);
                            if (member != null) {
                                member.setUid(snapshot.getKey());
                                // Apply fallbacks for missing data
                                enhanceMemberWithFallbacks(member, snapshot.getKey());
                                membersList.add(member);
                            }
                        }
                    } else {
                        // Fallback: try to load from families/{familyId}/members
                        loadMembersFromFamilyNode();
                        return;
                    }

                    // Sort members and update UI
                    sortMembers();
                    updateMembersUI();

                } catch (Exception e) {
                    Log.e(TAG, "Error loading members: " + e.getMessage(), e);
                    Toast.makeText(FamilyInfoActivity.this, "Failed to load members", Toast.LENGTH_SHORT).show();
                } finally {
                    showLoading(false);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Database error loading members: " + databaseError.getMessage());
                showLoading(false);
                Toast.makeText(FamilyInfoActivity.this, "Failed to load members", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Fallback method to load members from families/{familyId}/members
     */
    private void loadMembersFromFamilyNode() {
        familiesReference.child(familyId).child("members").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                try {
                    membersList.clear();

                    if (dataSnapshot.exists()) {
                        for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                            FamilyMemberModel member = snapshot.getValue(FamilyMemberModel.class);
                            if (member != null) {
                                member.setUid(snapshot.getKey());
                                // Apply fallbacks for missing data
                                enhanceMemberWithFallbacks(member, snapshot.getKey());
                                membersList.add(member);
                            }
                        }
                    }

                    // Sort members and update UI
                    sortMembers();
                    updateMembersUI();

                } catch (Exception e) {
                    Log.e(TAG, "Error loading members from family node: " + e.getMessage(), e);
                } finally {
                    showLoading(false);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Database error loading members from family node: " + databaseError.getMessage());
                showLoading(false);
            }
        });
    }

    /**
     * Sort members by role priority (Admin > Parent > Child) then alphabetically
     */
    private void sortMembers() {
        Collections.sort(membersList, new Comparator<FamilyMemberModel>() {
            @Override
            public int compare(FamilyMemberModel m1, FamilyMemberModel m2) {
                // Role priority
                int rolePriority1 = getRolePriority(m1.getRole());
                int rolePriority2 = getRolePriority(m2.getRole());
                
                if (rolePriority1 != rolePriority2) {
                    return Integer.compare(rolePriority1, rolePriority2);
                }
                
                // Alphabetical by name if same role
                String name1 = m1.getFullName() != null ? m1.getFullName() : "";
                String name2 = m2.getFullName() != null ? m2.getFullName() : "";
                return name1.compareToIgnoreCase(name2);
            }
        });
    }

    /**
     * Get priority for role sorting
     */
    private int getRolePriority(String role) {
        if (role == null) return 3;
        switch (role.toLowerCase()) {
            case "admin": return 0;
            case "parent": return 1;
            case "child": return 2;
            default: return 3;
        }
    }

    /**
     * Enhance member with fallbacks for missing data
     */
    private void enhanceMemberWithFallbacks(FamilyMemberModel member, String uid) {
        // Fallback for missing fullName
        if (member.getFullName() == null || member.getFullName().trim().isEmpty()) {
            // Try to get from users collection
            usersReference.child(uid).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                    UserModel user = dataSnapshot.getValue(UserModel.class);
                    if (user != null && user.getFullName() != null && !user.getFullName().trim().isEmpty()) {
                        member.setFullName(user.getFullName());
                    } else if (user != null && user.getEmail() != null) {
                        // Fallback to email username
                        String email = user.getEmail();
                        if (email.contains("@")) {
                            member.setFullName(email.substring(0, email.indexOf("@")));
                        } else {
                            member.setFullName(email);
                        }
                    } else {
                        member.setFullName("Family Member");
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError databaseError) {
                    Log.w(TAG, "Failed to load user for fallback: " + databaseError.getMessage());
                    member.setFullName("Family Member");
                }
            });
        }

        // Fallback for missing role
        if (member.getRole() == null || member.getRole().trim().isEmpty()) {
            // Check if this member is the family creator
            if (createdBy != null && createdBy.equals(uid)) {
                member.setRole("Admin");
            } else {
                member.setRole("Parent"); // Default fallback
            }
        }

        // Fallback for missing email
        if (member.getEmail() == null || member.getEmail().trim().isEmpty()) {
            usersReference.child(uid).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                    UserModel user = dataSnapshot.getValue(UserModel.class);
                    if (user != null && user.getEmail() != null) {
                        member.setEmail(user.getEmail());
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError databaseError) {
                    Log.w(TAG, "Failed to load user email for fallback: " + databaseError.getMessage());
                }
            });
        }
    }

    /**
     * Update members UI
     */
    private void updateMembersUI() {
        // Update member count
        memberCountTextView.setText(membersList.size() + " Members");

        // Update RecyclerView
        membersAdapter.notifyDataSetChanged();

        // Show/hide empty state
        if (membersList.isEmpty()) {
            emptyStateTextView.setVisibility(View.VISIBLE);
            membersRecyclerView.setVisibility(View.GONE);
        } else {
            emptyStateTextView.setVisibility(View.GONE);
            membersRecyclerView.setVisibility(View.VISIBLE);
        }

        Log.d(TAG, "Members UI updated with " + membersList.size() + " members");
    }

    /**
     * Show/hide loading state
     */
    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
