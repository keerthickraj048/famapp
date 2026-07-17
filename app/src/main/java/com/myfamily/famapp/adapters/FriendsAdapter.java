package com.myfamily.famapp.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.myfamily.famapp.R;
import com.myfamily.famapp.models.UserModel;

import java.util.List;

public class FriendsAdapter extends RecyclerView.Adapter<FriendsAdapter.ViewHolder> {

    private List<UserModel> users;
    private Context context;
    private OnFriendActionListener listener;

    public interface OnFriendActionListener {
        void onSendRequest(UserModel user);
    }

    public FriendsAdapter(List<UserModel> users, OnFriendActionListener listener) {
        this.users = users;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        View view = LayoutInflater.from(context).inflate(R.layout.item_friend_result, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        UserModel user = users.get(position);
        
        holder.fullNameText.setText(user.getFullName());
        holder.emailText.setText(user.getEmail());
        holder.phoneText.setText(user.getPhoneNumber() != null ? user.getPhoneNumber() : "");
        
        // Load profile image
        // For now using placeholder logic similar to other adapters or Glide
        // Assuming profileImage might be a URL or URI
        // If it's a letter-based placeholder, we could implement that too.
        
        // Simple letter-based fallback if no image
        String firstLetter = user.getFullName() != null && !user.getFullName().isEmpty() ? 
                             user.getFullName().substring(0, 1).toUpperCase() : "?";
        
        // Glide.with(context).load(user.getProfileImage()).placeholder(R.drawable.ic_phone).into(holder.profileImage);

        holder.sendRequestButton.setOnClickListener(v -> {
            if (listener != null) {
                listener.onSendRequest(user);
            }
        });
    }

    @Override
    public int getItemCount() {
        return users.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ShapeableImageView profileImage;
        TextView fullNameText, emailText, phoneText;
        MaterialButton sendRequestButton;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            profileImage = itemView.findViewById(R.id.profileImage);
            fullNameText = itemView.findViewById(R.id.fullNameText);
            emailText = itemView.findViewById(R.id.emailText);
            phoneText = itemView.findViewById(R.id.phoneText);
            sendRequestButton = itemView.findViewById(R.id.sendRequestButton);
        }
    }
}
