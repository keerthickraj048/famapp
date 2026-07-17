package com.myfamily.famapp.ui.chat;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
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
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;
import com.myfamily.famapp.R;
import com.myfamily.famapp.adapters.UsersAdapter;
import com.myfamily.famapp.models.UserModel;
import com.myfamily.famapp.ui.family.FamilySetupActivity;

import java.util.ArrayList;
import java.util.List;

/**
 * Activity to display list of family members only for private chat selection
 */
public class UsersListActivity extends AppCompatActivity {

    // UI Components
    private Toolbar toolbar;
    private RecyclerView usersRecyclerView;
    private ProgressBar progressBar;
    private TextView emptyStateTextView;

    // Firebase
    private FirebaseAuth firebaseAuth;
    private DatabaseReference databaseReference;
    
    // Data
    private List<UserModel> usersList;
    private UsersAdapter usersAdapter;
    
    // Current user
    private String currentUserId;
    private String currentFamilyId;
    private UserModel currentUser;

    private static final String TAG = "UsersListActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_users_list);

        // Initialize Firebase
        firebaseAuth = FirebaseAuth.getInstance();
        databaseReference = FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference();

        // Get current user
        FirebaseUser firebaseUser = firebaseAuth.getCurrentUser();
        if (firebaseUser == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        currentUserId = firebaseUser.getUid();

        // Initialize views
        initializeViews();
        
        // Setup toolbar
        setupToolbar();
        
        // Setup RecyclerView
        setupRecyclerView();
        
        // Load current user first
        loadCurrentUser();
    }

    /**
     * Initialize all views from layout
     */
    private void initializeViews() {
        toolbar = findViewById(R.id.toolbar);
        usersRecyclerView = findViewById(R.id.usersRecyclerView);
        progressBar = findViewById(R.id.progressBar);
        emptyStateTextView = findViewById(R.id.emptyStateTextView);
    }

    /**
     * Setup toolbar with back button
     */
    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Start Chat");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }

