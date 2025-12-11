package com.example.androidexample;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONException;
import org.json.JSONObject;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

/**
 * WebSocket Manager for handling real-time chat connections
 */
public class ChatWebSocketManager extends WebSocketListener {
    private static final String TAG = "ChatWebSocketManager";

    private WebSocket webSocket;
    private OkHttpClient client;
    private ChatMessageListener messageListener;
    private Handler mainHandler;
    private boolean isConnected = false;

    /**
     * Listener interface for chat message events.
     */
    public interface ChatMessageListener {
        /**
         * Called when a new message is received from the WebSocket.
         *
         * @param message the received message
         */
        void onMessageReceived(Message message);

        /**
         * Called when the WebSocket connection is established.
         */
        void onConnected();

        /**
         * Called when the WebSocket connection is closed.
         */
        void onDisconnected();

        /**
         * Called when an error occurs.
         *
         * @param error the error message
         */
        void onError(String error);
    }

    /**
     * Constructs a ChatWebSocketManager.
     */
    public ChatWebSocketManager() {
        client = new OkHttpClient();
        mainHandler = new Handler(Looper.getMainLooper());
    }

    /**
     * Sets the listener for chat message events.
     *
     * @param listener the listener to set
     */
    public void setMessageListener(ChatMessageListener listener) {
        this.messageListener = listener;
    }

    /**
     * Connect to WebSocket
     * @param chatRoomNum The chat room number (e.g., apartment number)
     * @param userEmail The user's email
     */
    public void connect(String chatRoomNum, String userEmail) {
        String wsUrl = ApiConfig.getWebSocketUrl(chatRoomNum, userEmail);
        Log.d(TAG, "Connecting to: " + wsUrl);

        Request request = new Request.Builder()
                .url(wsUrl)
                .build();

        webSocket = client.newWebSocket(request, this);
    }

    /**
     * Send a message through WebSocket with optional metadata
     * @param content The message content to send
     * @param userEmail The sender's email (optional, for identifying sender)
     * @param userName The sender's name (optional)
     */
    public void sendMessage(String content, String userEmail, String userName) {
        if (webSocket != null && isConnected) {
            try {
                JSONObject messageJson = new JSONObject();
                messageJson.put("type", "message");
                messageJson.put("content", content);
                if (userEmail != null && !userEmail.isEmpty()) {
                    messageJson.put("userEmail", userEmail);
                }
                if (userName != null && !userName.isEmpty()) {
                    messageJson.put("senderName", userName);
                }

                String jsonString = messageJson.toString();
                webSocket.send(jsonString);
                Log.d(TAG, "Sent message: " + jsonString);
            } catch (JSONException e) {
                Log.e(TAG, "Error creating message JSON", e);
                notifyError("Failed to send message");
            }
        } else {
            Log.e(TAG, "WebSocket not connected");
            notifyError("Not connected to chat");
        }
    }

    /**
     * Send a message through WebSocket (plain text version)
     * @param content The message content to send
     */
    public void sendMessage(String content) {
        sendMessage(content, "", "");
    }

    /**
     * Send a typing indicator through WebSocket
     * Notifies other users that this user is currently typing
     */
    public void sendTypingIndicator() {
        if (webSocket != null && isConnected) {
            try {
                JSONObject typingJson = new JSONObject();
                typingJson.put("type", "typing");
                typingJson.put("content", "");

                String jsonString = typingJson.toString();
                webSocket.send(jsonString);
                Log.d(TAG, "Sent typing indicator");
            } catch (JSONException e) {
                Log.e(TAG, "Error creating typing indicator JSON", e);
            }
        }
    }

    /**
     * Disconnect from WebSocket
     */
    public void disconnect() {
        if (webSocket != null) {
            webSocket.close(1000, "Client closing");
            webSocket = null;
        }
        isConnected = false;
    }

    @Override
    public void onOpen(WebSocket webSocket, Response response) {
        super.onOpen(webSocket, response);
        isConnected = true;
        Log.d(TAG, "WebSocket Connected");

        mainHandler.post(() -> {
            if (messageListener != null) {
                messageListener.onConnected();
            }
        });
    }

