package com.myfamily.famapp.adapters;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.format.DateFormat;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.myfamily.famapp.R;
import com.myfamily.famapp.ui.family.FullScreenMediaActivity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.myfamily.famapp.models.FamilyPostModel;
import com.myfamily.famapp.models.FamilyPostCommentModel;
import com.myfamily.famapp.utils.MediaUrlHelper;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * Adapter for Family Posts RecyclerView
 */
public class FamilyPostsAdapter extends RecyclerView.Adapter<FamilyPostsAdapter.PostViewHolder> {
    
    private static final String TAG = "FamilyPostsAdapter";
    
    private List<FamilyPostModel> postsList;
    private Context context;
    private OnPostInteractionListener listener;
    private FirebaseAuth firebaseAuth;
    
    // Selection mode fields
    private boolean isSelectionMode = false;
    private java.util.Set<String> selectedPostIds = new java.util.HashSet<>();
    private OnPostSelectionListener selectionListener;

    public interface OnPostSelectionListener {
        void onSelectionChanged(int count);
        void onSelectionModeChanged(boolean active);
    }
    
    public interface OnPostInteractionListener {
        void onLikeClicked(FamilyPostModel post, int position);
        void onSaveClicked(FamilyPostModel post, int position);
        void onCommentClicked(FamilyPostModel post, int position);
        // Remove onCommandMenuClicked method as it's not used
    }
    
    public FamilyPostsAdapter(List<FamilyPostModel> postsList, Context context, OnPostInteractionListener listener, OnPostSelectionListener selectionListener) {
        this.postsList = postsList;
        this.context = context;
        this.listener = listener;
        this.selectionListener = selectionListener;
        this.firebaseAuth = FirebaseAuth.getInstance();
    }
    
