package com.myfamily.famapp.ui.chat;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatImageView;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.myfamily.famapp.R;
import com.myfamily.famapp.adapters.UnifiedChatAdapter;
import com.myfamily.famapp.models.GroupMessageModel;
import com.myfamily.famapp.models.RecentChatModel;
import com.myfamily.famapp.models.UnifiedChatItem;
import com.myfamily.famapp.models.UserModel;
import com.myfamily.famapp.ui.auth.LoginActivity;
import com.myfamily.famapp.ui.family.FamilyPostsActivity;
import com.myfamily.famapp.ui.family.FamilySetupActivity;
import com.myfamily.famapp.ui.profile.UserProfileActivity;
import com.myfamily.famapp.ui.profile.EditProfileActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * ChatsActivity: WhatsApp-style unified recent chats screen
 * Shows both private chats and group chats in one unified list
 */
public class ChatsActivity extends AppCompatActivity {

    private static final String TAG = "ChatsActivity";

    private List<UnifiedChatItem> allChatItems = new ArrayList<>();
    private List<UnifiedChatItem> filteredChatItems = new ArrayList<>();
    private List<UnifiedChatItem> familyChatItems = new ArrayList<>();
    private List<UnifiedChatItem> privateChatItems = new ArrayList<>();
    
    // Firebase Listeners
    private ValueEventListener recentChatsListener;
    private ValueEventListener userFamiliesListener;
    private ValueEventListener userProfileListener;

    // UI Components
    private RecyclerView chatsRecyclerView;
    private UnifiedChatAdapter unifiedChatAdapter;
    private ProgressBar progressBar;
    private TextView emptyStateTextView;
    private FloatingActionButton fabNewChat;
    private EditText searchEditText;
    private AppCompatImageView clearSearchButton;
    private SwipeRefreshLayout swipeRefreshLayout;

    // Filter chips
    private TextView filterAllChip;
    private TextView filterPrivateChip;
    private TextView filterGroupsChip;
    private TextView filterUnreadChip;

    // Firebase
    private FirebaseAuth firebaseAuth;
    private DatabaseReference databaseReference;
    private DatabaseReference usersReference;
    private DatabaseReference chatsReference;
    private DatabaseReference userFamiliesReference;

    // Current User
    private FirebaseUser currentUser;
    private String currentUserId;
    private UserModel currentUserModel;
    
