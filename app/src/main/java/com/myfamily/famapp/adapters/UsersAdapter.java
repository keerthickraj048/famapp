package com.myfamily.famapp.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.myfamily.famapp.R;
import com.myfamily.famapp.models.UserModel;

import java.util.List;

/**
 * RecyclerView adapter for displaying users list
 */
public class UsersAdapter extends RecyclerView.Adapter<UsersAdapter.UserViewHolder> {

    private List<UserModel> usersList;
    private OnUserClickListener onUserClickListener;

    /**
     * Interface for handling user click events
     */
    public interface OnUserClickListener {
        void onUserClick(UserModel user);
    }

    public UsersAdapter(List<UserModel> usersList, OnUserClickListener onUserClickListener) {
        this.usersList = usersList;
        this.onUserClickListener = onUserClickListener;
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_user, parent, false);
        return new UserViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        UserModel user = usersList.get(position);
        holder.bind(user);
    }

    @Override
    public int getItemCount() {
        return usersList.size();
    }

    /**
     * ViewHolder for user items
     */
    class UserViewHolder extends RecyclerView.ViewHolder {
        private ImageView avatarImageView;
        private TextView nameTextView;
        private TextView emailTextView;

        public UserViewHolder(@NonNull View itemView) {
            super(itemView);
            
            avatarImageView = itemView.findViewById(R.id.avatarImageView);
            nameTextView = itemView.findViewById(R.id.nameTextView);
            emailTextView = itemView.findViewById(R.id.emailTextView);
        }

        /**
         * Bind user data to views
         * @param user User model to bind
         */
        public void bind(UserModel user) {
            if (user == null) return;

            // Set display name
            String displayName = user.getDisplayName();
            nameTextView.setText(displayName);

            // Set email (handle null safely)
            String email = user.getEmail();
            if (email != null && !email.trim().isEmpty()) {
                emailTextView.setText(email);
                emailTextView.setVisibility(View.VISIBLE);
            } else {
                emailTextView.setVisibility(View.GONE);
            }

            // Set avatar with first letter
            String firstLetter = user.getFirstLetter();
            avatarImageView.setBackgroundDrawable(createAvatarBackground(firstLetter));

            // Set click listener
            itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (onUserClickListener != null) {
                        onUserClickListener.onUserClick(user);
                    }
                }
            });
        }

        /**
         * Create circular avatar background with first letter
         * @param letter First letter of user name
         * @return Circular background drawable
         */
        private android.graphics.drawable.Drawable createAvatarBackground(String letter) {
            // Create a simple circular background with text
            android.graphics.drawable.ShapeDrawable shapeDrawable = new android.graphics.drawable.ShapeDrawable(
                    new android.graphics.drawable.shapes.OvalShape());
            shapeDrawable.getPaint().setColor(0x8B80F9); // Soft purple color
            
            // Create a layered drawable with background and text
            android.graphics.drawable.LayerDrawable layerDrawable = new android.graphics.drawable.LayerDrawable(
                    new android.graphics.drawable.Drawable[]{shapeDrawable});
            
            return layerDrawable;
        }
    }
}
