package com.myfamily.famapp.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.myfamily.famapp.R;
import com.myfamily.famapp.models.FriendRequestModel;

import java.util.List;

public class FriendRequestAdapter extends RecyclerView.Adapter<FriendRequestAdapter.RequestViewHolder> {

    private List<FriendRequestModel> requestList;
    private OnRequestInteractionListener listener;

    public interface OnRequestInteractionListener {
        void onAccept(FriendRequestModel request);
        void onDecline(FriendRequestModel request);
    }

    public FriendRequestAdapter(List<FriendRequestModel> requestList, OnRequestInteractionListener listener) {
        this.requestList = requestList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public RequestViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_friend_request, parent, false);
        return new RequestViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RequestViewHolder holder, int position) {
        FriendRequestModel request = requestList.get(position);
        holder.bind(request, listener);
    }

    @Override
    public int getItemCount() {
        return requestList.size();
    }

    public static class RequestViewHolder extends RecyclerView.ViewHolder {
        ImageView profileImage;
        TextView nameText, emailText;
        MaterialButton acceptButton, declineButton;

        public RequestViewHolder(@NonNull View itemView) {
            super(itemView);
            profileImage = itemView.findViewById(R.id.requestProfileImage);
            nameText = itemView.findViewById(R.id.requestNameText);
            emailText = itemView.findViewById(R.id.requestEmailText);
            acceptButton = itemView.findViewById(R.id.acceptButton);
            declineButton = itemView.findViewById(R.id.declineButton);
        }

        public void bind(FriendRequestModel request, OnRequestInteractionListener listener) {
            nameText.setText(request.getSenderName());
            emailText.setText(request.getSenderEmail() != null ? request.getSenderEmail() : request.getSenderPhone());

            // Fetch profile image for sender
            FirebaseDatabase.getInstance("https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("users").child(request.getSenderUid()).child("profileImage")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        String imageUrl = snapshot.getValue(String.class);
                        if (imageUrl != null && !imageUrl.isEmpty()) {
                            Glide.with(itemView.getContext())
                                .load(imageUrl)
                                .circleCrop()
                                .placeholder(R.drawable.ic_person)
                                .into(profileImage);
                        } else {
                            profileImage.setImageResource(R.drawable.ic_person);
                        }
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });

            acceptButton.setOnClickListener(v -> listener.onAccept(request));
            declineButton.setOnClickListener(v -> listener.onDecline(request));
        }
    }
}
