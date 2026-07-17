package com.myfamily.famapp.ui.chat;

import android.Manifest;
import android.content.ContentResolver;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;
import com.myfamily.famapp.R;
import com.myfamily.famapp.adapters.FriendRequestAdapter;
import com.myfamily.famapp.adapters.FriendsAdapter;
import com.myfamily.famapp.models.FriendRequestModel;
import com.myfamily.famapp.models.UserModel;
import com.myfamily.famapp.utils.PhoneUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AddFriendsActivity extends AppCompatActivity {

    private static final int PERMISSION_CONTACTS = 101;
    private static final int SCAN_QR_REQUEST = 102;
    private static final String TAG = "AddFriendsActivity";

    private Toolbar toolbar;
    private TabLayout tabLayout;
    private LinearLayout contactsSection, qrSection, emailSection, requestsSection;
    private RecyclerView contactsRecyclerView, requestsRecyclerView;
    private TextView noContactsText, searchStatusText, noRequestsText;
    private EditText emailEditText;
    private MaterialButton searchEmailButton, scanQrButton, myQrButton;
    private ProgressBar progressBar;
    private View searchResultItem;

    private DatabaseReference databaseReference;
    private String currentUid;
    private UserModel currentUser;

    private List<UserModel> matchedContactsList = new ArrayList<>();
    private FriendsAdapter contactsAdapter;
    private List<FriendRequestModel> incomingRequestsList = new ArrayList<>();
    private FriendRequestAdapter requestsAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_friends);

        initializeViews();
        setupFirebase();
        setupTabs();
        setupRecyclerView();
        setupListeners();

        // Default: Load contacts
        checkContactsPermission();
    }

    private void initializeViews() {
        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        tabLayout = findViewById(R.id.tabLayout);
        contactsSection = findViewById(R.id.contactsSection);
        qrSection = findViewById(R.id.qrSection);
        emailSection = findViewById(R.id.emailSection);
        
        contactsRecyclerView = findViewById(R.id.contactsRecyclerView);
        noContactsText = findViewById(R.id.noContactsText);
        
        emailEditText = findViewById(R.id.emailEditText);
        searchEmailButton = findViewById(R.id.searchEmailButton);
        searchStatusText = findViewById(R.id.searchStatusText);
        searchResultItem = findViewById(R.id.searchResultLayout);
        
        scanQrButton = findViewById(R.id.scanQrButton);
        myQrButton = findViewById(R.id.myQrButton);
        progressBar = findViewById(R.id.progressBar);

        requestsSection = findViewById(R.id.requestsSection);
        requestsRecyclerView = findViewById(R.id.requestsRecyclerView);
        noRequestsText = findViewById(R.id.noRequestsText);
    }

    private void setupFirebase() {
        currentUid = FirebaseAuth.getInstance().getUid();
        databaseReference = FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference();
        
        if (currentUid != null) {
            databaseReference.child("users").child(currentUid).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    currentUser = snapshot.getValue(UserModel.class);
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {}
            });
        }
    }

    private void setupTabs() {
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                contactsSection.setVisibility(View.GONE);
                qrSection.setVisibility(View.GONE);
                emailSection.setVisibility(View.GONE);
                requestsSection.setVisibility(View.GONE);

                switch (tab.getPosition()) {
                    case 0:
                        contactsSection.setVisibility(View.VISIBLE);
                        if (matchedContactsList.isEmpty()) checkContactsPermission();
                        break;
                    case 1:
                        qrSection.setVisibility(View.VISIBLE);
                        break;
                    case 2:
                        emailSection.setVisibility(View.VISIBLE);
                        break;
                    case 3:
                        requestsSection.setVisibility(View.VISIBLE);
                        loadIncomingRequests();
                        break;
                }
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void setupRecyclerView() {
        contactsAdapter = new FriendsAdapter(matchedContactsList, this::sendFriendRequest);
        contactsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        contactsRecyclerView.setAdapter(contactsAdapter);

        requestsAdapter = new FriendRequestAdapter(incomingRequestsList, new FriendRequestAdapter.OnRequestInteractionListener() {
            @Override
            public void onAccept(FriendRequestModel request) {
                acceptFriendRequest(request);
            }

            @Override
            public void onDecline(FriendRequestModel request) {
                declineFriendRequest(request);
            }
        });
        requestsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        requestsRecyclerView.setAdapter(requestsAdapter);
    }

    private void setupListeners() {
        searchEmailButton.setOnClickListener(v -> searchByEmail());
        scanQrButton.setOnClickListener(v -> {
            Intent intent = new Intent(this, ScanQrActivity.class);
            startActivityForResult(intent, SCAN_QR_REQUEST);
        });
        myQrButton.setOnClickListener(v -> startActivity(new Intent(this, MyQrCodeActivity.class)));
    }

    private void checkContactsPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.READ_CONTACTS}, PERMISSION_CONTACTS);
        } else {
            loadContactsAndMatch();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_CONTACTS) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                loadContactsAndMatch();
            } else {
                Toast.makeText(this, "Contacts permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void loadContactsAndMatch() {
        progressBar.setVisibility(View.VISIBLE);
        matchedContactsList.clear();
        contactsAdapter.notifyDataSetChanged();
        
        Set<String> contactNumbers = new HashSet<>();
        ContentResolver cr = getContentResolver();
        Cursor cur = cr.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI, null, null, null, null);

        if (cur != null) {
            while (cur.moveToNext()) {
                int phoneIndex = cur.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER);
                if (phoneIndex >= 0) {
                    String number = cur.getString(phoneIndex);
                    contactNumbers.add(PhoneUtils.normalizePhone(number));
                }
            }
            cur.close();
        }

        if (contactNumbers.isEmpty()) {
            progressBar.setVisibility(View.GONE);
            noContactsText.setVisibility(View.VISIBLE);
            return;
        }

        // Query Firebase users by phone (one by one or using index)
        // Since Firebase doesn't support "IN" query for many items, we iterate 
        // OR better yet, we fetch all users if the DB is small, or use optimized queries.
        // For privacy, we should ideally query for each specific number if possible.
        
        databaseReference.child("users").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                for (DataSnapshot userSnapshot : snapshot.getChildren()) {
                    UserModel user = userSnapshot.getValue(UserModel.class);
                    if (user != null && !user.getUid().equals(currentUid)) {
                        // User must be verified
                        if (!user.isEmailVerified() || !user.isPhoneVerified()) continue;
                        
                        String userPhone = user.getPhoneNumberNormalized();
                        if (userPhone != null && contactNumbers.contains(userPhone)) {
                            matchedContactsList.add(user);
                        }
                    }
                }
                
                progressBar.setVisibility(View.GONE);
                contactsAdapter.notifyDataSetChanged();
                
                if (matchedContactsList.isEmpty()) {
                    noContactsText.setText("No Family Chat users found in your contacts");
                    noContactsText.setVisibility(View.VISIBLE);
                } else {
                    noContactsText.setVisibility(View.GONE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                progressBar.setVisibility(View.GONE);
            }
        });
    }

    private void searchByEmail() {
        String email = emailEditText.getText().toString().trim().toLowerCase();
        if (email.isEmpty()) {
            Toast.makeText(this, "Please enter email", Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        searchResultItem.setVisibility(View.GONE);
        searchStatusText.setVisibility(View.GONE);

        // Exact match on emailLowercase
        Query emailQuery = databaseReference.child("users").orderByChild("emailLowercase").equalTo(email);
        emailQuery.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                progressBar.setVisibility(View.GONE);
                if (snapshot.exists()) {
                    for (DataSnapshot userSnapshot : snapshot.getChildren()) {
                        UserModel user = userSnapshot.getValue(UserModel.class);
                        if (user != null) {
                            if (!user.isEmailVerified() || !user.isPhoneVerified()) {
                                searchStatusText.setText("No user found"); // Privacy hide: exists but not verified
                                searchStatusText.setVisibility(View.VISIBLE);
                                return;
                            }
                            displaySearchResult(user);
                            return;
                        }
                    }
                } else {
                    Toast.makeText(AddFriendsActivity.this, "No user found", Toast.LENGTH_SHORT).show();
                    searchStatusText.setText("No user found");
                    searchStatusText.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                progressBar.setVisibility(View.GONE);
            }
        });
    }

    private void displaySearchResult(UserModel user) {
        searchResultItem.setVisibility(View.VISIBLE);
        TextView name = searchResultItem.findViewById(R.id.fullNameText);
        TextView email = searchResultItem.findViewById(R.id.emailText);
        TextView phone = searchResultItem.findViewById(R.id.phoneText);
        MaterialButton btn = searchResultItem.findViewById(R.id.sendRequestButton);

        name.setText(user.getFullName());
        email.setText(user.getEmail());
        phone.setText(user.getPhoneNumber());

        btn.setOnClickListener(v -> sendFriendRequest(user));
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == SCAN_QR_REQUEST && resultCode == RESULT_OK && data != null) {
            String scannedUid = data.getStringExtra("scannedUid");
            if (scannedUid != null) {
                loadUserByUid(scannedUid);
            } else {
                Toast.makeText(this, "Invalid QR code", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void loadUserByUid(String uid) {
        progressBar.setVisibility(View.VISIBLE);
        databaseReference.child("users").child(uid).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                progressBar.setVisibility(View.GONE);
                UserModel user = snapshot.getValue(UserModel.class);
                if (user != null) {
                    // Privacy check: must be verified
                    if (!user.isEmailVerified() || !user.isPhoneVerified()) {
                        Toast.makeText(AddFriendsActivity.this, "This user is not fully verified yet", Toast.LENGTH_LONG).show();
                        return;
                    }
                    
                    // Show in email section for convenience or switch tab
                    tabLayout.getTabAt(2).select();
                    displaySearchResult(user);
                } else {
                    Toast.makeText(AddFriendsActivity.this, "User details not found in database", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                progressBar.setVisibility(View.GONE);
            }
        });
    }

    private void sendFriendRequest(UserModel targetUser) {
        if (currentUser == null) return;
        
        String targetUid = targetUser.getUid();
        
        if (targetUid.equals(currentUid)) {
            Toast.makeText(this, "You cannot add yourself", Toast.LENGTH_SHORT).show();
            return;
        }

        // Validate: Not already friends
        databaseReference.child("friends").child(currentUid).child(targetUid).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    Toast.makeText(AddFriendsActivity.this, "Already friends", Toast.LENGTH_SHORT).show();
                } else {
                    checkPendingRequest(targetUser);
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void checkPendingRequest(UserModel targetUser) {
        databaseReference.child("friend_requests").child(targetUser.getUid()).child(currentUid).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    Toast.makeText(AddFriendsActivity.this, "Friend request already sent", Toast.LENGTH_SHORT).show();
                } else {
                    performSendRequest(targetUser);
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void performSendRequest(UserModel targetUser) {
        long timestamp = System.currentTimeMillis();
        FriendRequestModel request = new FriendRequestModel(
            currentUid,
            targetUser.getUid(),
            currentUser.getFullName(),
            currentUser.getEmail(),
            currentUser.getPhoneNumber(),
            "pending",
            timestamp
        );

        databaseReference.child("friend_requests").child(targetUser.getUid()).child(currentUid).setValue(request)
            .addOnSuccessListener(aVoid -> {
                Toast.makeText(AddFriendsActivity.this, "Friend request sent", Toast.LENGTH_SHORT).show();
            })
            .addOnFailureListener(e -> {
                Toast.makeText(AddFriendsActivity.this, "Failed to send request", Toast.LENGTH_SHORT).show();
            });
    }

    private void loadIncomingRequests() {
        if (currentUid == null) return;
        
        progressBar.setVisibility(View.VISIBLE);
        databaseReference.child("friend_requests").child(currentUid).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                incomingRequestsList.clear();
                for (DataSnapshot data : snapshot.getChildren()) {
                    FriendRequestModel request = data.getValue(FriendRequestModel.class);
                    if (request != null) {
                        incomingRequestsList.add(request);
                    }
                }
                
                progressBar.setVisibility(View.GONE);
                requestsAdapter.notifyDataSetChanged();
                
                if (incomingRequestsList.isEmpty()) {
                    noRequestsText.setVisibility(View.VISIBLE);
                } else {
                    noRequestsText.setVisibility(View.GONE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                progressBar.setVisibility(View.GONE);
            }
        });
    }

    private void acceptFriendRequest(FriendRequestModel request) {
        String senderUid = request.getSenderUid();
        
        // 1. Mark as friends for both
        databaseReference.child("friends").child(currentUid).child(senderUid).setValue(true);
        databaseReference.child("friends").child(senderUid).child(currentUid).setValue(true);
        
        // 2. Remove the request
        databaseReference.child("friend_requests").child(currentUid).child(senderUid).removeValue();
        
        // 3. Create recent chat entries for both
        createRecentChatForBoth(request);
        
        Toast.makeText(this, "Friend request accepted", Toast.LENGTH_SHORT).show();
    }

    private void createRecentChatForBoth(FriendRequestModel request) {
        String senderUid = request.getSenderUid();
        long timestamp = System.currentTimeMillis();
        
        // Use the same format as PrivateChatActivity for consistency
        // Node key prefix must be "private_" for the UnifiedChatAdapter to pick it up correctly
        String myRecentChatId = "private_" + senderUid;
        String senderRecentChatId = "private_" + currentUid;
        
        // Chat item for current user
        java.util.Map<String, Object> myRecent = new java.util.HashMap<>();
        myRecent.put("chatType", "private");
        myRecent.put("chatId", senderUid); // In this app, roomId for private chat is often the other user's ID
        myRecent.put("otherUserId", senderUid);
        myRecent.put("otherUserName", request.getSenderName());
        myRecent.put("lastMessage", "You are now friends! Say hi 👋");
        myRecent.put("lastTimestamp", timestamp);
        myRecent.put("lastMessageType", "text");
        
        databaseReference.child("recent_chats").child(currentUid).child(myRecentChatId).setValue(myRecent);
        
        // Chat item for sender
        if (currentUser != null) {
            java.util.Map<String, Object> senderRecent = new java.util.HashMap<>();
            senderRecent.put("chatType", "private");
            senderRecent.put("chatId", currentUid);
            senderRecent.put("otherUserId", currentUid);
            senderRecent.put("otherUserName", currentUser.getFullName());
            senderRecent.put("lastMessage", "You are now friends! Say hi 👋");
            senderRecent.put("lastTimestamp", timestamp);
            senderRecent.put("lastMessageType", "text");
            
            databaseReference.child("recent_chats").child(senderUid).child(senderRecentChatId).setValue(senderRecent);
        }
    }

    private void declineFriendRequest(FriendRequestModel request) {
        databaseReference.child("friend_requests").child(currentUid).child(request.getSenderUid()).removeValue()
            .addOnSuccessListener(aVoid -> Toast.makeText(AddFriendsActivity.this, "Friend request declined", Toast.LENGTH_SHORT).show());
    }
}
