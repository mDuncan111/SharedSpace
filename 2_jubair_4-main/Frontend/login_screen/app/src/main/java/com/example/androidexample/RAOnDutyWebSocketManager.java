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
 * WebSocket Manager for handling real-time RA on-duty chat connections.
 * Manages WebSocket communication for the on-duty support chat channel.
 */
public class RAOnDutyWebSocketManager extends WebSocketListener {
    private static final String TAG = "RAOnDutyWebSocketManager";

    private WebSocket webSocket;
    private OkHttpClient client;
    private RAOnDutyMessageListener messageListener;
    private Handler mainHandler;
    private boolean isConnected = false;

    /**
     * Listener interface for on-duty chat message events.
     */
    public interface RAOnDutyMessageListener {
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
     * Constructs a RAOnDutyWebSocketManager.
     */
    public RAOnDutyWebSocketManager() {
        client = new OkHttpClient();
        mainHandler = new Handler(Looper.getMainLooper());
    }

    /**
     * Sets the listener for on-duty chat message events.
     *
     * @param listener the listener to set
     */
    public void setMessageListener(RAOnDutyMessageListener listener) {
        this.messageListener = listener;
    }

    /**
     * Connect to the on-duty chat WebSocket using standard chat room endpoint
     *
     * @param chatRoomId The chat room ID (ra-on-duty)
     * @param userEmail The user's email
     */
    public void connect(String chatRoomId, String userEmail) {
        String wsUrl = ApiConfig.getWebSocketUrl(chatRoomId, userEmail);
        Log.d(TAG, "Connecting to on-duty chat: " + wsUrl);

        Request request = new Request.Builder()
                .url(wsUrl)
                .build();

        webSocket = client.newWebSocket(request, this);
    }

    /**
     * Send a message through WebSocket
     *
     * @param content The message content to send
     * @param userEmail The sender's email
     * @param userName The sender's name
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
                Log.d(TAG, "Sent on-duty message: " + jsonString);
            } catch (JSONException e) {
                Log.e(TAG, "Error creating message JSON", e);
                notifyError("Failed to send message");
            }
        } else {
            Log.e(TAG, "WebSocket not connected");
            notifyError("Not connected to on-duty chat");
        }
    }

    /**
     * Send a message through WebSocket (plain text version)
     *
     * @param content The message content to send
     */
    public void sendMessage(String content) {
        sendMessage(content, "", "");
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

    /**
     * Check if currently connected
     *
     * @return true if connected, false otherwise
     */
    public boolean isConnected() {
        return isConnected;
    }

    @Override
    public void onOpen(WebSocket webSocket, Response response) {
        super.onOpen(webSocket, response);
        isConnected = true;
        Log.d(TAG, "On-Duty WebSocket Connected");

        mainHandler.post(() -> {
            if (messageListener != null) {
                messageListener.onConnected();
            }
        });
    }

    @Override
    public void onMessage(WebSocket webSocket, String text) {
        super.onMessage(webSocket, text);
        Log.d(TAG, "On-Duty WebSocket message received: " + text);

        try {
            JSONObject jsonMessage = new JSONObject(text);

            // Check message type
            String messageType = jsonMessage.optString("type", "message");

            switch (messageType) {
                case "connection":
                    // Connection confirmation
                    Log.d(TAG, "Connection confirmed: " + jsonMessage.optString("message", ""));
                    return;

                case "user_joined":
                    // User joined the on-duty chat
                    String joinedUser = jsonMessage.optString("userEmail", "");
                    Log.d(TAG, "User joined on-duty chat: " + joinedUser);
                    return;

                case "user_left":
                    // User left the on-duty chat
                    String leftUser = jsonMessage.optString("userEmail", "");
                    Log.d(TAG, "User left on-duty chat: " + leftUser);
                    return;

                case "typing":
                    // User is typing
                    Log.d(TAG, "User typing indicator received");
                    return;

                case "message":
                default:
                    // Regular message
                    String content = jsonMessage.optString("content", "");
                    String senderEmail = jsonMessage.optString("userEmail", jsonMessage.optString("senderId", ""));
                    String senderName = jsonMessage.optString("senderName", senderEmail);
                    String timestamp = jsonMessage.optString("timestamp", "");
                    String messageId = jsonMessage.optString("id", System.currentTimeMillis() + "");

                    Message message = new Message(
                            messageId,
                            content,
                            senderName,
                            senderEmail,
                            timestamp,
                            false
                    );

                    mainHandler.post(() -> {
                        if (messageListener != null) {
                            messageListener.onMessageReceived(message);
                        }
                    });
                    break;
            }
        } catch (JSONException e) {
            Log.e(TAG, "Error parsing on-duty message: " + e.getMessage());
        }
    }

    @Override
    public void onClosing(WebSocket webSocket, int code, String reason) {
        super.onClosing(webSocket, code, reason);
        Log.d(TAG, "On-Duty WebSocket Closing: " + reason);
    }

    @Override
    public void onClosed(WebSocket webSocket, int code, String reason) {
        super.onClosed(webSocket, code, reason);
        isConnected = false;
        Log.d(TAG, "On-Duty WebSocket Closed: " + reason);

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
        Log.e(TAG, "On-Duty WebSocket Failure: " + t.getMessage());

        notifyError("WebSocket connection failed: " + t.getMessage());
    }

    private void notifyError(String error) {
        mainHandler.post(() -> {
            if (messageListener != null) {
                messageListener.onError(error);
            }
        });
    }
}

