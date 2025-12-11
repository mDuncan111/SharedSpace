package com.example.androidexample;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * RA Chat Interface Activity - Shows all rooms managed by the RA
 * <p>
 * This screen displays a list of apartment/room buttons for all rooms
 * the RA manages. When clicking a room button, they can access the chat
 * for that specific room. Chat rooms are created on-demand when first accessed.
 * <p>
 * Features:
 * - Fetches rooms managed by the RA from backend
 * - Displays rooms in a grid layout (2 columns)
 * - Creates/fetches chat rooms for each apartment
 * - Loads room residents for the chat
 * - Clean, intuitive interface matching app design
 */
public class RAChatInterface extends AppCompatActivity {

    private static final String BASE_URL = ApiConfig.BASE_URL;
    private static final String TAG = "RAChatInterface";

    private TextView btnBack;
    private LinearLayout roomsContainer;
    private TextView tvInstruction;

    private TokenManager tokenManager;
    private RequestQueue requestQueue;
    private List<String> roomsList;

    /**
     * Initializes the RA chat interface and loads managed rooms.
     *
     * @param savedInstanceState saved state bundle
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ra_chat_interface);

        tokenManager = new TokenManager(this);
        requestQueue = Volley.newRequestQueue(this);
        roomsList = new ArrayList<>();

    /**
     * Initializes all UI view references.
     */
        initializeViews();
        setupButtons();
        fetchManagedRooms();
    /**
     * Sets up button click listeners.
     */
    }

    private void initializeViews() {
        btnBack = findViewById(R.id.btnBackFromRAChat);
        roomsContainer = findViewById(R.id.roomsContainer);
        tvInstruction = findViewById(R.id.tvInstruction);
    }

    private void setupButtons() {
        btnBack.setOnClickListener(v -> finish());
    }

    /**
     * Fetch all rooms managed by this RA from the backend
     */
    private void fetchManagedRooms() {
        String raEmail = tokenManager.getEmail();
        if (raEmail == null || raEmail.isEmpty()) {
            Toast.makeText(this, "Error: RA email not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        String url = BASE_URL + "/apartments/ra/" + raEmail;
        Log.d(TAG, "Fetching managed rooms from: " + url);

        JsonArrayRequest request = new JsonArrayRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    roomsList.clear();
                    Log.d(TAG, "Response: " + response.toString());

                    try {
                        for (int i = 0; i < response.length(); i++) {
                            JSONObject apartment = response.getJSONObject(i);
                            String apartmentNumber = apartment.getString("apartmentNumber");
                            roomsList.add(apartmentNumber);
                        }
                        displayRooms();
                    } catch (JSONException e) {
                        Log.e(TAG, "Error parsing rooms: " + e.getMessage());
                        Toast.makeText(this, "Error loading rooms", Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    Log.e(TAG, "Error fetching rooms: " + error.toString());
                    Toast.makeText(this, "Failed to load rooms. Please try again.", Toast.LENGTH_SHORT).show();
                }
        );

        requestQueue.add(request);
    }

    /**
     * Display rooms in a grid layout (2 columns)
     */
    private void displayRooms() {
        roomsContainer.removeAllViews();

        if (roomsList.isEmpty()) {
            TextView emptyView = new TextView(this);
            emptyView.setText(R.string.no_rooms_assigned);
            emptyView.setTextColor(ContextCompat.getColor(this, android.R.color.darker_gray));
            emptyView.setTextSize(16);
            emptyView.setPadding(0, 40, 0, 40);
            emptyView.setGravity(android.view.Gravity.CENTER);
            roomsContainer.addView(emptyView);
            return;
        }

        // Update instruction text
        tvInstruction.setText(R.string.select_room_instruction);

        // Create rows with 2 buttons each
        LinearLayout currentRow = null;
        for (int i = 0; i < roomsList.size(); i++) {
            // Create a new row for every 2 buttons
            if (i % 2 == 0) {
                currentRow = new LinearLayout(this);
                currentRow.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
                rowParams.setMargins(0, 0, 0, 24);
                currentRow.setLayoutParams(rowParams);
                roomsContainer.addView(currentRow);
            }

            String roomNumber = roomsList.get(i);
            Button roomButton = createRoomButton(roomNumber);

            LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1.0f
            );

            // Add margins between buttons
            if (i % 2 == 0) {
                buttonParams.setMargins(0, 0, 12, 0);
            } else {
                buttonParams.setMargins(12, 0, 0, 0);
            }

            roomButton.setLayoutParams(buttonParams);
            currentRow.addView(roomButton);
        }
    }

    /**
     * Create a styled button for a room
     */
    private Button createRoomButton(String roomNumber) {
        Button button = new Button(this);
        button.setText(getString(R.string.room_number_format, roomNumber));
        button.setTextSize(18);
        button.setTextColor(ContextCompat.getColor(this, android.R.color.white));
        button.setBackgroundResource(R.drawable.button_rounded_cyan);
        button.setPadding(32, 32, 32, 32);

        // Set minimum height for better appearance
        button.setMinHeight(120);

        // Set click listener to open chat for this room
        button.setOnClickListener(v -> openRoomChat(roomNumber));

        return button;
    }

    /**
     * Open chat room for the selected apartment
     * This fetches the chat room or creates one if it doesn't exist
     */
    private void openRoomChat(String roomNumber) {
        Toast.makeText(this, getString(R.string.loading_chat, roomNumber), Toast.LENGTH_SHORT).show();

        // Step 1: Get all residents in this apartment
        fetchApartmentResidents(roomNumber);
    }

    /**
     * Fetch all residents in a given apartment
     */
    private void fetchApartmentResidents(String apartmentNumber) {
        String url = BASE_URL + "/apartments/" + apartmentNumber + "/roommates";
        Log.d(TAG, "Fetching residents for apartment " + apartmentNumber + " from: " + url);

        JsonArrayRequest request = new JsonArrayRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    try {
                        List<String> residentEmails = new ArrayList<>();
                        for (int i = 0; i < response.length(); i++) {
                            JSONObject resident = response.getJSONObject(i);
                            String email = resident.getString("email");
                            residentEmails.add(email);
                        }

                        Log.d(TAG, "Found " + residentEmails.size() + " residents");

                        // Step 2: Fetch user's existing chat rooms to see if one already exists
                        fetchUserChatRooms(apartmentNumber, residentEmails);
                    } catch (JSONException e) {
                        Log.e(TAG, "Error parsing residents: " + e.getMessage());
                        Toast.makeText(RAChatInterface.this, "Error loading residents", Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    Log.e(TAG, "Error fetching residents: " + error.toString());
                    Toast.makeText(RAChatInterface.this, "Failed to load residents", Toast.LENGTH_SHORT).show();
                }
        );

        requestQueue.add(request);
    }

    /**
     * Fetch all chat rooms the user is part of
     * Check if there's already a chat room for this apartment
     */
    private void fetchUserChatRooms(String apartmentNumber, List<String> residentEmails) {
        String raEmail = tokenManager.getEmail();
        if (raEmail == null || raEmail.isEmpty()) {
            Log.e(TAG, "Cannot fetch user chat rooms - RA email not found");
            return;
        }

        String url = BASE_URL + "/chat/user/" + raEmail;
        Log.d(TAG, "Fetching user chat rooms from: " + url);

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
                            chatRoomsArray = jsonObj.optJSONArray("chatRooms");
                            if (chatRoomsArray == null) {
                                chatRoomsArray = jsonObj.optJSONArray("rooms");
                            }
                            if (chatRoomsArray == null) {
                                chatRoomsArray = jsonObj.optJSONArray("data");
                            }
                        }

                        if (chatRoomsArray == null || chatRoomsArray.length() == 0) {
                            Log.d(TAG, "No existing chat rooms found, creating new one");
                            createNewChatRoom(apartmentNumber, residentEmails);
                            return;
                        }

                        // Look for an existing chat room for this apartment with matching participants
                        String existingChatRoomId = findExistingChatRoom(chatRoomsArray, apartmentNumber, residentEmails);

                        if (existingChatRoomId != null) {
                            Log.d(TAG, "Found existing chat room: " + existingChatRoomId);
                            openChatRoomActivity(existingChatRoomId, "Room " + apartmentNumber);
                        } else {
                            Log.d(TAG, "No matching chat room found, creating new one");
                            createNewChatRoom(apartmentNumber, residentEmails);
                        }
                    } catch (JSONException e) {
                        Log.e(TAG, "Error parsing user chat rooms: " + e.getMessage());
                        Toast.makeText(RAChatInterface.this, "Error loading chat rooms", Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    Log.e(TAG, "Error fetching user chat rooms: " + error.toString());
                    // If error, try to create new chat room
                    createNewChatRoom(apartmentNumber, residentEmails);
                }
        );

        requestQueue.add(request);
    }

    /**
     * Find an existing chat room for the apartment with the same participants
     * Returns the chat room ID if found, null otherwise
     */
    private String findExistingChatRoom(JSONArray chatRoomsArray, String apartmentNumber, List<String> residentEmails) throws JSONException {
        // Create a set of resident emails for comparison
        java.util.Set<String> targetEmails = new java.util.HashSet<>(residentEmails);
        String raEmail = tokenManager.getEmail();
        if (raEmail != null && !raEmail.isEmpty()) {
            targetEmails.add(raEmail);
        }

        for (int i = 0; i < chatRoomsArray.length(); i++) {
            JSONObject chatRoom = chatRoomsArray.getJSONObject(i);
            String chatRoomName = chatRoom.optString("chatRoomName", "");

            // Check if this chat room is for the correct apartment
            // Match by name containing "Room" and apartment number
            if (chatRoomName.contains("Room") && chatRoomName.contains(apartmentNumber)) {
                JSONArray participants = chatRoom.optJSONArray("participants");

                if (participants != null) {
                    // Get all participant emails in this chat room
                    java.util.Set<String> chatRoomEmails = new java.util.HashSet<>();
                    for (int j = 0; j < participants.length(); j++) {
                        JSONObject participant = participants.getJSONObject(j);
                        String email = participant.optString("email", "");
                        if (!email.isEmpty()) {
                            chatRoomEmails.add(email);
                        }
                    }

                    // Check if this chat room has all the residents (may have more)
                    if (chatRoomEmails.containsAll(targetEmails)) {
                        Log.d(TAG, "Found matching chat room with ID: " + chatRoom.getLong("id"));
                        return String.valueOf(chatRoom.getLong("id"));
                    }
                }
            }
        }

        return null;
    }

    /**
     * Create a new chat room with all apartment residents
     */
    private void createNewChatRoom(String apartmentNumber, List<String> residentEmails) {
        String url = ApiConfig.CHAT_CREATE_ROOM;
        Log.d(TAG, "Creating new chat room at: " + url);

        try {
            JSONObject requestBody = new JSONObject();
            requestBody.put("chatRoomName", "Room " + apartmentNumber);

            JSONArray emailsArray = new JSONArray();

            // Add all resident emails
            for (String email : residentEmails) {
                emailsArray.put(email);
            }

            // Add the RA's email so they can participate in the chat
            String raEmail = tokenManager.getEmail();
            if (raEmail != null && !raEmail.isEmpty()) {
                emailsArray.put(raEmail);
                Log.d(TAG, "Added RA email to chat room: " + raEmail);
            }

            requestBody.put("userEmails", emailsArray);

            Log.d(TAG, "Creating chat room with " + emailsArray.length() + " users");

            JsonObjectRequest request = new JsonObjectRequest(
                    Request.Method.POST,
                    url,
                    requestBody,
                    response -> {
                        try {
                            String chatRoomId = String.valueOf(response.getLong("id"));
                            Log.d(TAG, "Chat room created successfully with ID: " + chatRoomId);
                            openChatRoomActivity(chatRoomId, "Room " + apartmentNumber);
                        } catch (JSONException e) {
                            Log.e(TAG, "Error parsing chat room response: " + e.getMessage());
                            Toast.makeText(RAChatInterface.this, "Error creating chat room", Toast.LENGTH_SHORT).show();
                        }
                    },
                    error -> {
                        Log.e(TAG, "Error creating chat room: " + error.toString());
                        if (error.networkResponse != null) {
                            Log.e(TAG, "HTTP Status: " + error.networkResponse.statusCode);
                        }
                        Toast.makeText(RAChatInterface.this, "Failed to create chat room", Toast.LENGTH_SHORT).show();
                    }
            );

            requestQueue.add(request);
        } catch (JSONException e) {
            Log.e(TAG, "Error building chat room creation request: " + e.getMessage());
            Toast.makeText(this, "Error preparing chat room", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Open the ChatRoom activity with the given room ID and title
     */
    private void openChatRoomActivity(String chatRoomId, String roomTitle) {
        Intent intent = new Intent(RAChatInterface.this, ChatRoom.class);
        intent.putExtra("CHAT_TYPE", "ra_room");
        intent.putExtra("CHAT_TITLE", roomTitle);
        intent.putExtra("CHAT_ROOM_ID", chatRoomId);
        startActivity(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh the rooms list when returning to this screen
        fetchManagedRooms();
    }
}

