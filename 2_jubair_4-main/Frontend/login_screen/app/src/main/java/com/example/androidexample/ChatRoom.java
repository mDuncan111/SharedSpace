package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import android.os.Handler;
import android.os.Looper;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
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
 * ChatRoom Activity - Displays messages and allows sending new messages
 * Uses WebSocket for real-time messaging and HTTP API for loading message history
 */
public class ChatRoom extends AppCompatActivity implements ChatWebSocketManager.ChatMessageListener {
    private static final String TAG = "ChatRoom";

    private RecyclerView rvMessages;
    private EditText etMessage;
    private Button btnSendMessage;
    private TextView btnBackFromChat;
    private TextView tvChatRoomTitle;

    private MessageAdapter messageAdapter;
    private List<Message> messages;
    private TokenManager tokenManager;
    private RequestQueue requestQueue;
    private ChatWebSocketManager webSocketManager;

    private String chatType; // "roommates", "ra", or "ra_on_duty"
    private String currentUserName;
    private String currentUserEmail;
    private String apartmentNumber;
    private String chatRoomId;
    private String initialChatTitle; // preserve intent title to avoid server overwrites
    private boolean isConnecting = false; // Flag to prevent duplicate connections

    // Track the last optimistically-sent message to detect server echoes and avoid duplicates
    private String lastSentContent = null;
    private long lastSentTimeMs = 0L;

