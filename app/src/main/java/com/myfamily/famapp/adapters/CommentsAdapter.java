package com.myfamily.famapp.adapters;

import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.myfamily.famapp.R;
import com.myfamily.famapp.models.FamilyPostCommentModel;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * Adapter for displaying comments on family posts
 */
public class CommentsAdapter extends RecyclerView.Adapter<CommentsAdapter.CommentViewHolder> {
    
    private static final String TAG = "CommentsAdapter";
    
    private List<FamilyPostCommentModel> commentsList;
    private Context context;
    private OnCommentInteractionListener listener;
    
    public interface OnCommentInteractionListener {
        void onCommentLikeClicked(FamilyPostCommentModel comment, int position);
    }
    
    public CommentsAdapter(List<FamilyPostCommentModel> commentsList, Context context, OnCommentInteractionListener listener) {
        this.commentsList = commentsList;
        this.context = context;
        this.listener = listener;
    }
    
    @NonNull
    @Override
    public CommentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_comment, parent, false);
        return new CommentViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull CommentViewHolder holder, int position) {
        FamilyPostCommentModel comment = commentsList.get(position);
        
        try {
            // Set author name
            holder.authorNameTextView.setText(comment.getAuthorName() != null ? comment.getAuthorName() : "Family Member");
            
            // Set comment text
            holder.commentTextTextView.setText(comment.getText() != null ? comment.getText() : "");
            
            // Set timestamp
            SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy 'at' h:mm a");
            String timestamp = sdf.format(new Date(comment.getCreatedAt()));
            holder.timestampTextView.setText(timestamp);
            
            // Set like button state
            updateLikeButton(holder.likeButton, comment.isLikedByCurrentUser(), comment.getLikeCount());
            
            // Set like count
            updateLikeCount(holder.likeCountTextView, comment.getLikeCount());
            
            // Set click listener
            holder.likeButton.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onCommentLikeClicked(comment, holder.getAdapterPosition());
                }
            });
            
        } catch (Exception e) {
            Log.e(TAG, "Error binding comment at position " + position + ": " + e.getMessage());
        }
    }
    
    @Override
    public int getItemCount() {
        return commentsList != null ? commentsList.size() : 0;
    }
    
    /**
     * Update comments list
     */
    public void updateComments(List<FamilyPostCommentModel> newComments) {
        this.commentsList = newComments;
        notifyDataSetChanged();
    }
    
    /**
     * Update single comment
     */
    public void updateComment(int position, FamilyPostCommentModel updatedComment) {
        if (commentsList != null && position >= 0 && position < commentsList.size()) {
            commentsList.set(position, updatedComment);
            notifyItemChanged(position);
        }
    }
    
    /**
     * Update like button appearance
     */
    private void updateLikeButton(ImageButton likeButton, boolean isLiked, long likeCount) {
        try {
            if (isLiked) {
                likeButton.setImageResource(R.drawable.ic_heart_filled);
                likeButton.setColorFilter(context.getResources().getColor(R.color.primary));
            } else {
                likeButton.setImageResource(R.drawable.ic_heart_outline);
                likeButton.setColorFilter(context.getResources().getColor(R.color.text_medium));
            }
        } catch (Exception e) {
            Log.e(TAG, "Error updating comment like button: " + e.getMessage());
        }
    }
    
    /**
     * Update like count display
     */
    private void updateLikeCount(TextView likeCountTextView, long likeCount) {
        try {
            if (likeCount > 0) {
                likeCountTextView.setText(String.valueOf(likeCount));
                likeCountTextView.setVisibility(View.VISIBLE);
            } else {
                likeCountTextView.setVisibility(View.GONE);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error updating comment like count: " + e.getMessage());
        }
    }
    
    /**
     * ViewHolder for comments
     */
    public static class CommentViewHolder extends RecyclerView.ViewHolder {
        TextView authorNameTextView;
        TextView commentTextTextView;
        TextView timestampTextView;
        ImageButton likeButton;
        TextView likeCountTextView;
        
        public CommentViewHolder(@NonNull View itemView) {
            super(itemView);
            
            authorNameTextView = itemView.findViewById(R.id.commentAuthorNameTextView);
            commentTextTextView = itemView.findViewById(R.id.commentTextTextView);
            timestampTextView = itemView.findViewById(R.id.commentTimestampTextView);
            likeButton = itemView.findViewById(R.id.commentLikeButton);
            likeCountTextView = itemView.findViewById(R.id.commentLikeCountTextView);
        }
    }
}