    // Initialization state
    private boolean isViewsInitialized = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chats_unified);

        try {
            // Initialize Firebase first
            initializeFirebase();
            Log.d(TAG, "ChatsActivity initialized successfully");
        } catch (Exception e) {
            Log.e(TAG, "Error initializing ChatsActivity: " + e.getMessage(), e);
            Toast.makeText(this, "Initialization failed", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isViewsInitialized) {
            loadRecentChats();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        removeListeners();
    }

    private void removeListeners() {
        if (recentChatsListener != null) {
            databaseReference.child("recent_chats").child(currentUserId).removeEventListener(recentChatsListener);
        }
        if (userFamiliesListener != null) {
            databaseReference.child("user_families").child(currentUserId).removeEventListener(userFamiliesListener);
        }
        if (userProfileListener != null && currentUserModel != null) {
            usersReference.child(currentUserId).removeEventListener(userProfileListener);
        }
    }

    /**
     * Initialize Firebase references
     */
    private void initializeFirebase() {
        firebaseAuth = FirebaseAuth.getInstance();
        databaseReference = FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference();
        usersReference = databaseReference.child("users");
        chatsReference = databaseReference.child("chats");
        userFamiliesReference = databaseReference.child("user_families");

        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user == null) {
            Log.w(TAG, "User not authenticated, going to login");
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, com.myfamily.famapp.ui.auth.LoginActivity.class));
            finish();
            return;
        }
        currentUserId = user.getUid();

        // Load current user profile
        usersReference.child(currentUserId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                try {
                    UserModel userModel = dataSnapshot.getValue(UserModel.class);
                    if (userModel != null) {
                        Log.d(TAG, "UserModel loaded successfully");
                        currentUserModel = userModel;
                    } else {
                        Log.w(TAG, "UserModel is null, no familyId found");
                    }
                    
                    // Initialize views after getting user data
                    Log.d(TAG, "Initializing views...");
                    initializeViews();
                    setupToolbar();
                    setupRecyclerView();
                    setupFilterChips();
                    setupSearchBar();
                    setupFab();
                    loadRecentChats();
                    Log.d(TAG, "All initialization completed");
                } catch (Exception e) {
                    Log.e(TAG, "Error processing user data: " + e.getMessage(), e);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(ChatsActivity.this, "Failed to load user profile", Toast.LENGTH_SHORT).show();
                Log.e(TAG, "Failed to load user profile: " + databaseError.getMessage());
                finish();
            }
        });
    }

    /**
     * Initialize all views from layout
     */
    private void initializeViews() {
        chatsRecyclerView = findViewById(R.id.chatsRecyclerView);
        
        // Initialize filter chips
        filterAllChip = findViewById(R.id.filterAllChip);
        filterPrivateChip = findViewById(R.id.filterPrivateChip);
        filterGroupsChip = findViewById(R.id.filterGroupsChip);
        filterUnreadChip = findViewById(R.id.filterUnreadChip);
        progressBar = findViewById(R.id.progressBar);
        emptyStateTextView = findViewById(R.id.emptyStateTextView);
        fabNewChat = findViewById(R.id.fabNewChat);

        searchEditText = findViewById(R.id.searchEditText);
        clearSearchButton = findViewById(R.id.clearSearchButton);
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout);
        
        // Setup SwipeRefreshLayout
        if (swipeRefreshLayout != null) {
            swipeRefreshLayout.setColorSchemeResources(R.color.primary, R.color.primary_dark);
            swipeRefreshLayout.setOnRefreshListener(this::loadRecentChats);
        }

        // Mark views as initialized
        isViewsInitialized = true;
        
        Log.d(TAG, "Views initialized successfully");
    }

    /**
     * Setup toolbar with title
     */
    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            setSupportActionBar(toolbar);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle("Family Chat");
                // Remove subtitle
                getSupportActionBar().setSubtitle(null);
                // Remove back arrow
                getSupportActionBar().setDisplayHomeAsUpEnabled(false);
                getSupportActionBar().setDisplayShowHomeEnabled(false);
            }
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        try {
            Log.d(TAG, "Creating options menu");
            getMenuInflater().inflate(R.menu.menu_chats, menu);
            Log.d(TAG, "Menu inflated successfully");
            
            // Check if logout item exists
            MenuItem logoutItem = menu.findItem(R.id.action_logout);
            if (logoutItem != null) {
                Log.d(TAG, "Logout menu item found and visible: " + logoutItem.isVisible());
                logoutItem.setVisible(true);
                Log.d(TAG, "Logout menu item set to visible");
            } else {
                Log.e(TAG, "Logout menu item not found!");
            }
            
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Error creating options menu: " + e.getMessage(), e);
            return false;
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        Log.d(TAG, "Menu item selected: " + id);
        
        if (id == R.id.action_scan_qr) {
            Intent intent = new Intent(this, ScanQrActivity.class);
            startActivityForResult(intent, 102); // 102 is SCAN_QR_REQUEST
            return true;
        } else if (id == R.id.action_logout) {
            Log.d(TAG, "Logout menu item clicked");
            logout();
            return true;
        }
        
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 102 && resultCode == RESULT_OK && data != null) {
            String scannedValue = data.getStringExtra("scannedUid");
            handleScanResult(scannedValue);
        }
    }

    private void handleScanResult(String scannedValue) {
        if (scannedValue == null) return;

        // Pattern: FAMILYCHAT_USER:<uid>
        if (!scannedValue.startsWith("FAMILYCHAT_USER:")) {
            Toast.makeText(this, "Invalid QR code", Toast.LENGTH_SHORT).show();
            return;
        }

        String scannedUid = scannedValue.substring("FAMILYCHAT_USER:".length());
        
        if (scannedUid.equals(currentUserId)) {
            Toast.makeText(this, "This is your QR code", Toast.LENGTH_SHORT).show();
            return;
        }

        // Open scanned user's profile
        Intent intent = new Intent(this, UserProfileActivity.class);
        intent.putExtra("targetUserUid", scannedUid);
        intent.putExtra("isSelf", false);
        startActivity(intent);
    }

    /**
     * Setup filter chips
     */
    private void setupFilterChips() {
        // Set "All" as default active filter
        updateFilterChipAppearance(UnifiedChatAdapter.FILTER_ALL);
        
        // Set click listeners
        filterAllChip.setOnClickListener(v -> {
            applyFilter(UnifiedChatAdapter.FILTER_ALL);
        });
        
        filterPrivateChip.setOnClickListener(v -> {
            applyFilter(UnifiedChatAdapter.FILTER_PRIVATE);
        });
        
        filterGroupsChip.setOnClickListener(v -> {
            applyFilter(UnifiedChatAdapter.FILTER_GROUPS);
        });
        
        filterUnreadChip.setOnClickListener(v -> {
            applyFilter(UnifiedChatAdapter.FILTER_UNREAD);
        });
    }

    /**
     * Setup search bar functionality
     */
    private void setupSearchBar() {
        if (searchEditText != null) {
            searchEditText.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                    // Not needed
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    // Not needed
                }

                @Override
                public void afterTextChanged(Editable s) {
                    performSearch(s.toString());
                }
            });

            // Setup clear button
            if (clearSearchButton != null) {
                clearSearchButton.setOnClickListener(v -> {
                    clearSearch();
                });
            }
        }
    }

    /**
     * Perform search on chat items
     */
    private void performSearch(String query) {
        if (query == null || query.trim().isEmpty()) {
            // Show all filtered items
            if (unifiedChatAdapter != null) {
                unifiedChatAdapter.updateChatItems(filteredChatItems);
            }
            updateClearButtonVisibility(false);
            return;
        }

        // Show clear button when there's text
        updateClearButtonVisibility(true);

        // Filter the filteredChatItems based on search query
        List<UnifiedChatItem> searchResults = new ArrayList<>();
        String searchQuery = query.toLowerCase().trim();

        for (UnifiedChatItem item : filteredChatItems) {
            if (itemMatchesSearch(item, searchQuery)) {
                searchResults.add(item);
            }
        }

        // Update adapter with search results
        if (unifiedChatAdapter != null) {
            unifiedChatAdapter.updateChatItems(searchResults);
        }

        // Update empty state for search results
        updateSearchEmptyState(searchResults.isEmpty(), query);
    }

    /**
     * Check if chat item matches search query
     */
    private boolean itemMatchesSearch(UnifiedChatItem item, String query) {
        if (item == null || item.getTitle() == null) {
            return false;
        }

        String title = item.getTitle().toLowerCase();
        String lastMessage = item.getLastMessage() != null ? item.getLastMessage().toLowerCase() : "";

        // Search in title and last message
        return title.contains(query) || lastMessage.contains(query);
    }

    /**
     * Clear search
     */
    private void clearSearch() {
        if (searchEditText != null) {
            searchEditText.setText("");
            searchEditText.clearFocus();
        }
        updateClearButtonVisibility(false);
        
        // Restore the current filter view
        if (unifiedChatAdapter != null) {
            unifiedChatAdapter.updateChatItems(filteredChatItems);
        }
        updateEmptyStateMessage(getCurrentFilter());
    }

    /**
     * Update clear button visibility
     */
    private void updateClearButtonVisibility(boolean hasText) {
        if (clearSearchButton != null) {
            clearSearchButton.setVisibility(hasText ? View.VISIBLE : View.GONE);
        }
    }

    /**
     * Get current active filter
     */
    private int getCurrentFilter() {
        // This would need to be tracked, for now return FILTER_ALL
        return UnifiedChatAdapter.FILTER_ALL;
    }

    /**
     * Update empty state for search
     */
    private void updateSearchEmptyState(boolean isEmpty, String query) {
        if (isEmpty) {
            emptyStateTextView.setText("No chats found for \"" + query + "\"");
            emptyStateTextView.setVisibility(View.VISIBLE);
        } else {
            emptyStateTextView.setVisibility(View.GONE);
        }
    }

    /**
     * Apply filter and update chip appearance
     */
    private void applyFilter(int filter) {
        if (unifiedChatAdapter != null) {
            unifiedChatAdapter.applyFilter(filter);
            
            // Store the filtered items for search
            filteredChatItems = new ArrayList<>();
            for (UnifiedChatItem item : allChatItems) {
                boolean shouldInclude = false;
                
                switch (filter) {
                    case UnifiedChatAdapter.FILTER_ALL:
                        shouldInclude = true;
                        break;
                    case UnifiedChatAdapter.FILTER_PRIVATE:
                        shouldInclude = item.isPrivateChat();
                        break;
                    case UnifiedChatAdapter.FILTER_GROUPS:
                        shouldInclude = item.isGroupChat();
                        break;
                    case UnifiedChatAdapter.FILTER_UNREAD:
                        shouldInclude = item.getUnreadCount() > 0;
                        break;
                }
                
                if (shouldInclude) {
                    filteredChatItems.add(item);
                }
            }
            
            updateFilterChipAppearance(filter);
            updateEmptyStateMessage(filter);
            
            // Apply current search if there's text in search box
            if (searchEditText != null && searchEditText.getText() != null) {
                String searchText = searchEditText.getText().toString().trim();
                if (!searchText.isEmpty()) {
                    performSearch(searchText);
                }
            }
        }
    }

    /**
     * Update filter chip appearance based on active filter
     */
    private void updateFilterChipAppearance(int activeFilter) {
        // Reset all chips to inactive state
        filterAllChip.setTextColor(getResources().getColor(R.color.text_medium));
        filterAllChip.setBackgroundResource(R.drawable.circle_background);
        
        filterPrivateChip.setTextColor(getResources().getColor(R.color.text_medium));
        filterPrivateChip.setBackgroundResource(R.drawable.circle_background);
        
        filterGroupsChip.setTextColor(getResources().getColor(R.color.text_medium));
        filterGroupsChip.setBackgroundResource(R.drawable.circle_background);
        
        filterUnreadChip.setTextColor(getResources().getColor(R.color.text_medium));
        filterUnreadChip.setBackgroundResource(R.drawable.circle_background);
        
        // Set active chip
        switch (activeFilter) {
            case UnifiedChatAdapter.FILTER_ALL:
                filterAllChip.setTextColor(getResources().getColor(R.color.white));
                filterAllChip.setBackgroundResource(R.drawable.badge_group);
                break;
            case UnifiedChatAdapter.FILTER_PRIVATE:
                filterPrivateChip.setTextColor(getResources().getColor(R.color.white));
                filterPrivateChip.setBackgroundResource(R.drawable.badge_group);
                break;
            case UnifiedChatAdapter.FILTER_GROUPS:
                filterGroupsChip.setTextColor(getResources().getColor(R.color.white));
                filterGroupsChip.setBackgroundResource(R.drawable.badge_group);
                break;
            case UnifiedChatAdapter.FILTER_UNREAD:
                filterUnreadChip.setTextColor(getResources().getColor(R.color.white));
                filterUnreadChip.setBackgroundResource(R.drawable.badge_group);
                break;
        }
    }

    /**
     * Update empty state message based on active filter
     */
    private void updateEmptyStateMessage(int filter) {
        if (allChatItems.isEmpty()) {
            emptyStateTextView.setText("No chats yet.\nStart a private chat or create/join a family group!");
        } else if (unifiedChatAdapter.getItemCount() == 0) {
            switch (filter) {
                case UnifiedChatAdapter.FILTER_PRIVATE:
                    emptyStateTextView.setText("No private chats yet.");
                    break;
                case UnifiedChatAdapter.FILTER_GROUPS:
                    emptyStateTextView.setText("No families yet.\nCreate or join a family to start chatting!");
                    break;
                case UnifiedChatAdapter.FILTER_UNREAD:
                    emptyStateTextView.setText("No unread chats.");
                    break;
                default:
                    emptyStateTextView.setText("No chats found.");
                    break;
            }
        }
    }

    /**
     * Setup RecyclerView with adapter and layout manager
     */
    private void setupRecyclerView() {
        allChatItems = new ArrayList<>();
        filteredChatItems = new ArrayList<>();
        unifiedChatAdapter = new UnifiedChatAdapter(allChatItems, new UnifiedChatAdapter.OnUnifiedChatClickListener() {
            @Override
            public void onUnifiedChatClick(UnifiedChatItem chatItem) {
                if (chatItem.isPrivateChat()) {
                    openPrivateChat(chatItem);
                } else {
                    openFamilyGroupChat(chatItem);
                }
            }
            
            @Override
            public void onProfileClick(UnifiedChatItem chatItem) {
                openUserProfile(chatItem);
            }
        }, this);

        chatsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        chatsRecyclerView.setAdapter(unifiedChatAdapter);
    }

    /**
     * Setup Floating Action Button
     */
    private void setupFab() {
        try {
            Log.d(TAG, "Setting up FAB");
            
            if (fabNewChat != null) {
                Log.d(TAG, "FAB found, setting click listener");
                fabNewChat.setOnClickListener(v -> {
                    Log.d(TAG, "FAB clicked - showing options");
                    showFabOptions();
                });
            } else {
                Log.e(TAG, "FAB not found in layout");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error setting up FAB: " + e.getMessage(), e);
        }
    }

    /**
     * Show FAB options dialog
     */
    private void showFabOptions() {
        String[] options = {"Add Friends (Email/Phone)", "Start Private Chat", "Create Family", "Join Family", "Create Family Post"};
        
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Choose Action");
        builder.setItems(options, (dialog, which) -> {
            switch (which) {
                case 0: // Add Friends
                    startActivity(new Intent(ChatsActivity.this, AddFriendsActivity.class));
                    break;
                case 1: // Start Private Chat
                    startPrivateChat();
                    break;
                case 2: // Create Family
                    Intent createIntent = new Intent(ChatsActivity.this, FamilySetupActivity.class);
                    createIntent.putExtra("setup_action", "create");
                    startActivity(createIntent);
                    break;
                case 3: // Join Family
                    Intent joinIntent = new Intent(ChatsActivity.this, FamilySetupActivity.class);
                    joinIntent.putExtra("setup_action", "join");
                    startActivity(joinIntent);
                    break;
                case 4: // Create Family Post
                    if (currentUserModel != null && currentUserModel.getFamilyId() != null) {
                        Intent postIntent = new Intent(ChatsActivity.this, FamilyPostsActivity.class);
                        postIntent.putExtra("familyId", currentUserModel.getFamilyId());
                        startActivity(postIntent);
                    } else {
                        Toast.makeText(this, "Please join or create a family first", Toast.LENGTH_SHORT).show();
                    }
                    break;
            }
        });
        builder.show();
    }

    /**
     * Start private chat - opens user selection list
     */
    private void startPrivateChat() {
        try {
            Log.d(TAG, "Opening users list for private chat selection");
            
            // Open UsersListActivity to select a family member for private chat
            Intent intent = new Intent(this, UsersListActivity.class);
            startActivity(intent);
            
        } catch (Exception e) {
            Log.e(TAG, "Error opening users list: " + e.getMessage(), e);
            Toast.makeText(this, "Failed to open users list", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Unified list combiner to avoid duplicates and handle real-time updates
     */
    private void combineAndRefreshList() {
        allChatItems.clear();
        allChatItems.addAll(familyChatItems);
        allChatItems.addAll(privateChatItems);
        
        // Remove duplicates if any (by chatId)
        java.util.Map<String, UnifiedChatItem> uniqueItems = new java.util.LinkedHashMap<>();
        for (UnifiedChatItem item : allChatItems) {
            uniqueItems.put(item.getId(), item);
        }
        allChatItems.clear();
        allChatItems.addAll(uniqueItems.values());
        
        sortChatItems();
        updateRecentChatsUI();
        
        // Stop loading state
        progressBar.setVisibility(View.GONE);
        if (swipeRefreshLayout != null) {
            swipeRefreshLayout.setRefreshing(false);
        }
    }

    /**
     * Load recent chats from both families and individual chats
     */
    private void loadRecentChats() {
        if (currentUserId == null) return;
        Log.d(TAG, "=== LOAD RECENT CHATS ===");
        
        if (swipeRefreshLayout != null) swipeRefreshLayout.setRefreshing(true);
        familyChatItems.clear();
        
        // Load all families from user_families (multi-family support)
        if (userFamiliesListener != null) {
            userFamiliesReference.child(currentUserId).removeEventListener(userFamiliesListener);
        }
        
        userFamiliesListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                try {
                    familyChatItems.clear();
                    if (!dataSnapshot.exists()) {
                        Log.d(TAG, "User belongs to no families");
                        loadPrivateChats();
                        combineAndRefreshList();
                        return;
                    }

                    final int totalFamilies = (int) dataSnapshot.getChildrenCount();
                    final AtomicInteger loadedFamilies = new AtomicInteger(0);
                    Log.d(TAG, "Loading " + totalFamilies + " families from user_families");

                    for (DataSnapshot familySnapshot : dataSnapshot.getChildren()) {
                        String familyId = familySnapshot.child("familyId").getValue(String.class);
                        String familyName = familySnapshot.child("familyName").getValue(String.class);
                        String familyCode = familySnapshot.child("familyCode").getValue(String.class);
                        String role = familySnapshot.child("role").getValue(String.class);
                        Long joinedAt = familySnapshot.child("joinedAt").getValue(Long.class);
                        
                        if (familyId != null && familyName != null) {
                            loadLatestMessageForFamily(familyId, familyName, familyCode, role, joinedAt != null ? joinedAt : System.currentTimeMillis(), 
                                totalFamilies, loadedFamilies);
                        } else {
                            if (loadedFamilies.incrementAndGet() == totalFamilies) {
                                combineAndRefreshList();
                            }
                        }
                    }
                    
                    // Also load private chats (this will update its own list and then combine)
                    loadPrivateChats();
                    
                } catch (Exception e) {
                    Log.e(TAG, "Error loading user families: " + e.getMessage(), e);
                    loadPrivateChats();
                    combineAndRefreshList();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Database error loading user families: " + databaseError.getMessage());
                loadPrivateChats();
                combineAndRefreshList();
            }
        };
        userFamiliesReference.child(currentUserId).addValueEventListener(userFamiliesListener);
    }

    /**
     * Load private chats from recent_chats node
     */
    private void loadPrivateChats() {
        Log.d(TAG, "=== LOAD PRIVATE CHATS ===");
        
        if (recentChatsListener != null) {
            databaseReference.child("recent_chats").child(currentUserId).removeEventListener(recentChatsListener);
        }
        
        DatabaseReference recentChatsReference = databaseReference.child("recent_chats").child(currentUserId);
        recentChatsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                boolean hasSelfChat = false;
                if (dataSnapshot.exists()) {
                    Log.d(TAG, "Found " + dataSnapshot.getChildrenCount() + " recent chat items");
                    
                    for (DataSnapshot chatSnapshot : dataSnapshot.getChildren()) {
                        String chatId = chatSnapshot.getKey();
                        String chatType = chatSnapshot.child("chatType").getValue(String.class);
                        
                        // Only process private chats
                        if ("private".equals(chatType)) {
                            String otherUserId = chatSnapshot.child("otherUserId").getValue(String.class);
                            String otherUserName = chatSnapshot.child("otherUserName").getValue(String.class);
                            String lastMessage = chatSnapshot.child("lastMessage").getValue(String.class);
                            Long lastTimestamp = chatSnapshot.child("lastTimestamp").getValue(Long.class);
                            String lastMessageType = chatSnapshot.child("lastMessageType").getValue(String.class);
                            
                            if (currentUserId != null && currentUserId.equals(otherUserId)) {
                                hasSelfChat = true;
                            }
                            
                            if (otherUserId != null && otherUserName != null) {
                                Log.d(TAG, "Loading private chat: " + otherUserName);
                                
                                // Create UnifiedChatItem for private chat
                                UnifiedChatItem privateChatItem = new UnifiedChatItem(
                                    chatId,
                                    otherUserName,
                                    "video".equals(lastMessageType) ? "📹 Video" : (lastMessage != null ? lastMessage : "No messages yet"),
                                    lastTimestamp != null ? lastTimestamp : System.currentTimeMillis(),
                                    otherUserId,
                                    "" // otherUserEmail - not needed for recent chats
                                );
                                
                                 // Fetch profile image for other user
                                usersReference.child(otherUserId).child("profileImage").addListenerForSingleValueEvent(new ValueEventListener() {
                                    @Override
                                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                                        String imageUrl = snapshot.getValue(String.class);
                                        privateChatItem.setProfileImageUrl(imageUrl);
                                        if (unifiedChatAdapter != null) {
                                            unifiedChatAdapter.notifyDataSetChanged();
                                        }
                                    }
                                    @Override
                                    public void onCancelled(@NonNull DatabaseError error) {}
                                });
                                
                                privateChatItems.add(privateChatItem);
                            }
                        }
                    }
                    
                    Log.d(TAG, "Private chats loaded: " + privateChatItems.size());
                    
                    addMessageYourselfItemIfNeeded(hasSelfChat);
                    combineAndRefreshList();
                } else {
                    Log.d(TAG, "No recent chats found");
                    addMessageYourselfItemIfNeeded(hasSelfChat);
                    combineAndRefreshList();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Failed to load private chats: " + databaseError.getMessage());
                combineAndRefreshList();
            }
        };
        recentChatsReference.addValueEventListener(recentChatsListener);
    }

    /**
     * Add Message Yourself item if it doesn't already exist
     */
    private void addMessageYourselfItemIfNeeded(boolean alreadyLoaded) {
        if (alreadyLoaded) return;
        
        // Prevent duplicates if already added manually or from other sources
        String selfId = "private_" + currentUserId;
        for (UnifiedChatItem item : privateChatItems) {
            if (selfId.equals(item.getId())) return;
            if (currentUserId.equals(item.getOtherUserId())) return;
        }

        if (currentUserModel != null) {
            String userName = (currentUserModel.getFullName() != null && !currentUserModel.getFullName().trim().isEmpty()) ? currentUserModel.getFullName() : "Me";
            UnifiedChatItem selfChatItem = new UnifiedChatItem(
                "private_" + currentUserId,
                userName + " (You)",
                "Message yourself",
                System.currentTimeMillis(),
                currentUserId,
                currentUserModel.getEmail() != null ? currentUserModel.getEmail() : ""
            );
            
            // Set current user's profile image
            if (currentUserModel.getProfileImage() != null) {
                selfChatItem.setProfileImageUrl(currentUserModel.getProfileImage());
            }
            
            privateChatItems.add(selfChatItem);
            Log.d(TAG, "Added default message yourself item to private chats");
        }
    }

    /**
     * Load latest message for a specific family
     */
    private void loadLatestMessageForFamily(String familyId, String familyName, String familyCode, String role, long joinedAt, 
                                           final int totalFamilies, final AtomicInteger loadedFamilies) {
        DatabaseReference familyChatReference = databaseReference.child("familyChats").child(familyId).child("messages");
        
        familyChatReference.orderByChild("timestamp").limitToLast(1).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                try {
                    String lastMessage = "No messages yet";
                    long lastMessageTime = joinedAt; // Use joinedAt as fallback
                    
                    if (dataSnapshot.exists() && dataSnapshot.getChildrenCount() > 0) {
                        for (DataSnapshot messageSnapshot : dataSnapshot.getChildren()) {
                            GroupMessageModel message = messageSnapshot.getValue(GroupMessageModel.class);
                            if (message != null) {
                                if ("video".equals(message.getType())) {
                                    lastMessage = "📹 Video";
                                } else if (message.getMessage() != null) {
                                    lastMessage = message.getMessage();
                                }
                                lastMessageTime = message.getTimestamp();
                                break;
                            }
                        }
                    }
                    
                    // Create unified chat item for this family
                    UnifiedChatItem familyChat = new UnifiedChatItem(
                        familyId, 
                        familyName, 
                        lastMessage, 
                        lastMessageTime,
                        familyId, 
                        familyCode, 
                        role
                    );
                    
                    // Fetch family image
                    databaseReference.child("families").child(familyId).child("familyImage").addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot snapshot) {
                            String imageUrl = snapshot.getValue(String.class);
                            familyChat.setProfileImageUrl(imageUrl);
                            if (unifiedChatAdapter != null) {
                                unifiedChatAdapter.notifyDataSetChanged();
                            }
                        }
                        @Override
                        public void onCancelled(@NonNull DatabaseError error) {}
                    });
                    
                    familyChatItems.add(familyChat);
                    Log.d(TAG, "Added family chat item: " + familyName + " with last message: " + lastMessage);
                    
                } catch (Exception e) {
                    Log.e(TAG, "Error processing family message: " + e.getMessage(), e);
                } finally {
                    // Check if all families are loaded
                    if (loadedFamilies.incrementAndGet() == (int)totalFamilies) {
                        Log.d(TAG, "All families loaded, loading private chats");
                        loadPrivateChats();
                    }
                    combineAndRefreshList();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Failed to load family messages: " + databaseError.getMessage());
                // Still increment counter to avoid hanging
                if (loadedFamilies.incrementAndGet() == totalFamilies) {
                    Log.d(TAG, "All families loaded (with errors), updating UI");
                    sortChatItems();
                    updateRecentChatsUI();
                    progressBar.setVisibility(View.GONE);
                }
            }
        });
    }

    /**
        }

        @Override
        public void onCancelled(@NonNull DatabaseError databaseError) {
            Log.e(TAG, "Failed to load family messages: " + databaseError.getMessage());
            // Still increment counter to avoid hanging
            if (loadedFamilies.incrementAndGet() == totalFamilies) {
                Log.d(TAG, "All families loaded (with errors), updating UI");
                sortChatItems();
                updateRecentChatsUI();
                progressBar.setVisibility(View.GONE);
            }
        }
    });
    }

    /**
     * Open private chat for the selected user
     */
    private void openPrivateChat(UnifiedChatItem chatItem) {
        Intent intent = new Intent(this, PrivateChatActivity.class);
        intent.putExtra("otherUserId", chatItem.getOtherUserId());
        intent.putExtra("otherUserName", chatItem.getTitle());
        intent.putExtra("otherUserEmail", chatItem.getOtherUserEmail());
        startActivity(intent);
    }

    /**
     * Open family group chat
     */
    private void openFamilyGroupChat(UnifiedChatItem chatItem) {
        Intent intent = new Intent(this, FamilyGroupChatActivity.class);
        intent.putExtra("familyId", chatItem.getChatId());
        intent.putExtra("familyName", chatItem.getTitle());
        startActivity(intent);
    }

    /**
     * Open user or family profile options (Popup Menu)
     */
    private void openUserProfile(UnifiedChatItem chatItem) {
        // Find anchor view for PopupMenu
        int position = allChatItems.indexOf(chatItem);
        View anchor = chatsRecyclerView.getLayoutManager().findViewByPosition(position);
        if (anchor == null) return;
        
        View avatarView = anchor.findViewById(R.id.avatarImageView);
        if (avatarView == null || avatarView.getVisibility() == View.GONE) {
            avatarView = anchor.findViewById(R.id.avatarTextView);
        }
        if (avatarView == null) avatarView = anchor;

        androidx.appcompat.widget.PopupMenu popupMenu = new androidx.appcompat.widget.PopupMenu(this, avatarView);

        if (chatItem.isGroupChat()) {
            // Group Chat Profile
            popupMenu.getMenu().add("View Family Profile");
            
            // Check if current user is admin/creator of the family
            // We'll fetch this from the family node to be safe
            popupMenu.setOnMenuItemClickListener(item -> {
                if ("View Family Profile".equals(item.getTitle())) {
                    Intent intent = new Intent(this, com.myfamily.famapp.ui.family.FamilyProfileActivity.class);
                    intent.putExtra("familyId", chatItem.getChatId());
                    intent.putExtra("familyName", chatItem.getTitle());
                    startActivity(intent);
                } else if ("Edit Family Profile".equals(item.getTitle())) {
                    Intent intent = new Intent(this, com.myfamily.famapp.ui.family.EditFamilyProfileActivity.class);
                    intent.putExtra("familyId", chatItem.getChatId());
                    startActivity(intent);
                }
                return true;
            });

            // Fetch family creator info to decide whether to show "Edit"
            databaseReference.child("families").child(chatItem.getChatId()).child("createdBy").addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    String createdBy = snapshot.getValue(String.class);
                    if (currentUserId != null && currentUserId.equals(createdBy)) {
                        popupMenu.getMenu().add("Edit Family Profile");
                    }
                    popupMenu.show();
                }
                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    popupMenu.show();
                }
            });
        } else {
            // Private/Self Chat Profile
            popupMenu.getMenu().add("View Profile");
            
            boolean isSelf = currentUserId.equals(chatItem.getOtherUserId());
            if (isSelf) {
                popupMenu.getMenu().add("Edit Profile");
            }

            popupMenu.setOnMenuItemClickListener(item -> {
                String title = item.getTitle().toString();
                if ("View Profile".equals(title)) {
                    Intent intent = new Intent(this, UserProfileActivity.class);
                    intent.putExtra("targetUserUid", chatItem.getOtherUserId());
                    intent.putExtra("isSelf", isSelf);
                    startActivity(intent);
                } else if ("Edit Profile".equals(title)) {
                    Intent intent = new Intent(this, EditProfileActivity.class);
                    intent.putExtra("targetUserUid", chatItem.getOtherUserId());
                    startActivity(intent);
                }
                return true;
            });
            popupMenu.show();
        }
    }

    /**
     * Sort chat items by timestamp (newest first)
     */
    private void sortChatItems() {
        Collections.sort(allChatItems, (o1, o2) -> Long.compare(o2.getTimestamp(), o1.getTimestamp()));
    }

    /**
     * Update UI with loaded chats
     */
    private void updateRecentChatsUI() {
        if (!isViewsInitialized) return;

        runOnUiThread(() -> {
            progressBar.setVisibility(View.GONE);
            
            if (allChatItems.isEmpty()) {
                emptyStateTextView.setVisibility(View.VISIBLE);
                chatsRecyclerView.setVisibility(View.GONE);
            } else {
                emptyStateTextView.setVisibility(View.GONE);
                chatsRecyclerView.setVisibility(View.VISIBLE);
                
                // Initialize filtered items with all items initially
                filteredChatItems = new ArrayList<>(allChatItems);
                
                if (unifiedChatAdapter != null) {
                    unifiedChatAdapter.updateChatItems(allChatItems);
                }
            }
        });
    }

    /**
     * Logout user and navigate to login screen
     */
    private void logout() {
        try {
            Log.d(TAG, "Logout initiated");
            
            // Show confirmation dialog
            androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
            builder.setTitle("Logout");
            builder.setMessage("Are you sure you want to logout?");
            builder.setPositiveButton("Logout", (dialog, which) -> {
                try {
                    // Uninitialize ZEGO Call Service
                    com.myfamily.famapp.utils.ZegoCallManager.getInstance().unInit();
                    
                    // Sign out from Firebase
                    FirebaseAuth.getInstance().signOut();
                    Log.d(TAG, "Firebase sign out successful");
                    
                    // Navigate to LoginActivity
                    Intent intent = new Intent(ChatsActivity.this, com.myfamily.famapp.ui.auth.LoginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                    
                    Log.d(TAG, "Logout completed successfully");
                } catch (Exception e) {
                    Log.e(TAG, "Error during logout: " + e.getMessage(), e);
                    Toast.makeText(this, "Error during logout", Toast.LENGTH_SHORT).show();
                }
            });
            builder.setNegativeButton("Cancel", (dialog, which) -> {
                dialog.dismiss();
            });
            
            androidx.appcompat.app.AlertDialog dialog = builder.create();
            dialog.show();
            
        } catch (Exception e) {
            Log.e(TAG, "Error showing logout dialog: " + e.getMessage(), e);
            Toast.makeText(this, "Error showing logout dialog", Toast.LENGTH_SHORT).show();
        }
    }
}
