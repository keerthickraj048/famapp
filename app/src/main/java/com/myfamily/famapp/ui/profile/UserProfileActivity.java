package com.myfamily.famapp.ui.profile;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.bumptech.glide.Glide;
import com.google.android.material.appbar.CollapsingToolbarLayout;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.myfamily.famapp.R;
import com.google.zxing.BarcodeFormat;
import com.journeyapps.barcodescanner.BarcodeEncoder;
import com.myfamily.famapp.models.FriendRequestModel;
import com.myfamily.famapp.models.UserModel;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * UserProfileActivity: Shows user profile details.
 * Supports viewing own profile and other users' profiles.
 */
public class UserProfileActivity extends AppCompatActivity {

    private static final String TAG = "UserProfileActivity";

    // UI Components
    private ImageView profileImageView, qrCodeImageView;
    private TextView aboutTextView, emailTextView, phoneTextView, countryTextView, joinedTextView;
    private MaterialButton editProfileButton, friendRequestButton;
    private View qrCodeCard;
    private CollapsingToolbarLayout collapsingToolbarLayout;
    private Toolbar toolbar;

    // Firebase
    private DatabaseReference userRef;
    private DatabaseReference databaseReference;
    private String targetUserId;
    private String currentUserId;
    private boolean isSelf;
    private ValueEventListener profileListener;
    private UserModel currentUserModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_profile);

        // Get data from intent
        targetUserId = getIntent().getStringExtra("targetUserUid");
        isSelf = getIntent().getBooleanExtra("isSelf", false);
        currentUserId = FirebaseAuth.getInstance().getUid();

        if (targetUserId == null && !isSelf) {
            Toast.makeText(this, "User not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        if (isSelf) {
            targetUserId = currentUserId;
        }

        databaseReference = FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference();

        // Initialize Views
        initializeViews();

        // Setup Toolbar
        setupToolbar();

        if (isSelf) {
            qrCodeCard.setVisibility(View.VISIBLE);
            editProfileButton.setVisibility(View.VISIBLE);
            generateSelfQrCode();
        } else {
            qrCodeCard.setVisibility(View.GONE);
            editProfileButton.setVisibility(View.GONE);
            loadCurrentUserModel();
            checkFriendshipStatus();
        }

        // Load User Data
        loadUserProfile();
    }

    private void initializeViews() {
        profileImageView = findViewById(R.id.profileImageView);
        aboutTextView = findViewById(R.id.aboutTextView);
        emailTextView = findViewById(R.id.emailTextView);
        phoneTextView = findViewById(R.id.phoneTextView);
        countryTextView = findViewById(R.id.countryTextView);
        joinedTextView = findViewById(R.id.joinedTextView);
        editProfileButton = findViewById(R.id.editProfileButton);
        friendRequestButton = findViewById(R.id.friendRequestButton);
        qrCodeCard = findViewById(R.id.qrCodeCard);
        qrCodeImageView = findViewById(R.id.qrCodeImageView);
        collapsingToolbarLayout = findViewById(R.id.collapsingToolbarLayout);
        toolbar = findViewById(R.id.toolbar);

        editProfileButton.setOnClickListener(v -> {
            Intent intent = new Intent(UserProfileActivity.this, EditProfileActivity.class);
            intent.putExtra("targetUserUid", targetUserId);
            startActivity(intent);
        });

        friendRequestButton.setOnClickListener(v -> sendFriendRequest());
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("");
        }
        toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void loadUserProfile() {
        userRef = FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("users").child(targetUserId);

        profileListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (isFinishing() || isDestroyed()) return;
                
                UserModel user = snapshot.getValue(UserModel.class);
                if (user != null) {
                    displayUserData(user);
                } else {
                    Toast.makeText(UserProfileActivity.this, "Failed to load profile", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (isFinishing() || isDestroyed()) return;
                Log.e(TAG, "Error loading profile: " + error.getMessage());
                Toast.makeText(UserProfileActivity.this, "Failed to load profile", Toast.LENGTH_SHORT).show();
            }
        };
        
        userRef.addValueEventListener(profileListener);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (userRef != null && profileListener != null) {
            userRef.removeEventListener(profileListener);
        }
    }

    private void generateSelfQrCode() {
        try {
            String qrContent = "FAMILYCHAT_USER:" + currentUserId;
            BarcodeEncoder barcodeEncoder = new BarcodeEncoder();
            Bitmap bitmap = barcodeEncoder.encodeBitmap(qrContent, BarcodeFormat.QR_CODE, 512, 512);
            qrCodeImageView.setImageBitmap(bitmap);
        } catch (Exception e) {
            Log.e(TAG, "Error generating QR: " + e.getMessage());
        }
    }

    private void loadCurrentUserModel() {
        databaseReference.child("users").child(currentUserId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                currentUserModel = snapshot.getValue(UserModel.class);
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void checkFriendshipStatus() {
        if (isSelf || targetUserId == null) return;

        // Check if already friends
        databaseReference.child("friends").child(currentUserId).child(targetUserId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    friendRequestButton.setVisibility(View.VISIBLE);
                    friendRequestButton.setText("Already friends");
                    friendRequestButton.setEnabled(false);
                    friendRequestButton.setIconResource(R.drawable.ic_check);
                } else {
                    checkPendingRequest();
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void checkPendingRequest() {
        databaseReference.child("friend_requests").child(targetUserId).child(currentUserId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    friendRequestButton.setVisibility(View.VISIBLE);
                    friendRequestButton.setText("Request Pending");
                    friendRequestButton.setEnabled(false);
                } else {
                    friendRequestButton.setVisibility(View.VISIBLE);
                    friendRequestButton.setText("Send Friend Request");
                    friendRequestButton.setEnabled(true);
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void sendFriendRequest() {
        if (currentUserModel == null || targetUserId == null) {
            Toast.makeText(this, "User not ready, please try again", Toast.LENGTH_SHORT).show();
            return;
        }
        
        long timestamp = System.currentTimeMillis();
        FriendRequestModel request = new FriendRequestModel(
            currentUserId,
            targetUserId,
            currentUserModel.getFullName(),
            currentUserModel.getEmail(),
            currentUserModel.getPhoneNumber(),
            "pending",
            timestamp
        );

        databaseReference.child("friend_requests").child(targetUserId).child(currentUserId).setValue(request)
            .addOnSuccessListener(aVoid -> {
                Toast.makeText(UserProfileActivity.this, "Friend request sent", Toast.LENGTH_SHORT).show();
                friendRequestButton.setText("Request Pending");
                friendRequestButton.setEnabled(false);
            })
            .addOnFailureListener(e -> {
                Toast.makeText(UserProfileActivity.this, "Failed to send request", Toast.LENGTH_SHORT).show();
            });
    }

    private void displayUserData(UserModel user) {
        String name = user.getDisplayName();
        if (isSelf || targetUserId.equals(currentUserId)) {
            name += " (You)";
        }
        
        collapsingToolbarLayout.setTitle(name);
        emailTextView.setText(user.getEmail() != null ? user.getEmail() : "No email");
        phoneTextView.setText(user.getPhoneNumber() != null ? user.getPhoneNumber() : "No phone number");
        countryTextView.setText(user.getCountry() != null ? user.getCountry() : "Not specified");
        aboutTextView.setText(user.getAbout() != null && !user.getAbout().isEmpty() ? user.getAbout() : "Hey there! I am using Family Chat.");
        
        // Joined Date
        if (user.getCreatedAt() != 0) {
            SimpleDateFormat sdf = new SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault());
            joinedTextView.setText(sdf.format(new Date(user.getCreatedAt())));
        } else {
            joinedTextView.setText("Joining date unavailable");
        }

        // Profile Image
        if (user.getProfileImage() != null && !user.getProfileImage().isEmpty()) {
            if (!isFinishing() && !isDestroyed()) {
                Glide.with(this)
                        .load(user.getProfileImage())
                        .placeholder(R.drawable.ic_person)
                        .circleCrop()
                        .into(profileImageView);
            }
        } else {
            // Text avatar placeholder logic can be added here or just show drawable
            profileImageView.setImageResource(R.drawable.ic_person);
        }
    }
}
