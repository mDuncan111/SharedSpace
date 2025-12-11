package com.example.androidexample;

import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * RA On-Duty Chat Activity - Displays on-duty chat for resident support
 * <p>
 * This screen allows RAs to communicate with residents when on duty.
 * Messages are received in real-time via WebSocket.
 * <p>
 * Features:
 * - Real-time messaging via WebSocket
 * - Load message history from backend
 * - Send and receive messages
 * - Display on-duty RAs
 * - Auto-disconnect when leaving
 */
public class RAOnDutyChatActivity extends AppCompatActivity implements RAOnDutyWebSocketManager.RAOnDutyMessageListener {
    private static final String TAG = "RAOnDutyChatActivity";
    private static final String BASE_URL = ApiConfig.BASE_URL;

    private RecyclerView rvMessages;
    private EditText etMessage;
    private Button btnSendMessage;
    private TextView btnBackFromChat;
    private TextView tvChatTitle;
    private TextView tvOnDutyStatus;

    private MessageAdapter messageAdapter;
    private List<Message> messages;
    private TokenManager tokenManager;
    private RequestQueue requestQueue;
    private RAOnDutyWebSocketManager webSocketManager;

    private String currentUserName;
    private String currentUserEmail;
    private boolean isConnecting = false;
    private static final String ON_DUTY_CHAT_ROOM_ID = "ra-on-duty"; // Fixed chat room ID for on-duty

