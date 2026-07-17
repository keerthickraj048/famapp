package com.myfamily.famapp.adapters;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.myfamily.famapp.R;
import com.myfamily.famapp.models.UnifiedChatItem;
import com.bumptech.glide.Glide;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * RecyclerView adapter for unified chat list (private + group chats)
 */
public class UnifiedChatAdapter extends RecyclerView.Adapter<UnifiedChatAdapter.UnifiedChatViewHolder> {

    public static final int FILTER_ALL = 0;
    public static final int FILTER_PRIVATE = 1;
    public static final int FILTER_GROUPS = 2;
    public static final int FILTER_UNREAD = 3;

    private List<UnifiedChatItem> allChatItems;
    private List<UnifiedChatItem> filteredChatItems;
    private OnUnifiedChatClickListener onUnifiedChatClickListener;
    private Context context;
    private int currentFilter = FILTER_ALL;

    /**
     * Interface for handling click events on chat items
     */
    public interface OnUnifiedChatClickListener {
        void onUnifiedChatClick(UnifiedChatItem chatItem);
        void onProfileClick(UnifiedChatItem chatItem);
    }

    public UnifiedChatAdapter(List<UnifiedChatItem> chatItems, OnUnifiedChatClickListener onUnifiedChatClickListener, Context context) {
        this.allChatItems = chatItems;
        this.filteredChatItems = new java.util.ArrayList<>(chatItems);
        this.onUnifiedChatClickListener = onUnifiedChatClickListener;
        this.context = context;
    }