    @Override
    public void onMessage(WebSocket webSocket, String text) {
        super.onMessage(webSocket, text);
        Log.d(TAG, "=== WebSocket onMessage() called ===");
        Log.d(TAG, "Raw WebSocket message: " + text);

        try {
            JSONObject jsonMessage = new JSONObject(text);

            // Check message type
            String messageType = jsonMessage.optString("type", "message");

            switch (messageType) {
                case "connection":
                    // Connection confirmation message
                    Log.d(TAG, "Connection confirmed: " + jsonMessage.optString("message", ""));
                    return;

                case "user_joined":
                    // User joined the chat room
                    String joinedUser = jsonMessage.optString("userEmail", "");
                    Log.d(TAG, "User joined: " + joinedUser);
                    // Optionally notify UI about user joining
                    return;

                case "user_left":
                    // User left the chat room
                    String leftUser = jsonMessage.optString("userEmail", "");
                    Log.d(TAG, "User left: " + leftUser);
                    // Optionally notify UI about user leaving
                    return;

                case "typing":
                    // Typing indicator
                    String typingUser = jsonMessage.optString("userEmail", "");
                    Log.d(TAG, "User typing: " + typingUser);
                    // TODO: Optionally show typing indicator in UI
                    return;

                case "join":
                case "leave":
                    // Legacy join/leave messages
                    Log.d(TAG, "User " + messageType + ": " + jsonMessage.optString("message", ""));
                    return;

                case "system":
                    Log.d(TAG, "System message: " + jsonMessage.optString("message", ""));
                    return;

                case "message":
                default:
                    // This is an actual chat message - parse and display it
                    break;
            }

            // Parse chat message
            String id = jsonMessage.optString("id", "");
            String content = jsonMessage.optString("content", "");

            Log.d(TAG, "=== Parsing chat message ===");
            Log.d(TAG, "Message ID from WebSocket: " + (id.isEmpty() ? "NOT PROVIDED (will use timestamp)" : id));
            Log.d(TAG, "Message content: " + content);

            // Skip if no content
            if (content.isEmpty()) {
                Log.d(TAG, "Skipping message with no content");
                return;
            }

            // If no ID provided, generate one from timestamp
            if (id.isEmpty()) {
                id = String.valueOf(System.currentTimeMillis());
                Log.d(TAG, "⚠️  No message ID in WebSocket response - generated client-side ID: " + id);
            }

            // Get sender info - try from sender object first, then userEmail
            String senderName = "";
            String senderEmail = "";

            JSONObject senderObj = jsonMessage.optJSONObject("sender");
            if (senderObj != null) {
                senderName = senderObj.optString("name", "");
                senderEmail = senderObj.optString("email", "");
                Log.d(TAG, "Sender info from 'sender' object - Name: " + senderName + ", Email: " + senderEmail);
            } else {
                // Fallback to direct userEmail field
                senderEmail = jsonMessage.optString("userEmail", "");
                senderName = senderEmail;
                Log.d(TAG, "Sender info from 'userEmail' field: " + senderEmail);
            }

            // If we still don't have a sender name, use email
            if (senderName.isEmpty()) {
                senderName = senderEmail;
                Log.d(TAG, "Using email as sender name: " + senderName);
            }

            String rawTimestamp = jsonMessage.optString("timestamp", "");
            String timestamp = parseTimestamp(rawTimestamp);

            Log.d(TAG, "Parsed message - ID: " + id + ", From: " + senderName + " (" + senderEmail + "), Time: " + timestamp);

            Message message = new Message(id, content, senderName, senderEmail, timestamp, false);

            mainHandler.post(() -> {
                if (messageListener != null) {
                    messageListener.onMessageReceived(message);
                }
            });

        } catch (JSONException e) {
            Log.e(TAG, "Error parsing message", e);
            notifyError("Error receiving message");
        }
    }

    @Override
    public void onClosing(WebSocket webSocket, int code, String reason) {
        super.onClosing(webSocket, code, reason);
        Log.d(TAG, "WebSocket Closing: " + reason);
        isConnected = false;
    }

    @Override
    public void onClosed(WebSocket webSocket, int code, String reason) {
        super.onClosed(webSocket, code, reason);
        Log.d(TAG, "WebSocket Closed: " + reason);
        isConnected = false;

        mainHandler.post(() -> {
            if (messageListener != null) {
                messageListener.onDisconnected();
            }
        });
    }

    @Override
    public void onFailure(WebSocket webSocket, Throwable t, Response response) {
        super.onFailure(webSocket, t, response);
        isConnected = false;

        String errorMsg = t.getMessage() != null ? t.getMessage() : "Connection failed";
        int statusCode = response != null ? response.code() : -1;

        Log.e(TAG, "WebSocket Error - Status: " + statusCode + ", Message: " + errorMsg, t);
        if (response != null) {
            Log.e(TAG, "WebSocket Error Response: " + response.message() + " - URL was: " + response.request().url());
        }

        // Don't show error toast - WebSocket is optional, HTTP fallback is used
        // Silently fail and let HTTP handle message sending
        Log.d(TAG, "WebSocket unavailable - using HTTP for messages");

        mainHandler.post(() -> {
            if (messageListener != null) {
                messageListener.onDisconnected();
            }
        });
    }

    private void notifyError(final String error) {
        mainHandler.post(() -> {
            if (messageListener != null) {
                messageListener.onError(error);
            }
        });
    }

    /**
     * Parse ISO 8601 timestamp to readable format
     * Input: "2025-11-06T01:20:44.732654892"
     * Output: "1:20 AM"
     */
    private String parseTimestamp(String rawTimestamp) {
        if (rawTimestamp == null || rawTimestamp.isEmpty()) {
            return "now";
        }

        try {
            // Remove nanoseconds and timezone info for parsing
            // "2025-11-06T01:20:44.732654892" -> "2025-11-06T01:20:44"
            String cleanTimestamp = rawTimestamp.split("\\.")[0]; // Remove nanoseconds

            // Parse the ISO timestamp - backend sends in local time (no Z suffix), not UTC
            java.text.SimpleDateFormat isoFormat = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US);
            // Use device's default timezone for parsing since backend sends local time
            java.util.Date date = isoFormat.parse(cleanTimestamp);

            if (date != null) {
                // Convert to readable 12-hour format using device's local timezone
                java.text.SimpleDateFormat readableFormat = new java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault());
                return readableFormat.format(date);
            }
            return "now";
        } catch (Exception e) {
            Log.e(TAG, "Error parsing timestamp: " + rawTimestamp, e);
            return "now";
        }
    }

    public boolean isConnected() {
        return isConnected;
    }
}

