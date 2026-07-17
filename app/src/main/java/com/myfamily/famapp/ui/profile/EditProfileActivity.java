package com.myfamily.famapp.ui.profile;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.myfamily.famapp.R;
import com.myfamily.famapp.models.UserModel;
import com.myfamily.famapp.utils.CloudinaryUploadHelper;

import java.util.HashMap;
import java.util.Map;

/**
 * EditProfileActivity: Allows users to update their profile information.
 * Supports image upload to Cloudinary and real-time database updates.
 */
public class EditProfileActivity extends AppCompatActivity {

    private static final String TAG = "EditProfileActivity";

    // UI Components
    private ImageView editProfileImageView;
    private FloatingActionButton changeImageFab;
    private TextInputEditText fullNameEditText;
    private TextInputEditText aboutEditText;
    private TextInputEditText countryEditText;
    private MaterialButton saveProfileButton;
    private ProgressBar progressBar;
    private Toolbar toolbar;

    // Firebase & Utilities
    private DatabaseReference userRef;
    private String currentUserId;
    private String targetUserId;
    private CloudinaryUploadHelper cloudinaryUploadHelper;
    private Uri selectedImageUri;
    private String currentProfileImageUrl;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);

        // Security check
        currentUserId = FirebaseAuth.getInstance().getUid();
        targetUserId = getIntent().getStringExtra("targetUserUid");

        if (targetUserId == null || !targetUserId.equals(currentUserId)) {
            Toast.makeText(this, "You can only edit your own profile", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Initialize Components
        initializeViews();
        setupToolbar();

        // Load existing user data
        loadUserData();

        // Setup image picker
        setupImagePicker();
    }

    private void initializeViews() {
        editProfileImageView = findViewById(R.id.editProfileImageView);
        changeImageFab = findViewById(R.id.changeImageFab);
        fullNameEditText = findViewById(R.id.fullNameEditText);
        aboutEditText = findViewById(R.id.aboutEditText);
        countryEditText = findViewById(R.id.countryEditText);
        saveProfileButton = findViewById(R.id.saveProfileButton);
        progressBar = findViewById(R.id.progressBar);
        toolbar = findViewById(R.id.toolbar);
        
        cloudinaryUploadHelper = new CloudinaryUploadHelper();

        saveProfileButton.setOnClickListener(v -> saveProfileChanges());
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setHomeAsUpIndicator(R.drawable.ic_close);
        }
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void loadUserData() {
        userRef = FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("users").child(currentUserId);

        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                UserModel user = snapshot.getValue(UserModel.class);
                if (user != null) {
                    fullNameEditText.setText(user.getFullName());
                    aboutEditText.setText(user.getAbout());
                    countryEditText.setText(user.getCountry());
                    currentProfileImageUrl = user.getProfileImage();

                    if (!TextUtils.isEmpty(currentProfileImageUrl)) {
                        if (!isFinishing() && !isDestroyed()) {
                            Glide.with(EditProfileActivity.this)
                                    .load(currentProfileImageUrl)
                                    .placeholder(R.drawable.ic_person)
                                    .circleCrop()
                                    .into(editProfileImageView);
                        }
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Database error: " + error.getMessage());
            }
        });
    }

    private final ActivityResultLauncher<Intent> imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    selectedImageUri = result.getData().getData();
                    if (selectedImageUri != null) {
                        if (!isFinishing() && !isDestroyed()) {
                            Glide.with(this)
                                    .load(selectedImageUri)
                                    .circleCrop()
                                    .into(editProfileImageView);
                        }
                    }
                }
            }
    );

    private void setupImagePicker() {
        View.OnClickListener pickImageListener = v -> {
            Intent intent = new Intent(Intent.ACTION_PICK);
            intent.setType("image/*");
            imagePickerLauncher.launch(intent);
        };
        changeImageFab.setOnClickListener(pickImageListener);
        editProfileImageView.setOnClickListener(pickImageListener);
    }

    private void saveProfileChanges() {
        String fullName = fullNameEditText.getText().toString().trim();
        String about = aboutEditText.getText().toString().trim();
        String country = countryEditText.getText().toString().trim();

        if (TextUtils.isEmpty(fullName)) {
            fullNameEditText.setError("Name cannot be empty");
            return;
        }

        setLoading(true);

        if (selectedImageUri != null) {
            // Upload new image first
            uploadImageAndSaveProfile(fullName, about, country);
        } else {
            // Only update text fields
            updateDatabaseProfile(fullName, about, country, currentProfileImageUrl);
        }
    }

    private void uploadImageAndSaveProfile(String fullName, String about, String country) {
        cloudinaryUploadHelper.uploadMedia(this, selectedImageUri, new CloudinaryUploadHelper.UploadCallback() {
            @Override
            public void onUploadSuccess(String secureUrl, String publicId, String resourceType) {
                updateDatabaseProfile(fullName, about, country, secureUrl);
            }

            @Override
            public void onUploadFailed(String errorMessage) {
                runOnUiThread(() -> {
                    setLoading(false);
                    Toast.makeText(EditProfileActivity.this, "Failed to upload profile image", Toast.LENGTH_SHORT).show();
                    Log.e(TAG, "Upload failed: " + errorMessage);
                });
            }
        });
    }

    private void updateDatabaseProfile(String fullName, String about, String country, String imageUrl) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("fullName", fullName);
        updates.put("about", about);
        updates.put("country", country);
        updates.put("profileImage", imageUrl);
        updates.put("updatedAt", System.currentTimeMillis());

        userRef.updateChildren(updates).addOnCompleteListener(task -> {
            runOnUiThread(() -> {
                setLoading(false);
                if (task.isSuccessful()) {
                    Toast.makeText(EditProfileActivity.this, "Profile updated successfully", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    Toast.makeText(EditProfileActivity.this, "Failed to update profile", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void setLoading(boolean isLoading) {
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        saveProfileButton.setVisibility(isLoading ? View.GONE : View.VISIBLE);
        saveProfileButton.setEnabled(!isLoading);
        changeImageFab.setEnabled(!isLoading);
        fullNameEditText.setEnabled(!isLoading);
        aboutEditText.setEnabled(!isLoading);
        countryEditText.setEnabled(!isLoading);
    }
}
