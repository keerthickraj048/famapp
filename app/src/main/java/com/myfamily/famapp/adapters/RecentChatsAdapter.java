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
import com.myfamily.famapp.models.RecentChatModel;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * RecyclerView adapter for displaying recent chats
 */
public class RecentChatsAdapter extends RecyclerView.Adapter<RecentChatsAdapter.RecentChatViewHolder> {

    private List<RecentChatModel> recentChatsList;
    private OnRecentChatClickListener onRecentChatClickListener;
    private Context context;

    /**
     * Interface for handling click events on recent chat items
     */
    public interface OnRecentChatClickListener {
        void onRecentChatClick(RecentChatModel recentChat);
        void onProfileClick(RecentChatModel recentChat);
    }

    public RecentChatsAdapter(List<RecentChatModel> recentChatsList, OnRecentChatClickListener onRecentChatClickListener, Context context) {
        this.recentChatsList = recentChatsList;
        this.onRecentChatClickListener = onRecentChatClickListener;
        this.context = context;
    }

    @NonNull
    @Override
    public RecentChatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_recent_chat, parent, false);
        return new RecentChatViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RecentChatViewHolder holder, int position) {
        RecentChatModel recentChat = recentChatsList.get(position);
        holder.bind(recentChat, onRecentChatClickListener);
    }

    @Override
    public int getItemCount() {
        return recentChatsList.size();
    }

    /**
     * ViewHolder for recent chat items
     */
    static class RecentChatViewHolder extends RecyclerView.ViewHolder {
        private ImageView avatarImageView;
        private TextView nameTextView;
        private TextView messageTextView;
        private TextView timeTextView;

        public RecentChatViewHolder(@NonNull View itemView) {
            super(itemView);
            avatarImageView = itemView.findViewById(R.id.avatarImageView);
            nameTextView = itemView.findViewById(R.id.nameTextView);
            messageTextView = itemView.findViewById(R.id.messageTextView);
            timeTextView = itemView.findViewById(R.id.timeTextView);
        }

        public void bind(RecentChatModel recentChat, OnRecentChatClickListener clickListener) {
            if (recentChat == null) return;

            // Set avatar with first letter
            String firstLetter = recentChat.getFirstLetter();
            avatarImageView.setImageBitmap(createTextAvatar(firstLetter));

            // Set name
            nameTextView.setText(recentChat.getDisplayName());

            // Set last message
            String lastMessage = recentChat.getLastMessage();
            if (lastMessage != null && !lastMessage.trim().isEmpty()) {
                messageTextView.setText(lastMessage);
            } else {
                messageTextView.setText("Start chatting");
            }

            // Set formatted time
            timeTextView.setText(formatTimestamp(recentChat.getLastMessageTime()));
            
            // Set click listener for entire item
            itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (clickListener != null) {
                        clickListener.onRecentChatClick(recentChat);
                    }
                }
            });
            
            // Set click listener for profile image
            avatarImageView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (clickListener != null) {
                        // Open profile view when avatar is clicked
                        clickListener.onProfileClick(recentChat);
                    }
                }
            });
        }

        /**
         * Create a simple text avatar
         */
        private android.graphics.Bitmap createTextAvatar(String text) {
            android.graphics.Bitmap.Config config = android.graphics.Bitmap.Config.ARGB_8888;
            android.graphics.Bitmap bitmap = android.graphics.Bitmap.createBitmap(80, 80, config);
            android.graphics.Canvas canvas = new android.graphics.Canvas(bitmap);

            // Background circle
            android.graphics.Paint paint = new android.graphics.Paint();
            paint.setColor(0xFF8B80F9); // Soft lavender
            paint.setAntiAlias(true);
            canvas.drawCircle(40, 40, 40, paint);

            // Text
            paint.setColor(android.graphics.Color.WHITE);
            paint.setTextSize(32);
            paint.setTextAlign(android.graphics.Paint.Align.CENTER);
            paint.setFakeBoldText(true);
            canvas.drawText(text, 40, 50, paint);

            return bitmap;
        }

        /**
         * Format timestamp to readable format
         */
        private String formatTimestamp(long timestamp) {
            try {
                SimpleDateFormat sdf;
                Date now = new Date();
                Date messageDate = new Date(timestamp);

                // Check if message is from today
                SimpleDateFormat dayFormat = new SimpleDateFormat("yyyyMMdd", Locale.getDefault());
                if (dayFormat.format(now).equals(dayFormat.format(messageDate))) {
                    // Today - show time only
                    sdf = new SimpleDateFormat("h:mm a", Locale.getDefault());
                } else {
                    // Different day - show date only
                    sdf = new SimpleDateFormat("d MMM", Locale.getDefault());
                }
                return sdf.format(messageDate);
            } catch (Exception e) {
                return "";
            }
        }
    }
}
