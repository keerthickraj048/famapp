package com.myfamily.famapp.ui.chat;

import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import com.myfamily.famapp.R;

/**
 * ChatActivity: Displays chat messages for one-to-one or group chats.
 * Uses ChatViewModel for message loading and sending.
 */
public class ChatActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);
        // TODO: Initialize chat UI, recycler view, input field
    }
}
