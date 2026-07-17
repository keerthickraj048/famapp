package com.myfamily.famapp.adapters;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.myfamily.famapp.R;
import com.myfamily.famapp.models.FamilyMemberModel;

import java.util.List;

/**
 * RecyclerView adapter for displaying family members
 */
public class FamilyMembersAdapter extends RecyclerView.Adapter<FamilyMembersAdapter.MemberViewHolder> {

    private List<FamilyMemberModel> membersList;
    private String currentUserId;

    public FamilyMembersAdapter(List<FamilyMemberModel> membersList, String currentUserId) {
        this.membersList = membersList;
        this.currentUserId = currentUserId;
    }

    @NonNull
    @Override
    public MemberViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_family_member, parent, false);
        return new MemberViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MemberViewHolder holder, int position) {
        FamilyMemberModel member = membersList.get(position);
        
        // Set member name
        String fullName = member.getFullName();
        if (fullName != null && !fullName.trim().isEmpty()) {
            holder.nameTextView.setText(fullName);
            // Set first letter as avatar
            holder.avatarTextView.setText(String.valueOf(fullName.charAt(0)).toUpperCase());
        } else {
            holder.nameTextView.setText("Unknown Member");
            holder.avatarTextView.setText("?");
        }

        // Set email
        String email = member.getEmail();
        if (email != null && !email.trim().isEmpty()) {
            holder.emailTextView.setText(email);
            holder.emailTextView.setVisibility(View.VISIBLE);
        } else {
            holder.emailTextView.setVisibility(View.GONE);
        }

        // Show "You" indicator if this is current user
        if (currentUserId != null && currentUserId.equals(member.getUid())) {
            holder.youIndicatorTextView.setVisibility(View.VISIBLE);
        } else {
            holder.youIndicatorTextView.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return membersList.size();
    }

    /**
     * ViewHolder for family member items
     */
    static class MemberViewHolder extends RecyclerView.ViewHolder {
        TextView avatarTextView;
        TextView nameTextView;
        TextView emailTextView;
        TextView youIndicatorTextView;

        public MemberViewHolder(@NonNull View itemView) {
            super(itemView);
            avatarTextView = itemView.findViewById(R.id.avatarTextView);
            nameTextView = itemView.findViewById(R.id.nameTextView);
            emailTextView = itemView.findViewById(R.id.emailTextView);
            youIndicatorTextView = itemView.findViewById(R.id.youIndicatorTextView);
        }
    }
}
