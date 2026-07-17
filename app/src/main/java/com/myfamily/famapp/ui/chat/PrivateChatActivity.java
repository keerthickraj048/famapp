package com.myfamily.famapp.ui.chat;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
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
import com.google.firebase.database.ValueEventListener;
import com.myfamily.famapp.R;
import com.myfamily.famapp.adapters.MessagesAdapter;
import com.myfamily.famapp.models.MessageModel;
import com.myfamily.famapp.models.UserModel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import android.content.Intent;
import android.net.Uri;
import android.provider.MediaStore;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import com.myfamily.famapp.utils.CloudinaryUploadHelper;
import com.myfamily.famapp.utils.FileUtils;
import com.myfamily.famapp.utils.VideoCompressionHelper;
import android.provider.OpenableColumns;
import android.database.Cursor;
import java.io.File;

import com.zegocloud.uikit.prebuilt.call.invite.widget.ZegoSendCallInvitationButton;
import com.zegocloud.uikit.service.defines.ZegoUIKitUser;
import java.util.Collections;

/**
 * Activity for 1-to-1 private chat between users
 */
public class PrivateChatActivity extends AppCompatActivity {

    // UI Components
    private Toolbar toolbar;
    private RecyclerView messagesRecyclerView;
    private EditText messageEditText;
    private ImageButton sendButton;
    private ImageButton attachVideoButton;
    private TextView emptyStateTextView;
    private Toolbar selectionToolbar;
    private ZegoSendCallInvitationButton voiceCallButton;
    private ZegoSendCallInvitationButton videoCallButton;

    // Firebase
    private FirebaseAuth firebaseAuth;
    private DatabaseReference databaseReference;
    private DatabaseReference messagesReference;
    private DatabaseReference chatsReference;

    // Data
    private List<MessageModel> messagesList;
    private MessagesAdapter messagesAdapter;

    // Chat info
    private String currentUserId;
    private String otherUserId;
    private String otherUserName;
    private String otherUserEmail;
    private String roomId;
    private CloudinaryUploadHelper cloudinaryUploadHelper;
    private UserModel currentUserModel;

    private static final String TAG = "PrivateChatActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_private_chat);

        // Initialize Firebase
        firebaseAuth = FirebaseAuth.getInstance();
        databaseReference = FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference();

        // Get current user
        FirebaseUser currentUser = firebaseAuth.getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        currentUserId = currentUser.getUid();

