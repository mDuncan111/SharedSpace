package com.example.androidexample;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import org.java_websocket.handshake.ServerHandshake;
import java.util.ArrayList;
import java.util.List;

public class ChatActivity1 extends AppCompatActivity implements WebSocketListener, ChatMessageAdapter.OnReactionClickListener {

    private static final String TAG = "ChatActivity1";
    private static final String EMPTY_MESSAGE_ERROR = "Message cannot be empty!";

    private Button sendBtn;
    private Button backMainBtn;
    private EditText messageEditText;
    private RecyclerView messagesRecyclerView;
    private ChatMessageAdapter messageAdapter;
    private List<ChatMessage> messageList;
    private String currentUsername = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat1);

        initializeUIElements();
        setupRecyclerView();
        connectWebSocketListener();
        setupClickListeners();
    }

    /**
     * Initializes all UI elements by binding them to their corresponding view IDs.
     */
    private void initializeUIElements() {
        sendBtn = findViewById(R.id.sendBtn);
        backMainBtn = findViewById(R.id.backMainBtn);
        messageEditText = findViewById(R.id.msgEdt);
        messagesRecyclerView = findViewById(R.id.messagesRecyclerView);
    }

    /**
     * Sets up the RecyclerView with LinearLayoutManager and message adapter.
     */
    private void setupRecyclerView() {
        messageList = new ArrayList<>();
        messageAdapter = new ChatMessageAdapter(messageList);
        messageAdapter.setContext(this);
        messageAdapter.setOnReactionClickListener(this);

        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true);
        messagesRecyclerView.setLayoutManager(layoutManager);
        messagesRecyclerView.setAdapter(messageAdapter);
    }

    /**
     * Connects this activity as a WebSocket listener to the WebSocketManager1 instance.
     */
    private void connectWebSocketListener() {
        WebSocketManager1.getInstance().setWebSocketListener(this);
    }

    /**
     * Sets up click listeners for all buttons in the activity.
     */
    private void setupClickListeners() {
        sendBtn.setOnClickListener(view -> handleSendMessage());
        backMainBtn.setOnClickListener(view -> navigateToMainActivity());
    }

    /**
     * Handles sending a message through the WebSocket connection.
     */
    private void handleSendMessage() {
        String message = messageEditText.getText().toString().trim();

        if (message.isEmpty()) {
            Toast.makeText(ChatActivity1.this, EMPTY_MESSAGE_ERROR, Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            WebSocketManager1.getInstance().sendMessage(messageEditText.getText().toString());
            messageEditText.setText("");
            // Message will be added to chat when it comes back from WebSocket
        } catch (Exception exception) {
            Log.e(TAG, "Exception sending message: ", exception);
        }
    }

    /**
     * Navigates back to MainActivity.
     */
    private void navigateToMainActivity() {
        Intent intent = new Intent(this, MainActivity.class);
        startActivity(intent);
    }

    @Override
    public void onReactionClick(int messagePosition, String emoji) {
        if (messagePosition >= 0 && messagePosition < messageList.size()) {
            ChatMessage message = messageList.get(messagePosition);
            MessageReaction reactions = message.getReactions();

            // Toggle reaction: if user already reacted with this emoji, remove it; otherwise add it
            if (reactions.hasUserReacted(emoji, currentUsername)) {
                reactions.removeReaction(emoji, currentUsername);
                Log.d(TAG, "Removed " + emoji + " reaction from " + currentUsername);
            } else {
                // If it's a vote emoji (thumbs up or down), remove opposite vote if exists
                if (emoji.equals("👍") && reactions.hasUserReacted("👎", currentUsername)) {
                    reactions.removeReaction("👎", currentUsername);
                } else if (emoji.equals("👎") && reactions.hasUserReacted("👍", currentUsername)) {
                    reactions.removeReaction("👍", currentUsername);
                }
                reactions.addReaction(emoji, currentUsername);
                Log.d(TAG, "Added " + emoji + " reaction from " + currentUsername);
            }

            // Update UI
            messageAdapter.updateMessageReactions(messagePosition, reactions);
        }
    }

    @Override
    public void onAddReactionClick(int messagePosition) {
        // This callback is available if needed in future
        Log.d(TAG, "Add reaction clicked for message at position: " + messagePosition);
    }

    @Override
    public void onWebSocketMessage(String message) {
        runOnUiThread(() -> {
            // Parse message format: "username: message" or just "message"
            String senderName = "Server";
            String messageText = message;

            int colonIndex = message.indexOf(":");
            if (colonIndex > 0 && colonIndex < message.length() - 1) {
                senderName = message.substring(0, colonIndex).trim();
                messageText = message.substring(colonIndex + 1).trim();
                if (currentUsername.isEmpty()) {
                    currentUsername = senderName;
                    messageAdapter.setCurrentUsername(currentUsername);
                }
            }

            // Determine message type: if sender is current user, show on right (TYPE_SENT), otherwise on left (TYPE_RECEIVED)
            int messageType = senderName.equals(currentUsername) ? ChatMessage.TYPE_SENT : ChatMessage.TYPE_RECEIVED;

            ChatMessage chatMessage = new ChatMessage(
                senderName,
                messageText,
                messageType
            );
            messageAdapter.addMessage(chatMessage);
            messagesRecyclerView.scrollToPosition(messageList.size() - 1);
        });
    }

    @Override
    public void onWebSocketClose(int code, String reason, boolean remote) {
        String closedBy = remote ? "server" : "local";
        runOnUiThread(() -> {
            ChatMessage closeMessage = new ChatMessage(
                "System",
                "Connection closed by " + closedBy + ". Reason: " + reason,
                ChatMessage.TYPE_RECEIVED
            );
            messageAdapter.addMessage(closeMessage);
            messagesRecyclerView.scrollToPosition(messageList.size() - 1);
        });
    }

    @Override
    public void onWebSocketOpen(ServerHandshake handshakedata) {
        // Connection opened
    }

    @Override
    public void onWebSocketError(Exception exception) {
        Log.e(TAG, "WebSocket error: ", exception);
    }
}