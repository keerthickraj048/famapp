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

import com.myfamily.famapp.R;
import com.myfamily.famapp.models.GroupMessageModel;

import com.bumptech.glide.Glide;
import com.myfamily.famapp.ui.chat.VideoPlayerActivity;
import com.myfamily.famapp.utils.MediaUrlHelper;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * RecyclerView adapter for displaying family group chat messages
 */
public class GroupMessageAdapter extends RecyclerView.Adapter<GroupMessageAdapter.MessageViewHolder> {

    private List<GroupMessageModel> messagesList;
    private String currentUserId;
    private String familyId;

    // View types for sent and received messages
    private static final int VIEW_TYPE_SENT = 1;
    private static final int VIEW_TYPE_RECEIVED = 2;

    // Selection mode fields
    private boolean isSelectionMode = false;
    private java.util.Set<String> selectedMessageIds = new java.util.HashSet<>();
    private OnGroupMessageSelectionListener selectionListener;

    public interface OnGroupMessageSelectionListener {
        void onSelectionChanged(int count);
        void onSelectionModeChanged(boolean active);
    }

    /**
     * Constructor
     */
    public GroupMessageAdapter(List<GroupMessageModel> messagesList, String currentUserId, String familyId, OnGroupMessageSelectionListener selectionListener) {
        this.messagesList = messagesList;
        this.currentUserId = currentUserId;
        this.familyId = familyId;
        this.selectionListener = selectionListener;
    }

    @NonNull
    @Override
    public MessageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == VIEW_TYPE_SENT) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_group_message_sent, parent, false);
            return new MessageViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_group_message_received, parent, false);
            return new MessageViewHolder(view);
        }
    }

    @Override
    public int getItemViewType(int position) {
        GroupMessageModel message = messagesList.get(position);
        if (message != null && message.getSenderId() != null) {
            return message.getSenderId().equals(currentUserId) ? VIEW_TYPE_SENT : VIEW_TYPE_RECEIVED;
        }
        return VIEW_TYPE_RECEIVED;
    }

    @Override
    public void onBindViewHolder(@NonNull MessageViewHolder holder, int position) {
        GroupMessageModel message = messagesList.get(position);
        if (message != null) {
            // Set IDs in holder for proper state fetching
            holder.setIds(currentUserId, familyId);
            holder.bind(message, isSelectionMode, selectedMessageIds.contains(message.getMessageId()), this);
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
        return messagesList != null ? messagesList.size() : 0;
    }

    /**
     * ViewHolder for message items
     */
    public static class MessageViewHolder extends RecyclerView.ViewHolder {
        private TextView messageTextView;
        private TextView senderTextView;
        private TextView timestampTextView;
        private ImageView mediaImageView;
        private View videoPlaceholder;
        private ImageView playButton;
        private TextView fileSizeTextView;
        private ImageButton saveButton;
        private String currentUserId;
        private String familyId;

        public MessageViewHolder(@NonNull View itemView) {
            super(itemView);
            messageTextView = itemView.findViewById(R.id.messageTextView);
            senderTextView = itemView.findViewById(R.id.senderTextView);
            timestampTextView = itemView.findViewById(R.id.timestampTextView);
            mediaImageView = itemView.findViewById(R.id.mediaImageView);
            videoPlaceholder = itemView.findViewById(R.id.videoPlaceholder);
            playButton = itemView.findViewById(R.id.playButton);
            fileSizeTextView = itemView.findViewById(R.id.fileSizeTextView);
            saveButton = itemView.findViewById(R.id.saveButton);
        }

        public void setIds(String currentUserId, String familyId) {
            this.currentUserId = currentUserId;
            this.familyId = familyId;
        }

        public void bind(GroupMessageModel message, boolean selectionMode, boolean isSelected, GroupMessageAdapter adapter) {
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

            // Set message text
            if (message.getMessage() != null && !message.getMessage().trim().isEmpty()) {
                messageTextView.setText(message.getMessage());
                messageTextView.setVisibility(View.VISIBLE);
            } else {
                messageTextView.setVisibility(View.GONE);
            }

            // Handle media content
            if ("video".equals(message.getType())) {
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

            // Set sender name (only for received messages)
            if (senderTextView != null) {
                boolean isSentMessage = message.getSenderId() != null && message.getSenderId().equals(this.currentUserId);
                if (!isSentMessage && message.getSenderName() != null && !message.getSenderName().trim().isEmpty()) {
                    senderTextView.setText(message.getSenderName());
                    senderTextView.setVisibility(View.VISIBLE);
                    
                    // Add click listener to view profile
                    senderTextView.setOnClickListener(v -> {
                        android.content.Intent intent = new android.content.Intent(v.getContext(), com.myfamily.famapp.ui.profile.UserProfileActivity.class);
                        intent.putExtra("userId", message.getSenderId());
                        v.getContext().startActivity(intent);
                    });
                } else {
                    senderTextView.setVisibility(View.GONE);
                }
            }

            // Set timestamp
            if (timestampTextView != null) {
                timestampTextView.setText(formatTimestamp(message.getTimestamp()));
                timestampTextView.setVisibility(View.VISIBLE);
            }
            
            // Handle save button click
            if (saveButton != null) {
                // Fetch saved state for this specific user
                com.google.firebase.database.FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/")
                    .getReference("familyPostUserState")
                    .child(familyId)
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
                    com.myfamily.famapp.utils.AutoDeleteHelper.saveFamilyPostToMemories(familyId, message.getMessageId(), currentUserId);
                    saveButton.setImageResource(R.drawable.ic_bookmark_filled);
                    android.widget.Toast.makeText(v.getContext(), "Saved to memories", android.widget.Toast.LENGTH_SHORT).show();
                });
            }
        }

        private void setupMediaView(GroupMessageModel message, android.content.Context context) {
            if (mediaImageView == null || videoPlaceholder == null || playButton == null) return;

            videoPlaceholder.setVisibility(View.VISIBLE);
            mediaImageView.setVisibility(View.VISIBLE);
            playButton.setVisibility(View.VISIBLE);

            if ("supabase".equals(message.getStorageProvider())) {
                mediaImageView.setImageResource(R.drawable.ic_play_circle);
                mediaImageView.setBackgroundResource(R.color.black_overlay);
            } else {
                String thumbnailUrl = MediaUrlHelper.getVideoThumbnailUrl(message.getPublicId());
                if (thumbnailUrl != null) {
                    Glide.with(context)
                            .load(thumbnailUrl)
                            .placeholder(R.color.primary_light)
                            .error(R.drawable.ic_play_circle)
                            .into(mediaImageView);
                } else {
                    mediaImageView.setImageResource(R.drawable.ic_play_circle);
                }
            }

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
        }

        private void hideMediaViews() {
            if (mediaImageView != null) mediaImageView.setVisibility(View.GONE);
            if (videoPlaceholder != null) videoPlaceholder.setVisibility(View.GONE);
            if (playButton != null) playButton.setVisibility(View.GONE);
        }
 
        /**
         * Format timestamp for display
         */
        private String formatTimestamp(long timestamp) {
            if (timestamp == 0) {
                return "";
            }
            
            try {
                SimpleDateFormat sdf = new SimpleDateFormat("h:mm a", Locale.US);
                Date date = new Date(timestamp);
                return sdf.format(date);
            } catch (Exception e) {
                return "";
            }
        }
    }
}