        // Get chat data from intent
        if (!getChatDataFromIntent()) {
            Toast.makeText(this, "Invalid chat data", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Load current user profile
        loadCurrentUser();

        // Validate family access before initializing chat
        validateFamilyAccess();
    }

    private void loadCurrentUser() {
        databaseReference.child("users").child(currentUserId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                currentUserModel = snapshot.getValue(UserModel.class);
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    /**
     * Validate that users are either friends or belong to the same family
     */
    private void validateFamilyAccess() {
        initializeViews();
        sendButton.setEnabled(false);

        // 1. Bypass for self-chat
        if (currentUserId.equals(otherUserId)) {
            Log.d(TAG, "Self-chat detected: Bypassing validation");
            initializeChat();
            return;
        }

        // 2. Check if they are already friends (Bypass family check if they are friends)
        databaseReference.child("friends").child(currentUserId).child(otherUserId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot friendSnapshot) {
                if (friendSnapshot.exists()) {
                    Log.d(TAG, "Users are friends: Bypassing family validation");
                    initializeChat();
                } else {
                    // 3. If not friends, check if they share a family
                    checkFamilyMembership();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                checkFamilyMembership();
            }
        });
    }

    /**
     * Helper to check if both users share at least one family
     */
    private void checkFamilyMembership() {
        databaseReference.child("user_families").child(currentUserId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot currentUserFamiliesSnapshot) {
                if (!currentUserFamiliesSnapshot.exists() || currentUserFamiliesSnapshot.getChildrenCount() == 0) {
                    Toast.makeText(PrivateChatActivity.this, "Please join or create a family first", Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }

                List<String> currentUserFamilyIds = new ArrayList<>();
                for (DataSnapshot familySnapshot : currentUserFamiliesSnapshot.getChildren()) {
                    String familyId = familySnapshot.child("familyId").getValue(String.class);
                    if (familyId != null) currentUserFamilyIds.add(familyId);
                }

                // Check receiver's families
                databaseReference.child("user_families").child(otherUserId).addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot receiverFamiliesSnapshot) {
                        boolean sharesAFamily = false;
                        if (receiverFamiliesSnapshot.exists()) {
                            for (DataSnapshot familySnapshot : receiverFamiliesSnapshot.getChildren()) {
                                String familyId = familySnapshot.child("familyId").getValue(String.class);
                                if (familyId != null && currentUserFamilyIds.contains(familyId)) {
                                    sharesAFamily = true;
                                    break;
                                }
                            }
                        }

                        if (sharesAFamily) {
                            initializeChat();
                        } else {
                            Toast.makeText(PrivateChatActivity.this, "You can only chat with family members or friends", Toast.LENGTH_LONG).show();
                            finish();
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        finish();
                    }
                });
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                finish();
            }
        });
    }

    /**
     * Initialize chat after family validation passes
     */
    private void initializeChat() {
        // Room ID for self chat will be room_uid_uid
        roomId = generateRoomId(currentUserId, otherUserId);
        if (roomId == null) {
            Toast.makeText(this, "Failed to create chat room", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Setup toolbar
        setupToolbar();
        
        // Setup RecyclerView
        setupRecyclerView();
        
        // Setup message input
        setupMessageInput();
        
        // Load messages
        loadMessages();
        
        // Add layout change listener for keyboard auto-scroll
        addLayoutChangeListener();
        
        // Update chat room info
        updateChatRoom();
        
        // Enable send button
        sendButton.setEnabled(true);
    }

    /**
     * Get chat data from intent extras
     * @return true if data is valid, false otherwise
     */
    private boolean getChatDataFromIntent() {
        Bundle extras = getIntent().getExtras();
        if (extras == null) {
            Log.e(TAG, "Intent extras are null");
            return false;
        }

        otherUserId = extras.getString("otherUserId");
        otherUserName = extras.getString("otherUserName");
        otherUserEmail = extras.getString("otherUserEmail");

        Log.d(TAG, "Received intent extras:");
        Log.d(TAG, "otherUserId: " + otherUserId);
        Log.d(TAG, "otherUserName: " + otherUserName);
        Log.d(TAG, "otherUserEmail: " + otherUserEmail);

        return !TextUtils.isEmpty(otherUserId) && !TextUtils.isEmpty(otherUserName);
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
        
        voiceCallButton = findViewById(R.id.voiceCallButton);
        videoCallButton = findViewById(R.id.videoCallButton);

        setupSelectionToolbar();
        setupCallButtons();
    }

    /**
     * Set up ZEGO voice and video call buttons
     */
    private void setupCallButtons() {
        if (otherUserId == null || otherUserId.isEmpty()) return;

        // Hide call buttons for self-chat
        if (currentUserId.equals(otherUserId)) {
            voiceCallButton.setVisibility(View.GONE);
            videoCallButton.setVisibility(View.GONE);
            return;
        }

        // Configure Voice Call
        voiceCallButton.setIsVideoCall(false);
        voiceCallButton.setResourceID(com.myfamily.famapp.utils.ZegoCallManager.RESOURCE_ID);
        voiceCallButton.setInvitees(Collections.singletonList(new ZegoUIKitUser(otherUserId, otherUserName)));

        // Configure Video Call
        videoCallButton.setIsVideoCall(true);
        videoCallButton.setResourceID(com.myfamily.famapp.utils.ZegoCallManager.RESOURCE_ID);
        videoCallButton.setInvitees(Collections.singletonList(new ZegoUIKitUser(otherUserId, otherUserName)));
    }

    /**
     * Setup the contextual selection toolbar
     */
    private void setupSelectionToolbar() {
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
            .setMessage("Are you sure you want to delete selected messages for you? They will still be visible to the other user.")
            .setPositiveButton("Delete", (dialog, which) -> deleteSelectedMessages())
            .setNegativeButton("Cancel", null)
            .show();
    }

    /**
     * Setup toolbar with user info
     */
    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(otherUserName);
            getSupportActionBar().setSubtitle(otherUserEmail);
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
     * Setup RecyclerView for messages
     */
    private void setupRecyclerView() {
        messagesList = new ArrayList<>();
        messagesAdapter = new MessagesAdapter(messagesList, currentUserId, roomId, new MessagesAdapter.OnMessageSelectionListener() {
            @Override
            public void onSelectionChanged(int count) {
                selectionToolbar.setTitle(String.valueOf(count));
            }

            @Override
            public void onSelectionModeChanged(boolean active) {
                if (active) {
                    selectionToolbar.setVisibility(View.VISIBLE);
                    toolbar.setVisibility(View.GONE);
                } else {
                    selectionToolbar.setVisibility(View.GONE);
                    toolbar.setVisibility(View.VISIBLE);
                }
            }
        });

        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true); // Start from bottom
        messagesRecyclerView.setLayoutManager(layoutManager);
        messagesRecyclerView.setAdapter(messagesAdapter);
    }

    /**
     * Setup message input and send button
     */
    private void setupMessageInput() {
        sendButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sendMessage();
            }
        });

        attachVideoButton.setOnClickListener(v -> pickVideo());
        
        // Initialize Cloudinary helper
        cloudinaryUploadHelper = new CloudinaryUploadHelper();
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
        // Validate and handle video
        String mimeType = getContentResolver().getType(videoUri);
        if (mimeType == null || !mimeType.startsWith("video/")) {
            Toast.makeText(this, "Selected file is not a valid video.", Toast.LENGTH_SHORT).show();
            return;
        }

        long fileSize = getFileSize(videoUri);
        if (fileSize <= 0) {
            Toast.makeText(this, "Unable to read selected video.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Limit for private chat is 25MB
        long maxSizeBytes = 25 * 1024 * 1024;

        if (fileSize > maxSizeBytes) {
            compressAndUploadVideo(videoUri, false);
        } else {
            try {
                // Even if it's small, we use a temp file for Cloudinary upload to ensure resource_type="video"
                File file = FileUtils.getFileFromUri(this, videoUri);
                if (file != null && file.exists()) {
                    uploadVideoToCloudinary(file);
                } else {
                    Toast.makeText(this, "Failed to process video file.", Toast.LENGTH_SHORT).show();
                }
            } catch (java.io.IOException e) {
                Log.e(TAG, "Error getting file from Uri: " + e.getMessage());
                Toast.makeText(this, "Failed to read video file: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
    }

    private long getFileSize(Uri uri) {
        Cursor cursor = getContentResolver().query(uri, null, null, null, null);
        if (cursor != null && cursor.moveToFirst()) {
            int sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE);
            long size = cursor.getLong(sizeIndex);
            cursor.close();
            return size;
        }
        return 0;
    }

    private void compressAndUploadVideo(Uri videoUri, boolean isFamilyPost) {
        Toast.makeText(this, "Compressing video...", Toast.LENGTH_SHORT).show();
        VideoCompressionHelper.compressVideo(this, videoUri, isFamilyPost, new VideoCompressionHelper.CompressionCallback() {
            @Override
            public void onCompressionSuccess(File compressedFile) {
                uploadVideoToCloudinary(compressedFile);
            }

            @Override
            public void onCompressionFailed(String error) {
                Toast.makeText(PrivateChatActivity.this, "Compression failed: " + error, Toast.LENGTH_LONG).show();
            }

            @Override
            public void onCompressionProgress(float percent) {
                // Could update a progress bar here
            }
        });
    }

    private void uploadVideoToCloudinary(File file) {
        Toast.makeText(this, "Uploading video...", Toast.LENGTH_SHORT).show();
        
        cloudinaryUploadHelper.uploadVideo(this, file, new CloudinaryUploadHelper.UploadCallback() {
            @Override
            public void onUploadSuccess(String secureUrl, String publicId, String resourceType) {
                runOnUiThread(() -> {
                    sendVideoMessage(secureUrl, publicId, file.getName(), file.length());
                    // Cleanup temp compressed file
                    if (file.getAbsolutePath().contains("compressed_videos")) {
                        file.delete();
                    }
                });
            }

            @Override
            public void onUploadFailed(String errorMessage) {
                runOnUiThread(() -> {
                    Toast.makeText(PrivateChatActivity.this, "Upload failed: " + errorMessage, Toast.LENGTH_LONG).show();
                    // Cleanup temp compressed file
                    if (file.getAbsolutePath().contains("compressed_videos")) {
                        file.delete();
                    }
                });
            }
        });
    }

    private void sendVideoMessage(String mediaUrl, String publicId, String fileName, long fileSize) {
        String messageId = messagesReference.push().getKey();
        MessageModel message = new MessageModel(
                currentUserId,
                otherUserId,
                "",
                System.currentTimeMillis(),
                "video",
                mediaUrl,
                publicId, // publicId (Cloudinary)
                fileSize,
                fileName,
                null, // thumbnailUrl
                "cloudinary",
                null, // filePath (Cloudinary doesn't need this like Supabase)
                "video/mp4"
        );

        if (messageId != null) {
            messagesReference.child(messageId).setValue(message)
                    .addOnSuccessListener(aVoid -> {
                        updateChatRoom("📹 Video", "video");
                        scrollToLatestMessage();
                        
                        // Create auto-delete state for sender and receiver
                        com.myfamily.famapp.utils.AutoDeleteHelper.createPrivateMessageUserState(roomId, messageId, currentUserId);
                        com.myfamily.famapp.utils.AutoDeleteHelper.createPrivateMessageUserState(roomId, messageId, otherUserId);
                    })
                    .addOnFailureListener(e -> Toast.makeText(PrivateChatActivity.this, "Failed to send video record", Toast.LENGTH_SHORT).show());
        }
    }

    /**
     * Load messages from Firebase Realtime Database
     */
    private void loadMessages() {
        messagesReference = databaseReference.child("messages").child(roomId);

        messagesReference.addChildEventListener(new ChildEventListener() {
            @Override
            public void onChildAdded(@NonNull DataSnapshot dataSnapshot, String previousChildName) {
                MessageModel message = dataSnapshot.getValue(MessageModel.class);
                if (message != null) {
                    final String messageId = dataSnapshot.getKey();
                    message.setMessageId(messageId);
                    // Fetch user state for this message
                    databaseReference.child("privateMessageUserState").child(roomId).child(messageId).child(currentUserId)
                        .addListenerForSingleValueEvent(new ValueEventListener() {
                            @Override
                            public void onDataChange(@NonNull DataSnapshot stateSnapshot) {
                                com.myfamily.famapp.models.UserItemState state = stateSnapshot.getValue(com.myfamily.famapp.models.UserItemState.class);
                                boolean isHidden = false;
                                if (state != null) {
                                    // Check if it should be hidden based on expiry
                                    if (state.getPersonalExpiryTime() > 0 && System.currentTimeMillis() >= state.getPersonalExpiryTime() && !state.isSaved() && !state.isHiddenForUser()) {
                                        stateSnapshot.getRef().child("isHiddenForUser").setValue(true);
                                        isHidden = true;
                                    } else {
                                        isHidden = state.isHiddenForUser();
                                    }
                                }
                                
                                if (!isHidden) {
                                    // Also check if deleted for this user in the new system
                                    if (message.getDeletedForUsers() != null && message.getDeletedForUsers().contains(currentUserId)) {
                                        isHidden = true;
                                    }
                                }

                                if (!isHidden) {
                                    if (!messagesList.contains(message)) {
                                        messagesList.add(message);
                                        messagesAdapter.notifyItemInserted(messagesList.size() - 1);
                                        scrollToLatestMessage(); // Auto-scroll to latest message
                                        updateEmptyState(); // Update empty state visibility
                                        Log.d(TAG, "New message added: " + messageId);
                                    }
                                }
                            }

                            @Override
                            public void onCancelled(@NonNull DatabaseError error) {
                                // Fallback: show if error
                                if (!messagesList.contains(message)) {
                                    messagesList.add(message);
                                    messagesAdapter.notifyItemInserted(messagesList.size() - 1);
                                }
                            }
                        });
                }
            }

            @Override
            public void onChildChanged(@NonNull DataSnapshot dataSnapshot, String previousChildName) {
                // Handle message changes if needed
            }

            @Override
            public void onChildRemoved(@NonNull DataSnapshot dataSnapshot) {
                // Handle message removal if needed
            }

            @Override
            public void onChildMoved(@NonNull DataSnapshot dataSnapshot, String previousChildName) {
                // Handle message move if needed
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e(TAG, "Failed to load messages: " + databaseError.getMessage());
                Toast.makeText(PrivateChatActivity.this, "Failed to load messages", Toast.LENGTH_SHORT).show();
            }
        });
        
        // Initial empty state update
        updateEmptyState();
    }

    /**
     * Send message to Firebase Realtime Database
     */
    private void sendMessage() {
        String messageText = messageEditText.getText().toString().trim();
        
        if (TextUtils.isEmpty(messageText)) {
            Toast.makeText(this, "Enter a message", Toast.LENGTH_SHORT).show();
            return;
        }

        // Disable send button while sending
        sendButton.setEnabled(false);

        // Create message object
        String messageId = messagesReference.push().getKey();
        MessageModel message = new MessageModel(
                currentUserId,
                otherUserId,
                messageText,
                System.currentTimeMillis(),
                "text"
        );

        if (messageId != null) {
            messagesReference.child(messageId).setValue(message)
                    .addOnSuccessListener(aVoid -> {
                        // Clear input field
                        messageEditText.setText("");
                        
                        // Re-enable send button
                        sendButton.setEnabled(true);
                        
                        // Update chat room with last message
                        updateChatRoom(messageText);
                        
                        // Auto-scroll to show the sent message
                        scrollToLatestMessage();
                        
                        Log.d(TAG, "Message sent successfully");
                        
                        // Create auto-delete state for sender and receiver
                        com.myfamily.famapp.utils.AutoDeleteHelper.createPrivateMessageUserState(roomId, messageId, currentUserId);
                        com.myfamily.famapp.utils.AutoDeleteHelper.createPrivateMessageUserState(roomId, messageId, otherUserId);
                    })
                    .addOnFailureListener(e -> {
                        // Re-enable send button
                        sendButton.setEnabled(true);
                        
                        Toast.makeText(PrivateChatActivity.this, "Failed to send message", Toast.LENGTH_SHORT).show();
                        Log.e(TAG, "Failed to send message: " + e.getMessage());
                    });
        } else {
            sendButton.setEnabled(true);
            Toast.makeText(this, "Failed to generate message ID", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Update chat room with participants and last message info
     */
    private void updateChatRoom() {
        updateChatRoom(null);
    }

    /**
     * Update chat room with participants and last message info
     * @param lastMessage Last message text (optional)
     */
    /**
     * Update chat room with participants and last message info
     * @param lastMessage Last message text (optional)
     */
    private void updateChatRoom(String lastMessage) {
        updateChatRoom(lastMessage, "text");
    }

    /**
     * Update chat room with participants and last message info and type
     * @param lastMessage Last message text
     * @param messageType Message type
     */
    private void updateChatRoom(String lastMessage, String messageType) {
        chatsReference = databaseReference.child("chats").child(roomId);
        
        Map<String, Object> chatData = new HashMap<>();
        chatData.put("participants/" + currentUserId, true);
        chatData.put("participants/" + otherUserId, true);
        chatData.put("lastMessageTime", System.currentTimeMillis());
        
        if (lastMessage != null) {
            chatData.put("lastMessage", lastMessage);
            
            // Also update recent chats list for private chat
            updateRecentChats(lastMessage, messageType);
        }

        chatsReference.updateChildren(chatData);
    }
    
    /**
     * Update recent chats for private chat
     * @param lastMessage The last message text
     */
    /**
     * Update recent chats for private chat
     * @param lastMessage The last message text
     */
    private void updateRecentChats(String lastMessage) {
        updateRecentChats(lastMessage, "text");
    }

    /**
     * Update recent chats for private chat with specific message type
     * @param lastMessage The last message text
     * @param messageType The message type (text, video, image, etc.)
     */
    private void updateRecentChats(String lastMessage, String messageType) {
        try {
            long timestamp = System.currentTimeMillis();
            String myRecentId = "private_" + otherUserId;
            String otherRecentId = "private_" + currentUserId;
            
            // 1. Update sender's recent chat
            DatabaseReference myRecentRef = databaseReference.child("recent_chats").child(currentUserId).child(myRecentId);
            Map<String, Object> myUpdates = new HashMap<>();
            myUpdates.put("lastMessage", lastMessage);
            myUpdates.put("lastTimestamp", timestamp);
            myUpdates.put("lastMessageType", messageType);
            // Also ensure these are set if it's a first-time message
            myUpdates.put("chatType", "private");
            myUpdates.put("chatId", roomId);
            myUpdates.put("otherUserId", otherUserId);
            myUpdates.put("otherUserName", otherUserName); 
            
            myRecentRef.updateChildren(myUpdates);

            // 2. Update receiver's recent chat
            DatabaseReference otherRecentRef = databaseReference.child("recent_chats").child(otherUserId).child(otherRecentId);
            Map<String, Object> otherUpdates = new HashMap<>();
            otherUpdates.put("lastMessage", lastMessage);
            otherUpdates.put("lastTimestamp", timestamp);
            otherUpdates.put("lastMessageType", messageType);
            otherUpdates.put("chatType", "private");
            otherUpdates.put("chatId", roomId);
            otherUpdates.put("otherUserId", currentUserId);
            
            // Use current user's name if we have it, otherwise it stays as it was
            if (currentUserModel != null && currentUserModel.getFullName() != null) {
                otherUpdates.put("otherUserName", currentUserModel.getFullName());
            }

            otherRecentRef.updateChildren(otherUpdates);
            
            Log.d(TAG, "Recent chats synchronized for both users");
        } catch (Exception e) {
            Log.e(TAG, "Error synchronizing recent chats: " + e.getMessage(), e);
        }
    }

    /**
     * Auto-scroll to the latest message
     */
    private void scrollToLatestMessage() {
        if (messagesAdapter != null && messagesAdapter.getItemCount() > 0) {
            messagesRecyclerView.post(() -> {
                messagesRecyclerView.smoothScrollToPosition(messagesAdapter.getItemCount() - 1);
            });
        }
    }
    
    /**
     * Add layout change listener to auto-scroll when keyboard opens
     */
    private void addLayoutChangeListener() {
        messagesRecyclerView.getViewTreeObserver().addOnGlobalLayoutListener(new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                // Auto-scroll to latest message when layout changes (keyboard open/close)
                scrollToLatestMessage();
            }
        });
    }

    /**
     * Generate shared room ID for two users
     * @param uid1 First user ID
     * @param uid2 Second user ID
     * @return Shared room ID in format: room_<smallerUid>_<largerUid>
     */
    private String generateRoomId(String uid1, String uid2) {
        if (uid1 == null || uid2 == null) {
            return null;
        }
        
        // Sort UIDs alphabetically to ensure consistency
        if (uid1.compareTo(uid2) < 0) {
            return "room_" + uid1 + "_" + uid2;
        } else {
            return "room_" + uid2 + "_" + uid1;
        }
    }

    /**
     * Update empty state visibility based on messages list
     */
    private void updateEmptyState() {
        if (emptyStateTextView != null && messagesRecyclerView != null) {
            if (messagesList == null || messagesList.isEmpty()) {
                emptyStateTextView.setVisibility(View.VISIBLE);
                messagesRecyclerView.setVisibility(View.GONE);
            } else {
                emptyStateTextView.setVisibility(View.GONE);
                messagesRecyclerView.setVisibility(View.VISIBLE);
            }
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }

    @Override
    public boolean onCreateOptionsMenu(android.view.Menu menu) {
        getMenuInflater().inflate(R.menu.menu_private_chat, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull android.view.MenuItem item) {
        if (item.getItemId() == R.id.action_auto_delete) {
            showAutoDeleteDialog();
            return true;
        } else if (item.getItemId() == R.id.action_view_profile) {
            Intent intent = new Intent(this, com.myfamily.famapp.ui.profile.UserProfileActivity.class);
            intent.putExtra("userId", otherUserId);
            startActivity(intent);
            return true;
        }
        return super.onOptionsItemSelected(item);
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
            com.myfamily.famapp.utils.AutoDeleteHelper.saveUserChatSetting(currentUserId, "private", roomId, selectedPolicy);
            Toast.makeText(this, "Auto-delete preference updated", Toast.LENGTH_SHORT).show();
        });
        builder.show();
    }
    /**
     * Delete selected messages for the current user only
     */
    private void deleteSelectedMessages() {
        if (messagesAdapter == null) return;
        
        java.util.Set<String> selectedIds = messagesAdapter.getSelectedMessageIds();
        if (selectedIds == null || selectedIds.isEmpty()) return;
        
        for (String messageId : selectedIds) {
            DatabaseReference msgRef = messagesReference.child(messageId);
            msgRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    MessageModel msg = snapshot.getValue(MessageModel.class);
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
}
