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
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Roommate Management screen for RAs
 * Allows RAs to view, add, and remove roommates for a specific room
 */
public class RAManageRoommates extends AppCompatActivity {

    private static final String BASE_URL = "http://coms-3090-029.class.las.iastate.edu:8080";
    private static final String TAG = "RAManageRoommates";

    private TextView tvRoomNumber;
    private LinearLayout roommatesContainer;
    private Button btnAddRoommate, btnBack;
    private TokenManager tokenManager;
    private RequestQueue requestQueue;
    private String roomNumber;
    private List<Roommate> roommatesList;

    /**
     * Initializes the roommate management activity for a specific room.
     *
     * @param savedInstanceState saved state bundle
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ra_manage_roommates);

        tokenManager = new TokenManager(this);
        requestQueue = Volley.newRequestQueue(this);
        roommatesList = new ArrayList<>();

        // Get room number from intent
        roomNumber = getIntent().getStringExtra("ROOM_NUMBER");
        if (roomNumber == null || roomNumber.isEmpty()) {
            Toast.makeText(this, "Error: Room number not provided", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

    /**
     * Initializes all UI view references.
     */
        initializeViews();
        setupButtons();
        fetchRoommates();
    }

    private void initializeViews() {
    /**
     * Sets up button click listeners.
     */
        tvRoomNumber = findViewById(R.id.tvRoomNumber);
        roommatesContainer = findViewById(R.id.roommatesContainer);
        btnAddRoommate = findViewById(R.id.btnAddRoommate);
    /**
     * Fetches the list of roommates for the current room from the backend API.
     */
        btnBack = findViewById(R.id.btnBackRoommates);

        tvRoomNumber.setText("Room " + roomNumber);
    }

    private void setupButtons() {
        btnBack.setOnClickListener(v -> finish());

        btnAddRoommate.setOnClickListener(v -> showAddRoommateDialog());
    }

    private void fetchRoommates() {
        String url = BASE_URL + "/apartments/" + roomNumber + "/roommates";
        Log.d(TAG, "Fetching roommates from: " + url);

        JsonArrayRequest request = new JsonArrayRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    roommatesList.clear();
                    Log.d(TAG, "Response: " + response.toString());

                    try {
                        for (int i = 0; i < response.length(); i++) {
                            JSONObject roommateObj = response.getJSONObject(i);
                            String name = roommateObj.getString("name");
                            String email = roommateObj.getString("email");
                            roommatesList.add(new Roommate(name, email));
                        }
                        displayRoommates();
                    } catch (JSONException e) {
                        Log.e(TAG, "Error parsing roommates: " + e.getMessage());
                        Toast.makeText(this, "Error loading roommates", Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    Log.e(TAG, "Error fetching roommates: " + error.toString());
                    if (error.networkResponse != null && error.networkResponse.statusCode == 404) {
                        // Room exists but has no roommates
                        roommatesList.clear();
                        displayRoommates();
                    } else {
                        Toast.makeText(this, "Error loading roommates", Toast.LENGTH_SHORT).show();
                    }
                }
        );

        requestQueue.add(request);
    }

    private void displayRoommates() {
        roommatesContainer.removeAllViews();

        if (roommatesList.isEmpty()) {
            TextView emptyView = new TextView(this);
            emptyView.setText("No roommates assigned yet");
            emptyView.setTextColor(getResources().getColor(android.R.color.darker_gray));
            emptyView.setTextSize(16);
            emptyView.setPadding(0, 40, 0, 40);
            roommatesContainer.addView(emptyView);
            return;
        }

        // Create buttons for each roommate
        for (Roommate roommate : roommatesList) {
            Button roommateButton = createRoommateButton(roommate);

            LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            buttonParams.setMargins(0, 0, 0, 24);

            roommateButton.setLayoutParams(buttonParams);
            roommatesContainer.addView(roommateButton);
        }
    }

    private Button createRoommateButton(Roommate roommate) {
        Button button = new Button(this);
        button.setText(roommate.name);
        button.setTextSize(18);
        button.setTextColor(getResources().getColor(android.R.color.white));
        button.setBackgroundResource(R.drawable.button_rounded_black);
        button.setPadding(48, 48, 48, 48);

        button.setOnClickListener(v -> showRoommateOptionsDialog(roommate));

        return button;
    }

    private void showRoommateOptionsDialog(Roommate roommate) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_roommate_options);

        TextView tvName = dialog.findViewById(R.id.tvRoommateOptionsName);
        TextView tvEmail = dialog.findViewById(R.id.tvRoommateOptionsEmail);
        Button btnRemoveRoommate = dialog.findViewById(R.id.btnRemoveRoommate);
        Button btnCancel = dialog.findViewById(R.id.btnCancelRoommateOptions);

        tvName.setText(roommate.name);
        tvEmail.setText("Email: " + roommate.email);

        btnRemoveRoommate.setOnClickListener(v -> {
            dialog.dismiss();
            showRemoveRoommateConfirmation(roommate);
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        dialog.show();

        // Set dialog width to 90% of screen width
        if (dialog.getWindow() != null) {
            int width = (int)(getResources().getDisplayMetrics().widthPixels * 0.9);
            dialog.getWindow().setLayout(width, LinearLayout.LayoutParams.WRAP_CONTENT);
        }
    }

    private void showAddRoommateDialog() {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_add_roommate);

        EditText etRoommateEmail = dialog.findViewById(R.id.etRoommateEmail);
        Button btnAdd = dialog.findViewById(R.id.btnAddRoommateConfirm);
        Button btnCancel = dialog.findViewById(R.id.btnCancelRoommate);

        btnAdd.setOnClickListener(v -> {
            String email = etRoommateEmail.getText().toString().trim();
            if (email.isEmpty()) {
                Toast.makeText(this, "Please enter an email", Toast.LENGTH_SHORT).show();
                return;
            }
            addRoommate(email);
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

    private void addRoommate(String email) {
        String url = BASE_URL + "/apartments/" + roomNumber + "/roommates/" + email;

        StringRequest request = new StringRequest(
                Request.Method.POST,
                url,
                response -> {
                    Log.d(TAG, "Roommate added: " + response);
                    Toast.makeText(this, "Roommate added successfully", Toast.LENGTH_SHORT).show();
                    fetchRoommates();
                },
                error -> {
                    Log.e(TAG, "Error adding roommate: " + error.toString());
                    String errorMessage = "Error adding roommate";
                    if (error.networkResponse != null) {
                        if (error.networkResponse.statusCode == 404) {
                            errorMessage = "User not found with that email";
                        } else if (error.networkResponse.statusCode == 400) {
                            errorMessage = "Roommate already assigned to a room";
                        }
                    }
                    Toast.makeText(this, errorMessage, Toast.LENGTH_SHORT).show();
                }
        );

        requestQueue.add(request);
    }

    private void showRemoveRoommateConfirmation(Roommate roommate) {
        new AlertDialog.Builder(this)
                .setTitle("Remove Roommate")
                .setMessage("Are you sure you want to remove " + roommate.name + " from this room?")
                .setPositiveButton("Remove", (dialog, which) -> removeRoommate(roommate.email))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void removeRoommate(String email) {
        String url = BASE_URL + "/apartments/" + roomNumber + "/roommates/" + email;

        StringRequest request = new StringRequest(
                Request.Method.DELETE,
                url,
                response -> {
                    Log.d(TAG, "Roommate removed: " + response);
                    Toast.makeText(this, "Roommate removed successfully", Toast.LENGTH_SHORT).show();
                    fetchRoommates();
                },
                error -> {
                    Log.e(TAG, "Error removing roommate: " + error.toString());
                    Toast.makeText(this, "Error removing roommate", Toast.LENGTH_SHORT).show();
                }
        );

        requestQueue.add(request);
    }

    // Inner class to hold roommate data
    private static class Roommate {
        String name;
        String email;

        Roommate(String name, String email) {
            this.name = name;
            this.email = email;
        }
    }
}

