package com.myfamily.famapp.ui.family;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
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
import com.myfamily.famapp.models.FamilyModel;
import com.myfamily.famapp.utils.CloudinaryUploadHelper;

import java.util.HashMap;
import java.util.Map;

public class EditFamilyProfileActivity extends AppCompatActivity {

    private static final String TAG = "EditFamilyProfileActivity";

    // UI Components
    private ImageView editFamilyImageView;
    private TextView editFamilyLetterPlaceholder;
    private TextInputEditText editFamilyNameEditText;
    private TextInputEditText editFamilyAboutEditText;
    private MaterialButton saveFamilyProfileButton;
    private FloatingActionButton changeImageFab;
    private ProgressBar progressBar;
    private Toolbar toolbar;

    // Firebase
    private DatabaseReference familyRef;
    private String familyId;
    private String currentUserId;
    private FamilyModel currentFamily;

    // Helpers
    private CloudinaryUploadHelper cloudinaryUploadHelper;
    private Uri selectedImageUri;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_family_profile);

        familyId = getIntent().getStringExtra("familyId");
        currentUserId = FirebaseAuth.getInstance().getUid();

        if (familyId == null) {
            Toast.makeText(this, "Family ID not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        familyRef = FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference().child("families").child(familyId);
        cloudinaryUploadHelper = new CloudinaryUploadHelper();

        initializeViews();
        setupToolbar();
        loadFamilyData();
    }

    private void initializeViews() {
        editFamilyImageView = findViewById(R.id.editFamilyImageView);
        editFamilyLetterPlaceholder = findViewById(R.id.editFamilyLetterPlaceholder);
        editFamilyNameEditText = findViewById(R.id.editFamilyNameEditText);
        editFamilyAboutEditText = findViewById(R.id.editFamilyAboutEditText);
        saveFamilyProfileButton = findViewById(R.id.saveFamilyProfileButton);
        changeImageFab = findViewById(R.id.changeImageFab);
        progressBar = findViewById(R.id.progressBar);
        toolbar = findViewById(R.id.toolbar);

        changeImageFab.setOnClickListener(v -> pickImage());
        saveFamilyProfileButton.setOnClickListener(v -> validateAndSave());
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void loadFamilyData() {
        progressBar.setVisibility(View.VISIBLE);
        familyRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                progressBar.setVisibility(View.GONE);
                currentFamily = snapshot.getValue(FamilyModel.class);

                if (currentFamily != null) {
                    // SECURITY CHECK
                    if (currentUserId == null || !currentUserId.equals(currentFamily.getCreatedBy())) {
                        Toast.makeText(EditFamilyProfileActivity.this, "Only family creator can edit this profile", Toast.LENGTH_SHORT).show();
                        finish();
                        return;
                    }

                    displayFamilyData();
                } else {
                    Toast.makeText(EditFamilyProfileActivity.this, "Failed to load family profile", Toast.LENGTH_SHORT).show();
                    finish();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(EditFamilyProfileActivity.this, "Failed to load family profile", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void displayFamilyData() {
        editFamilyNameEditText.setText(currentFamily.getFamilyName());
        editFamilyAboutEditText.setText(currentFamily.getFamilyAbout());

        String imageUrl = currentFamily.getFamilyImage();
        if (imageUrl != null && !imageUrl.isEmpty()) {
            editFamilyImageView.setVisibility(View.VISIBLE);
            editFamilyLetterPlaceholder.setVisibility(View.GONE);
            Glide.with(this)
                    .load(imageUrl)
                    .placeholder(R.drawable.bg_circle_purple)
                    .circleCrop()
                    .into(editFamilyImageView);
        } else {
            editFamilyImageView.setVisibility(View.GONE);
            editFamilyLetterPlaceholder.setVisibility(View.VISIBLE);
            String firstLetter = currentFamily.getFamilyName() != null && !currentFamily.getFamilyName().isEmpty() 
                ? String.valueOf(currentFamily.getFamilyName().charAt(0)).toUpperCase() : "?";
            editFamilyLetterPlaceholder.setText(firstLetter);
        }
    }

    private final ActivityResultLauncher<Intent> imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    selectedImageUri = result.getData().getData();
                    if (selectedImageUri != null) {
                        editFamilyImageView.setVisibility(View.VISIBLE);
                        editFamilyLetterPlaceholder.setVisibility(View.GONE);
                        Glide.with(this).load(selectedImageUri).circleCrop().into(editFamilyImageView);
                    }
                }
            }
    );

    private void pickImage() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        imagePickerLauncher.launch(intent);
    }

    private void validateAndSave() {
        String name = editFamilyNameEditText.getText().toString().trim();
        String about = editFamilyAboutEditText.getText().toString().trim();

        if (name.isEmpty()) {
            editFamilyNameEditText.setError("Family name is required");
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        saveFamilyProfileButton.setEnabled(false);

        if (selectedImageUri != null) {
            // Upload new image
            uploadImage(name, about);
        } else {
            // Just update text fields
            saveToFirebase(name, about, currentFamily.getFamilyImage());
        }
    }

    private void uploadImage(String name, String about) {
        cloudinaryUploadHelper.uploadMedia(this, selectedImageUri, new CloudinaryUploadHelper.UploadCallback() {
            @Override
            public void onUploadSuccess(String secureUrl, String publicId, String resourceType) {
                runOnUiThread(() -> saveToFirebase(name, about, secureUrl));
            }

            @Override
            public void onUploadFailed(String errorMessage) {
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    saveFamilyProfileButton.setEnabled(true);
                    Toast.makeText(EditFamilyProfileActivity.this, "Failed to upload family image", Toast.LENGTH_SHORT).show();
                    Log.e(TAG, "Upload failed: " + errorMessage);
                });
            }
        });
    }

    private void saveToFirebase(String name, String about, String imageUrl) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("familyName", name);
        updates.put("familyAbout", about);
        updates.put("familyImage", imageUrl);

        familyRef.updateChildren(updates).addOnCompleteListener(task -> {
            progressBar.setVisibility(View.GONE);
            saveFamilyProfileButton.setEnabled(true);

            if (task.isSuccessful()) {
                Toast.makeText(EditFamilyProfileActivity.this, "Family profile updated successfully", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(EditFamilyProfileActivity.this, "Failed to update family profile", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
