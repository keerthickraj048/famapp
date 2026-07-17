package com.myfamily.famapp.adapters;

import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.myfamily.famapp.R;
import com.myfamily.famapp.models.MessageModel;
import com.myfamily.famapp.ui.chat.VideoPlayerActivity;
import com.myfamily.famapp.utils.MediaUrlHelper;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * RecyclerView adapter for displaying chat messages
 */
public class MessagesAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int VIEW_TYPE_SENT = 1;
    private static final int VIEW_TYPE_RECEIVED = 2;

    private List<MessageModel> messagesList;
    private String currentUserId;
    private String roomId;
    
    // Selection mode fields
    private boolean isSelectionMode = false;
    private java.util.Set<String> selectedMessageIds = new java.util.HashSet<>();
    private OnMessageSelectionListener selectionListener;

    public interface OnMessageSelectionListener {
        void onSelectionChanged(int count);
        void onSelectionModeChanged(boolean active);
    }

    public MessagesAdapter(List<MessageModel> messagesList, String currentUserId, String roomId, OnMessageSelectionListener selectionListener) {
        this.messagesList = messagesList;
        this.currentUserId = currentUserId;
        this.roomId = roomId;
        this.selectionListener = selectionListener;
    }

    @Override
    public int getItemViewType(int position) {
        MessageModel message = messagesList.get(position);
        if (message.isFromCurrentUser(currentUserId)) {
            return VIEW_TYPE_SENT;
        } else {
            return VIEW_TYPE_RECEIVED;
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == VIEW_TYPE_SENT) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_message_sent, parent, false);
            return new SentMessageViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_message_received, parent, false);
            return new ReceivedMessageViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        MessageModel message = messagesList.get(position);
        
        if (getItemViewType(position) == VIEW_TYPE_SENT) {
            ((SentMessageViewHolder) holder).bind(message, roomId, currentUserId, 
                isSelectionMode, selectedMessageIds.contains(message.getMessageId()), this);
        } else {
            ((ReceivedMessageViewHolder) holder).bind(message, roomId, currentUserId, 
                isSelectionMode, selectedMessageIds.contains(message.getMessageId()), this);
        }
    }

    /**
     * Toggles selection of an item
     */
    public void toggleSelection(String messageId) {
        if (selectedMessageIds.contains(messageId)) {
            selectedMessageIds.remove(messageId);
        } else {
            selectedMessageIds.add(messageId);
        }
        
        if (selectedMessageIds.isEmpty()) {
            isSelectionMode = false;
            if (selectionListener != null) selectionListener.onSelectionModeChanged(false);
        } else {
            if (selectionListener != null) selectionListener.onSelectionChanged(selectedMessageIds.size());
        }
        notifyDataSetChanged();
    }

    /**
     * Starts selection mode with a specific item
     */
    public void startSelection(String messageId) {
        isSelectionMode = true;
        selectedMessageIds.clear();
        selectedMessageIds.add(messageId);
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
        selectedMessageIds.clear();
        if (selectionListener != null) selectionListener.onSelectionModeChanged(false);
        notifyDataSetChanged();
    }

    public java.util.Set<String> getSelectedMessageIds() {
        return selectedMessageIds;
    }

    public boolean isSelectionMode() {
        return isSelectionMode;
    }

    @Override
    public int getItemCount() {
        return messagesList.size();
    }

    /**
     * ViewHolder for sent messages
     */
    static class SentMessageViewHolder extends RecyclerView.ViewHolder {
        private TextView messageTextView;
        private TextView timestampTextView;
        private ImageView mediaImageView;
        private View videoPlaceholder;
        private ImageView playButton;
        private ImageView profileImageView;
        private TextView fileSizeTextView;
        private android.widget.ImageButton saveButton;

        public SentMessageViewHolder(@NonNull View itemView) {
            super(itemView);
            messageTextView = itemView.findViewById(R.id.messageTextView);
            timestampTextView = itemView.findViewById(R.id.timestampTextView);
            mediaImageView = itemView.findViewById(R.id.mediaImageView);
            videoPlaceholder = itemView.findViewById(R.id.videoPlaceholder);
            playButton = itemView.findViewById(R.id.playButton);
            profileImageView = itemView.findViewById(R.id.profileImageView);
            fileSizeTextView = itemView.findViewById(R.id.fileSizeTextView);
            saveButton = itemView.findViewById(R.id.saveButton);
        }

        public void bind(MessageModel message, String roomId, String currentUserId,
                        boolean selectionMode, boolean isSelected, MessagesAdapter adapter) {
            if (message == null) return;

            // Handle selection UI
            if (isSelected) {
                itemView.setBackgroundColor(itemView.getContext().getResources().getColor(R.color.selection_highlight));
            } else {
                itemView.setBackgroundColor(android.graphics.Color.TRANSPARENT);
            }

            // Handle clicks
            itemView.setOnClickListener(v -> {
                if (selectionMode) {
                    adapter.toggleSelection(message.getMessageId());
                }
            });

            itemView.setOnLongClickListener(v -> {
                if (!selectionMode) {
                    adapter.startSelection(message.getMessageId());
                    return true;
                }
                return false;
            });

            // Handle text message
            if (message.getText() != null && !message.getText().isEmpty()) {
                messageTextView.setText(message.getText());
                messageTextView.setVisibility(View.VISIBLE);
            } else {
                messageTextView.setVisibility(View.GONE);
            }
            
            // Handle media message
            if (message.hasMedia()) {
                setupMediaView(message, itemView.getContext());
                if (message.getFileSizeBytes() != null && message.getFileSizeBytes() > 0 && fileSizeTextView != null) {
                    fileSizeTextView.setText(com.myfamily.famapp.utils.FileUtils.formatFileSize(message.getFileSizeBytes()));
                    fileSizeTextView.setVisibility(View.VISIBLE);
                } else if (fileSizeTextView != null) {
                    fileSizeTextView.setVisibility(View.GONE);
                }
            } else {
                hideMediaViews();
                if (fileSizeTextView != null) fileSizeTextView.setVisibility(View.GONE);
            }
            
            // Handle timestamp
            long timestamp = message.getTimestamp();
            if (timestamp > 0) {
                timestampTextView.setText(formatTimestamp(timestamp));
                timestampTextView.setVisibility(View.VISIBLE);
            } else {
                timestampTextView.setVisibility(View.GONE);
            }

            // Handle save button click
            if (saveButton != null) {
                // Fetch saved state for this specific user
                com.google.firebase.database.FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/")
                    .getReference("privateMessageUserState")
                    .child(roomId)
                    .child(message.getMessageId())
                    .child(currentUserId)
                    .child("isSaved")
                    .addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
                        @Override
                        public void onDataChange(@androidx.annotation.NonNull com.google.firebase.database.DataSnapshot snapshot) {
                            boolean isSaved = snapshot.exists() && snapshot.getValue(Boolean.class) != null && snapshot.getValue(Boolean.class);
                            if (isSaved) {
                                saveButton.setImageResource(R.drawable.ic_bookmark_filled);
                            } else {
                                saveButton.setImageResource(R.drawable.ic_bookmark_outline);
                            }
                        }

                        @Override
                        public void onCancelled(@androidx.annotation.NonNull com.google.firebase.database.DatabaseError error) {}
                    });

                saveButton.setOnClickListener(v -> {
                    com.myfamily.famapp.utils.AutoDeleteHelper.savePrivateMessageToMemories(roomId, message.getMessageId(), currentUserId);
                    saveButton.setImageResource(R.drawable.ic_bookmark_filled);
                    android.widget.Toast.makeText(v.getContext(), "Saved to memories", android.widget.Toast.LENGTH_SHORT).show();
                });
            }
        }
        
        private void setupMediaView(MessageModel message, android.content.Context context) {
            if (message.isVideoMessage()) {
                // Show video placeholder with thumbnail
                videoPlaceholder.setVisibility(View.VISIBLE);
                mediaImageView.setVisibility(View.VISIBLE);
                playButton.setVisibility(View.VISIBLE);
                
                // Handle different storage providers
                if ("supabase".equals(message.getStorageProvider())) {
                    // For Supabase videos, show a generic video placeholder for now
                    mediaImageView.setImageResource(R.drawable.ic_play_circle);
                    mediaImageView.setBackgroundResource(R.color.black_overlay);
                } else {
                    // Load video thumbnail for Cloudinary
                    String thumbnailUrl = MediaUrlHelper.getVideoThumbnailUrl(message.getPublicId());
                    if (thumbnailUrl != null) {
                        Glide.with(context)
                                .load(thumbnailUrl)
                                .placeholder(R.color.primary_light)
                                .error(R.drawable.ic_play_circle)
                                .into(mediaImageView);
                    } else {
                        // Fallback to generic video icon
                        mediaImageView.setImageResource(R.drawable.ic_play_circle);
                    }
                }
                
                // Set click listener to open video player
                View.OnClickListener videoClickListener = v -> {
                    Intent intent = new Intent(context, VideoPlayerActivity.class);
                    intent.putExtra("mediaUrl", message.getMediaUrl());
                    intent.putExtra("publicId", message.getPublicId());
                    intent.putExtra("storageProvider", message.getStorageProvider());
                    context.startActivity(intent);
                };
                
                videoPlaceholder.setOnClickListener(videoClickListener);
                mediaImageView.setOnClickListener(videoClickListener);
                playButton.setOnClickListener(videoClickListener);
                
            } else if (message.isImageMessage()) {
                // Show image
                mediaImageView.setVisibility(View.VISIBLE);
                videoPlaceholder.setVisibility(View.GONE);
                playButton.setVisibility(View.GONE);
                
                Glide.with(context)
                        .load(message.getMediaUrl())
                        .placeholder(R.color.primary_light)
                        .error(R.drawable.ic_error_outline)
                        .into(mediaImageView);
                        
                // Set click listener for image (can open in existing image viewer)
                mediaImageView.setOnClickListener(v -> {
                    // TODO: Open image in full screen viewer
                });
                
            } else {
                hideMediaViews();
            }
        }
        
        private void hideMediaViews() {
            mediaImageView.setVisibility(View.GONE);
            videoPlaceholder.setVisibility(View.GONE);
            playButton.setVisibility(View.GONE);
        }
    }

    /**
     * ViewHolder for received messages
     */
    static class ReceivedMessageViewHolder extends RecyclerView.ViewHolder {
        private TextView messageTextView;
        private TextView timestampTextView;
        private ImageView mediaImageView;
        private View videoPlaceholder;
        private ImageView playButton;
        private TextView fileSizeTextView;
        private ImageView profileImageView;
        private android.widget.ImageButton saveButton;

        public ReceivedMessageViewHolder(@NonNull View itemView) {
            super(itemView);
            messageTextView = itemView.findViewById(R.id.messageTextView);
            timestampTextView = itemView.findViewById(R.id.timestampTextView);
            mediaImageView = itemView.findViewById(R.id.mediaImageView);
            videoPlaceholder = itemView.findViewById(R.id.videoPlaceholder);
            playButton = itemView.findViewById(R.id.playButton);
            fileSizeTextView = itemView.findViewById(R.id.fileSizeTextView);
            profileImageView = itemView.findViewById(R.id.profileImageView);
            saveButton = itemView.findViewById(R.id.saveButton);
        }

        public void bind(MessageModel message, String roomId, String currentUserId,
                        boolean selectionMode, boolean isSelected, MessagesAdapter adapter) {
            if (message == null) return;

            // Handle selection UI
            if (isSelected) {
                itemView.setBackgroundColor(itemView.getContext().getResources().getColor(R.color.selection_highlight));
            } else {
                itemView.setBackgroundColor(android.graphics.Color.TRANSPARENT);
            }

            // Handle clicks
            itemView.setOnClickListener(v -> {
                if (selectionMode) {
                    adapter.toggleSelection(message.getMessageId());
                }
            });

            itemView.setOnLongClickListener(v -> {
                if (!selectionMode) {
                    adapter.startSelection(message.getMessageId());
                    return true;
                }
                return false;
            });

            // Handle text message
            if (message.getText() != null && !message.getText().isEmpty()) {
                messageTextView.setText(message.getText());
                messageTextView.setVisibility(View.VISIBLE);
            } else {
                messageTextView.setVisibility(View.GONE);
            }
            
            // Handle profile picture
            if (profileImageView != null) {
                profileImageView.setVisibility(View.VISIBLE);
                
                // Set click listener to view profile
                profileImageView.setOnClickListener(v -> {
                    android.content.Intent intent = new android.content.Intent(v.getContext(), com.myfamily.famapp.ui.profile.UserProfileActivity.class);
                    intent.putExtra("userId", message.getSenderId());
                    v.getContext().startActivity(intent);
                });
            }
            
            // Handle media message
            if (message.hasMedia()) {
                setupMediaView(message, itemView.getContext());
                if (message.getFileSizeBytes() != null && message.getFileSizeBytes() > 0 && fileSizeTextView != null) {
                    fileSizeTextView.setText(com.myfamily.famapp.utils.FileUtils.formatFileSize(message.getFileSizeBytes()));
                    fileSizeTextView.setVisibility(View.VISIBLE);
                } else if (fileSizeTextView != null) {
                    fileSizeTextView.setVisibility(View.GONE);
                }
            } else {
                hideMediaViews();
                if (fileSizeTextView != null) fileSizeTextView.setVisibility(View.GONE);
            }
            
            // Handle timestamp
            long timestamp = message.getTimestamp();
            if (timestamp > 0) {
                timestampTextView.setText(formatTimestamp(timestamp));
                timestampTextView.setVisibility(View.VISIBLE);
            } else {
                timestampTextView.setVisibility(View.GONE);
            }

            // Handle save button click
            if (saveButton != null) {
                // Fetch saved state for this specific user
                com.google.firebase.database.FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/")
                    .getReference("privateMessageUserState")
                    .child(roomId)
                    .child(message.getMessageId())
                    .child(currentUserId)
                    .child("isSaved")
                    .addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
                        @Override
                        public void onDataChange(@androidx.annotation.NonNull com.google.firebase.database.DataSnapshot snapshot) {
                            boolean isSaved = snapshot.exists() && snapshot.getValue(Boolean.class) != null && snapshot.getValue(Boolean.class);
                            if (isSaved) {
                                saveButton.setImageResource(R.drawable.ic_bookmark_filled);
                            } else {
                                saveButton.setImageResource(R.drawable.ic_bookmark_outline);
                            }
                        }

                        @Override
                        public void onCancelled(@androidx.annotation.NonNull com.google.firebase.database.DatabaseError error) {}
                    });

                saveButton.setOnClickListener(v -> {
                    com.myfamily.famapp.utils.AutoDeleteHelper.savePrivateMessageToMemories(roomId, message.getMessageId(), currentUserId);
                    saveButton.setImageResource(R.drawable.ic_bookmark_filled);
                    android.widget.Toast.makeText(v.getContext(), "Saved to memories", android.widget.Toast.LENGTH_SHORT).show();
                });
            }
        }
        
        private void setupMediaView(MessageModel message, android.content.Context context) {
            if (message.isVideoMessage()) {
                // Show video placeholder with thumbnail
                videoPlaceholder.setVisibility(View.VISIBLE);
                mediaImageView.setVisibility(View.VISIBLE);
                playButton.setVisibility(View.VISIBLE);
                
                // Handle different storage providers
                if ("supabase".equals(message.getStorageProvider())) {
                    // For Supabase videos, show a generic video placeholder for now
                    mediaImageView.setImageResource(R.drawable.ic_play_circle);
                    mediaImageView.setBackgroundResource(R.color.black_overlay);
                } else {
                    // Load video thumbnail for Cloudinary
                    String thumbnailUrl = MediaUrlHelper.getVideoThumbnailUrl(message.getPublicId());
                    if (thumbnailUrl != null) {
                        Glide.with(context)
                                .load(thumbnailUrl)
                                .placeholder(R.color.primary_light)
                                .error(R.drawable.ic_play_circle)
                                .into(mediaImageView);
                    } else {
                        // Fallback to generic video icon
                        mediaImageView.setImageResource(R.drawable.ic_play_circle);
                    }
                }
                
                // Set click listener to open video player
                View.OnClickListener videoClickListener = v -> {
                    Intent intent = new Intent(context, VideoPlayerActivity.class);
                    intent.putExtra("mediaUrl", message.getMediaUrl());
                    intent.putExtra("publicId", message.getPublicId());
                    intent.putExtra("storageProvider", message.getStorageProvider());
                    context.startActivity(intent);
                };
                
                videoPlaceholder.setOnClickListener(videoClickListener);
                mediaImageView.setOnClickListener(videoClickListener);
                playButton.setOnClickListener(videoClickListener);
                
            } else if (message.isImageMessage()) {
                // Show image
                mediaImageView.setVisibility(View.VISIBLE);
                videoPlaceholder.setVisibility(View.GONE);
                playButton.setVisibility(View.GONE);
                
                Glide.with(context)
                        .load(message.getMediaUrl())
                        .placeholder(R.color.primary_light)
                        .error(R.drawable.ic_error_outline)
                        .into(mediaImageView);
                        
                // Set click listener for image (can open in existing image viewer)
                mediaImageView.setOnClickListener(v -> {
                    // TODO: Open image in full screen viewer
                });
                
            } else {
                hideMediaViews();
            }
        }
        
        private void hideMediaViews() {
            mediaImageView.setVisibility(View.GONE);
            videoPlaceholder.setVisibility(View.GONE);
            playButton.setVisibility(View.GONE);
        }
    }

    /**
     * Format timestamp to readable time
     * @param timestamp Unix timestamp
     * @return Formatted time string
     */
    private static String formatTimestamp(long timestamp) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("h:mm a", Locale.US);
            return sdf.format(new Date(timestamp));
        } catch (Exception e) {
            return "";
        }
    }
}
