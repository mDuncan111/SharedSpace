package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * ChatInterface Activity - Main chat selection screen
 *
 * Allows users to choose between chat types:
 * 1. Roommates Only Chat - Private chat with just roommates (no RA)
 * 2. Roommates + RA Chat - Chat with roommates and their Resident Advisor
 * 3. RA On Duty - Chat with the RA currently on duty
 *
 * Features:
 * - Simple card-based selection UI
 * - Color-coded chat types
 * - Easy navigation to chat rooms
 */
public class ChatInterface extends AppCompatActivity {

    private static final String TAG = "ChatInterface";

    private CardView cardRoommatesOnly, cardRoommatesAndRA, cardRAOnDuty;
    private TextView btnBack;
    private TokenManager tokenManager;
    private RequestQueue requestQueue;

    /**
     * Initializes the chat interface and sets up chat type selection cards.
     *
     * @param savedInstanceState saved state bundle
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat_interface);

        // Initialize TokenManager and RequestQueue
        tokenManager = new TokenManager(this);
        requestQueue = Volley.newRequestQueue(this);

        // Initialize views
        cardRoommatesOnly = findViewById(R.id.cardRoommatesOnly);
        cardRoommatesAndRA = findViewById(R.id.cardRoommatesAndRA);
        cardRAOnDuty = findViewById(R.id.cardRAOnDuty);
        btnBack = findViewById(R.id.btnBack);

        // Set click listeners
        cardRoommatesOnly.setOnClickListener(v -> openChatRoom("roommates_only", "Roommates Chat"));
        cardRoommatesAndRA.setOnClickListener(v -> openChatRoom("roommates_and_ra", "Roommates + RA Chat"));
        cardRAOnDuty.setOnClickListener(v -> openRAOnDutyChat());
        btnBack.setOnClickListener(v -> finish());
    }

    /**
     * Opens a chat room for the specified chat type.
     * Validates that the user has an apartment assigned before opening.
     *
     * @param chatType the type of chat ("roommates_only", "roommates_and_ra", etc.)
     * @param chatTitle the display title for the chat room
     */
    private void openChatRoom(String chatType, String chatTitle) {
        // Check if user has apartment assigned
        String apartmentId = tokenManager.getApartmentNumber();
        if (apartmentId == null || apartmentId.isEmpty()) {
            Toast.makeText(this, "No apartment assigned. Please contact your RA.", Toast.LENGTH_LONG).show();
            return;
        }

        // Open chat room
        Intent intent = new Intent(ChatInterface.this, ChatRoom.class);
        intent.putExtra("CHAT_TYPE", chatType);
        intent.putExtra("CHAT_TITLE", chatTitle);
        startActivity(intent);
    }

    /**
     * Opens the RA On-Duty chat room.
     * Fetches or creates the RA On-Duty chat room from the backend.
     */
    private void openRAOnDutyChat() {
        Toast.makeText(this, "Loading RA On-Duty chat...", Toast.LENGTH_SHORT).show();

        // Get current user email for 1-on-1 chat
        String currentUserEmail = tokenManager.getEmail();
        if (currentUserEmail == null || currentUserEmail.isEmpty()) {
            Toast.makeText(this, "User email not found", Toast.LENGTH_SHORT).show();
            return;
        }

        String url = ApiConfig.getRaOnDutyChatUrl();
        Log.d(TAG, "Fetching RA On-Duty chat room: " + url);

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    try {
                        // Extract the chat room ID from the response
                        long chatRoomId = response.getLong("id");
                        String chatRoomName = response.optString("chatRoomName", "RA On Duty");

                        Log.d(TAG, "RA On-Duty chat room ID: " + chatRoomId + ", Name: " + chatRoomName);

                        // Open the chat room
                        Intent intent = new Intent(ChatInterface.this, ChatRoom.class);
                        intent.putExtra("CHAT_TYPE", "ra_on_duty");
                        intent.putExtra("CHAT_TITLE", "RA On Duty Chat");
                        intent.putExtra("CHAT_ROOM_ID", String.valueOf(chatRoomId));
                        startActivity(intent);

                    } catch (JSONException e) {
                        Log.e(TAG, "Error parsing RA On-Duty chat response", e);
                        Toast.makeText(ChatInterface.this, "Error loading RA On-Duty chat", Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    Log.e(TAG, "Error fetching RA On-Duty chat", error);
                    if (error.networkResponse != null) {
                        Log.e(TAG, "HTTP Status: " + error.networkResponse.statusCode);
                    }
                    Toast.makeText(ChatInterface.this, "Failed to load RA On-Duty chat", Toast.LENGTH_SHORT).show();
                }
        );

        requestQueue.add(request);
    }
}

