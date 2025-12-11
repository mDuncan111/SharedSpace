package com.example.androidexample;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.*;

import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONObject;
import java.util.HashMap;
import java.util.Map;

/**
 * Activity for submitting maintenance requests.
 * Allows roommates to create maintenance requests with priority levels.
 */
public class MaintenanceReq extends AppCompatActivity {
    private Button btnBack, btnSubmitRequest, btnSeeRequests;
    private EditText etRequestName, etApartmentNumber, etNotes;
    private Spinner spinnerSeverity;
    private TokenManager tokenManager;

    /**
     * Initializes the maintenance request form and auto-fills apartment number.
     *
     * @param savedInstanceState saved state bundle
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_maintenance_req);

        tokenManager = new TokenManager(this);

        btnBack = findViewById(R.id.btnBack);
        btnSubmitRequest = findViewById(R.id.btnSubmitRequest);
        btnSeeRequests = findViewById(R.id.btnSeeRequests);
        etRequestName = findViewById(R.id.etRequestName);
        etApartmentNumber = findViewById(R.id.etApartmentNumber);
        etNotes = findViewById(R.id.etNotes);
        spinnerSeverity = findViewById(R.id.spinnerSeverity);

        // Auto-fill apartment number and make it read-only
        String userEmail = getIntent().getStringExtra("EMAIL");
        if (userEmail != null && !userEmail.isEmpty()) {
            tokenManager.fetchApartmentNumber(apartment -> {
                if (apartment != null && !apartment.isEmpty()) {
                    etApartmentNumber.setText(apartment);
                    etApartmentNumber.setEnabled(false);  // Make it read-only
                    etApartmentNumber.setFocusable(false);
                } else {
                    Toast.makeText(this, "Could not load apartment number", Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            Toast.makeText(this, "User email not found. Please log in again.", Toast.LENGTH_SHORT).show();
            finish();
        }

        // Set up the Spinner
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this,
                R.array.severity_options,
                R.layout.spinner_item  // Custom layout for spinner items
        );
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item);  // Use custom dropdown layout
        spinnerSeverity.setAdapter(adapter);

        // Optional: Set a listener to handle selection
        spinnerSeverity.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selectedSeverity = parent.getItemAtPosition(position).toString();
                // Do something with the selected severity
                Toast.makeText(MaintenanceReq.this, "Selected: " + selectedSeverity, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Optional: Handle case when nothing is selected
            }
        });

        // Button listeners
        btnBack.setOnClickListener(v -> finish());

        btnSubmitRequest.setOnClickListener(v -> {
            String requestName = etRequestName.getText().toString().trim();
            String apartmentNumber = etApartmentNumber.getText().toString().trim();
            String notes = etNotes.getText().toString().trim();
            String severity = spinnerSeverity.getSelectedItem().toString();
            String email = getIntent().getStringExtra("EMAIL");

            if (requestName.isEmpty()) {
                Toast.makeText(this, "Please enter a request name", Toast.LENGTH_SHORT).show();
                return;
            }

            if (email == null || email.isEmpty()) {
                Toast.makeText(this, "User email not found. Please log in again.", Toast.LENGTH_SHORT).show();
                return;
            }

            addMaintenanceRequest(requestName, notes, apartmentNumber, severity, email);
        });

        btnSeeRequests.setOnClickListener(v -> {
            Intent intent = new Intent(MaintenanceReq.this, MaintenanceListActivity.class);
            intent.putExtra("EMAIL", getIntent().getStringExtra("EMAIL"));
            startActivity(intent);
        });
    }

    private void addMaintenanceRequest(String name, String notes, String apartmentNumber, String severity, String userEmail) {
        RequestQueue queue = Volley.newRequestQueue(this);
        String url = "http://coms-3090-029.class.las.iastate.edu:8080/maintenance-requests";
        JSONObject jsonBody = new JSONObject();
        try {
            jsonBody.put("title", name);
            jsonBody.put("description", notes.isEmpty() ? "N/A" : notes);
            jsonBody.put("apartmentNumber", apartmentNumber);
            jsonBody.put("userEmail", userEmail);
            jsonBody.put("priority", severity);

            // Create a custom JsonObjectRequest that includes Authorization header
            JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.POST,
                url,
                jsonBody,
                response -> {
                    Toast.makeText(this, "Maintenance request submitted successfully", Toast.LENGTH_SHORT).show();
                    finish();
                },
                error -> {
                    String errorMsg = "Failed to submit maintenance request";
                    if (error.networkResponse != null) {
                        errorMsg += " (Error: " + error.networkResponse.statusCode + ")";
                    }
                    Toast.makeText(this, errorMsg, Toast.LENGTH_SHORT).show();
                    error.printStackTrace();
                }
            ) {
                @Override
                public Map<String, String> getHeaders() {
                    Map<String, String> headers = new HashMap<>();
                    String token = tokenManager.getToken();
                    if (token != null) {
                        headers.put("Authorization", "Bearer " + token);
                    }
                    headers.put("Content-Type", "application/json");
                    return headers;
                }
            };

            queue.add(request);
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error creating maintenance request", Toast.LENGTH_SHORT).show();
        }
    }
}