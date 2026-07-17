package com.myfamily.famapp.ui.family;

import android.content.Intent;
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
import com.myfamily.famapp.models.FamilyModel;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class FamilyProfileActivity extends AppCompatActivity {

    private static final String TAG = "FamilyProfileActivity";

    // UI Components
    private ImageView familyImageView;
    private TextView familyLetterPlaceholder;
    private TextView familyAboutTextView;
    private TextView memberCountTextView;
    private TextView createdDateTextView;
    private TextView familyCodeTextView;
    private MaterialButton editFamilyButton;
    private CollapsingToolbarLayout collapsingToolbarLayout;
    private Toolbar toolbar;

    // Firebase
    private DatabaseReference baseRef;
    private String familyId;
    private String currentUserId;
    private ValueEventListener familyListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_family_profile);

        // Get data from intent
        familyId = getIntent().getStringExtra("familyId");
        currentUserId = FirebaseAuth.getInstance().getUid();

        if (familyId == null) {
            Toast.makeText(this, "Family ID not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        baseRef = FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference();

        // Initialize Views
        initializeViews();

        // Setup Toolbar
        setupToolbar();

        // Load Family Data
        loadFamilyProfile();
        
        // Load Member Count
        loadMemberCount();
    }

    private void initializeViews() {
        familyImageView = findViewById(R.id.familyImageView);
        familyLetterPlaceholder = findViewById(R.id.familyLetterPlaceholder);
        familyAboutTextView = findViewById(R.id.familyAboutTextView);
        memberCountTextView = findViewById(R.id.memberCountTextView);
        createdDateTextView = findViewById(R.id.createdDateTextView);
        familyCodeTextView = findViewById(R.id.familyCodeTextView);
        editFamilyButton = findViewById(R.id.editFamilyButton);
        collapsingToolbarLayout = findViewById(R.id.collapsingToolbarLayout);
        toolbar = findViewById(R.id.toolbar);

        editFamilyButton.setOnClickListener(v -> {
            Intent intent = new Intent(FamilyProfileActivity.this, EditFamilyProfileActivity.class);
            intent.putExtra("familyId", familyId);
            startActivity(intent);
        });
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("");
        }
        toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void loadFamilyProfile() {
        DatabaseReference familyRef = baseRef.child("families").child(familyId);

        familyListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (isFinishing() || isDestroyed()) return;
                
                FamilyModel family = snapshot.getValue(FamilyModel.class);
                if (family != null) {
                    displayFamilyData(family);
                } else {
                    Toast.makeText(FamilyProfileActivity.this, "Failed to load family profile", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (isFinishing() || isDestroyed()) return;
                Log.e(TAG, "Error loading family profile: " + error.getMessage());
                Toast.makeText(FamilyProfileActivity.this, "Failed to load family profile", Toast.LENGTH_SHORT).show();
            }
        };
        
        familyRef.addValueEventListener(familyListener);
    }

    private void loadMemberCount() {
        baseRef.child("families").child(familyId).child("members").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                long count = snapshot.getChildrenCount();
                memberCountTextView.setText(count + (count == 1 ? " member" : " members"));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void displayFamilyData(FamilyModel family) {
        collapsingToolbarLayout.setTitle(family.getFamilyName());
        familyAboutTextView.setText(family.getFamilyAbout() != null && !family.getFamilyAbout().isEmpty() 
            ? family.getFamilyAbout() : "No description available.");
        familyCodeTextView.setText(family.getInviteCode() != null ? family.getInviteCode() : "N/A");

        // Created Date
        if (family.getCreatedAt() != 0) {
            SimpleDateFormat sdf = new SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault());
            createdDateTextView.setText(sdf.format(new Date(family.getCreatedAt())));
        } else {
            createdDateTextView.setText("Date unavailable");
        }

        // Show Edit Button only for Creator
        if (currentUserId != null && currentUserId.equals(family.getCreatedBy())) {
            editFamilyButton.setVisibility(View.VISIBLE);
        } else {
            editFamilyButton.setVisibility(View.GONE);
        }

        // Profile Image
        String imageUrl = family.getFamilyImage();
        if (imageUrl != null && !imageUrl.isEmpty()) {
            familyImageView.setVisibility(View.VISIBLE);
            familyLetterPlaceholder.setVisibility(View.GONE);
            if (!isFinishing() && !isDestroyed()) {
                Glide.with(this)
                        .load(imageUrl)
                        .placeholder(R.drawable.bg_circle_purple)
                        .circleCrop()
                        .into(familyImageView);
            }
        } else {
            familyImageView.setVisibility(View.GONE);
            familyLetterPlaceholder.setVisibility(View.VISIBLE);
            String firstLetter = family.getFamilyName() != null && !family.getFamilyName().isEmpty() 
                ? String.valueOf(family.getFamilyName().charAt(0)).toUpperCase() : "?";
            familyLetterPlaceholder.setText(firstLetter);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (familyId != null && familyListener != null) {
            baseRef.child("families").child(familyId).removeEventListener(familyListener);
        }
    }
}