    @NonNull
    @Override
    public PostViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_family_post, parent, false);
        return new PostViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull PostViewHolder holder, int position) {
        FamilyPostModel post = postsList.get(position);
        
        try {
            // Set author name
            holder.authorNameTextView.setText(post.getAuthorName() != null ? post.getAuthorName() : "Family Member");
            
            // Set post text
            holder.postTextView.setText(post.getText() != null ? post.getText() : "");
            
            // Set timestamp
            SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy 'at' h:mm a", java.util.Locale.US);
            String timestamp = sdf.format(new Date(post.getCreatedAt()));
            holder.timestampTextView.setText(timestamp);
            
            // Set up media content
            setupMediaContent(holder, post);
            
            // Set click listeners
            
            // Set custom author name click listener
            holder.authorNameTextView.setOnClickListener(v -> {
                android.content.Intent intent = new android.content.Intent(context, com.myfamily.famapp.ui.profile.UserProfileActivity.class);
                intent.putExtra("userId", post.getAuthorId());
                context.startActivity(intent);
            });
            
            // Set up social interactions
            updateLikeButton(holder, post);
            updateSaveButton(holder, post);
            
            holder.commentCountTextView.setText(String.valueOf(post.getCommentCount()));
            
            // Click listeners
            holder.likeButton.setOnClickListener(v -> {
                if (listener != null) listener.onLikeClicked(post, holder.getAdapterPosition());
            });
            
            holder.commentButton.setOnClickListener(v -> {
                // Toggle comments section
                boolean isVisible = holder.commentsSectionLayout.getVisibility() == View.VISIBLE;
                holder.commentsSectionLayout.setVisibility(isVisible ? View.GONE : View.VISIBLE);
                
                if (!isVisible) {
                    setupCommentsRecyclerView(holder, post);
                }
            });
            
            holder.addCommentTextView.setOnClickListener(v -> {
                if (listener != null) listener.onCommentClicked(post, holder.getAdapterPosition());
            });
            
            holder.saveButton.setOnClickListener(v -> {
                if (listener != null) listener.onSaveClicked(post, holder.getAdapterPosition());
            });

            holder.commandMenuButton.setOnClickListener(v -> {
                showPopupMenu(v, post, holder.getAdapterPosition());
            });
            
            holder.commentsSectionLayout.setVisibility(View.GONE);
            holder.cleanupCommentsListener();
            
            // Handle selection UI
            boolean isSelected = selectedPostIds.contains(post.getPostId());
            if (isSelected) {
                holder.itemView.setBackgroundColor(context.getResources().getColor(R.color.selection_highlight));
            } else {
                holder.itemView.setBackgroundColor(android.graphics.Color.TRANSPARENT);
            }

            // Handle clicks for selection
            holder.itemView.setOnClickListener(v -> {
                if (isSelectionMode) {
                    toggleSelection(post.getPostId());
                }
            });

            holder.itemView.setOnLongClickListener(v -> {
                if (!isSelectionMode) {
                    startSelection(post.getPostId());
                    return true;
                }
                return false;
            });
            
        } catch (Exception e) {
            Log.e(TAG, "Error binding post at position " + position + ": " + e.getMessage());
        }
    }

    /**
     * Toggles selection of an item
     */
    public void toggleSelection(String postId) {
        if (selectedPostIds.contains(postId)) {
            selectedPostIds.remove(postId);
        } else {
            selectedPostIds.add(postId);
        }
        
        if (selectedPostIds.isEmpty()) {
            isSelectionMode = false;
            if (selectionListener != null) selectionListener.onSelectionModeChanged(false);
        } else {
            if (selectionListener != null) selectionListener.onSelectionChanged(selectedPostIds.size());
        }
        notifyDataSetChanged();
    }

    /**
     * Starts selection mode with a specific item
     */
    public void startSelection(String postId) {
        isSelectionMode = true;
        selectedPostIds.clear();
        selectedPostIds.add(postId);
        if (selectionListener != null) {
            selectionListener.onSelectionModeChanged(true);
            selectionListener.onSelectionChanged(1);
        }
        notifyDataSetChanged();
    }

    /**
     * Exits selection mode
     */
    public void clearSelection() {
        isSelectionMode = false;
        selectedPostIds.clear();
        if (selectionListener != null) selectionListener.onSelectionModeChanged(false);
        notifyDataSetChanged();
    }

    public java.util.Set<String> getSelectedPostIds() {
        return selectedPostIds;
    }

    public boolean isSelectionMode() {
        return isSelectionMode;
    }
    
    /**
     * Set up media content (image, video, audio) for a post
     */
    private void setupMediaContent(PostViewHolder holder, FamilyPostModel post) {
        try {
            String type = post.getType();
            String mediaUrl = post.getMediaUrl();

            if (type == null || type.equals("text") || mediaUrl == null || mediaUrl.isEmpty()) {
                holder.mediaContainer.setVisibility(View.GONE);
                return;
            }

            holder.mediaContainer.setVisibility(View.VISIBLE);
            
            // Hide all media types first
            holder.postImageView.setVisibility(View.GONE);
            holder.videoPlaceholder.setVisibility(View.GONE);
            holder.audioPlaceholder.setVisibility(View.GONE);

            switch (type) {
                case "image":
                    holder.postImageView.setVisibility(View.VISIBLE);
                    Glide.with(context)
                            .load(mediaUrl)
                            .transform(new com.bumptech.glide.load.resource.bitmap.FitCenter(), new RoundedCorners(24))
                            .placeholder(R.color.primary_light)
                            .error(R.drawable.ic_error_outline)
                            .into(holder.postImageView);
                    
                    holder.postImageView.setOnClickListener(v -> {
                        Intent intent = new Intent(context, FullScreenMediaActivity.class);
                        intent.putExtra("mediaUrl", mediaUrl);
                        intent.putExtra("mediaType", "image");
                        context.startActivity(intent);
                    });
                    break;
                    
                case "video":
                    // Show video placeholder and thumbnail
                    holder.videoPlaceholder.setVisibility(View.VISIBLE);
                    holder.postImageView.setVisibility(View.VISIBLE);
                    
                    String storageProvider = post.getStorageProvider();
                    if (storageProvider == null) {
                        storageProvider = (mediaUrl != null && mediaUrl.contains("cloudinary.com")) ? "cloudinary" : "supabase";
                    }

                    if ("cloudinary".equals(storageProvider)) {
                        // Load optimized Cloudinary thumbnail
                        String thumbnailUrl = MediaUrlHelper.getVideoThumbnailUrl(post.getPublicId());
                        if (thumbnailUrl == null) {
                            thumbnailUrl = mediaUrl; // Fallback
                        }
                        
                        Glide.with(context)
                                .load(thumbnailUrl)
                                .transform(new com.bumptech.glide.load.resource.bitmap.FitCenter(), new RoundedCorners(24))
                                .placeholder(R.color.primary_light)
                                .error(R.drawable.ic_play_circle)
                                .into(holder.postImageView);
                    } else {
                        // Original Supabase/Fallback logic: Use Glide to show a video thumbnail from the media URL
                        Glide.with(context)
                                .asBitmap()
                                .load(mediaUrl)
                                .frame(1000000) // 1 second into the video
                                .transform(new com.bumptech.glide.load.resource.bitmap.FitCenter(), new RoundedCorners(24))
                                .placeholder(R.color.primary_light)
                                .error(R.drawable.ic_play_circle) // Fallback to play icon
                                .into(holder.postImageView);
                    }

                    final String finalStorageProvider = storageProvider;
                    View.OnClickListener videoClickListener = v -> {
                        Intent intent = new Intent(context, com.myfamily.famapp.ui.chat.VideoPlayerActivity.class);
                        intent.putExtra("mediaUrl", mediaUrl);
                        intent.putExtra("publicId", post.getPublicId());
                        intent.putExtra("storageProvider", finalStorageProvider);
                        context.startActivity(intent);
                    };

                    holder.videoPlaceholder.setOnClickListener(videoClickListener);
                    holder.postImageView.setOnClickListener(videoClickListener);
                    break;
                    
                case "audio":
                case "voice":
                    holder.audioPlaceholder.setVisibility(View.VISIBLE);
                    holder.audioPlayButton.setOnClickListener(v -> {
                        // Handle audio play - simplify with external player or toast
                        try {
                            Intent intent = new Intent(Intent.ACTION_VIEW);
                            intent.setDataAndType(Uri.parse(mediaUrl), "audio/*");
                            context.startActivity(intent);
                        } catch (Exception e) {
                            Toast.makeText(context, "Error playing audio", Toast.LENGTH_SHORT).show();
                        }
                    });
                    break;
            }
        } catch (Exception e) {
            Log.e(TAG, "Error setting up media content: " + e.getMessage());
            holder.mediaContainer.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return postsList != null ? postsList.size() : 0;
    }
    
    /**
     * Update posts list with DiffUtil for smooth updates
     */
    public void updatePosts(List<FamilyPostModel> newPosts) {
        if (this.postsList == null) {
            this.postsList = new java.util.ArrayList<>(newPosts);
            notifyDataSetChanged();
            return;
        }

        List<FamilyPostModel> oldList = this.postsList;
        List<FamilyPostModel> newList = new java.util.ArrayList<>(newPosts);

        DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override
            public int getOldListSize() {
                return oldList.size();
            }

            @Override
            public int getNewListSize() {
                return newList.size();
            }

            @Override
            public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
                String oldId = oldList.get(oldItemPosition).getPostId();
                String newId = newList.get(newItemPosition).getPostId();
                return oldId != null && oldId.equals(newId);
            }

            @Override
            public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
                return oldList.get(oldItemPosition).equals(newList.get(newItemPosition));
            }
        });

        this.postsList = newList;
        diffResult.dispatchUpdatesTo(this);
    }

    @Override
    public void onViewRecycled(@NonNull PostViewHolder holder) {
        super.onViewRecycled(holder);
        // Ensure listeners are removed when the view holder is recycled
        holder.cleanupCommentsListener();
    }
    
    /**
     * Update Like button state and count
     */
    private void updateLikeButton(PostViewHolder holder, FamilyPostModel post) {
        holder.likeCountTextView.setText(String.valueOf(post.getLikeCount()));
        
        // Disable button if processing to prevent multiple clicks
        holder.likeButton.setEnabled(!post.isProcessingLike());
        holder.likeButton.setAlpha(post.isProcessingLike() ? 0.5f : 1.0f);
        
        if (post.isLikedByCurrentUser()) {
            holder.likeButton.setImageResource(R.drawable.ic_heart_filled);
            holder.likeButton.setColorFilter(context.getResources().getColor(R.color.red));
        } else {
            holder.likeButton.setImageResource(R.drawable.ic_heart_outline);
            holder.likeButton.setColorFilter(context.getResources().getColor(R.color.text_medium));
        }
    }

    /**
     * Update Save button state and count
     */
    private void updateSaveButton(PostViewHolder holder, FamilyPostModel post) {
        holder.saveCountTextView.setText(String.valueOf(post.getSaveCount()));
        
        // Disable button if processing to prevent multiple clicks
        holder.saveButton.setEnabled(!post.isProcessingSave());
        holder.saveButton.setAlpha(post.isProcessingSave() ? 0.5f : 1.0f);
        
        if (post.isSavedByCurrentUser()) {
            holder.saveButton.setImageResource(R.drawable.ic_bookmark_filled);
            holder.saveButton.setColorFilter(context.getResources().getColor(R.color.primary));
        } else {
            holder.saveButton.setImageResource(R.drawable.ic_bookmark_outline);
            holder.saveButton.setColorFilter(context.getResources().getColor(R.color.text_medium));
        }
    }

    /**
     * Set up real-time comments for a post
     */
    private void setupCommentsRecyclerView(PostViewHolder holder, FamilyPostModel post) {
        if (post.getPostId() == null) return;

        holder.commentsRecyclerView.setLayoutManager(new androidx.recyclerview.widget.LinearLayoutManager(context));
        java.util.ArrayList<FamilyPostCommentModel> comments = new java.util.ArrayList<>();
        CommentsAdapter adapter = new CommentsAdapter(comments, context, (comment, pos) -> {
            // Optional: Handle comment like
        });
        holder.commentsRecyclerView.setAdapter(adapter);

        // Remove any existing listener first
        holder.cleanupCommentsListener();

        // Load comments from Firebase
        holder.commentRef = com.google.firebase.database.FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("post_comments")
                .child(post.getPostId());
        
        holder.commentListener = new com.google.firebase.database.ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull com.google.firebase.database.DataSnapshot snapshot) {
                        comments.clear();
                        for (com.google.firebase.database.DataSnapshot child : snapshot.getChildren()) {
                            FamilyPostCommentModel comment = child.getValue(FamilyPostCommentModel.class);
                            if (comment != null) {
                                if (comment.getCommentId() == null) comment.setCommentId(child.getKey());
                                comments.add(comment);
                            }
                        }
                        // Sort by time
                        java.util.Collections.sort(comments, (c1, c2) -> Long.compare(c1.getCreatedAt(), c2.getCreatedAt()));
                        adapter.notifyDataSetChanged();
                    }

                    @Override
                    public void onCancelled(@NonNull com.google.firebase.database.DatabaseError error) {
                        Log.e(TAG, "Error loading comments for post " + post.getPostId() + ": " + error.getMessage());
                    }
                };
        
        holder.commentRef.addValueEventListener(holder.commentListener);
    }
    
    /**
     * Update single post
     */
    public void updatePost(int position, FamilyPostModel updatedPost) {
        if (postsList != null && position >= 0 && position < postsList.size()) {
            postsList.set(position, updatedPost);
            notifyItemChanged(position);
        }
    }
    
    
    /**
     * Update protection indicator visibility
     */
    private void updateProtectionIndicator(ImageView protectionIndicator, FamilyPostModel post) {
        try {
            if (post.isExpired() && post.isSavedByAnyUser()) {
                // Show protection indicator for expired but saved posts
                protectionIndicator.setVisibility(View.VISIBLE);
                protectionIndicator.setOnClickListener(v -> {
                    // Show toast explaining protection
                    Toast.makeText(context, "This post is protected because someone saved it", Toast.LENGTH_SHORT).show();
                });
            } else {
                protectionIndicator.setVisibility(View.GONE);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error updating protection indicator: " + e.getMessage());
        }
    }
    
    
    /**
     * Show popup menu for post options
     */
    private void showPopupMenu(View view, FamilyPostModel post, int position) {
        android.widget.PopupMenu popup = new android.widget.PopupMenu(context, view);
        
        // Only show delete if user is author
        String currentUserId = firebaseAuth.getCurrentUser() != null ? firebaseAuth.getCurrentUser().getUid() : null;
        if (currentUserId != null && currentUserId.equals(post.getAuthorId())) {
            popup.getMenu().add("Delete Post");
        }
        
        popup.getMenu().add("Report Post");

        popup.setOnMenuItemClickListener(item -> {
            if (item.getTitle().equals("Delete Post")) {
                if (context instanceof com.myfamily.famapp.ui.family.FamilyPostsActivity) {
                    ((com.myfamily.famapp.ui.family.FamilyPostsActivity) context).confirmDeletePost(post);
                }
                return true;
            } else if (item.getTitle().equals("Report Post")) {
                Toast.makeText(context, "Post reported", Toast.LENGTH_SHORT).show();
                return true;
            }
            return false;
        });
        
        popup.show();
    }
    
    /**
     * ViewHolder for family posts
     */
    public static class PostViewHolder extends RecyclerView.ViewHolder {
        TextView authorNameTextView;
        TextView postTextView;
        TextView timestampTextView;
        ImageButton commandMenuButton;
        
        // Interaction buttons
        ImageButton likeButton;
        ImageButton commentButton;
        ImageButton saveButton;
        TextView likeCountTextView;
        TextView commentCountTextView;
        TextView saveCountTextView;
        
        // Media content
        View mediaContainer;
        ImageView postImageView;
        View videoPlaceholder;
        View audioPlaceholder;
        ImageButton audioPlayButton;
        
        // Comments section
        LinearLayout commentsSectionLayout;
        ImageButton toggleCommentsButton;
        androidx.recyclerview.widget.RecyclerView commentsRecyclerView;
        TextView addCommentTextView;
        
        // Listener management
        com.google.firebase.database.DatabaseReference commentRef;
        com.google.firebase.database.ValueEventListener commentListener;
        
        public PostViewHolder(@NonNull View itemView) {
            super(itemView);
            
            authorNameTextView = itemView.findViewById(R.id.authorNameTextView);
            postTextView = itemView.findViewById(R.id.postTextView);
            timestampTextView = itemView.findViewById(R.id.timestampTextView);
            commandMenuButton = itemView.findViewById(R.id.commandMenuButton);
            
            // Media content
            mediaContainer = itemView.findViewById(R.id.mediaContainer);
            postImageView = itemView.findViewById(R.id.postImageView);
            videoPlaceholder = itemView.findViewById(R.id.videoPlaceholder);
            audioPlaceholder = itemView.findViewById(R.id.audioPlaceholder);
            audioPlayButton = itemView.findViewById(R.id.audioPlayButton);
            
            // Interaction buttons
            likeButton = itemView.findViewById(R.id.likeButton);
            commentButton = itemView.findViewById(R.id.commentButton);
            saveButton = itemView.findViewById(R.id.saveButton);
            likeCountTextView = itemView.findViewById(R.id.likeCountTextView);
            commentCountTextView = itemView.findViewById(R.id.commentCountTextView);
            saveCountTextView = itemView.findViewById(R.id.saveCountTextView);
            
            // Comments section
            commentsSectionLayout = itemView.findViewById(R.id.commentsSectionLayout);
            commentsRecyclerView = itemView.findViewById(R.id.commentsRecyclerView);
            addCommentTextView = itemView.findViewById(R.id.addCommentTextView);
        }

        public void cleanupCommentsListener() {
            if (commentRef != null && commentListener != null) {
                commentRef.removeEventListener(commentListener);
                commentRef = null;
                commentListener = null;
            }
        }
    }
}
