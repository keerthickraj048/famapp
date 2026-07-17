package com.myfamily.famapp.ui.chat;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewPropertyAnimator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.ChildEventListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;
import com.google.firebase.database.ValueEventListener;
import com.myfamily.famapp.R;
import com.myfamily.famapp.adapters.GroupMessageAdapter;
import com.myfamily.famapp.models.GroupMessageModel;
import com.myfamily.famapp.models.UserModel;
import com.myfamily.famapp.ui.family.FamilySetupActivity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.DocumentSnapshot;
import android.net.Uri;
import android.provider.MediaStore;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import com.myfamily.famapp.utils.CloudinaryUploadHelper;
import com.myfamily.famapp.utils.VideoValidationHelper;
import java.io.File;

/**
 * Activity for Family Group Chat
 */
public class FamilyGroupChatActivity extends AppCompatActivity {

    // UI Components
    private Toolbar toolbar;
    private RecyclerView messagesRecyclerView;
    private EditText messageEditText;
    private ImageButton sendButton;
    private ImageButton attachVideoButton;
    private TextView emptyStateTextView;
    private Toolbar selectionToolbar;

    // Firebase
    private FirebaseAuth firebaseAuth;
    private DatabaseReference databaseReference;
    private DatabaseReference familyMessagesReference;

    // Data
    private List<GroupMessageModel> messagesList;
    private GroupMessageAdapter messagesAdapter;

    // Current user
    private String currentUserId;
    private String currentUserName;
    private String currentFamilyId;
    private String familyName;
    private String familyCreatorId;
    private boolean isGroupCallActive = false;
    private String activeGroupCallType = null;
    private String activeCallStartedByName = null;
    private CloudinaryUploadHelper cloudinaryUploadHelper;

    // Call UI
    private View callBanner;
    private TextView callBannerText;
    private Button joinCallButton;

    // Firestore
    private FirebaseFirestore firestore;
    private ListenerRegistration callListener;

