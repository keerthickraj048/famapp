package com.myfamily.famapp.ui.family;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.MediaController;
import android.widget.ProgressBar;
import android.widget.Toast;
import android.widget.VideoView;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.myfamily.famapp.R;

public class FullScreenMediaActivity extends AppCompatActivity {

    private ImageView imageView;
    private VideoView videoView;
    private ImageButton closeButton;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_full_screen_media);

        imageView = findViewById(R.id.fullScreenImageView);
        videoView = findViewById(R.id.fullScreenVideoView);
        closeButton = findViewById(R.id.closeButton);
        progressBar = findViewById(R.id.progressBar);

        String mediaUrl = getIntent().getStringExtra("mediaUrl");
        String mediaType = getIntent().getStringExtra("mediaType");

        if (mediaUrl == null || mediaUrl.isEmpty()) {
            Toast.makeText(this, "Error: Media URL not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        closeButton.setOnClickListener(v -> finish());

        if ("image".equals(mediaType)) {
            showImage(mediaUrl);
        } else if ("video".equals(mediaType)) {
            showVideo(mediaUrl);
        } else {
            Toast.makeText(this, "Unsupported media type", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void showImage(String url) {
        imageView.setVisibility(View.VISIBLE);
        videoView.setVisibility(View.GONE);
        progressBar.setVisibility(View.VISIBLE);

        Glide.with(this)
                .load(url)
                .into(new com.bumptech.glide.request.target.CustomTarget<android.graphics.drawable.Drawable>() {
                    @Override
                    public void onResourceReady(@androidx.annotation.NonNull android.graphics.drawable.Drawable resource, @androidx.annotation.Nullable com.bumptech.glide.request.transition.Transition<? super android.graphics.drawable.Drawable> transition) {
                        progressBar.setVisibility(View.GONE);
                        imageView.setImageDrawable(resource);
                    }

                    @Override
                    public void onLoadCleared(@androidx.annotation.Nullable android.graphics.drawable.Drawable placeholder) {
                    }

                    @Override
                    public void onLoadFailed(@androidx.annotation.Nullable android.graphics.drawable.Drawable errorDrawable) {
                        progressBar.setVisibility(View.GONE);
                        Toast.makeText(FullScreenMediaActivity.this, "Failed to load image", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void showVideo(String url) {
        imageView.setVisibility(View.GONE);
        videoView.setVisibility(View.VISIBLE);
        progressBar.setVisibility(View.VISIBLE);

        // Add debug logging
        Toast.makeText(this, "Loading video: " + url, Toast.LENGTH_SHORT).show();
        
        MediaController mediaController = new MediaController(this);
        mediaController.setAnchorView(videoView);
        videoView.setMediaController(mediaController);
        
        // Cloudinary videos need special handling - try direct streaming format
        String streamingUrl = url;
        if (url.contains("cloudinary.com")) {
            // Convert to streaming format for better compatibility
            streamingUrl = url.replace("/upload/", "/upload/sp_auto/");
            Toast.makeText(this, "Trying streaming format", Toast.LENGTH_SHORT).show();
        }
        
        try {
            videoView.setVideoURI(Uri.parse(streamingUrl));
        } catch (Exception e) {
            videoView.setVideoPath(streamingUrl);
        }
        
        videoView.setOnPreparedListener(mp -> {
            progressBar.setVisibility(View.GONE);
            Toast.makeText(this, "Video prepared, starting playback", Toast.LENGTH_SHORT).show();
            videoView.start();
        });

        videoView.setOnErrorListener((mp, what, extra) -> {
            progressBar.setVisibility(View.GONE);
            String errorMsg = "Video error: " + what + ", extra: " + extra;
            Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show();
            
            // Try fallback method
            if (url.contains("cloudinary.com")) {
                Toast.makeText(this, "Trying fallback format", Toast.LENGTH_SHORT).show();
                try {
                    // Try with .mp4 extension
                    String fallbackUrl = url;
                    if (!fallbackUrl.endsWith(".mp4")) {
                        fallbackUrl += ".mp4";
                    }
                    videoView.setVideoURI(Uri.parse(fallbackUrl));
                    videoView.start();
                } catch (Exception fallbackException) {
                    Toast.makeText(this, "Fallback failed too", Toast.LENGTH_SHORT).show();
                }
            }
            return false;
        });
        
        videoView.setOnCompletionListener(mp -> {
            Toast.makeText(this, "Video completed", Toast.LENGTH_SHORT).show();
        });
        
        // Start video preparation
        videoView.start();
    }
}
