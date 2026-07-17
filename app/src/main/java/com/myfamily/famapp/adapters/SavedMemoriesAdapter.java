package com.myfamily.famapp.adapters;

import android.content.Context;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.myfamily.famapp.R;
import com.myfamily.famapp.models.UserItemState;
import com.myfamily.famapp.models.FamilyPostModel;
import com.myfamily.famapp.models.MessageModel;

import java.util.List;

/**
 * Adapter to display saved items (Memories)
 */
public class SavedMemoriesAdapter extends RecyclerView.Adapter<SavedMemoriesAdapter.MemoryViewHolder> {

    private List<UserItemState> savedItems;
    private Context context;
    private static final String DATABASE_URL = "https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/";

    public SavedMemoriesAdapter(List<UserItemState> savedItems, Context context) {
        this.savedItems = savedItems;
        this.context = context;
    }

    @NonNull
    @Override
    public MemoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Use a generic grid item layout or reuse post item
        // For simplicity, we'll create a simple memory item layout if it exists, 
        // or reuse item_family_post but simplified
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_family_post, parent, false);
        return new MemoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MemoryViewHolder holder, int position) {
        UserItemState state = savedItems.get(position);
        holder.bind(state);
    }

    @Override
    public int getItemCount() {
        return savedItems.size();
    }

    class MemoryViewHolder extends RecyclerView.ViewHolder {
        ImageView postImageView;
        TextView postTextView;
        TextView authorNameTextView;
        TextView timestampTextView;
        View videoPlaceholder;

        public MemoryViewHolder(@NonNull View itemView) {
            super(itemView);
            videoPlaceholder = itemView.findViewById(R.id.videoPlaceholder);
            
            // Hide interaction buttons for memories screen
            itemView.findViewById(R.id.likeButton).setVisibility(View.GONE);
            itemView.findViewById(R.id.commentButton).setVisibility(View.GONE);
            itemView.findViewById(R.id.saveButton).setVisibility(View.GONE);
            if (itemView.findViewById(R.id.likeCountTextView) != null) itemView.findViewById(R.id.likeCountTextView).setVisibility(View.GONE);
            if (itemView.findViewById(R.id.commentCountTextView) != null) itemView.findViewById(R.id.commentCountTextView).setVisibility(View.GONE);
            if (itemView.findViewById(R.id.saveCountTextView) != null) itemView.findViewById(R.id.saveCountTextView).setVisibility(View.GONE);
            if (itemView.findViewById(R.id.commandMenuButton) != null) itemView.findViewById(R.id.commandMenuButton).setVisibility(View.GONE);
        }

        public void bind(UserItemState state) {
            DatabaseReference itemRef;
            if ("family".equals(state.getChatType())) {
                itemRef = FirebaseDatabase.getInstance(DATABASE_URL).getReference("family_posts").child(state.getChatId()).child(state.getItemId());
                itemRef.addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        FamilyPostModel post = snapshot.getValue(FamilyPostModel.class);
                        if (post != null) {
                            displayFamilyPost(post);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });
            } else {
                itemRef = FirebaseDatabase.getInstance(DATABASE_URL).getReference("private_messages").child(state.getChatId()).child(state.getItemId());
                itemRef.addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        MessageModel msg = snapshot.getValue(MessageModel.class);
                        if (msg != null) {
                            displayPrivateMessage(msg);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });
            }
        }

        private void displayFamilyPost(FamilyPostModel post) {
            authorNameTextView.setText(post.getAuthorName());
            postTextView.setText(post.getText());
            timestampTextView.setText(DateFormat.format("MMM dd, yyyy", post.getCreatedAt()));
            
            if (post.getMediaUrl() != null && !post.getMediaUrl().isEmpty()) {
                postImageView.setVisibility(View.VISIBLE);
                Glide.with(context).load(post.getMediaUrl()).into(postImageView);
                if ("video".equals(post.getType())) videoPlaceholder.setVisibility(View.VISIBLE);
            } else {
                postImageView.setVisibility(View.GONE);
                videoPlaceholder.setVisibility(View.GONE);
            }
        }

        private void displayPrivateMessage(MessageModel msg) {
            authorNameTextView.setText("Private Message");
            postTextView.setText(msg.getText());
            timestampTextView.setText(DateFormat.format("MMM dd, yyyy", msg.getTimestamp()));
            
            if (msg.getMediaUrl() != null && !msg.getMediaUrl().isEmpty()) {
                postImageView.setVisibility(View.VISIBLE);
                Glide.with(context).load(msg.getMediaUrl()).into(postImageView);
                if ("video".equals(msg.getMessageType())) videoPlaceholder.setVisibility(View.VISIBLE);
            } else {
                postImageView.setVisibility(View.GONE);
                videoPlaceholder.setVisibility(View.GONE);
            }
        }
    }
}
