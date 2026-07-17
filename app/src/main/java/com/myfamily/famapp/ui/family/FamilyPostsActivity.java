package com.myfamily.famapp.ui.family;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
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
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.myfamily.famapp.R;
import com.myfamily.famapp.adapters.FamilyPostsAdapter;
import com.myfamily.famapp.models.FamilyPostModel;
import com.myfamily.famapp.models.UserModel;
import com.myfamily.famapp.utils.ExpiryUtils;
import com.myfamily.famapp.utils.VideoCompressionHelper;
import com.myfamily.famapp.utils.FileUtils;
import android.provider.OpenableColumns;
import android.database.Cursor;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import com.myfamily.famapp.utils.CloudinaryUploadHelper;
import java.util.Comparator;

public class FamilyPostsActivity extends AppCompatActivity {

    private static final String TAG = "FamilyPostsActivity";
    
    // UI components
    private RecyclerView recyclerView;
    private FamilyPostsAdapter postsAdapter;
    private List<FamilyPostModel> postsList;
    private LinearLayout textEmpty;
    private FloatingActionButton fabAddPost;
    private Toolbar selectionToolbar;
    
    // Firebase
    private DatabaseReference databaseReference;
    private DatabaseReference familyPostsReference;
    private DatabaseReference postLikesReference;
    private DatabaseReference postSavesReference;
    private DatabaseReference postSavedByAnyReference;
    private DatabaseReference postCommentsReference;
    private FirebaseAuth firebaseAuth;
    private FirebaseUser currentUser;
    
    // User data
    private String currentUserId;
    private String currentUserName;
    private String currentFamilyId;
    
    // Firebase Storage
    private FirebaseStorage firebaseStorage;
    private StorageReference storageReference;
    private CloudinaryUploadHelper cloudinaryUploadHelper;
    