    // Track received message signatures for multi-level deduplication
    // Use a set of "sender_email:content_hash" to catch duplicates even with different message IDs
    private final java.util.Set<String> receivedMessageSignatures = new java.util.HashSet<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat_room);

        // Initialize TokenManager and RequestQueue
        tokenManager = new TokenManager(this);
        requestQueue = Volley.newRequestQueue(this);
        webSocketManager = new ChatWebSocketManager();
        webSocketManager.setMessageListener(this);

        // Get user info
        currentUserName = tokenManager.getName();
        currentUserEmail = tokenManager.getEmail();
        apartmentNumber = tokenManager.getApartmentNumber();

        if (currentUserName == null || currentUserName.isEmpty()) {
            currentUserName = "You";
        }

        if (currentUserEmail == null || currentUserEmail.isEmpty()) {
            Toast.makeText(this, "User email not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Get chat type from intent
        chatType = getIntent().getStringExtra("CHAT_TYPE");
        String chatTitle = getIntent().getStringExtra("CHAT_TITLE");
        chatRoomId = getIntent().getStringExtra("CHAT_ROOM_ID");

        // Preserve the intent-provided title so we don't overwrite it with server data later
        initialChatTitle = chatTitle;

        // Initialize views
        rvMessages = findViewById(R.id.rvMessages);
        etMessage = findViewById(R.id.etMessage);
        btnSendMessage = findViewById(R.id.btnSendMessage);
        btnBackFromChat = findViewById(R.id.btnBackFromChat);
        tvChatRoomTitle = findViewById(R.id.tvChatRoomTitle);

        // Set title
        tvChatRoomTitle.setText(chatTitle != null ? chatTitle : "Chat");

        // Setup RecyclerView
        messages = new ArrayList<>();
        messageAdapter = new MessageAdapter();
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        rvMessages.setLayoutManager(layoutManager);
        rvMessages.setAdapter(messageAdapter);

        // Add scroll listener to detect visible messages and mark as read
        rvMessages.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);
                checkVisibleMessagesForRead(layoutManager);
            }
        });

        // Back button
        btnBackFromChat.setOnClickListener(v -> finish());

        // Send message button
        btnSendMessage.setOnClickListener(v -> sendMessage());

        // Initialize chat room or connect to existing one
        if (chatRoomId != null && !chatRoomId.isEmpty()) {
            // Connect to existing chat room
            loadMessagesFromBackend(chatRoomId);
            connectWebSocket(chatRoomId);
        } else {
            // Fetch chat room based on chat type
            if ("roommates_only".equals(chatType) || "roommates_and_ra".equals(chatType) || "roommates".equals(chatType)) {
                fetchChatRoomByType(chatType);
            } else {
                Toast.makeText(this, "Invalid chat configuration", Toast.LENGTH_SHORT).show();
                finish();
            }
        }
    }
    //

    /**
     * Fetch the appropriate chat room based on chat type
     * - roommates_only: Chat room with just roommates (name contains "Roommates Only" or similar)
     * - roommates_and_ra: Chat room with roommates and RA (name contains "Room" + apartment number)
     */
    private void fetchChatRoomByType(String type) {
        if (currentUserEmail == null || currentUserEmail.isEmpty()) {
            Toast.makeText(this, "User email not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        String url = ApiConfig.getUserRoomsUrl(currentUserEmail);
        Log.d(TAG, "Fetching chat rooms for user: " + url + " (type: " + type + ")");

        // Use StringRequest to handle both array and object responses
        com.android.volley.toolbox.StringRequest request = new com.android.volley.toolbox.StringRequest(
                Request.Method.GET,
                url,
                response -> {
                    try {
                        Log.d(TAG, "Raw response: " + response);
                        JSONArray chatRoomsArray = null;

                        // Try to parse as JSON - could be an array or object
                        String trimmedResponse = response.trim();
                        if (trimmedResponse.startsWith("[")) {
                            // Response is a JSON array
                            chatRoomsArray = new JSONArray(trimmedResponse);
                        } else if (trimmedResponse.startsWith("{")) {
                            // Response is a JSON object
                            JSONObject jsonObj = new JSONObject(trimmedResponse);
                            // Try common field names for chat rooms array
                            chatRoomsArray = jsonObj.optJSONArray("chatRooms");
                            if (chatRoomsArray == null) {
                                chatRoomsArray = jsonObj.optJSONArray("rooms");
                            }
                            if (chatRoomsArray == null) {
                                chatRoomsArray = jsonObj.optJSONArray("data");
                            }
                        }

                        if (chatRoomsArray == null || chatRoomsArray.length() == 0) {
                            Log.d(TAG, "No chat rooms found for user, creating new one");
                            // No chat rooms exist, we need to create one
                            createChatRoom(type);
                            return;
                        }

                        // Find the correct chat room based on type
                        JSONObject targetChatRoom = findChatRoomByType(chatRoomsArray, type);

                        if (targetChatRoom == null) {
                            Log.d(TAG, "No matching chat room found for type: " + type + ", creating new one");
                            createChatRoom(type);
                            return;
                        }

                        chatRoomId = String.valueOf(targetChatRoom.getLong("id"));
                        String chatRoomName = targetChatRoom.optString("chatRoomName", "Chat");

                        Log.d(TAG, "Found chat room - ID: " + chatRoomId + ", Name: " + chatRoomName);
                        // Only update the visible title if the activity wasn't started with an explicit title
                        if (initialChatTitle == null || initialChatTitle.isEmpty()) {
                            tvChatRoomTitle.setText(chatRoomName);
                        } else {
                            Log.d(TAG, "Preserving initial title: " + initialChatTitle + " (server name: " + chatRoomName + ")");
                        }

                        // Load messages and connect to WebSocket
                        loadMessagesFromBackend(chatRoomId);
                        connectWebSocket(chatRoomId);

                    } catch (JSONException e) {
                        Log.e(TAG, "Error parsing chat rooms", e);
                        Toast.makeText(ChatRoom.this, "Error loading chat room", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                },
                error -> {
                    Log.e(TAG, "Error fetching chat rooms", error);
                    // Try to create a new chat room on error
                    createChatRoom(type);
                }
        );

        requestQueue.add(request);
    }

    /**
     * Find the correct chat room from the array based on chat type
     * - roommates_only: Look for rooms with "Roommates Only" in name
     * - roommates_and_ra: Look for rooms with "Room" + apartment number (includes RA)
     */
    private JSONObject findChatRoomByType(JSONArray chatRoomsArray, String type) throws JSONException {
        for (int i = 0; i < chatRoomsArray.length(); i++) {
            JSONObject chatRoom = chatRoomsArray.getJSONObject(i);
            String chatRoomName = chatRoom.optString("chatRoomName", "").toLowerCase();

            if ("roommates_only".equals(type)) {
                // Look for "Roommates Only" chat room
                if (chatRoomName.contains("roommates only") || chatRoomName.contains("roommate only")) {
                    return chatRoom;
                }
            } else if ("roommates_and_ra".equals(type) || "roommates".equals(type)) {
                // Look for "Room X" or apartment chat with RA
                // This is typically named "Room {apartmentNumber}" and includes the RA
                if (chatRoomName.contains("room") && !chatRoomName.contains("roommates only")) {
                    return chatRoom;
                }
            }
        }

        // If no matching room found by name, return first one for backwards compatibility
        // (only if looking for roommates_and_ra which is the legacy "roommates" type)
        if (("roommates_and_ra".equals(type) || "roommates".equals(type)) && chatRoomsArray.length() > 0) {
            return chatRoomsArray.getJSONObject(0);
        }

        return null;
    }

    /**
     * Create a new chat room based on type
     */
    private void createChatRoom(String type) {
        Toast.makeText(this, "Creating new chat room...", Toast.LENGTH_SHORT).show();

        // Get apartment roommates and optionally RA
        fetchApartmentDataAndCreateRoom(type);
    }

    /**
     * Fetch apartment data (roommates and RA) and create a chat room
     */
    private void fetchApartmentDataAndCreateRoom(String type) {
        String apartmentNumber = tokenManager.getApartmentNumber();
        if (apartmentNumber == null || apartmentNumber.isEmpty()) {
            Toast.makeText(this, "No apartment assigned", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        String url = ApiConfig.BASE_URL + "/apartments/" + apartmentNumber + "/roommates";
        Log.d(TAG, "Fetching apartment roommates from: " + url);

        com.android.volley.toolbox.JsonArrayRequest request = new com.android.volley.toolbox.JsonArrayRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    try {
                        List<String> userEmails = new ArrayList<>();

                        // Add all roommates
                        for (int i = 0; i < response.length(); i++) {
                            JSONObject resident = response.getJSONObject(i);
                            String email = resident.getString("email");
                            userEmails.add(email);
                        }

                        if ("roommates_and_ra".equals(type) || "roommates".equals(type)) {
                            // Also fetch and add the RA
                            fetchRAAndCreateRoom(apartmentNumber, userEmails, type);
                        } else {
                            // roommates_only - create without RA
                            sendCreateRoomRequest(apartmentNumber, userEmails, type);
                        }

                    } catch (JSONException e) {
                        Log.e(TAG, "Error parsing roommates", e);
                        Toast.makeText(ChatRoom.this, "Error loading roommates", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                },
                error -> {
                    Log.e(TAG, "Error fetching roommates", error);
                    Toast.makeText(ChatRoom.this, "Failed to load roommates", Toast.LENGTH_SHORT).show();
                    finish();
                }
        );

        requestQueue.add(request);
    }

    /**
     * Fetch the RA for the apartment and add to the chat room
     */
    private void fetchRAAndCreateRoom(String apartmentNumber, List<String> userEmails, String type) {
        String url = ApiConfig.BASE_URL + "/apartments/" + apartmentNumber;
        Log.d(TAG, "Fetching apartment info for RA from: " + url);

        com.android.volley.toolbox.JsonObjectRequest request = new com.android.volley.toolbox.JsonObjectRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    try {
                        // Get RA email from apartment info
                        JSONObject raInfo = response.optJSONObject("ra");
                        if (raInfo != null) {
                            String raEmail = raInfo.optString("email", "");
                            if (!raEmail.isEmpty() && !userEmails.contains(raEmail)) {
                                userEmails.add(raEmail);
                                Log.d(TAG, "Added RA to chat room: " + raEmail);
                            }
                        }
                        sendCreateRoomRequest(apartmentNumber, userEmails, type);
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing apartment info", e);
                        // Create room without RA if we can't fetch RA info
                        sendCreateRoomRequest(apartmentNumber, userEmails, type);
                    }
                },
                error -> {
                    Log.e(TAG, "Error fetching apartment info", error);
                    // Create room without RA if we can't fetch apartment info
                    sendCreateRoomRequest(apartmentNumber, userEmails, type);
                }
        );

        requestQueue.add(request);
    }

    /**
     * Send the create room request to the backend
     */
    private void sendCreateRoomRequest(String apartmentNumber, List<String> userEmails, String type) {
        String url = ApiConfig.CHAT_CREATE_ROOM;
        Log.d(TAG, "Creating chat room at: " + url);

        try {
            JSONObject requestBody = new JSONObject();

            // Set chat room name based on type
            String roomName;
            if ("roommates_only".equals(type)) {
                roomName = "Roommates Only - Apt " + apartmentNumber;
            } else {
                roomName = "Room " + apartmentNumber;
            }
            requestBody.put("chatRoomName", roomName);

            JSONArray emailsArray = new JSONArray();
            for (String email : userEmails) {
                emailsArray.put(email);
            }
            requestBody.put("userEmails", emailsArray);

            Log.d(TAG, "Creating chat room '" + roomName + "' with " + emailsArray.length() + " users");

            com.android.volley.toolbox.JsonObjectRequest request = new com.android.volley.toolbox.JsonObjectRequest(
                    Request.Method.POST,
                    url,
                    requestBody,
                    response -> {
                        try {
                            chatRoomId = String.valueOf(response.getLong("id"));
                            Log.d(TAG, "Chat room created with ID: " + chatRoomId);

                            // Load messages and connect to WebSocket
                            loadMessagesFromBackend(chatRoomId);
                            connectWebSocket(chatRoomId);
                        } catch (JSONException e) {
                            Log.e(TAG, "Error parsing create room response", e);
                            Toast.makeText(ChatRoom.this, "Error creating chat room", Toast.LENGTH_SHORT).show();
                            finish();
                        }
                    },
                    error -> {
                        Log.e(TAG, "Error creating chat room", error);
                        Toast.makeText(ChatRoom.this, "Failed to create chat room", Toast.LENGTH_SHORT).show();
                        finish();
                    }
            );

            requestQueue.add(request);

        } catch (JSONException e) {
            Log.e(TAG, "Error building create room request", e);
            Toast.makeText(this, "Error preparing chat room", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    /**
     * Fetch the apartment's chat room for roommates from backend
     * @deprecated Use fetchChatRoomByType instead
     */
    private void fetchRoommateChat() {
        fetchChatRoomByType("roommates_and_ra");
    }

    /**
     * Connect to WebSocket for real-time messaging
     */
    private void connectWebSocket(String roomId) {
        // Prevent duplicate connections
        if (isConnecting || (webSocketManager != null && webSocketManager.isConnected())) {
            Log.d(TAG, "WebSocket already connecting or connected, skipping duplicate connection attempt");
            return;
        }

        if (currentUserEmail != null && roomId != null) {
            isConnecting = true; // Set flag to prevent duplicates
            String wsUrl = ApiConfig.getWebSocketUrl(roomId, currentUserEmail);
            Log.d(TAG, "=== Attempting WebSocket connection ===");
            Log.d(TAG, "WebSocket URL: " + wsUrl);
            Log.d(TAG, "Room ID: " + roomId);
            Log.d(TAG, "User Email: " + currentUserEmail);

            try {
                webSocketManager.connect(roomId, currentUserEmail);
                Log.d(TAG, "✅ WebSocket connect() called successfully");
            } catch (Exception e) {
                Log.e(TAG, "❌ Error initiating WebSocket connection", e);
                isConnecting = false; // Reset flag on error
            }
        } else {
            Log.e(TAG, "❌ Cannot connect WebSocket - missing data. Email: " + currentUserEmail + ", RoomID: " + roomId);
        }
    }

    /**
     * Load message history from backend
     * Backend returns messages with sender object containing user details
     */
    private void loadMessagesFromBackend(String roomId) {
        String url = ApiConfig.getMessagesUrl(roomId);
        Log.d(TAG, "=== Loading messages from backend ===");
        Log.d(TAG, "URL: " + url);

        // Use StringRequest to handle both array and object responses
        com.android.volley.toolbox.StringRequest request = new com.android.volley.toolbox.StringRequest(
                Request.Method.GET,
                url,
                response -> {
                    try {
                        Log.d(TAG, "Raw messages response: " + response);
                        JSONArray messagesArray = null;

                        // Try to parse as JSON - could be an array or object
                        String trimmedResponse = response.trim();
                        if (trimmedResponse.startsWith("[")) {
                            // Response is a JSON array
                            messagesArray = new JSONArray(trimmedResponse);
                        } else if (trimmedResponse.startsWith("{")) {
                            // Response is a JSON object
                            JSONObject jsonObj = new JSONObject(trimmedResponse);
                            // Try common field names for messages array
                            messagesArray = jsonObj.optJSONArray("messages");
                            if (messagesArray == null) {
                                messagesArray = jsonObj.optJSONArray("data");
                            }
                            if (messagesArray == null) {
                                messagesArray = jsonObj.optJSONArray("content");
                            }
                        }

                        if (messagesArray == null) {
                            Log.d(TAG, "No messages found in response");
                            return;
                        }

                        List<Message> loadedMessages = new ArrayList<>();

                        for (int i = 0; i < messagesArray.length(); i++) {
                            JSONObject msgJson = messagesArray.getJSONObject(i);

                            // Extract message ID
                            String messageId = String.valueOf(msgJson.optLong("id", i));
                            String content = msgJson.optString("content", "");
                            String rawTimestamp = msgJson.optString("timestamp", "");
                            boolean isRead = msgJson.optBoolean("read", false);
                            boolean isDelivered = msgJson.optBoolean("delivered", false);

                            // Parse and format timestamp from ISO format to readable time
                            String formattedTimestamp = parseTimestamp(rawTimestamp);

                            // Parse sender information from sender object
                            JSONObject senderObj = msgJson.optJSONObject("sender");
                            String senderName = "Unknown";
                            String senderEmail = "";
                            long userId = 0;

                            if (senderObj != null) {
                                senderName = senderObj.optString("name", "Unknown");
                                senderEmail = senderObj.optString("email", "");
                                userId = senderObj.optLong("id", 0);
                            } else {
                                // Fallback: try direct fields
                                senderEmail = msgJson.optString("userEmail", "");
                                senderName = msgJson.optString("senderName", "Unknown");
                            }

                            boolean isSentByMe = senderEmail.equals(currentUserEmail);

                            Message message = new Message(
                                    messageId,
                                    content,
                                    senderName,
                                    senderEmail,
                                    formattedTimestamp,
                                    isSentByMe
                            );

                            message.setUserId(userId);
                            message.setChatRoomId(msgJson.optLong("chatRoomId", 0));
                            message.setDelivered(isDelivered);
                            message.setRead(isRead);

                            loadedMessages.add(message);

                            // ========== IMPORTANT: Record message signature to prevent duplicates ==========
                            // When WebSocket messages arrive later, we check against these signatures
                            String messageSignature = generateMessageSignature(senderEmail, content);
                            recordMessageSignature(messageSignature);
                            Log.d(TAG, "Recorded message signature from history: " + messageSignature);
                        }

                        messageAdapter.setMessages(loadedMessages);
                        if (loadedMessages.size() > 0) {
                            rvMessages.scrollToPosition(loadedMessages.size() - 1);
                        }

                        Log.d(TAG, "✅ Loaded " + loadedMessages.size() + " messages from backend");

                    } catch (JSONException e) {
                        Log.e(TAG, "Error parsing messages", e);
                        Toast.makeText(ChatRoom.this, "Error loading messages", Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    Log.e(TAG, "Error loading messages", error);
                    Toast.makeText(ChatRoom.this, "Failed to load messages", Toast.LENGTH_SHORT).show();
                }
        );

        requestQueue.add(request);
    }

    /**
     * Check which messages are visible in the RecyclerView and mark unread ones as read
     */
    private void checkVisibleMessagesForRead(LinearLayoutManager layoutManager) {
        int firstVisiblePosition = layoutManager.findFirstVisibleItemPosition();
        int lastVisiblePosition = layoutManager.findLastVisibleItemPosition();

        if (firstVisiblePosition < 0 || lastVisiblePosition < 0) {
            return;
        }

        // Mark visible received messages as read
        for (int i = firstVisiblePosition; i <= lastVisiblePosition; i++) {
            if (i >= 0 && i < messages.size()) {
                Message message = messages.get(i);
                // Only mark unread messages from others as read
                if (!message.isSentByMe() && !message.isRead()) {
                    markMessageAsRead(message.getId());
                    message.setRead(true);
                }
            }
        }
    }

    /**
     * Send a message through WebSocket
     */
    private void sendMessage() {
        String messageContent = etMessage.getText().toString().trim();

        if (messageContent.isEmpty()) {
            Toast.makeText(this, "Please enter a message", Toast.LENGTH_SHORT).show();
            return;
        }

        // Clear input first for better UX
        etMessage.setText("");

        // Optimistically add message to UI
        Message newMessage = new Message(
                String.valueOf(System.currentTimeMillis()),
                messageContent,
                currentUserName,
                currentUserEmail,
                getCurrentTime(),
                true
        );

        messageAdapter.addMessage(newMessage);
        rvMessages.scrollToPosition(messageAdapter.getItemCount() - 1);

        // Track last optimistic message for de-duplication of echoed messages
        lastSentContent = messageContent == null ? null : messageContent.trim();
        lastSentTimeMs = System.currentTimeMillis();

        Log.d(TAG, "=== Sending Message ===");
        Log.d(TAG, "Content: " + messageContent);
        Log.d(TAG, "Tracking for echo detection: " + lastSentContent);
        Log.d(TAG, "Tracking timestamp: " + lastSentTimeMs);

        // Clear the optimistic tracking after 15 seconds to avoid blocking future identical messages
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            Log.d(TAG, "Clearing echo detection tracking (15s timeout)");
            lastSentContent = null;
            lastSentTimeMs = 0L;
        }, 15_000L);

        // ALWAYS send via HTTP to ensure backend receives it
        Log.d(TAG, "Sending message via HTTP (primary channel)");
        sendMessageViaHttp(chatRoomId, messageContent);

        // Also try WebSocket if connected for real-time delivery
        if (webSocketManager != null && webSocketManager.isConnected()) {
            Log.d(TAG, "Also sending via WebSocket (backup channel)");
            webSocketManager.sendMessage(messageContent, currentUserEmail, currentUserName);
        } else {
            Log.d(TAG, "WebSocket not connected, HTTP is primary send method");
        }
    }

    private String getCurrentTime() {
        SimpleDateFormat sdf = new SimpleDateFormat("h:mm a", Locale.getDefault());
        return sdf.format(new Date());
    }

    /**
     * Parse ISO 8601 timestamp to readable format
     * Input: "2025-11-06T22:29:41"
     * Output: "10:29 PM"
     */
    private String parseTimestamp(String rawTimestamp) {
        if (rawTimestamp == null || rawTimestamp.isEmpty()) {
            return "now";
        }

        try {
            // Handle both formats: with and without nanoseconds/milliseconds
            // "2025-11-06T22:29:41" or "2025-11-06T22:29:41.123456"
            String cleanTimestamp = rawTimestamp.split("\\.")[0]; // Remove nanoseconds/milliseconds if present

            // Parse the ISO timestamp - backend sends in local time (no Z suffix), not UTC
            SimpleDateFormat isoFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
            // Use device's default timezone for parsing since backend sends local time
            java.util.Date date = isoFormat.parse(cleanTimestamp);

            if (date != null) {
                // Convert to readable 12-hour format using device's local timezone
                SimpleDateFormat readableFormat = new SimpleDateFormat("h:mm a", Locale.getDefault());
                return readableFormat.format(date);
            }
            return "now";
        } catch (Exception e) {
            Log.e(TAG, "Error parsing timestamp: " + rawTimestamp, e);
            return "now";
        }
    }

    /**
     * Send message via HTTP with authentication
     */
    private void sendMessageViaHttp(String roomId, String content) {
        if (roomId == null || roomId.isEmpty()) {
            Log.e(TAG, "Cannot send message: no chat room ID");
            return;
        }

        String url = ApiConfig.getSendMessageUrl(roomId);
        Log.d(TAG, "=== Sending message via HTTP ===");
        Log.d(TAG, "URL: " + url);
        Log.d(TAG, "Content: " + content);
        Log.d(TAG, "User Email: " + currentUserEmail);

        try {
            JSONObject requestBody = new JSONObject();
            requestBody.put("content", content);
            requestBody.put("userEmail", currentUserEmail);

            Log.d(TAG, "HTTP Request body: " + requestBody.toString());

            // Use AuthenticatedJsonRequest to include JWT token
            AuthenticatedJsonRequest request = new AuthenticatedJsonRequest(
                    this,
                    Request.Method.POST,
                    url,
                    requestBody,
                    response -> {
                        Log.d(TAG, "=== HTTP Response received ===");
                        Log.d(TAG, "Response body: " + response.toString());

                        // Extract server-assigned message ID from response if available
                        try {
                            String serverMessageId = response.optString("id", "");
                            Log.d(TAG, "Server-assigned message ID: " + serverMessageId);
                        } catch (Exception e) {
                            Log.e(TAG, "Could not extract ID from response", e);
                        }

                        Log.d(TAG, "Message sent via HTTP successfully");
                        // Mark the last sent message as delivered
                        if (messages.size() > 0) {
                            Message lastMessage = messages.get(messages.size() - 1);
                            if (lastMessage.isSentByMe() && lastMessage.getContent().equals(content)) {
                                lastMessage.setDelivered(true);
                                messageAdapter.notifyItemChanged(messages.size() - 1);
                                Log.d(TAG, "Marked message as delivered: " + content);
                            }
                        }
                    },
                    error -> {
                        Log.e(TAG, "=== HTTP Error ===");
                        Log.e(TAG, "Failed to send message via HTTP", error);
                        if (error.networkResponse != null) {
                            Log.e(TAG, "HTTP Error Status: " + error.networkResponse.statusCode);
                            if (error.networkResponse.data != null) {
                                Log.e(TAG, "Error body: " + new String(error.networkResponse.data));
                            }
                        }
                    }
            );

            requestQueue.add(request);

        } catch (JSONException e) {
            Log.e(TAG, "Error creating message request", e);
        }
    }

    /**
     * Mark a message as read
     */
    private void markMessageAsRead(String messageId) {
        String url = ApiConfig.getMarkMessageAsReadUrl(messageId);
        Log.d(TAG, "Marking message as read: " + messageId);

        AuthenticatedJsonRequest request = new AuthenticatedJsonRequest(
                this,
                Request.Method.PUT,
                url,
                null,
                response -> {
                    Log.d(TAG, "Message marked as read");
                },
                error -> {
                    Log.e(TAG, "Failed to mark message as read", error);
                }
        );

        requestQueue.add(request);
    }

    /**
     * Generate a unique signature for a message based on sender + content
     * Used as fallback deduplication when server message IDs are not available
     */
    private String generateMessageSignature(String senderEmail, String content) {
        if (senderEmail == null) senderEmail = "";
        if (content == null) content = "";
        int contentHash = content.hashCode();
        return senderEmail + ":" + contentHash;
    }

    /**
     * Check if a message with this signature has already been received
     */
    private boolean isMessageDuplicate(String signature) {
        return receivedMessageSignatures.contains(signature);
    }

    /**
     * Record that we've received a message with this signature
     */
    private void recordMessageSignature(String signature) {
        receivedMessageSignatures.add(signature);
    }

    /**
     * Check if a message already exists in the adapter by ID
     */
    private boolean messageIdExists(String messageId) {
        if (messageId == null || messageId.isEmpty()) {
            return false;
        }
        for (Message msg : messages) {
            if (messageId.equals(msg.getId())) {
                return true;
            }
        }
        return false;
    }

    // ========== WebSocket Listener Methods ==========

    @Override
    public void onMessageReceived(Message message) {
        String senderId = message.getSenderId();
        String senderEmail = senderId != null ? senderId.trim() : "";
        String senderName = message.getSenderName() != null ? message.getSenderName().trim() : "";
        String content = message.getContent() != null ? message.getContent().trim() : "";
        String messageId = message.getId();

        // ========== COMPREHENSIVE LOGGING ==========
        Log.d(TAG, "=== onMessageReceived() called ===");
        Log.d(TAG, "Message ID (from WebSocket): " + messageId);
        Log.d(TAG, "Sender Email: " + senderEmail);
        Log.d(TAG, "Sender Name: " + senderName);
        Log.d(TAG, "Content: " + content);
        Log.d(TAG, "Current User Email: " + currentUserEmail);
        Log.d(TAG, "Current User Name: " + currentUserName);
        Log.d(TAG, "Total messages in adapter: " + messages.size());

        // ========== PRIMARY CHECK: Deduplicate by message ID ==========
        if (messageId != null && !messageId.isEmpty()) {
            if (messageIdExists(messageId)) {
                Log.d(TAG, "❌ DUPLICATE: Message with ID " + messageId + " already exists in list");
                return;
            }
        }

        // ========== SECONDARY CHECK: Echo detection by sender email ==========
        // If sender email matches current user's email -> ignore echo
        if (!senderEmail.isEmpty() && currentUserEmail != null && !currentUserEmail.isEmpty()
                && senderEmail.equalsIgnoreCase(currentUserEmail.trim())) {
            Log.d(TAG, "❌ ECHO: Message from same email as current user. Ignoring: " + content);
            return;
        }

        // ========== TERTIARY CHECK: Echo detection by sender name ==========
        // If sender name matches our name (fallback) -> ignore
        if (!senderName.isEmpty() && currentUserName != null && !currentUserName.isEmpty()
                && senderName.equalsIgnoreCase(currentUserName.trim())) {
            Log.d(TAG, "❌ ECHO: Message from same name as current user. Ignoring: " + content);
            return;
        }

        // ========== QUATERNARY CHECK: Content-based echo detection ==========
        // If content matches last optimistic send within time window -> treat as echo
        long now = System.currentTimeMillis();
        if (lastSentContent != null && !lastSentContent.isEmpty()
                && content.equals(lastSentContent)
                && (now - lastSentTimeMs) < 15_000L) {
            Log.d(TAG, "❌ ECHO: Message content matches last sent message within 15s window. Ignoring: " + content);
            return;
        }

        // ========== QUATERNARY CHECK: Signature-based deduplication ==========
        // Use sender email + content hash as fallback when message IDs are unreliable
        String messageSignature = generateMessageSignature(senderEmail, content);
        Log.d(TAG, "Message signature: " + messageSignature);

        if (isMessageDuplicate(messageSignature)) {
            Log.d(TAG, "❌ DUPLICATE: Message with signature " + messageSignature + " already received");
            return;
        }

        // ========== GENUINE MESSAGE: Accept and display ==========
        Log.d(TAG, "✅ ACCEPTED: Adding genuine incoming message from " + senderEmail);
        message.setSentByMe(false);

        // Record this message signature to prevent future duplicates
        recordMessageSignature(messageSignature);

        messageAdapter.addMessage(message);
        rvMessages.scrollToPosition(messageAdapter.getItemCount() - 1);

        Log.d(TAG, "Message added to adapter. Total messages: " + messages.size());
    }


    @Override
    public void onConnected() {
        runOnUiThread(() -> {
            isConnecting = false; // Reset flag on successful connection
            Log.d(TAG, "✅ Connected to chat WebSocket");
            Toast.makeText(this, "Connected to chat", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    public void onDisconnected() {
        runOnUiThread(() -> {
            isConnecting = false; // Reset flag on disconnection
            Log.d(TAG, "❌ Disconnected from chat WebSocket");
            Toast.makeText(this, "Disconnected from chat", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    public void onError(String error) {
        runOnUiThread(() -> {
            isConnecting = false; // Reset flag on error
            Log.e(TAG, "WebSocket error: " + error);
            // WebSocket is optional - HTTP fallback handles message sending
            Log.d(TAG, "WebSocket unavailable, messages will be sent via HTTP");
        });
    }

    // ========== Activity Lifecycle ==========

    @Override
    protected void onDestroy() {
        super.onDestroy();
        isConnecting = false; // Reset flag
        if (webSocketManager != null) {
            webSocketManager.disconnect();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Optionally disconnect when app goes to background
        // Uncomment if you want to save resources
        // if (webSocketManager != null) {
        //     webSocketManager.disconnect();
        // }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Reconnect if disconnected
        if (webSocketManager != null && !webSocketManager.isConnected() && chatRoomId != null) {
            connectWebSocket(chatRoomId);
        }
    }
}
