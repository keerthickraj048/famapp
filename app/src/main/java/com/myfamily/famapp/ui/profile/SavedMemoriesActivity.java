package com.myfamily.famapp.ui.profile;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.myfamily.famapp.R;
import com.myfamily.famapp.adapters.SavedMemoriesAdapter;
import com.myfamily.famapp.models.UserItemState;

import java.util.ArrayList;
import java.util.List;

/**
 * Activity to display all media and messages saved by the user from different chats.
 * These items are protected from auto-deletion for this user.
 */
public class SavedMemoriesActivity extends AppCompatActivity {

    private static final String TAG = "SavedMemoriesActivity";
    private static final String DATABASE_URL = "https://famapp-aa873-default-rtdb.asia-southeast1.firebasedatabase.app/";

    private RecyclerView recyclerView;
    private SavedMemoriesAdapter adapter;
    private List<UserItemState> savedItemsList;
    private LinearLayout emptyStateLayout;
    
    private String currentUserId;
    private DatabaseReference familyStateRef;
    private DatabaseReference privateStateRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_saved_memories);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            toolbar.setNavigationOnClickListener(v -> onBackPressed());
        }

        currentUserId = FirebaseAuth.getInstance().getUid();
        if (currentUserId == null) {
            finish();
            return;
        }

        recyclerView = findViewById(R.id.memoriesRecyclerView);
        emptyStateLayout = findViewById(R.id.emptyStateLayout);

        // Use a grid for media-heavy memories
        recyclerView.setLayoutManager(new GridLayoutManager(this, 2));
        savedItemsList = new ArrayList<>();
        adapter = new SavedMemoriesAdapter(savedItemsList, this);
        recyclerView.setAdapter(adapter);

        familyStateRef = FirebaseDatabase.getInstance(DATABASE_URL).getReference("familyPostUserState");
        privateStateRef = FirebaseDatabase.getInstance(DATABASE_URL).getReference("privateMessageUserState");

        loadSavedMemories();
    }

    private void loadSavedMemories() {
        savedItemsList.clear();
        
        // This is a complex query because saved state is per-item per-user
        // In a real app, we might maintain a separate index: /userSavedItems/{uid}/{itemId}
        // For this minimal update, we crawl current nodes (limited to demonstration)
        
        // Scan Family Posts States
        familyStateRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot familiesSnapshot) {
                for (DataSnapshot familySnap : familiesSnapshot.getChildren()) {
                    for (DataSnapshot itemSnap : familySnap.getChildren()) {
                        DataSnapshot userSnap = itemSnap.child(currentUserId);
                        if (userSnap.exists()) {
                            UserItemState state = userSnap.getValue(UserItemState.class);
                            if (state != null && state.isSaved()) {
                                // For display purposes, we need the actual post data
                                // This would normally be fetched here or stored in a flattened way
                                // For now, we add the state and the adapter will load details
                                state.setItemId(itemSnap.getKey());
                                state.setChatId(familySnap.getKey());
                                state.setChatType("family");
                                savedItemsList.add(state);
                            }
                        }
                    }
                }
                updateUI();
                
                // Then Scan Private Messages
                loadPrivateMemories();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Error loading family memories: " + error.getMessage());
            }
        });
    }

    private void loadPrivateMemories() {
        privateStateRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot roomsSnapshot) {
                for (DataSnapshot roomSnap : roomsSnapshot.getChildren()) {
                    for (DataSnapshot itemSnap : roomSnap.getChildren()) {
                        DataSnapshot userSnap = itemSnap.child(currentUserId);
                        if (userSnap.exists()) {
                            UserItemState state = userSnap.getValue(UserItemState.class);
                            if (state != null && state.isSaved()) {
                                state.setItemId(itemSnap.getKey());
                                state.setChatId(roomSnap.getKey());
                                state.setChatType("private");
                                savedItemsList.add(state);
                            }
                        }
                    }
                }
                updateUI();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void updateUI() {
        if (savedItemsList.isEmpty()) {
            emptyStateLayout.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            emptyStateLayout.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
            adapter.notifyDataSetChanged();
        }
    }
}