    @NonNull
    @Override
    public UnifiedChatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_unified_chat, parent, false);
        return new UnifiedChatViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull UnifiedChatViewHolder holder, int position) {
        UnifiedChatItem chatItem = filteredChatItems.get(position);
        
        // Set title
        holder.titleTextView.setText(chatItem.getTitle() != null ? chatItem.getTitle() : "Unknown");
        
        // Set avatar text
        holder.avatarTextView.setText(chatItem.getAvatarText() != null ? chatItem.getAvatarText() : "?");
        
        // Set visual distinction for private vs group
        if (chatItem.isGroupChat()) {
            holder.groupBadgeTextView.setText("Group");
            holder.groupBadgeTextView.setVisibility(View.VISIBLE);
            
            // Handle Family/Group Avatar
            String imageUrl = chatItem.getProfileImageUrl();
            if (imageUrl != null && !imageUrl.isEmpty()) {
                holder.avatarImageView.setVisibility(View.VISIBLE);
                holder.avatarTextView.setVisibility(View.GONE);
                holder.avatarImageView.setPadding(0, 0, 0, 0);
                holder.avatarImageView.setBackground(null);
                
                Glide.with(context)
                        .load(imageUrl)
                        .placeholder(R.drawable.bg_circle_purple)
                        .circleCrop()
                        .into(holder.avatarImageView);
            } else {
                // Fallback to letter placeholder
                holder.avatarImageView.setVisibility(View.GONE);
                holder.avatarTextView.setVisibility(View.VISIBLE);
                holder.avatarTextView.setBackgroundResource(R.drawable.bg_circle_purple);
                holder.avatarTextView.setText(chatItem.getAvatarText() != null ? chatItem.getAvatarText() : "?");
            }
        } else {
            holder.groupBadgeTextView.setVisibility(View.GONE);
            
            // Handle Private/Self Chat Avatar
            String imageUrl = chatItem.getProfileImageUrl();
            if (imageUrl != null && !imageUrl.isEmpty()) {
                holder.avatarImageView.setVisibility(View.VISIBLE);
                holder.avatarTextView.setVisibility(View.GONE);
                holder.avatarImageView.setPadding(0, 0, 0, 0);
                holder.avatarImageView.setBackground(null);
                
                Glide.with(context)
                        .load(imageUrl)
                        .placeholder(R.drawable.bg_circle_purple)
                        .circleCrop()
                        .into(holder.avatarImageView);
            } else {
                holder.avatarImageView.setVisibility(View.GONE);
                holder.avatarTextView.setVisibility(View.VISIBLE);
                holder.avatarTextView.setBackgroundResource(R.drawable.bg_circle_purple);
            }
        }
        
        // Set last message
        String lastMessage = chatItem.getLastMessage();
        if (lastMessage != null && !lastMessage.trim().isEmpty()) {
            holder.messageTextView.setText(lastMessage);
        } else {
            if (chatItem.isGroupChat()) {
                holder.messageTextView.setText("No messages yet");
            } else {
                holder.messageTextView.setText("Tap to chat");
            }
        }
        
        // Set timestamp
        holder.timeTextView.setText(formatTimestamp(chatItem.getTimestamp()));
        
        // Set unread badge if available
        if (chatItem.getUnreadCount() > 0) {
            holder.unreadBadgeTextView.setVisibility(View.VISIBLE);
            holder.unreadBadgeTextView.setText(String.valueOf(chatItem.getUnreadCount()));
        } else {
            holder.unreadBadgeTextView.setVisibility(View.GONE);
        }
        
        // Set click listener for item
        holder.itemView.setOnClickListener(v -> {
            if (onUnifiedChatClickListener != null) {
                onUnifiedChatClickListener.onUnifiedChatClick(chatItem);
            }
        });
        
        // Set click listener for profile image/text
        View.OnClickListener profileClickListener = v -> {
            if (onUnifiedChatClickListener != null) {
                onUnifiedChatClickListener.onProfileClick(chatItem);
            }
        };
        holder.avatarImageView.setOnClickListener(profileClickListener);
        holder.avatarTextView.setOnClickListener(profileClickListener);
    }

    @Override
    public int getItemCount() {
        return filteredChatItems.size();
    }

    /**
     * Apply filter to the chat list
     */
    public void applyFilter(int filter) {
        this.currentFilter = filter;
        filteredChatItems.clear();
        
        for (UnifiedChatItem item : allChatItems) {
            boolean shouldInclude = false;
            
            switch (filter) {
                case FILTER_ALL:
                    shouldInclude = true;
                    break;
                case FILTER_PRIVATE:
                    shouldInclude = item.isPrivateChat();
                    break;
                case FILTER_GROUPS:
                    shouldInclude = item.isGroupChat();
                    break;
                case FILTER_UNREAD:
                    shouldInclude = item.getUnreadCount() > 0;
                    break;
            }
            
            if (shouldInclude) {
                filteredChatItems.add(item);
            }
        }
        
        notifyDataSetChanged();
    }

    /**
     * Update the full list and reapply current filter
     */
    public void updateChatItems(List<UnifiedChatItem> newChatItems) {
        if (newChatItems == null) {
            this.allChatItems = new java.util.ArrayList<>();
        } else {
            this.allChatItems = new java.util.ArrayList<>(newChatItems);
        }
        applyFilter(currentFilter);
    }

    /**
     * Format timestamp for display
     */
    private String formatTimestamp(long timestamp) {
        if (timestamp == 0) {
            return "";
        }
        
        SimpleDateFormat sdf = new SimpleDateFormat("h:mm a", Locale.US);
        return sdf.format(new Date(timestamp));
    }

    /**
     * ViewHolder for unified chat items
     */
    static class UnifiedChatViewHolder extends RecyclerView.ViewHolder {
        ImageView avatarImageView;
        TextView avatarTextView;
        TextView titleTextView;
        TextView messageTextView;
        TextView timeTextView;
        TextView groupBadgeTextView;
        TextView unreadBadgeTextView;

        public UnifiedChatViewHolder(@NonNull View itemView) {
            super(itemView);
            
            avatarImageView = itemView.findViewById(R.id.avatarImageView);
            avatarTextView = itemView.findViewById(R.id.avatarTextView);
            titleTextView = itemView.findViewById(R.id.titleTextView);
            messageTextView = itemView.findViewById(R.id.messageTextView);
            timeTextView = itemView.findViewById(R.id.timeTextView);
            groupBadgeTextView = itemView.findViewById(R.id.groupBadgeTextView);
            unreadBadgeTextView = itemView.findViewById(R.id.unreadBadgeTextView);
        }
    }
}