        toolbar.setNavigationOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onBackPressed();
            }
        });
    }

    /**
     * Setup RecyclerView with adapter and layout manager
     */
    private void setupRecyclerView() {
        usersList = new ArrayList<>();
        usersAdapter = new UsersAdapter(usersList, new UsersAdapter.OnUserClickListener() {
            @Override
            public void onUserClick(UserModel user) {
                openPrivateChat(user);
            }
        });

        usersRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        usersRecyclerView.setAdapter(usersAdapter);
    }

    /**
     * Load current user profile first
     */
    private void loadCurrentUser() {
        progressBar.setVisibility(View.VISIBLE);
        emptyStateTextView.setVisibility(View.GONE);

        databaseReference.child("users").child(currentUserId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                progressBar.setVisibility(View.GONE);
                
                currentUser = dataSnapshot.getValue(UserModel.class);
                
                if (currentUser == null) {
                    Toast.makeText(UsersListActivity.this, "User profile not found", Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }

                // Add current user to list immediately (Message yourself)
                addSelfToUserList();
                
                // Load families AND friends
                checkUserFamilies();
                loadFriendsList();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(UsersListActivity.this, "Failed to load user profile: " + databaseError.getMessage(), 
                        Toast.LENGTH_LONG).show();
                Log.e(TAG, "Failed to load current user: " + databaseError.getMessage());
                finish();
            }
        });
    }
    
    /**
     * Check if user has any families in the multi-family system
     */
    private void checkUserFamilies() {
        databaseReference.child("user_families").child(currentUserId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists() && dataSnapshot.getChildrenCount() > 0) {
                    // User has at least one family, get the first one for this demo
                    DataSnapshot firstFamily = dataSnapshot.getChildren().iterator().next();
                    currentFamilyId = firstFamily.child("familyId").getValue(String.class);
                    
                    if (currentFamilyId != null && !currentFamilyId.trim().isEmpty()) {
                        Log.d(TAG, "Found family ID: " + currentFamilyId);
                        // Load family members
                        loadFamilyMembers();
                    } else {
                        Log.w(TAG, "Invalid family data found - continuing with only self-chat");
                        updateEmptyState();
                    }
                } else {
                    // User has no families - that's okay, they can still message themselves
                    Log.d(TAG, "User has no families - only self-chat available");
                    updateEmptyState();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Failed to check user families: " + databaseError.getMessage());
                updateEmptyState();
            }
        });
    }
    
    /**
     * Add current user to usersList for "Message yourself"
     */
    private void addSelfToUserList() {
        if (currentUser != null) {
            UserModel selfUser = new UserModel();
            selfUser.setUid(currentUser.getUid());
            String displayName = currentUser.getFullName() != null && !currentUser.getFullName().trim().isEmpty() ? currentUser.getFullName() : "Me";
            selfUser.setFullName(displayName + " (You)");
            selfUser.setEmail(currentUser.getEmail());
            selfUser.setCreatedAt(currentUser.getCreatedAt());
            selfUser.setFamilyId(currentUser.getFamilyId());
            selfUser.setRole(currentUser.getRole());
            selfUser.setAbout(currentUser.getAbout());
            
            // Check if already in list to avoid duplicates
            boolean alreadyInList = false;
            for (UserModel user : usersList) {
                if (user.getUid() != null && user.getUid().equals(selfUser.getUid())) {
                    alreadyInList = true;
                    break;
                }
            }
            
            if (!alreadyInList) {
                usersList.add(selfUser);
                usersAdapter.notifyDataSetChanged();
            }
            
            updateEmptyState();
        }
    }

    /**
     * Load accepted friends from the friends node
     */
    private void loadFriendsList() {
        progressBar.setVisibility(View.VISIBLE);
        databaseReference.child("friends").child(currentUserId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    for (DataSnapshot friendSnapshot : dataSnapshot.getChildren()) {
                        String friendUid = friendSnapshot.getKey();
                        if (friendUid != null) {
                            fetchUserDetails(friendUid);
                        }
                    }
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError databaseError) {}
        });
    }

    private void fetchUserDetails(String userId) {
        databaseReference.child("users").child(userId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                UserModel user = snapshot.getValue(UserModel.class);
                if (user != null) {
                    // Avoid duplicates
                    boolean alreadyInList = false;
                    for (UserModel existing : usersList) {
                        if (user.getUid().equals(existing.getUid())) {
                            alreadyInList = true;
                            break;
                        }
                    }
                    if (!alreadyInList) {
                        usersList.add(user);
                        usersAdapter.notifyDataSetChanged();
                    }
                }
                progressBar.setVisibility(View.GONE);
                updateEmptyState();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    /**
     * Redirect to family setup activity
     */
    private void redirectToFamilySetup() {
        Intent intent = new Intent(UsersListActivity.this, FamilySetupActivity.class);
        startActivity(intent);
        finish();
    }

    /**
     * Load family members only from Firebase Realtime Database
     */
    private void loadFamilyMembers() {
        progressBar.setVisibility(View.VISIBLE);
        emptyStateTextView.setVisibility(View.GONE);

        // Query family_members node for this family
        databaseReference.child("family_members").child(currentFamilyId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                // Keep the current user (if added by addSelfToUserList)
                // but clear others if we were to reload
                
                if (dataSnapshot.exists()) {
                    Log.d(TAG, "Found family members, count: " + dataSnapshot.getChildrenCount());
                    
                    // Load all family members' user details
                    for (DataSnapshot memberSnapshot : dataSnapshot.getChildren()) {
                        String userId = memberSnapshot.getKey();
                        
                        // Skip current user
                        if (currentUserId.equals(userId)) {
                            continue;
                        }
                        
                        // Get user details
                        databaseReference.child("users").child(userId).addListenerForSingleValueEvent(new ValueEventListener() {
                            @Override
                            public void onDataChange(@NonNull DataSnapshot userSnapshot) {
                                UserModel user = userSnapshot.getValue(UserModel.class);
                                if (user != null) {
                                    usersList.add(user);
                                    usersAdapter.notifyDataSetChanged();
                                }
                                
                                // Hide progress bar after loading
                                if (usersList.size() > 0 || !dataSnapshot.hasChildren()) {
                                    progressBar.setVisibility(View.GONE);
                                    updateEmptyState();
                                }
                            }

                            @Override
                            public void onCancelled(@NonNull DatabaseError databaseError) {
                                Log.e(TAG, "Failed to load user details: " + databaseError.getMessage());
                                progressBar.setVisibility(View.GONE);
                                updateEmptyState();
                            }
                        });
                    }
                    
                    // Handle case where only current user is in family
                    if (dataSnapshot.getChildrenCount() <= 1) {
                        progressBar.setVisibility(View.GONE);
                        updateEmptyState();
                    }
                } else {
                    Log.d(TAG, "No family members found");
                    progressBar.setVisibility(View.GONE);
                    updateEmptyState();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Failed to load family members: " + databaseError.getMessage());
                progressBar.setVisibility(View.GONE);
                Toast.makeText(UsersListActivity.this, "Failed to load family members", Toast.LENGTH_SHORT).show();
                updateEmptyState();
            }
        });
    }
    
    /**
     * Update empty state visibility
     */
    private void updateEmptyState() {
        if (usersList.isEmpty()) {
            emptyStateTextView.setText("No other family members found");
            emptyStateTextView.setVisibility(View.VISIBLE);
        } else {
            emptyStateTextView.setVisibility(View.GONE);
        }
    }

    /**
     * Open private chat with selected family member
     * @param user Selected user model
     */
    private void openPrivateChat(UserModel user) {
        if (user == null || user.getUid() == null) {
            Toast.makeText(this, "Invalid user selected", Toast.LENGTH_SHORT).show();
            return;
        }

        Log.d(TAG, "Opening chat with family member: " + user.getFullName());
        
        // Open PrivateChatActivity with user details
        Intent intent = new Intent(UsersListActivity.this, PrivateChatActivity.class);
        intent.putExtra("otherUserId", user.getUid());
        intent.putExtra("otherUserName", user.getFullName());
        intent.putExtra("otherUserEmail", user.getEmail() != null ? user.getEmail() : "");
        startActivity(intent);
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