    // Track received message signatures for deduplication
    private final java.util.Set<String> receivedMessageSignatures = new java.util.HashSet<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ra_on_duty_chat);

        // Initialize managers
        tokenManager = new TokenManager(this);
        requestQueue = Volley.newRequestQueue(this);
        webSocketManager = new RAOnDutyWebSocketManager();
        webSocketManager.setMessageListener(this);

        // Get user info
        currentUserName = tokenManager.getName();
        currentUserEmail = tokenManager.getEmail();

        if (currentUserName == null || currentUserName.isEmpty()) {
            currentUserName = "User";
        }

        if (currentUserEmail == null || currentUserEmail.isEmpty()) {
            Toast.makeText(this, "User email not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Initialize views
        rvMessages = findViewById(R.id.rvMessages);
        etMessage = findViewById(R.id.etMessage);
        btnSendMessage = findViewById(R.id.btnSendMessage);
        btnBackFromChat = findViewById(R.id.btnBackFromChat);
        tvChatTitle = findViewById(R.id.tvChatRoomTitle);
        tvOnDutyStatus = findViewById(R.id.tvOnDutyStatus);

        // Set title
        tvChatTitle.setText("On-Duty Support Chat");

        // Setup RecyclerView
        messages = new ArrayList<>();
        messageAdapter = new MessageAdapter();
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true); // Start from bottom
        rvMessages.setLayoutManager(layoutManager);
        rvMessages.setAdapter(messageAdapter);

        // Back button
        btnBackFromChat.setOnClickListener(v -> finish());

        // Send message button
        btnSendMessage.setOnClickListener(v -> sendMessage());

        // Load message history and connect WebSocket
        loadMessageHistory();
        connectWebSocket();
        updateOnDutyStatus();
    }

    /**
     * Load message history from backend API
     */
    private void loadMessageHistory() {
        String url = ApiConfig.BASE_URL + "/chat/ra-on-duty/messages";

        JsonArrayRequest request = new JsonArrayRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    Log.d(TAG, "Message history loaded: " + response.length() + " messages");
                    try {
                        messages.clear();
                        receivedMessageSignatures.clear();

                        for (int i = 0; i < response.length(); i++) {
                            JSONObject msgJson = response.getJSONObject(i);
                            Message msg = parseMessageFromJson(msgJson);
                            if (msg != null) {
                                messages.add(msg);
                                recordMessageSignature(msg);
                            }
                        }

                        // Notify adapter of data change
                        messageAdapter.setMessages(messages);
                        rvMessages.scrollToPosition(messages.size() - 1);

                    } catch (JSONException e) {
                        Log.e(TAG, "Error parsing message history: " + e.getMessage());
                    }
                },
                error -> {
                    Log.d(TAG, "No message history found or error: " + error.toString());
                    // Not critical - just start empty
                }
        ) {
            @Override
            public java.util.Map<String, String> getHeaders() {
                java.util.Map<String, String> headers = new java.util.HashMap<>();
                String token = tokenManager.getToken();
                if (token != null) {
                    headers.put("Authorization", "Bearer " + token);
                }
                return headers;
            }
        };

        requestQueue.add(request);
    }

    /**
     * Connect to on-duty chat WebSocket using standard chat room endpoint
     */
    private void connectWebSocket() {
        if (isConnecting || webSocketManager.isConnected()) {
            return;
        }

        isConnecting = true;
        Log.d(TAG, "Connecting to on-duty chat WebSocket");
        // Use standard chat WebSocket with "ra-on-duty" as chat room ID
        webSocketManager.connect(ON_DUTY_CHAT_ROOM_ID, currentUserEmail);
    }

    /**
     * Send a message via WebSocket
     */
    private void sendMessage() {
        String content = etMessage.getText().toString().trim();

        if (content.isEmpty()) {
            Toast.makeText(this, "Please enter a message", Toast.LENGTH_SHORT).show();
            return;
        }

        // Send via WebSocket
        webSocketManager.sendMessage(content, currentUserEmail, currentUserName);

        // Create local message for immediate display
        long nowMs = System.currentTimeMillis();
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
        String timestamp = sdf.format(new Date(nowMs));

        Message localMessage = new Message(
                nowMs + "",
                content,
                currentUserName,
                currentUserEmail,
                timestamp,
                true
        );

        messages.add(localMessage);
        messageAdapter.setMessages(messages);
        rvMessages.scrollToPosition(messages.size() - 1);

        etMessage.setText("");
        etMessage.requestFocus();
    }

    /**
     * Update on-duty status display
     */
    private void updateOnDutyStatus() {
        RAOnDutyManager manager = new RAOnDutyManager(this);
        manager.isCurrentlyOnDuty(currentUserEmail, new RAOnDutyManager.OnDutyStatusCallback() {
            @Override
            public void onStatusReceived(boolean isOnDuty) {
                String status = isOnDuty ? "✓ ON DUTY" : "✗ OFF DUTY";
                int color = isOnDuty ? android.R.color.holo_green_dark : android.R.color.holo_red_dark;
                tvOnDutyStatus.setText(status);
                tvOnDutyStatus.setTextColor(getResources().getColor(color));
            }

            @Override
            public void onError(String error) {
                Log.e(TAG, "Error checking on-duty status: " + error);
                tvOnDutyStatus.setText("Status Unknown");
            }
        });
    }

    /**
     * Parse a message from JSON response
     */
    private Message parseMessageFromJson(JSONObject json) {
        try {
            String id = json.optString("id", System.currentTimeMillis() + "");
            String content = json.optString("content", "");
            String senderName = json.optString("senderName", json.optString("userName", "Unknown"));
            String senderId = json.optString("userEmail", json.optString("senderId", ""));
            String timestamp = json.optString("timestamp", "");

            Message msg = new Message(id, content, senderName, senderId, timestamp, false);
            return msg;
        } catch (Exception e) {
            Log.e(TAG, "Error parsing message: " + e.getMessage());
            return null;
        }
    }

    /**
     * Record message signature for deduplication
     */
    private void recordMessageSignature(Message msg) {
        String signature = msg.getSenderId() + ":" + msg.getContent().hashCode();
        receivedMessageSignatures.add(signature);
    }

    /**
     * Check if message was already received (for deduplication)
     */
    private boolean isMessageDuplicate(Message msg) {
        String signature = msg.getSenderId() + ":" + msg.getContent().hashCode();
        return receivedMessageSignatures.contains(signature);
    }

    // ====== WebSocket Listener Implementation ======

    @Override
    public void onMessageReceived(Message message) {
        Log.d(TAG, "Message received from WebSocket: " + message.getContent());

        // Check for duplicates
        if (isMessageDuplicate(message)) {
            Log.d(TAG, "Duplicate message detected, ignoring");
            return;
        }

        recordMessageSignature(message);
        messages.add(message);
        messageAdapter.setMessages(messages);
        rvMessages.scrollToPosition(messages.size() - 1);
    }

    @Override
    public void onConnected() {
        Log.d(TAG, "WebSocket connected");
        runOnUiThread(() -> {
            Toast.makeText(RAOnDutyChatActivity.this, "Connected to on-duty chat", Toast.LENGTH_SHORT).show();
            isConnecting = false;
        });
    }

    @Override
    public void onDisconnected() {
        Log.d(TAG, "WebSocket disconnected");
        runOnUiThread(() -> {
            Toast.makeText(RAOnDutyChatActivity.this, "Disconnected from on-duty chat", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    public void onError(String error) {
        Log.e(TAG, "WebSocket error: " + error);
        runOnUiThread(() -> {
            Toast.makeText(RAOnDutyChatActivity.this, "Chat error: " + error, Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (webSocketManager != null) {
            webSocketManager.disconnect();
        }
    }
}

