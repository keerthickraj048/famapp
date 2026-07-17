package com.myfamily.famapp.ui.posts;

import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import com.myfamily.famapp.R;

/**
 * FamilyPostsActivity: Displays family posts with likes and save options.
 * Uses PostsViewModel for post management.
 */
public class FamilyPostsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_family_posts);
        // TODO: Initialize recycler view for posts
    }
}
