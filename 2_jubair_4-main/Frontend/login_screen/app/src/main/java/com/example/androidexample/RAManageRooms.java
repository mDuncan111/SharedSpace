package com.example.androidexample;

import android.app.Dialog;
import android.os.Bundle;
import android.util.Log;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Room Management screen for RAs
 * Allows RAs to view, add, edit, and delete rooms they manage
 */
public class RAManageRooms extends AppCompatActivity {

    private static final String BASE_URL = "http://coms-3090-029.class.las.iastate.edu:8080";
    private static final String TAG = "RAManageRooms";

    private TextView tvTitle;
    private LinearLayout roomsContainer;
    private Button btnAddRoom, btnBack;
    private TokenManager tokenManager;
    private RequestQueue requestQueue;
    private List<String> roomsList;

    /**
     * Initializes the room management activity.
     *
     * @param savedInstanceState saved state bundle
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ra_manage_rooms);

        tokenManager = new TokenManager(this);
        requestQueue = Volley.newRequestQueue(this);
        roomsList = new ArrayList<>();

    /**
     * Initializes all UI view references.
     */
        initializeViews();
        setupButtons();
        fetchRooms();
    }
    /**
     * Sets up button click listeners.
     */

    private void initializeViews() {
        tvTitle = findViewById(R.id.tvRoomsTitle);
    /**
     * Fetches the list of rooms managed by the current RA from the backend API.
     */
        roomsContainer = findViewById(R.id.roomsContainer);
        btnAddRoom = findViewById(R.id.btnAddRoom);
        btnBack = findViewById(R.id.btnBack);
    }

    private void setupButtons() {
        btnBack.setOnClickListener(v -> finish());

        btnAddRoom.setOnClickListener(v -> showAddRoomDialog());
    }

    private void fetchRooms() {
        String raEmail = tokenManager.getEmail();
        if (raEmail == null || raEmail.isEmpty()) {
            Toast.makeText(this, "Error: RA email not found", Toast.LENGTH_SHORT).show();
            return;
        }

        String url = BASE_URL + "/apartments/ra/" + raEmail;
        Log.d(TAG, "Fetching rooms from: " + url);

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
                    Toast.makeText(this, "Error loading rooms", Toast.LENGTH_SHORT).show();
                }
        );

        requestQueue.add(request);
    }

    private void displayRooms() {
        roomsContainer.removeAllViews();

        if (roomsList.isEmpty()) {
            TextView emptyView = new TextView(this);
            emptyView.setText("No rooms assigned yet");
            emptyView.setTextColor(getResources().getColor(android.R.color.darker_gray));
            emptyView.setTextSize(16);
            emptyView.setPadding(0, 40, 0, 40);
            roomsContainer.addView(emptyView);
            return;
        }

        // Create rows with 2 buttons each
        LinearLayout currentRow = null;
        for (int i = 0; i < roomsList.size(); i++) {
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

            if (i % 2 == 0) {
                buttonParams.setMargins(0, 0, 12, 0);
            } else {
                buttonParams.setMargins(12, 0, 0, 0);
            }

            roomButton.setLayoutParams(buttonParams);
            currentRow.addView(roomButton);
        }
    }

    private Button createRoomButton(String roomNumber) {
        Button button = new Button(this);
        button.setText(roomNumber);
        button.setTextSize(20);
        button.setTextColor(getResources().getColor(android.R.color.white));
        button.setBackgroundResource(R.drawable.button_rounded_outline);
        button.setPadding(32, 32, 32, 32);

        button.setOnClickListener(v -> showRoomOptionsDialog(roomNumber));

        return button;
    }

    private void showRoomOptionsDialog(String roomNumber) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_room_options);

        TextView tvTitle = dialog.findViewById(R.id.tvRoomOptionsTitle);
        Button btnManageRoommates = dialog.findViewById(R.id.btnManageRoommates);
        Button btnEditRoomNumber = dialog.findViewById(R.id.btnEditRoomNumber);
        Button btnDeleteRoom = dialog.findViewById(R.id.btnDeleteRoom);
        Button btnCancel = dialog.findViewById(R.id.btnCancelRoomOptions);

        tvTitle.setText("Room " + roomNumber);

        btnManageRoommates.setOnClickListener(v -> {
            dialog.dismiss();
            openRoommateManagement(roomNumber);
        });

        btnEditRoomNumber.setOnClickListener(v -> {
            dialog.dismiss();
            showEditRoomDialog(roomNumber);
        });

        btnDeleteRoom.setOnClickListener(v -> {
            dialog.dismiss();
            showDeleteRoomConfirmation(roomNumber);
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        dialog.show();

        // Set dialog width to 90% of screen width
        if (dialog.getWindow() != null) {
            int width = (int)(getResources().getDisplayMetrics().widthPixels * 0.9);
            dialog.getWindow().setLayout(width, LinearLayout.LayoutParams.WRAP_CONTENT);
        }
    }

    private void openRoommateManagement(String roomNumber) {
        android.content.Intent intent = new android.content.Intent(this, RAManageRoommates.class);
        intent.putExtra("ROOM_NUMBER", roomNumber);
        startActivity(intent);
    }

    private void showAddRoomDialog() {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_add_room);

        EditText etRoomNumber = dialog.findViewById(R.id.etRoomNumber);
        Button btnCreate = dialog.findViewById(R.id.btnCreateRoom);
        Button btnCancel = dialog.findViewById(R.id.btnCancelRoom);

        btnCreate.setOnClickListener(v -> {
            String roomNumber = etRoomNumber.getText().toString().trim();
            if (roomNumber.isEmpty()) {
                Toast.makeText(this, "Please enter a room number", Toast.LENGTH_SHORT).show();
                return;
            }
            createRoom(roomNumber);
            dialog.dismiss();
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        dialog.show();

        // Set dialog width to 90% of screen width
        if (dialog.getWindow() != null) {
            int width = (int)(getResources().getDisplayMetrics().widthPixels * 0.9);
            dialog.getWindow().setLayout(width, LinearLayout.LayoutParams.WRAP_CONTENT);
        }
    }

    private void showEditRoomDialog(String oldRoomNumber) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_add_room);

        EditText etRoomNumber = dialog.findViewById(R.id.etRoomNumber);
        Button btnCreate = dialog.findViewById(R.id.btnCreateRoom);
        Button btnCancel = dialog.findViewById(R.id.btnCancelRoom);

        etRoomNumber.setText(oldRoomNumber);
        btnCreate.setText("Update");

        btnCreate.setOnClickListener(v -> {
            String newRoomNumber = etRoomNumber.getText().toString().trim();
            if (newRoomNumber.isEmpty()) {
                Toast.makeText(this, "Please enter a room number", Toast.LENGTH_SHORT).show();
                return;
            }
            updateRoom(oldRoomNumber, newRoomNumber);
            dialog.dismiss();
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        dialog.show();

        // Set dialog width to 90% of screen width
        if (dialog.getWindow() != null) {
            int width = (int)(getResources().getDisplayMetrics().widthPixels * 0.9);
            dialog.getWindow().setLayout(width, LinearLayout.LayoutParams.WRAP_CONTENT);
        }
    }

    private void createRoom(String roomNumber) {
        String url = BASE_URL + "/apartments";

        JSONObject jsonBody = new JSONObject();
        try {
            jsonBody.put("apartmentNumber", roomNumber);
        } catch (JSONException e) {
            Log.e(TAG, "Error creating JSON: " + e.getMessage());
            return;
        }

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.POST,
                url,
                jsonBody,
                response -> {
                    Log.d(TAG, "Room created: " + response.toString());

                    // Assign the RA to this new room
                    assignRAToRoom(roomNumber);
                },
                error -> {
                    Log.e(TAG, "Error creating room: " + error.toString());
                    Toast.makeText(this, "Error creating room", Toast.LENGTH_SHORT).show();
                }
        );

        requestQueue.add(request);
    }

    private void assignRAToRoom(String roomNumber) {
        String raEmail = tokenManager.getEmail();
        String url = BASE_URL + "/apartments/" + roomNumber + "/ra/" + raEmail;

        StringRequest request = new StringRequest(
                Request.Method.POST,
                url,
                response -> {
                    Log.d(TAG, "RA assigned to room: " + response);
                    Toast.makeText(this, "Room created successfully", Toast.LENGTH_SHORT).show();
                    fetchRooms();
                },
                error -> {
                    Log.e(TAG, "Error assigning RA: " + error.toString());
                    Toast.makeText(this, "Room created but error assigning RA", Toast.LENGTH_SHORT).show();
                    fetchRooms();
                }
        );

        requestQueue.add(request);
    }

    private void updateRoom(String oldRoomNumber, String newRoomNumber) {
        String url = BASE_URL + "/apartments/" + oldRoomNumber;

        JSONObject jsonBody = new JSONObject();
        try {
            jsonBody.put("apartmentNumber", newRoomNumber);
        } catch (JSONException e) {
            Log.e(TAG, "Error creating JSON: " + e.getMessage());
            return;
        }

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.PUT,
                url,
                jsonBody,
                response -> {
                    Log.d(TAG, "Room updated: " + response.toString());
                    Toast.makeText(this, "Room updated successfully", Toast.LENGTH_SHORT).show();
                    fetchRooms();
                },
                error -> {
                    Log.e(TAG, "Error updating room: " + error.toString());
                    Toast.makeText(this, "Error updating room", Toast.LENGTH_SHORT).show();
                }
        );

        requestQueue.add(request);
    }

    private void showDeleteRoomConfirmation(String roomNumber) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Room")
                .setMessage("Are you sure you want to delete room " + roomNumber + "?")
                .setPositiveButton("Delete", (dialog, which) -> deleteRoom(roomNumber))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteRoom(String roomNumber) {
        String url = BASE_URL + "/apartments/" + roomNumber;

        StringRequest request = new StringRequest(
                Request.Method.DELETE,
                url,
                response -> {
                    Log.d(TAG, "Room deleted: " + response);
                    Toast.makeText(this, "Room deleted successfully", Toast.LENGTH_SHORT).show();
                    fetchRooms();
                },
                error -> {
                    Log.e(TAG, "Error deleting room: " + error.toString());
                    Toast.makeText(this, "Error deleting room", Toast.LENGTH_SHORT).show();
                }
        );

        requestQueue.add(request);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh rooms when returning from roommate management
        fetchRooms();
    }
}

