package com.myfamily.famapp.ui.chat;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;

import com.myfamily.famapp.R;
import com.myfamily.famapp.utils.MediaUrlHelper;

/**
 * Dedicated video player activity using ExoPlayer for reliable video playback
 * Supports large videos with proper buffering and error handling
 */
public class VideoPlayerActivity extends AppCompatActivity {

    private PlayerView playerView;
    private ExoPlayer exoPlayer;
    private ProgressBar progressBar;
    private TextView errorTextView;
    private ImageButton closeButton;

    private String mediaUrl;
    private String publicId;
    private String storageProvider;
    private String senderName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_video_player);

        // Get intent extras
        mediaUrl = getIntent().getStringExtra("mediaUrl");
        publicId = getIntent().getStringExtra("publicId");
        storageProvider = getIntent().getStringExtra("storageProvider");
        senderName = getIntent().getStringExtra("senderName");

        if (mediaUrl == null || mediaUrl.isEmpty()) {
            showError("Video URL not found");
            return;
        }

        android.util.Log.d("VideoPlayerActivity", "mediaUrl: " + mediaUrl);
        android.util.Log.d("VideoPlayerActivity", "publicId: " + publicId);
        android.util.Log.d("VideoPlayerActivity", "storageProvider: " + storageProvider);

        initializeViews();
        setupVideoPlayer();
    }

    private void initializeViews() {
        playerView = findViewById(R.id.playerView);
        progressBar = findViewById(R.id.progressBar);
        errorTextView = findViewById(R.id.errorTextView);
        closeButton = findViewById(R.id.closeButton);

        closeButton.setOnClickListener(v -> finish());
    }

    private void setupVideoPlayer() {
        try {
            String playUrl = mediaUrl;
            
            // Build optimized video URL for Cloudinary
            // Be careful only to optimize if we are sure it's a Cloudinary video
            boolean isCloudinary = "cloudinary".equals(storageProvider) || MediaUrlHelper.isCloudinaryUrl(mediaUrl);
            
            if (isCloudinary && publicId != null && !publicId.isEmpty()) {
                playUrl = MediaUrlHelper.getOptimizedVideoUrl(publicId, mediaUrl);
            }
            
            android.util.Log.d("VideoPlayerActivity", "Final playUrl: " + playUrl);
            
            // Initialize ExoPlayer
            exoPlayer = new ExoPlayer.Builder(this).build();
            playerView.setPlayer(exoPlayer);

            // Create media item
            MediaItem mediaItem = MediaItem.fromUri(Uri.parse(playUrl));
            exoPlayer.setMediaItem(mediaItem);

            // Set up player listeners
            setupPlayerListeners();

            // Show loading indicator
            showLoading();

            // Prepare and start playback
            exoPlayer.prepare();
            exoPlayer.setPlayWhenReady(true);

        } catch (Exception e) {
            showError("Failed to initialize video player: " + e.getMessage());
        }
    }

    private void setupPlayerListeners() {
        // Listen for player state changes
        exoPlayer.addListener(new Player.Listener() {
            @Override
            public void onPlaybackStateChanged(int playbackState) {
                runOnUiThread(() -> {
                    switch (playbackState) {
                        case Player.STATE_BUFFERING:
                            showLoading();
                            break;
                        case Player.STATE_READY:
                            hideLoading();
                            break;
                        case Player.STATE_ENDED:
                            // Video ended - you could add auto-close logic here if needed
                            break;
                        case Player.STATE_IDLE:
                            hideLoading();
                            break;
                    }
                });
            }

            @Override
            public void onPlayWhenReadyChanged(boolean playWhenReady, int reason) {
                // Handle play/pause state changes
            }

            @Override
            public void onIsPlayingChanged(boolean isPlaying) {
                // Handle playing state changes
            }

            @Override
            public void onPlayerError(PlaybackException error) {
                runOnUiThread(() -> {
                    String errorMessage = "Playback error: " + error.getErrorCodeName();
                    if (error.getCause() != null) {
                        errorMessage += " (" + error.getCause().getMessage() + ")";
                    }
                    android.util.Log.e("VideoPlayerActivity", "ExoPlayer Error: " + errorMessage, error);
                    showError(errorMessage);
                });
            }
        });
    }

    private void showLoading() {
        progressBar.setVisibility(View.VISIBLE);
        errorTextView.setVisibility(View.GONE);
        playerView.setVisibility(View.VISIBLE);
    }

    private void hideLoading() {
        progressBar.setVisibility(View.GONE);
    }

    private void showError(String errorMessage) {
        progressBar.setVisibility(View.GONE);
        errorTextView.setText(errorMessage);
        errorTextView.setVisibility(View.VISIBLE);
        playerView.setVisibility(View.GONE);
        
        Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (exoPlayer != null) {
            exoPlayer.setPlayWhenReady(false); // Pause playback
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (exoPlayer != null) {
            exoPlayer.setPlayWhenReady(true); // Resume playback
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (exoPlayer != null) {
            exoPlayer.setPlayWhenReady(false);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        releasePlayer();
    }

    private void releasePlayer() {
        if (exoPlayer != null) {
            exoPlayer.release();
            exoPlayer = null;
        }
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        releasePlayer();
    }
}