    private static final String TAG = "FamilyGroupChatActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        try {
            setContentView(R.layout.activity_family_group_chat);
            Log.d(TAG, "Layout set successfully");
        } catch (Exception e) {
            Log.e(TAG, "Error setting layout: " + e.getMessage());
            finish();
            return;
        }

        try {
            // Initialize Firebase
            firebaseAuth = FirebaseAuth.getInstance();
            databaseReference = FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference();
            Log.d(TAG, "Firebase initialized successfully");
        } catch (Exception e) {
            Log.e(TAG, "Error initializing Firebase: " + e.getMessage());
            Toast.makeText(this, "Firebase initialization failed", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        try {
            // Get current user
            FirebaseUser currentUser = firebaseAuth.getCurrentUser();
            if (currentUser == null) {
                Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            currentUserId = currentUser.getUid();
            Log.d(TAG, "Current user found: " + currentUserId);
        } catch (Exception e) {
            Log.e(TAG, "Error getting current user: " + e.getMessage());
            Toast.makeText(this, "User authentication failed", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        try {
            // Get familyId from intent
            Intent intent = getIntent();
            if (intent != null && intent.hasExtra("familyId")) {
                currentFamilyId = intent.getStringExtra("familyId");
                Log.d(TAG, "FamilyId received from intent: " + currentFamilyId);
            } else {
                Log.w(TAG, "No familyId in intent, will load from user profile");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getting familyId from intent: " + e.getMessage());
        }

        try {
            // Initialize views
            initializeViews();
            Log.d(TAG, "Views initialized successfully");
        } catch (Exception e) {
            Log.e(TAG, "Error initializing views: " + e.getMessage());
            Toast.makeText(this, "UI initialization failed", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        
        try {
            // Load current user and validate family access
            loadCurrentUserAndValidate();
            Log.d(TAG, "User validation started");
        } catch (Exception e) {
            Log.e(TAG, "Error in user validation: " + e.getMessage());
            Toast.makeText(this, "User validation failed", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
    }

    /**
     * Initialize all views from layout
     */
    private void initializeViews() {
        toolbar = findViewById(R.id.toolbar);
        messagesRecyclerView = findViewById(R.id.messagesRecyclerView);
        messageEditText = findViewById(R.id.messageEditText);
        sendButton = findViewById(R.id.sendButton);
        attachVideoButton = findViewById(R.id.attachVideoButton);
        emptyStateTextView = findViewById(R.id.emptyStateTextView);
        selectionToolbar = findViewById(R.id.selectionToolbar);
        setupSelectionToolbar();
        
        // Initialize Cloudinary helper
        cloudinaryUploadHelper = new CloudinaryUploadHelper();
        
        // Check if all views are found
        if (toolbar == null) {
            Log.e(TAG, "Toolbar not found in layout");
            throw new RuntimeException("Toolbar not found in layout");
        }
        if (messagesRecyclerView == null) {
            Log.e(TAG, "Messages RecyclerView not found in layout");
            throw new RuntimeException("Messages RecyclerView not found in layout");
        }
        if (messageEditText == null) {
            Log.e(TAG, "Message EditText not found in layout");
            throw new RuntimeException("Message EditText not found in layout");
        }
        if (sendButton == null) {
            Log.e(TAG, "Send button not found in layout");
            throw new RuntimeException("Send button not found in layout");
        }
        if (emptyStateTextView == null) {
            Log.e(TAG, "Empty state TextView not found in layout");
            throw new RuntimeException("Empty state TextView not found in layout");
        }

        // Initialize Call Banner Views
        callBanner = findViewById(R.id.callBanner);
        callBannerText = findViewById(R.id.callBannerText);
        joinCallButton = findViewById(R.id.joinCallButton);
        
        if (joinCallButton != null) {
            joinCallButton.setOnClickListener(v -> joinGroupCall());
        }
        
        // Initialize Firestore
        firestore = FirebaseFirestore.getInstance();

        Log.d(TAG, "All views found successfully");
        
        // Listen for group call status changes
        listenForGroupCallStatus();
    }

    /**
     * Listens for changes in the family's group call status
     */
    private void listenForGroupCallStatus() {
        if (currentFamilyId == null) return;
        
        if (callListener != null) {
            callListener.remove();
        }

        callListener = firestore.collection("families").document(currentFamilyId)
                .addSnapshotListener((snapshot, e) -> {
                    if (e != null) {
                        Log.e(TAG, "Listen failed.", e);
                        return;
                    }

                    if (snapshot != null && snapshot.exists()) {
                        Map<String, Object> activeCall = (Map<String, Object>) snapshot.get("activeCall");
                        if (activeCall != null) {
                            isGroupCallActive = Boolean.TRUE.equals(activeCall.get("isCallActive"));
                            activeGroupCallType = (String) activeCall.get("callType");
                            activeCallStartedByName = (String) activeCall.get("startedByName");
                        } else {
                            isGroupCallActive = false;
                            activeGroupCallType = null;
                            activeCallStartedByName = null;
                        }
                        
                        // Get creator ID for Admin checks
                        familyCreatorId = snapshot.getString("createdBy");
                        
                        updateCallUI();
                    }
                });
    }

    /**
     * Updates the call banner and toolbar based on active call status
     */
    private void updateCallUI() {
        if (isGroupCallActive) {
            if (callBanner != null) {
                callBanner.setVisibility(View.VISIBLE);
                String type = "video".equalsIgnoreCase(activeGroupCallType) ? "Video" : "Voice";
                callBannerText.setText("Ongoing " + type + " Call - Tap to join");
                
                // Animate banner entry
                callBanner.setAlpha(0f);
                callBanner.animate().alpha(1f).setDuration(500).start();
            }
            if (getSupportActionBar() != null) {
                getSupportActionBar().setSubtitle("Ongoing Call by " + (activeCallStartedByName != null ? activeCallStartedByName : "Admin"));
            }
        } else {
            if (callBanner != null) {
                callBanner.setVisibility(View.GONE);
            }
            if (getSupportActionBar() != null) {
                getSupportActionBar().setSubtitle("Family Group Chat");
            }
        }
        invalidateOptionsMenu();
    }

    /**
     * Setup the contextual selection toolbar
     */
    private void setupSelectionToolbar() {
        if (selectionToolbar == null) return;
        
        selectionToolbar.inflateMenu(R.menu.menu_selection);
        selectionToolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_delete) {
                showDeleteConfirmation();
                return true;
            }
            return false;
        });

        selectionToolbar.setNavigationOnClickListener(v -> {
            if (messagesAdapter != null) {
                messagesAdapter.clearSelection();
            }
        });
    }

    private void showDeleteConfirmation() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Delete for me")
            .setMessage("Are you sure you want to delete selected messages for you? They will still be visible to other family members.")
            .setPositiveButton("Delete", (dialog, which) -> deleteSelectedMessages())
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void deleteSelectedMessages() {
        if (messagesAdapter == null || currentFamilyId == null) return;
        
        java.util.Set<String> selectedIds = messagesAdapter.getSelectedMessageIds();
        if (selectedIds == null || selectedIds.isEmpty()) return;
        
        DatabaseReference messagesRef = databaseReference.child("familyChats").child(currentFamilyId).child("messages");
        
        for (String messageId : selectedIds) {
            DatabaseReference msgRef = messagesRef.child(messageId);
            msgRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    GroupMessageModel msg = snapshot.getValue(GroupMessageModel.class);
                    if (msg != null) {
                        java.util.List<String> deletedFor = msg.getDeletedForUsers();
                        if (deletedFor == null) deletedFor = new java.util.ArrayList<>();
                        
                        if (!deletedFor.contains(currentUserId)) {
                            deletedFor.add(currentUserId);
                            msgRef.child("deletedForUsers").setValue(deletedFor);
                        }
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {}
            });
            
            // Locally hide it immediately
            int index = -1;
            for (int i = 0; i < messagesList.size(); i++) {
                if (messagesList.get(i).getMessageId().equals(messageId)) {
                    index = i;
                    break;
                }
            }
            if (index != -1) {
                messagesList.remove(index);
                messagesAdapter.notifyItemRemoved(index);
            }
        }
        
        messagesAdapter.clearSelection();
        updateEmptyState();
        Toast.makeText(this, "Messages deleted for you", Toast.LENGTH_SHORT).show();
    }

    /**
     * Load current user profile and validate family access
     */
    private void loadCurrentUserAndValidate() {
        // First check if we have a familyId from intent (multi-family support)
        if (currentFamilyId != null && !currentFamilyId.trim().isEmpty()) {
            Log.d(TAG, "Using familyId from intent: " + currentFamilyId);
            
            // Load user profile for name only
            databaseReference.child("users").child(currentUserId).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                    UserModel currentUserModel = dataSnapshot.getValue(UserModel.class);
                    
                    if (currentUserModel != null) {
                        currentUserName = currentUserModel.getFullName();
                        if (currentUserName == null || currentUserName.trim().isEmpty()) {
                            currentUserName = currentUserModel.getEmail();
                            if (currentUserName != null && currentUserName.contains("@")) {
                                currentUserName = currentUserName.substring(0, currentUserName.indexOf("@"));
                            }
                        }
                    }
                    
                    if (currentUserName == null || currentUserName.trim().isEmpty()) {
                        currentUserName = "User";
                    }
                    
                    Log.d(TAG, "Current user name: " + currentUserName);
                    
                    // Load optional family name for better title
                    loadFamilyName();
                    
                    // Initialize chat after validation
                    initializeChat();
                }

                @Override
                public void onCancelled(@NonNull DatabaseError databaseError) {
                    Log.e(TAG, "Failed to load user profile: " + databaseError.getMessage());
                    // Continue with default name
                    currentUserName = "User";
                    
                    // Load optional family name for better title
                    loadFamilyName();
                    
                    // Initialize chat after validation
                    initializeChat();
                }
            });
        } else {
            // Fallback: Check user profile for familyId (old single-family approach)
            databaseReference.child("users").child(currentUserId).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                    UserModel currentUserModel = dataSnapshot.getValue(UserModel.class);
                    
                    if (currentUserModel == null) {
                        Toast.makeText(FamilyGroupChatActivity.this, "User profile not found", Toast.LENGTH_SHORT).show();
                        finish();
                        return;
                    }

                    currentUserName = currentUserModel.getFullName();
                    currentFamilyId = currentUserModel.getFamilyId();
                    
                    if (currentFamilyId == null || currentFamilyId.trim().isEmpty()) {
                        Toast.makeText(FamilyGroupChatActivity.this, "Please create or join a family first", Toast.LENGTH_LONG).show();
                        Intent intent = new Intent(FamilyGroupChatActivity.this, FamilySetupActivity.class);
                        startActivity(intent);
                        finish();
                        return;
                    }

                    Log.d(TAG, "Using familyId from user profile: " + currentFamilyId);

                    // Load optional family name for better title
                    loadFamilyName();
                    
                    initializeChat();
                }

                @Override
                public void onCancelled(@NonNull DatabaseError databaseError) {
                    Toast.makeText(FamilyGroupChatActivity.this, "Failed to load user profile: " + databaseError.getMessage(), Toast.LENGTH_SHORT).show();
                    finish();
                }
            });
        }
    }

    /**
     * Load family name for better toolbar title
     */
    private void loadFamilyName() {
        if (currentFamilyId == null) return;
        
        databaseReference.child("families").child(currentFamilyId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    // Load family name
                    String name = dataSnapshot.child("familyName").getValue(String.class);
                    if (name != null && !name.trim().isEmpty()) {
                        familyName = name;
                    } else {
                        familyName = "Family Group";
                    }
                    
                    // Critical: Load creator ID for Admin checks (Call Buttons)
                    familyCreatorId = dataSnapshot.child("createdBy").getValue(String.class);
                    Log.d(TAG, "Loaded family creator ID: " + familyCreatorId);
                } else {
                    familyName = "Family Group";
                }
                
                setupToolbar();
                invalidateOptionsMenu(); // Refresh menu to show/hide call buttons
                initializeChat(); // Ensure chat is initialized after metadata is loaded
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.w(TAG, "Failed to load family data: " + databaseError.getMessage());
                familyName = "Family Group";
                setupToolbar();
                initializeChat();
            }
        });
    }

    /**
     * Initialize chat after validation passes
     */
    private void initializeChat() {
        if (currentFamilyId == null || currentFamilyId.trim().isEmpty()) {
            Log.e(TAG, "Cannot initialize chat: familyId is null");
            Toast.makeText(this, "Error: You are not assigned to a family yet.", Toast.LENGTH_LONG).show();
            return;
        }

        // Setup family messages reference
        familyMessagesReference = databaseReference.child("familyChats").child(currentFamilyId).child("messages");

        // Setup RecyclerView
        setupRecyclerView();
        
        // Setup toolbar with family name
        setupToolbar();
        
        // Setup message input
        setupMessageInput();
        
        // Load messages
        loadMessages();
    }

    /**
     * Setup toolbar with proper title and subtitle
     */
    private void setupToolbar() {
        setSupportActionBar(toolbar);
        
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
            
            // Set title and subtitle based on family name availability
            if (familyName != null && !familyName.trim().isEmpty()) {
                getSupportActionBar().setTitle(familyName);
                getSupportActionBar().setSubtitle("Family Group Chat");
            } else {
                getSupportActionBar().setTitle("Family Group Chat");
                getSupportActionBar().setSubtitle(null);
            }
        }
        
        // Set toolbar navigation click listener
        toolbar.setNavigationOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onBackPressed();
            }
        });

        // Make toolbar clickable to open Family Profile
        toolbar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(FamilyGroupChatActivity.this, com.myfamily.famapp.ui.family.FamilyProfileActivity.class);
                intent.putExtra("familyId", currentFamilyId);
                intent.putExtra("familyName", familyName);
                startActivity(intent);
            }
        });
    }

    /**
     * Setup RecyclerView for messages
     */
    private void setupRecyclerView() {
        messagesList = new ArrayList<>();
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true); // Start from bottom
        messagesRecyclerView.setLayoutManager(layoutManager);
        
        // Setup adapter
        messagesAdapter = new GroupMessageAdapter(messagesList, currentUserId, currentFamilyId, new GroupMessageAdapter.OnGroupMessageSelectionListener() {
            @Override
            public void onSelectionChanged(int count) {
                if (selectionToolbar != null) {
                    selectionToolbar.setTitle(String.valueOf(count));
                }
            }

            @Override
            public void onSelectionModeChanged(boolean active) {
                if (active) {
                    if (selectionToolbar != null) selectionToolbar.setVisibility(View.VISIBLE);
                    if (toolbar != null) toolbar.setVisibility(View.GONE);
                } else {
                    if (selectionToolbar != null) selectionToolbar.setVisibility(View.GONE);
                    if (toolbar != null) toolbar.setVisibility(View.VISIBLE);
                }
            }
        });
        messagesRecyclerView.setAdapter(messagesAdapter);
        
        // Auto-scroll to bottom when new messages are added
        messagesAdapter.registerAdapterDataObserver(new RecyclerView.AdapterDataObserver() {
            @Override
            public void onItemRangeInserted(int positionStart, int itemCount) {
                super.onItemRangeInserted(positionStart, itemCount);
                messagesRecyclerView.smoothScrollToPosition(messagesAdapter.getItemCount() - 1);
            }
        });
    }

    private void scrollToBottom() {
        if (messagesAdapter.getItemCount() > 0) {
            messagesRecyclerView.smoothScrollToPosition(messagesAdapter.getItemCount() - 1);
        }
    }

    /**
     * Setup message input and send button
     */
    private void setupMessageInput() {
        sendButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // WhatsApp-style button press animation
                animateSendButton(v);
                sendMessage();
            }
        });

        attachVideoButton.setOnClickListener(v -> pickVideo());
    }

    private final ActivityResultLauncher<Intent> videoPickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri videoUri = result.getData().getData();
                    if (videoUri != null) {
                        handleSelectedVideo(videoUri);
                    }
                }
            }
    );

    private void pickVideo() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Video.Media.EXTERNAL_CONTENT_URI);
        videoPickerLauncher.launch(intent);
    }

    private void handleSelectedVideo(Uri videoUri) {
        VideoValidationHelper.validateVideo(this, videoUri, new VideoValidationHelper.ValidationCallback() {
            @Override
            public void onValid(File file) {
                uploadVideoToCloudinary(videoUri, file);
            }

            @Override
            public void onInvalid(String error) {
                Toast.makeText(FamilyGroupChatActivity.this, error, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void uploadVideoToCloudinary(Uri videoUri, File file) {
        Toast.makeText(this, "Uploading video...", Toast.LENGTH_SHORT).show();
        
        cloudinaryUploadHelper.uploadMedia(this, videoUri, new CloudinaryUploadHelper.UploadCallback() {
            @Override
            public void onUploadSuccess(String secureUrl, String publicId, String resourceType) {
                runOnUiThread(() -> {
                    sendVideoMessage(secureUrl, publicId, file.getName(), file.length());
                });
            }

            @Override
            public void onUploadFailed(String errorMessage) {
                runOnUiThread(() -> {
                    Toast.makeText(FamilyGroupChatActivity.this, "Upload failed: " + errorMessage, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void sendVideoMessage(String mediaUrl, String publicId, String fileName, long fileSize) {
        // Generate unique message ID
        String messageId = databaseReference.child("familyChats").child(currentFamilyId).child("messages").push().getKey();

        if (messageId != null) {
            Map<String, Object> messageMap = new HashMap<>();
            messageMap.put("messageId", messageId);
            messageMap.put("senderId", currentUserId);
            messageMap.put("senderName", currentUserName);
            messageMap.put("message", "");
            messageMap.put("timestamp", ServerValue.TIMESTAMP);
            messageMap.put("type", "video");
            messageMap.put("mediaUrl", mediaUrl);
            messageMap.put("storageProvider", "cloudinary");
            messageMap.put("publicId", publicId);
            messageMap.put("fileName", fileName);
            messageMap.put("fileSizeBytes", fileSize);
            messageMap.put("mimeType", "video/mp4");

            familyMessagesReference.child(messageId).setValue(messageMap)
                    .addOnSuccessListener(aVoid -> {
                        Log.d(TAG, "Video message record saved");
                        
                        // Create auto-delete state for each family member
                        databaseReference.child("families").child(currentFamilyId).child("members").addListenerForSingleValueEvent(new ValueEventListener() {
                            @Override
                            public void onDataChange(@NonNull DataSnapshot snapshot) {
                                for (DataSnapshot memberSnap : snapshot.getChildren()) {
                                    String memberUid = memberSnap.getKey();
                                    if (memberUid != null) {
                                        com.myfamily.famapp.utils.AutoDeleteHelper.createFamilyPostUserState(currentFamilyId, messageId, memberUid);
                                    }
                                }
                            }

                            @Override
                            public void onCancelled(@NonNull DatabaseError error) {
                                Log.w(TAG, "Failed to create video state for members: " + error.getMessage());
                            }
                        });
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(FamilyGroupChatActivity.this, "Failed to save video record", Toast.LENGTH_SHORT).show();
                    });
        }
    }

    /**
     * Update empty state visibility based on messages
     */
    private void updateEmptyState() {
        if (messagesList == null || messagesList.isEmpty()) {
            emptyStateTextView.setVisibility(View.VISIBLE);
            emptyStateTextView.setText("No family messages yet\nStart the first conversation ❤️");
            messagesRecyclerView.setVisibility(View.GONE);
        } else {
            emptyStateTextView.setVisibility(View.GONE);
            messagesRecyclerView.setVisibility(View.VISIBLE);
        }
    }

    /**
     * WhatsApp-style send button animation
     */
    private void animateSendButton(View button) {
        // Scale down animation
        ViewPropertyAnimator animator = button.animate()
                .scaleX(0.8f)
                .scaleY(0.8f)
                .setDuration(100)
                .withEndAction(() -> {
                    // Scale back up
                    button.animate()
                            .scaleX(1.0f)
                            .scaleY(1.0f)
                            .setDuration(100)
                            .start();
                });
        animator.start();
    }

    /**
     * Load messages from Firebase Realtime Database
     */
    private void loadMessages() {
        familyMessagesReference.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                // Clear the local list and set of tracked IDs
                messagesList.clear();
                messagesAdapter.notifyDataSetChanged();
                
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    GroupMessageModel message = snapshot.getValue(GroupMessageModel.class);
                    if (message != null) {
                        message.setMessageId(snapshot.getKey());
                        
                        // Check if deleted for this user
                        if (message.getDeletedForUsers() != null && message.getDeletedForUsers().contains(currentUserId)) {
                            continue;
                        }
                        
                        messagesList.add(message);
                        messagesAdapter.notifyItemInserted(messagesList.size() - 1);
                        scrollToBottom();
                        updateEmptyState();
                    }
                }
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                Toast.makeText(FamilyGroupChatActivity.this, "Failed to load messages: " + databaseError.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
                        messagesAdapter.notifyDataSetChanged();
                    }
                }
            });
    }

    /**
     * Send message to family group chat
     */
    private void sendMessage() {
        String messageText = messageEditText.getText().toString().trim();

        if (TextUtils.isEmpty(messageText)) {
            Toast.makeText(this, "Please enter a message", Toast.LENGTH_SHORT).show();
            return;
        }

        // Disable send button temporarily
        sendButton.setEnabled(false);

        // Generate unique message ID
        String messageId = databaseReference.child("familyChats").child(currentFamilyId).child("messages").push().getKey();

        // Create message object
        GroupMessageModel message = new GroupMessageModel(
                messageId,
                currentUserId,
                currentUserName,
                messageText,
                System.currentTimeMillis(),
                "text"
        );

        // Save message to database
        Map<String, Object> messageMap = new HashMap<>();
        messageMap.put("messageId", message.getMessageId());
        messageMap.put("senderId", message.getSenderId());
        messageMap.put("senderName", message.getSenderName());
        messageMap.put("message", message.getMessage());
        messageMap.put("timestamp", ServerValue.TIMESTAMP);
        messageMap.put("type", message.getType());

        familyMessagesReference.child(message.getMessageId()).setValue(messageMap)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Message sent successfully");
                    messageEditText.setText(""); // Clear input
                    
                    // Create auto-delete state for each family member
                    databaseReference.child("families").child(currentFamilyId).child("members").addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot snapshot) {
                            for (DataSnapshot memberSnap : snapshot.getChildren()) {
                                String memberUid = memberSnap.getKey();
                                if (memberUid != null) {
                                    com.myfamily.famapp.utils.AutoDeleteHelper.createFamilyPostUserState(currentFamilyId, messageId, memberUid);
                                }
                            }
                        }

                        @Override
                        public void onCancelled(@NonNull DatabaseError error) {
                            // Non-critical: just log it
                            Log.w(TAG, "Failed to create message state for members: " + error.getMessage());
                        }
                    });
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(FamilyGroupChatActivity.this, "Failed to send message: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    Log.e(TAG, "Failed to send message: " + e.getMessage());
                })
                .addOnCompleteListener(task -> {
                    // Re-enable send button
                    sendButton.setEnabled(true);
                });
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_family_group_chat, menu);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        MenuItem voiceItem = menu.findItem(R.id.action_group_voice_call);
        MenuItem videoItem = menu.findItem(R.id.action_group_video_call);
        
        if (isGroupCallActive) {
            // Highlight the active call type
            if ("video".equals(activeGroupCallType)) {
                if (videoItem != null) videoItem.setIcon(R.drawable.ic_video_call_white);
                if (voiceItem != null) voiceItem.setVisible(false);
            } else {
                if (voiceItem != null) voiceItem.setIcon(R.drawable.ic_phone);
                if (videoItem != null) videoItem.setVisible(false);
            }
            // You could also add a "Join" text or tint the icon
        } else {
            // Only admin can see the start call icons if no call is active
            boolean isAdmin = currentUserId != null && currentUserId.equals(familyCreatorId);
            if (voiceItem != null) voiceItem.setVisible(isAdmin);
            if (videoItem != null) videoItem.setVisible(isAdmin);
        }
        
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_family_posts) {
            openFamilyPosts();
            return true;
        } else if (item.getItemId() == R.id.action_family_info) {
            openFamilyInfo();
            return true;
        } else if (item.getItemId() == R.id.action_auto_delete) {
            showAutoDeleteDialog();
            return true;
        } else if (item.getItemId() == R.id.action_group_voice_call) {
            handleGroupCallClick(false);
            return true;
        } else if (item.getItemId() == R.id.action_group_video_call) {
            handleGroupCallClick(true);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    /**
     * Handles clicking on call icons
     */
    private void handleGroupCallClick(boolean isVideo) {
        if (isGroupCallActive) {
            // If call is already active, just join (regardless of which icon was clicked)
            joinGroupCall();
        } else {
            // Check if user is admin/creator
            if (currentUserId != null && currentUserId.equals(familyCreatorId)) {
                startGroupCall(isVideo);
            } else {
                Toast.makeText(this, "Only family admin can start a group call.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void startGroupCall(boolean isVideo) {
        if (currentFamilyId == null) return;

        // Show progress or disable buttons
        Toast.makeText(this, "Starting group call...", Toast.LENGTH_SHORT).show();

        Map<String, Object> activeCall = new HashMap<>();
        activeCall.put("isCallActive", true);
        activeCall.put("callType", isVideo ? "video" : "voice");
        activeCall.put("startedBy", currentUserId);
        activeCall.put("startedByName", currentUserName != null ? currentUserName : "Admin");
        activeCall.put("startedAt", FieldValue.serverTimestamp());

        Map<String, Object> data = new HashMap<>();
        data.put("activeCall", activeCall);

        firestore.collection("families").document(currentFamilyId)
                .set(data, com.google.firebase.firestore.SetOptions.merge())
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Call state saved to Firestore");
                    Intent intent = new Intent(this, FamilyGroupCallActivity.class);
                    intent.putExtra("familyId", currentFamilyId);
                    intent.putExtra("familyName", familyName);
                    intent.putExtra("userId", currentUserId);
                    intent.putExtra("userName", currentUserName);
                    intent.putExtra("isVideoCall", isVideo);
                    intent.putExtra("isAdmin", true);
                    startActivity(intent);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to start call", e);
                    Toast.makeText(this, "Failed to start call: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void joinGroupCall() {
        if (currentFamilyId == null) return;

        Intent intent = new Intent(this, FamilyGroupCallActivity.class);
        intent.putExtra("familyId", currentFamilyId);
        intent.putExtra("familyName", familyName);
        intent.putExtra("userId", currentUserId);
        intent.putExtra("userName", currentUserName);
        intent.putExtra("isVideoCall", "video".equals(activeGroupCallType));
        intent.putExtra("isAdmin", currentUserId.equals(familyCreatorId));
        startActivity(intent);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (callListener != null) {
            callListener.remove();
        }
    }

    /**
     * Open Family Posts screen
     */
    private void openFamilyPosts() {
        try {
            Intent intent = new Intent(this, com.myfamily.famapp.ui.family.FamilyPostsActivity.class);
            intent.putExtra("familyId", currentFamilyId);
            intent.putExtra("familyName", familyName);
            startActivity(intent);
            Log.d(TAG, "Opening FamilyPostsActivity for family: " + currentFamilyId);
        } catch (Exception e) {
            Log.e(TAG, "Error opening family posts: " + e.getMessage(), e);
            Toast.makeText(this, "Failed to open family posts", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Open Family Info screen
     */
    private void openFamilyInfo() {
        try {
            Intent intent = new Intent(this, com.myfamily.famapp.ui.family.FamilyInfoActivity.class);
            intent.putExtra("familyId", currentFamilyId);
            intent.putExtra("familyName", familyName);
            startActivity(intent);
            Log.d(TAG, "Opening FamilyInfoActivity for family: " + currentFamilyId);
        } catch (Exception e) {
            Log.e(TAG, "Error opening family info: " + e.getMessage(), e);
            Toast.makeText(this, "Failed to open family info", Toast.LENGTH_SHORT).show();
        }
    }
    /**
     * Show dialog to select personal auto-delete preference
     */
    private void showAutoDeleteDialog() {
        String[] options = {"7 days", "30 days", "6 months", "1 year", "Never delete"};
        String[] codes = {
            com.myfamily.famapp.utils.AutoDeleteHelper.POLICY_7_DAYS,
            com.myfamily.famapp.utils.AutoDeleteHelper.POLICY_30_DAYS,
            com.myfamily.famapp.utils.AutoDeleteHelper.POLICY_6_MONTHS,
            com.myfamily.famapp.utils.AutoDeleteHelper.POLICY_1_YEAR,
            com.myfamily.famapp.utils.AutoDeleteHelper.POLICY_NEVER
        };

        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
        builder.setTitle("Auto-Delete For Me");
        builder.setItems(options, (dialog, which) -> {
            String selectedPolicy = codes[which];
            com.myfamily.famapp.utils.AutoDeleteHelper.saveUserChatSetting(currentUserId, "family", currentFamilyId, selectedPolicy);
            Toast.makeText(this, "Auto-delete preference updated", Toast.LENGTH_SHORT).show();
        });
        builder.show();
    }

    /**
     * Handle back navigation to go to ChatsActivity
     */
    @Override
    public void onBackPressed() {
        Log.d(TAG, "Back pressed - navigating to ChatsActivity");
        
        try {
            // Navigate back to ChatsActivity
            Intent intent = new Intent(FamilyGroupChatActivity.this, com.myfamily.famapp.ui.chat.ChatsActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
            
            Log.d(TAG, "Successfully navigated to ChatsActivity");
        } catch (Exception e) {
            Log.e(TAG, "Error navigating to ChatsActivity: " + e.getMessage(), e);
            // Fallback - let system handle it
            super.onBackPressed();
        }
    }
}