    // Request codes for media pickers
    private static final int PICK_IMAGE_REQUEST = 1001;
    private static final int PICK_VIDEO_REQUEST = 1002;
    private static final int PICK_AUDIO_REQUEST = 1003;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_family_posts);

        // Initialize Firebase
        firebaseAuth = FirebaseAuth.getInstance();
        currentUser = firebaseAuth.getCurrentUser();
        databaseReference = FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference("family_posts");
        familyPostsReference = databaseReference;
        postLikesReference = FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference("post_likes");
        postSavesReference = FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference("post_saves");
        postSavedByAnyReference = FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference("post_saved_by_any");
        postCommentsReference = FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference("post_comments");
        
        // Initialize Firebase Storage using default instance
        firebaseStorage = FirebaseStorage.getInstance();
        storageReference = firebaseStorage.getReference();
        cloudinaryUploadHelper = new CloudinaryUploadHelper();

        // Get current user info
        if (currentUser != null) {
            currentUserId = currentUser.getUid();
            currentUserName = currentUser.getDisplayName() != null ? currentUser.getDisplayName() : "Anonymous";
            
            // Get family ID from intent extras
            currentFamilyId = getIntent().getStringExtra("familyId");
            Log.d(TAG, "Family ID from intent: " + currentFamilyId);
            
            if (currentFamilyId == null || currentFamilyId.isEmpty()) {
                // Try to get from userModel as fallback
                UserModel userModel = (UserModel) getIntent().getSerializableExtra("userModel");
                Log.d(TAG, "UserModel from intent: " + (userModel != null ? "found" : "null"));
                if (userModel != null && userModel.getFamilyId() != null) {
                    currentFamilyId = userModel.getFamilyId();
                    Log.d(TAG, "Family ID from userModel: " + currentFamilyId);
                } else {
                    // Fallback - try to get user's actual family or show error
                    Log.e(TAG, "No family ID found in intent or userModel");
                    Toast.makeText(this, "No family selected. Please select a family first.", Toast.LENGTH_LONG).show();
                    finish(); // Close this activity and go back
                    return;
                }
            }
        } else {
            // User not logged in
            Toast.makeText(this, "Please login to view family posts", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Initialize UI
        initializeUI();
        
        // Load posts
        loadFamilyPosts();
    }

    private void initializeUI() {
        // Setup toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Family Posts");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        // Setup RecyclerView
        recyclerView = findViewById(R.id.postsRecyclerView);
        textEmpty = findViewById(R.id.emptyStateLayout);
        fabAddPost = findViewById(R.id.fabCreatePost);
        selectionToolbar = findViewById(R.id.selectionToolbar);
        setupSelectionToolbar();

        // Setup adapter
        postsList = new ArrayList<>();
        postsAdapter = new FamilyPostsAdapter(postsList, this, new FamilyPostsAdapter.OnPostInteractionListener() {
            @Override
            public void onLikeClicked(FamilyPostModel post, int position) {
                toggleLikePost(post);
            }

            @Override
            public void onSaveClicked(FamilyPostModel post, int position) {
                toggleSavePost(post);
            }

            @Override
            public void onCommentClicked(FamilyPostModel post, int position) {
                showCommentDialog(post);
            }
        }, new FamilyPostsAdapter.OnPostSelectionListener() {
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
                } else {
                    if (selectionToolbar != null) selectionToolbar.setVisibility(View.GONE);
                }
            }
        });

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(postsAdapter);

        // Setup FAB
        fabAddPost.setOnClickListener(view -> showPostTypeSelectionDialog());

        // Update empty state
        updateEmptyState();
    }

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
            if (postsAdapter != null) {
                postsAdapter.clearSelection();
            }
        });
    }

    private void showDeleteConfirmation() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Delete for me")
            .setMessage("Are you sure you want to delete selected posts for you? They will still be visible to other family members.")
            .setPositiveButton("Delete", (dialog, which) -> deleteSelectedPosts())
            .setNegativeButton("Cancel", null)
            .show();
    }


    private void loadFamilyPosts() {
        if (currentFamilyId == null) {
            Log.e(TAG, "Cannot load posts: family ID is null");
            updateEmptyState();
            return;
        }

        Log.d(TAG, "Loading posts for family: " + currentFamilyId);
        
        familyPostsReference.child(currentFamilyId)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                        // Create a temporary list to hold current posts
                        List<FamilyPostModel> newPostsList = new ArrayList<>();
                        
                        if (dataSnapshot.exists() && dataSnapshot.hasChildren()) {
                            long totalPosts = dataSnapshot.getChildrenCount();
                            final int[] processedCount = {0};
                            
                            for (DataSnapshot postSnapshot : dataSnapshot.getChildren()) {
                                FamilyPostModel post = postSnapshot.getValue(FamilyPostModel.class);
                                if (post != null) {
                                    if (post.getPostId() == null) post.setPostId(postSnapshot.getKey());
                                    if (post.getFamilyId() == null) post.setFamilyId(currentFamilyId);
                                    
                                    // Process checking and adding in a way that allows us to batch updates
                                    checkHiddenAndCollectPost(post, newPostsList, () -> {
                                        processedCount[0]++;
                                        if (processedCount[0] == totalPosts) {
                                            // All posts from this Snapshot processed
                                            finalizeAndSortPosts(newPostsList);
                                        }
                                    });
                                } else {
                                    processedCount[0]++; // Skip null posts
                                }
                            }
                        } else {
                            finalizeAndSortPosts(new ArrayList<>());
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                        Log.e(TAG, "Database error loading posts: " + databaseError.getMessage());
                        Toast.makeText(FamilyPostsActivity.this, "Error loading posts", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private boolean shouldShowPost(FamilyPostModel post) {
        if (!post.isExpired()) {
            return true; // Not expired, show it
        }
        
        // Expired - check if protected (saved by any user)
        // This protection applies to ALL users, including the original poster
        return post.isSavedByAnyUser();
    }

    private void safelyDeleteExpiredPost(String postId) {
        if (postId == null) return;
        
        // Double-check protection status before deletion
        postSavedByAnyReference.child(postId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                        boolean isProtected = dataSnapshot.exists() && dataSnapshot.hasChildren();
                        
                        if (!isProtected) {
                            // No one saved this post, safe to delete
                            familyPostsReference.child(currentFamilyId).child(postId).removeValue()
                                    .addOnSuccessListener(aVoid -> {
                                        Log.d(TAG, "Safely deleted expired post: " + postId);
                                    })
                                    .addOnFailureListener(e -> {
                                        Log.e(TAG, "Error deleting expired post: " + e.getMessage());
                                    });
                        } else {
                            Log.d(TAG, "Post protected from deletion: " + postId);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                        Log.e(TAG, "Error checking protection before deletion: " + databaseError.getMessage());
                    }
                });
    }

    private void loadPostInteractionStates(FamilyPostModel post) {
        if (post.getPostId() == null || currentUserId == null) return;
        
        // Check if current user liked this post
        postLikesReference.child(post.getPostId()).child(currentUserId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                        post.setLikedByCurrentUser(dataSnapshot.exists());
                        postsAdapter.updatePost(postsList.indexOf(post), post);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                        Log.e(TAG, "Error checking like state: " + databaseError.getMessage());
                    }
                });
        
        // Check if current user saved this post
        FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("familyPostUserState")
                .child(currentFamilyId)
                .child(post.getPostId())
                .child(currentUserId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                        if (dataSnapshot.exists()) {
                            Boolean isSaved = dataSnapshot.child("isSaved").getValue(Boolean.class);
                            post.setSavedByCurrentUser(isSaved != null && isSaved);
                        } else {
                            post.setSavedByCurrentUser(false);
                        }
                        postsAdapter.updatePost(postsList.indexOf(post), post);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                        Log.e(TAG, "Error checking save state: " + databaseError.getMessage());
                    }
                });
        
        // Load comment count
        loadCommentCount(post);
    }

    private void loadCommentCount(FamilyPostModel post) {
        if (post.getPostId() == null) return;
        
        postCommentsReference.child(post.getPostId())
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                        long commentCount = dataSnapshot.getChildrenCount();
                        post.setCommentCount(commentCount);
                        
                        // Update UI
                        postsAdapter.updatePost(postsList.indexOf(post), post);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                        Log.e(TAG, "Database error loading comments: " + databaseError.getMessage());
                        Toast.makeText(FamilyPostsActivity.this, "Error loading comments", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void toggleLikePost(FamilyPostModel post) {
        if (post.getPostId() == null || currentUserId == null || post.isProcessingLike()) return;
        
        post.setProcessingLike(true);
        postsAdapter.updatePost(postsList.indexOf(post), post);
        
        DatabaseReference postLikeRef = postLikesReference.child(post.getPostId()).child(currentUserId);
        
        if (post.isLikedByCurrentUser()) {
            // Unlike the post
            postLikeRef.removeValue()
                    .addOnSuccessListener(aVoid -> {
                        post.setLikedByCurrentUser(false);
                        post.setLikeCount(Math.max(0, post.getLikeCount() - 1));
                        updateLikeCountInDatabase(post, -1);
                        post.setProcessingLike(false);
                        postsAdapter.updatePost(postsList.indexOf(post), post);
                        Log.d(TAG, "Post unliked: " + post.getPostId());
                    })
                    .addOnFailureListener(e -> {
                        post.setProcessingLike(false);
                        postsAdapter.updatePost(postsList.indexOf(post), post);
                        Log.e(TAG, "Error unliking post: " + e.getMessage());
                        Toast.makeText(FamilyPostsActivity.this, "Error unliking post", Toast.LENGTH_SHORT).show();
                    });
        } else {
            // Like the post
            postLikeRef.setValue(true)
                    .addOnSuccessListener(aVoid -> {
                        post.setLikedByCurrentUser(true);
                        post.setLikeCount(post.getLikeCount() + 1);
                        updateLikeCountInDatabase(post, 1);
                        post.setProcessingLike(false);
                        postsAdapter.updatePost(postsList.indexOf(post), post);
                        Log.d(TAG, "Post liked: " + post.getPostId());
                    })
                    .addOnFailureListener(e -> {
                        post.setProcessingLike(false);
                        postsAdapter.updatePost(postsList.indexOf(post), post);
                        Log.e(TAG, "Error liking post: " + e.getMessage());
                        Toast.makeText(FamilyPostsActivity.this, "Error liking post", Toast.LENGTH_SHORT).show();
                    });
        }
    }

    private void updateLikeCountInDatabase(FamilyPostModel post, int increment) {
        if (post.getPostId() == null) return;
        
        familyPostsReference.child(currentFamilyId).child(post.getPostId()).child("likeCount")
                .setValue(ServerValue.increment(increment))
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating like count: " + e.getMessage());
                });
    }

    private void toggleSavePost(FamilyPostModel post) {
        if (post.getPostId() == null || currentUserId == null || currentFamilyId == null || post.isProcessingSave()) return;
        
        post.setProcessingSave(true);
        postsAdapter.updatePost(postsList.indexOf(post), post);

        DatabaseReference stateRef = FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("familyPostUserState")
                .child(currentFamilyId)
                .child(post.getPostId())
                .child(currentUserId);
        
        boolean newSaveState = !post.isSavedByCurrentUser();
        
        stateRef.child("isSaved").setValue(newSaveState)
                .addOnSuccessListener(aVoid -> {
                    post.setSavedByCurrentUser(newSaveState);
                    // Still update the global save count for social visibility
                    int increment = newSaveState ? 1 : -1;
                    post.setSaveCount(Math.max(0, post.getSaveCount() + increment));
                    updateSaveCountInDatabase(post, increment);
                    
                    post.setProcessingSave(false);
                    postsAdapter.updatePost(postsList.indexOf(post), post);
                    
                    String message = newSaveState ? "Saved to memories" : "Unsaved post";
                    Toast.makeText(FamilyPostsActivity.this, message, Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    post.setProcessingSave(false);
                    postsAdapter.updatePost(postsList.indexOf(post), post);
                    Log.e(TAG, "Error toggling personal save state: " + e.getMessage());
                    Toast.makeText(FamilyPostsActivity.this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void updateSaveCountInDatabase(FamilyPostModel post, int increment) {
        if (post.getPostId() == null) return;
        
        familyPostsReference.child(currentFamilyId).child(post.getPostId()).child("saveCount")
                .setValue(ServerValue.increment(increment))
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating save count: " + e.getMessage());
                });
    }

    private void showCommentDialog(FamilyPostModel post) {
        if (post.getPostId() == null || currentUserId == null) {
            Toast.makeText(this, "Cannot comment on this post", Toast.LENGTH_SHORT).show();
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Add Comment");

        // Create input field
        final EditText input = new EditText(this);
        input.setHint("Enter your comment...");
        input.setMaxLines(3);
        
        // Setup layout
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        input.setLayoutParams(lp);
        
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 10);
        layout.addView(input);
        
        builder.setView(layout);

        // Add buttons
        builder.setPositiveButton("Post", (dialog, which) -> {
            String commentText = input.getText().toString().trim();
            if (!TextUtils.isEmpty(commentText)) {
                postComment(post, commentText);
            } else {
                Toast.makeText(FamilyPostsActivity.this, "Comment cannot be empty", Toast.LENGTH_SHORT).show();
            }
        });
        
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        
        builder.show();
    }

    private void postComment(FamilyPostModel post, String commentText) {
        if (post.getPostId() == null || currentUserId == null) return;
        
        // Create comment
        com.myfamily.famapp.models.FamilyPostCommentModel comment = new com.myfamily.famapp.models.FamilyPostCommentModel(
                null, // Will be set by Firebase
                post.getPostId(),
                currentUserId,
                currentUserName,
                commentText,
                System.currentTimeMillis(),
                0, // likeCount
                false // isLikedByCurrentUser
        );

        // Generate unique comment ID
        String commentId = postCommentsReference.child(post.getPostId()).push().getKey();
        comment.setCommentId(commentId);

        // Save comment to Firebase
        Map<String, Object> commentMap = comment.toMap();
        postCommentsReference.child(post.getPostId()).child(commentId).setValue(commentMap)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(FamilyPostsActivity.this, "Comment posted successfully", Toast.LENGTH_SHORT).show();
                    Log.d(TAG, "Comment created: " + commentId + " for post: " + post.getPostId());
                    
                    // Update post comment count
                    updatePostCommentCount(post, 1);
                    
                    // Update UI immediately
                    postsAdapter.updatePost(postsList.indexOf(post), post);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(FamilyPostsActivity.this, "Failed to post comment", Toast.LENGTH_SHORT).show();
                    Log.e(TAG, "Error creating comment: " + e.getMessage());
                });
    }

    private void updatePostCommentCount(FamilyPostModel post, int increment) {
        if (post.getPostId() == null) return;
        
        familyPostsReference.child(currentFamilyId).child(post.getPostId()).child("commentCount")
                .setValue(ServerValue.increment(increment))
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating comment count: " + e.getMessage());
                });
    }

    private void sharePost(FamilyPostModel post) {
        if (post == null) return;
        
        // Create share intent
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        
        String shareContent = "";
        if (post.getType() != null && post.getType().equals("text")) {
            // Text post
            shareContent = post.getText();
        } else {
            // Media post - include caption
            shareContent = post.getText();
            if (!TextUtils.isEmpty(shareContent)) {
                shareContent += "\n\n";
            }
            shareContent += "[Media Post]";
        }
        
        if (post.getAuthorName() != null) {
            shareContent = "Post by " + post.getAuthorName() + ":\n\n" + shareContent;
        }
        
        shareIntent.putExtra(Intent.EXTRA_TEXT, shareContent);
        
        // Add app attribution
        String appUrl = "https://play.google.com/store/apps/details?id=com.myfamily.famapp";
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Check out this post on Family Chat");
        
        try {
            startActivity(Intent.createChooser(shareIntent, "Share post via"));
        } catch (Exception e) {
            Log.e(TAG, "Error sharing post: " + e.getMessage());
            Toast.makeText(this, "Error sharing post", Toast.LENGTH_SHORT).show();
        }
    }

    public void confirmDeletePost(FamilyPostModel post) {
        if (post == null || post.getPostId() == null) {
            Toast.makeText(this, "Cannot delete this post", Toast.LENGTH_SHORT).show();
            return;
        }

        // Check if user can delete this post
        boolean canDelete = currentUserId != null && currentUserId.equals(post.getAuthorId());
        
        if (!canDelete) {
            Toast.makeText(this, "You can only delete your own posts", Toast.LENGTH_SHORT).show();
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Delete Post");
        builder.setMessage("Are you sure you want to delete this post? This action cannot be undone.");
        
        builder.setPositiveButton("Delete", (dialog, which) -> {
            deletePost(post);
        });
        
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        
        builder.show();
    }

    private void deletePost(FamilyPostModel post) {
        if (post.getPostId() == null || currentFamilyId == null) return;
        
        familyPostsReference.child(currentFamilyId).child(post.getPostId()).removeValue()
                .addOnSuccessListener(aVoid -> {
                    // Remove from local list
                    int index = postsList.indexOf(post);
                    if (index >= 0) {
                        postsList.remove(index);
                        postsAdapter.updatePosts(postsList);
                        updateEmptyState();
                    }
                    
                    Toast.makeText(FamilyPostsActivity.this, "Post deleted successfully", Toast.LENGTH_SHORT).show();
                    Log.d(TAG, "Post deleted: " + post.getPostId());
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(FamilyPostsActivity.this, "Failed to delete post", Toast.LENGTH_SHORT).show();
                    Log.e(TAG, "Error deleting post: " + e.getMessage());
                });
    }

    private void updateEmptyState() {
        if (textEmpty != null) {
            if (postsList == null || postsList.isEmpty()) {
                textEmpty.setVisibility(View.VISIBLE);
                recyclerView.setVisibility(View.GONE);
            } else {
                textEmpty.setVisibility(View.GONE);
                recyclerView.setVisibility(View.VISIBLE);
            }
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_family_posts, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        
        if (id == android.R.id.home) {
            // Handle back button
            onBackPressed();
            return true;
        } else if (id == R.id.action_refresh) {
            // Refresh posts
            loadFamilyPosts();
            return true;
        }
        
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onBackPressed() {
        // Navigate back to home or previous screen
        super.onBackPressed();
    }

    private void showPostTypeSelectionDialog() {
        if (currentUserId == null) {
            Toast.makeText(this, "Please login to create posts", Toast.LENGTH_SHORT).show();
            return;
        }

        final String[] postTypes = {"Text Post", "Image Post", "Video Post", "Voice Post"};
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Choose Post Type");
        builder.setItems(postTypes, (dialog, which) -> {
            switch (which) {
                case 0: // Text Post
                    showCreateTextPostDialog(null);
                    break;
                case 1: // Image Post
                    openMediaPicker(PICK_IMAGE_REQUEST, "image/*");
                    break;
                case 2: // Video Post
                    openMediaPicker(PICK_VIDEO_REQUEST, "video/*");
                    break;
                case 3: // Voice Post
                    openMediaPicker(PICK_AUDIO_REQUEST, "audio/*");
                    break;
            }
        });
        builder.show();
    }

    private void openMediaPicker(int requestCode, String type) {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType(type);
        startActivityForResult(Intent.createChooser(intent, "Select Media"), requestCode);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        
        if (resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri mediaUri = data.getData();
            showCaptionDialog(mediaUri, requestCode);
        }
    }

    private void showCaptionDialog(Uri mediaUri, int mediaTypeRequestCode) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Add Caption (Optional)");

        final EditText input = new EditText(this);
        input.setHint("Enter caption...");
        builder.setView(input);

        builder.setPositiveButton("Post", (dialog, which) -> {
            String caption = input.getText().toString().trim();
            uploadMediaAndCreatePost(mediaUri, caption, mediaTypeRequestCode);
        });
        
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private void uploadMediaAndCreatePost(Uri mediaUri, String caption, int mediaTypeRequestCode) {
        String postId = databaseReference.child(currentFamilyId).push().getKey();
        if (postId == null) {
            Toast.makeText(this, "Failed to create post ID.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (mediaTypeRequestCode == PICK_VIDEO_REQUEST) {
            handleVideoPost(mediaUri, caption, postId);
        } else {
            // Existing flow for images and audio
            showLoadingDialog("Uploading media...");
            cloudinaryUploadHelper.uploadMedia(this, mediaUri, new CloudinaryUploadHelper.UploadCallback() {
                @Override
                public void onUploadSuccess(String secureUrl, String publicId, String resourceType) {
                    runOnUiThread(() -> {
                        dismissLoadingDialog();
                        String postType = determinePostType(resourceType, mediaTypeRequestCode);
                        createMediaPost(postId, currentFamilyId, currentUserId, currentUserName, caption, postType, secureUrl, publicId, resourceType, "cloudinary");
                    });
                }

                @Override
                public void onUploadFailed(String errorMessage) {
                    runOnUiThread(() -> {
                        dismissLoadingDialog();
                        Toast.makeText(FamilyPostsActivity.this, "Upload failed: " + errorMessage, Toast.LENGTH_LONG).show();
                    });
                }
            });
        }
    }

    private void handleVideoPost(Uri videoUri, String caption, String postId) {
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

        // Limit for family posts is 50MB
        long maxSizeBytes = 50 * 1024 * 1024;

        if (fileSize > maxSizeBytes) {
            compressAndUploadVideoPost(videoUri, caption, postId);
        } else {
            try {
                File file = FileUtils.getFileFromUri(this, videoUri);
                if (file != null && file.exists()) {
                    uploadVideoFileToCloudinary(file, caption, postId);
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

    private void compressAndUploadVideoPost(Uri videoUri, String caption, String postId) {
        showLoadingDialog("Compressing video...");
        VideoCompressionHelper.compressVideo(this, videoUri, true, new VideoCompressionHelper.CompressionCallback() {
            @Override
            public void onCompressionSuccess(File compressedFile) {
                uploadVideoFileToCloudinary(compressedFile, caption, postId);
            }

            @Override
            public void onCompressionFailed(String error) {
                runOnUiThread(() -> {
                    dismissLoadingDialog();
                    Toast.makeText(FamilyPostsActivity.this, "Compression failed: " + error, Toast.LENGTH_LONG).show();
                });
            }

            @Override
            public void onCompressionProgress(float percent) {
                // Progress update could be shown here
            }
        });
    }

    private void uploadVideoFileToCloudinary(File file, String caption, String postId) {
        showLoadingDialog("Uploading video...");
        cloudinaryUploadHelper.uploadVideo(this, file, new CloudinaryUploadHelper.UploadCallback() {
            @Override
            public void onUploadSuccess(String secureUrl, String publicId, String resourceType) {
                runOnUiThread(() -> {
                    dismissLoadingDialog();
                    createMediaPost(postId, currentFamilyId, currentUserId, currentUserName, caption, "video", secureUrl, publicId, resourceType, "cloudinary");
                    if (file.getAbsolutePath().contains("compressed_videos")) {
                        file.delete();
                    }
                });
            }

            @Override
            public void onUploadFailed(String errorMessage) {
                runOnUiThread(() -> {
                    dismissLoadingDialog();
                    Toast.makeText(FamilyPostsActivity.this, "Upload failed: " + errorMessage, Toast.LENGTH_LONG).show();
                    if (file.getAbsolutePath().contains("compressed_videos")) {
                        file.delete();
                    }
                });
            }
        });
    }

    private String determinePostType(String resourceType, int mediaTypeRequestCode) {
        String postType;
        if ("image".equals(resourceType)) {
            postType = "image";
        } else if ("video".equals(resourceType)) {
            postType = "video";
        } else {
            postType = "audio";
        }
        if (mediaTypeRequestCode == PICK_AUDIO_REQUEST) {
            postType = "audio";
        } else if (mediaTypeRequestCode == PICK_VIDEO_REQUEST) {
            postType = "video";
        }
        return postType;
    }

    private void createMediaPost(String postId, String familyId, String authorId, String authorName, String caption, String type, String mediaUrl, String publicId, String resourceType, String storageProvider) {
        FamilyPostModel newPost = new FamilyPostModel(
                postId,
                familyId,
                authorId,
                authorName,
                caption, // text
                type,
                mediaUrl,
                null, // mediaThumbnailUrl
                publicId,
                resourceType,
                storageProvider,
                false, // isImportant
                System.currentTimeMillis(), // createdAt
                0, // likeCount
                0, // saveCount
                0, // commentCount
                new ArrayList<>(), // commentsList
                "NEVER", // deleteOption
                -1, // expiryTime
                false, // isLikedByCurrentUser
                false // isSavedByCurrentUser
        );

        databaseReference.child(familyId).child(postId).setValue(newPost.toMap())
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(FamilyPostsActivity.this, "Post uploaded successfully", Toast.LENGTH_SHORT).show();
                    Log.d(TAG, "Media post created successfully: " + postId);
                    
                    // Create auto-delete state for all family members
                    databaseReference.child("families").child(familyId).child("members").addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot snapshot) {
                            for (DataSnapshot memberSnap : snapshot.getChildren()) {
                                String memberUid = memberSnap.getKey();
                                if (memberUid != null) {
                                    com.myfamily.famapp.utils.AutoDeleteHelper.createFamilyPostUserState(familyId, postId, memberUid);
                                }
                            }
                        }

                        @Override
                        public void onCancelled(@NonNull DatabaseError error) {
                            Log.w(TAG, "Failed to create media post state for members: " + error.getMessage());
                        }
                    });
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(FamilyPostsActivity.this, "Failed to save post: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    Log.e(TAG, "Failed to save post to Firebase", e);
                });
    }

    private void showCreateTextPostDialog(String preFilledText) {
        if (currentUserId == null) {
            Toast.makeText(this, "Please login to create posts", Toast.LENGTH_SHORT).show();
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Create Text Post");

        final EditText input = new EditText(this);
        input.setHint("What's on your mind?");
        input.setText(preFilledText);
        input.setMaxLines(5);
        
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        input.setLayoutParams(lp);
        
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 10);
        layout.addView(input);
        
        builder.setView(layout);

        builder.setPositiveButton("Post", (dialog, which) -> {
            String postText = input.getText().toString().trim();
            if (!TextUtils.isEmpty(postText)) {
                createTextPost(postText);
            } else {
                Toast.makeText(FamilyPostsActivity.this, "Post cannot be empty", Toast.LENGTH_SHORT).show();
            }
        });
        
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        
        builder.show();
    }

    private void createTextPost(String postText) {
        String postId = databaseReference.child(currentFamilyId).push().getKey();
        if (postId == null) {
            Toast.makeText(this, "Failed to create post ID.", Toast.LENGTH_SHORT).show();
            return;
        }

        FamilyPostModel newPost = new FamilyPostModel(
                postId,
                currentFamilyId,
                currentUserId,
                currentUserName,
                postText, // text
                "text", // type
                null, // mediaUrl
                null, // mediaThumbnailUrl
                null, // publicId
                null, // resourceType
                null, // storageProvider
                false, // isImportant
                System.currentTimeMillis(), // createdAt
                0, // likeCount
                0, // saveCount
                0, // commentCount
                new ArrayList<>(), // commentsList
                "NEVER", // deleteOption
                -1, // expiryTime
                false, // isLikedByCurrentUser
                false // isSavedByCurrentUser
        );

        databaseReference.child(currentFamilyId).child(postId).setValue(newPost.toMap())
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(FamilyPostsActivity.this, "Post created successfully!", Toast.LENGTH_SHORT).show();
                    
                    // Create auto-delete state for all family members
                    databaseReference.child("families").child(currentFamilyId).child("members").addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot snapshot) {
                            for (DataSnapshot memberSnap : snapshot.getChildren()) {
                                String memberUid = memberSnap.getKey();
                                if (memberUid != null) {
                                    com.myfamily.famapp.utils.AutoDeleteHelper.createFamilyPostUserState(currentFamilyId, postId, memberUid);
                                }
                            }
                        }

                        @Override
                        public void onCancelled(@NonNull DatabaseError error) {
                            Log.w(TAG, "Failed to create post state for members: " + error.getMessage());
                        }
                    });
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(FamilyPostsActivity.this, "Failed to create post: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    Log.e(TAG, "Failed to create post", e);
                });
    }

    /**
     * Finalizes the posts list, sorts them, and updates the adapter.
     */
    private void finalizeAndSortPosts(List<FamilyPostModel> list) {
        Collections.sort(list, (a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
        this.postsList = list;
        postsAdapter.updatePosts(list);
        updateEmptyState();
        Log.d(TAG, "Displayed " + list.size() + " family posts");
    }

    /**
     * Helper to check if a post is hidden and collect it into the provided list.
     */
    private void checkHiddenAndCollectPost(FamilyPostModel post, List<FamilyPostModel> collection, Runnable callback) {
        FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("familyPostUserState")
                .child(currentFamilyId)
                .child(post.getPostId())
                .child(currentUserId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        com.myfamily.famapp.models.UserItemState state = snapshot.getValue(com.myfamily.famapp.models.UserItemState.class);
                        boolean isHidden = false;
                        
                        if (state != null) {
                            if (state.getPersonalExpiryTime() > 0 
                                && System.currentTimeMillis() >= state.getPersonalExpiryTime() 
                                && !state.isSaved() 
                                && !state.isHiddenForUser()) {
                                snapshot.getRef().child("isHiddenForUser").setValue(true);
                                isHidden = true;
                            } else {
                                isHidden = state.isHiddenForUser();
                            }
                            post.setSavedByCurrentUser(state.isSaved());
                        }

                        // Check if deleted for this user in the new system
                        if (post.getDeletedForUsers() != null && post.getDeletedForUsers().contains(currentUserId)) {
                            isHidden = true;
                        }

                        if (!isHidden) {
                            synchronized (collection) {
                                if (!collection.contains(post)) {
                                    collection.add(post);
                                    loadPostInteractionStates(post);
                                }
                            }
                        }
                        callback.run();
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        synchronized (collection) {
                            if (!collection.contains(post)) {
                                collection.add(post);
                                loadPostInteractionStates(post);
                            }
                        }
                        callback.run();
                    }
                });
    }


    private void showLoadingDialog(String message) {
        // Implementation depends on your UI framework
        // This is a placeholder - implement based on your app's loading dialog
        Log.d(TAG, "Loading: " + message);
    }

    private void dismissLoadingDialog() {
        // Implementation depends on your UI framework
        // This is a placeholder - implement based on your app's loading dialog
        Log.d(TAG, "Loading dialog dismissed");
    }

    // MediaUploadCallback implementation
    public void onSuccess(String downloadUrl, String thumbnailUrl) {
        // This is handled in the uploadMediaAndCreatePost method
    }

    public void onFailure(Exception exception) {
        // This is handled in the uploadMediaAndCreatePost method
    }

    /**
     * Delete selected posts for the current user only
     */
    private void deleteSelectedPosts() {
        if (postsAdapter == null || currentFamilyId == null) return;
        
        java.util.Set<String> selectedIds = postsAdapter.getSelectedPostIds();
        if (selectedIds == null || selectedIds.isEmpty()) return;
        
        DatabaseReference postsRef = FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference("family_posts").child(currentFamilyId);
        
        for (String postId : selectedIds) {
            DatabaseReference postRef = postsRef.child(postId);
            postRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    FamilyPostModel post = snapshot.getValue(FamilyPostModel.class);
                    if (post != null) {
                        java.util.List<String> deletedFor = post.getDeletedForUsers();
                        if (deletedFor == null) deletedFor = new java.util.ArrayList<>();
                        
                        if (!deletedFor.contains(currentUserId)) {
                            deletedFor.add(currentUserId);
                            postRef.child("deletedForUsers").setValue(deletedFor);
                        }
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {}
            });
            
            // Locally hide it immediately
            int index = -1;
            for (int i = 0; i < postsList.size(); i++) {
                if (postsList.get(i).getPostId().equals(postId)) {
                    index = i;
                    break;
                }
            }
            if (index != -1) {
                postsList.remove(index);
                postsAdapter.notifyItemRemoved(index);
            }
        }
        
        postsAdapter.clearSelection();
        updateEmptyState();
        Toast.makeText(this, "Posts deleted for you", Toast.LENGTH_SHORT).show();
    }
}
