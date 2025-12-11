package com.example.androidexample;

import android.os.Bundle;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.HashMap;
import java.util.Map;

/**
 * Activity for roommates to submit issues to the RA on duty.
 * Issues can be categorized and prioritized.
 */
public class SubmitIssueActivity extends AppCompatActivity {

    private static final String TAG = "SubmitIssue";

    private EditText etTitle;
    private EditText etDescription;
    private Spinner spinnerCategory;
    private Spinner spinnerPriority;
    private Button btnSubmit;
    private Button btnBack;

    private TokenManager tokenManager;
    private RequestQueue requestQueue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_submit_issue);

        tokenManager = new TokenManager(this);
        requestQueue = Volley.newRequestQueue(this);

        if (!tokenManager.isLoggedIn()) {
            Toast.makeText(this, "Please log in first", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initializeViews();
        setupSpinners();
        setupClickListeners();
    }

    private void initializeViews() {
        etTitle = findViewById(R.id.etIssueTitle);
        etDescription = findViewById(R.id.etIssueDescription);
        spinnerCategory = findViewById(R.id.spinnerIssueCategory);
        spinnerPriority = findViewById(R.id.spinnerIssuePriority);
        btnSubmit = findViewById(R.id.btnSubmitIssue);
        btnBack = findViewById(R.id.btnBackFromSubmitIssue);
    }

    private void setupSpinners() {
        String[] categories = {"Select Category", "Noise Complaint", "Roommate Conflict", "Safety Concern", "Policy Violation", "Other"};
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                this, R.layout.spinner_item, categories);
        categoryAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spinnerCategory.setAdapter(categoryAdapter);

        String[] priorities = {"Select Priority", "Low", "Medium", "High", "Urgent"};
        ArrayAdapter<String> priorityAdapter = new ArrayAdapter<>(
                this, R.layout.spinner_item, priorities);
        priorityAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spinnerPriority.setAdapter(priorityAdapter);
    }

    private void setupClickListeners() {
        btnSubmit.setOnClickListener(v -> submitIssue());
        btnBack.setOnClickListener(v -> finish());
    }

    private void submitIssue() {
        String title = etTitle.getText().toString().trim();
        String description = etDescription.getText().toString().trim();
        int categoryPosition = spinnerCategory.getSelectedItemPosition();
        int priorityPosition = spinnerPriority.getSelectedItemPosition();

        if (title.isEmpty()) {
            etTitle.setError("Title is required");
            return;
        }

        if (description.isEmpty()) {
            etDescription.setError("Description is required");
            return;
        }

        if (categoryPosition == 0) {
            Toast.makeText(this, "Please select a category", Toast.LENGTH_SHORT).show();
            return;
        }

        if (priorityPosition == 0) {
            Toast.makeText(this, "Please select a priority", Toast.LENGTH_SHORT).show();
            return;
        }

        String category = getCategoryValue(categoryPosition);
        String priority = getPriorityValue(priorityPosition);

        btnSubmit.setEnabled(false);
        btnSubmit.setText("Submitting...");

        createIssue(title, description, category, priority);
    }

    private String getCategoryValue(int position) {
        switch (position) {
            case 1: return "NOISE";
            case 2: return "ROOMMATE_CONFLICT";
            case 3: return "SAFETY";
            case 4: return "POLICY_VIOLATION";
            case 5: return "OTHER";
            default: return "OTHER";
        }
    }

    private String getPriorityValue(int position) {
        switch (position) {
            case 1: return "LOW";
            case 2: return "MEDIUM";
            case 3: return "HIGH";
            case 4: return "URGENT";
            default: return "LOW";
        }
    }

    private void createIssue(String title, String description, String category, String priority) {
        // First, get the apartment number from TokenManager
        String apartmentNumber = tokenManager.getApartment();
        if (apartmentNumber == null || apartmentNumber.isEmpty()) {
            Toast.makeText(this, "No apartment assigned. Cannot submit issue.", Toast.LENGTH_SHORT).show();
            btnSubmit.setEnabled(true);
            btnSubmit.setText("Submit Issue");
            return;
        }

        // Fetch apartment ID from the API using apartment number
        String apartmentApiUrl = "http://coms-3090-029.class.las.iastate.edu:8080/apartments/number/" + apartmentNumber;
        Log.d(TAG, "Fetching apartment ID from: " + apartmentApiUrl);

        JsonObjectRequest apartmentRequest = new JsonObjectRequest(
                Request.Method.GET,
                apartmentApiUrl,
                null,
                response -> {
                    try {
                        long apartmentId = response.getLong("id");
                        Log.d(TAG, "Apartment ID fetched: " + apartmentId);
                        submitIssueWithApartmentId(title, description, category, priority, apartmentId);
                    } catch (JSONException e) {
                        Log.e(TAG, "Error parsing apartment response", e);
                        Toast.makeText(SubmitIssueActivity.this, "Error getting apartment information", Toast.LENGTH_SHORT).show();
                        btnSubmit.setEnabled(true);
                        btnSubmit.setText("Submit Issue");
                    }
                },
                error -> {
                    Log.e(TAG, "Error fetching apartment ID", error);
                    String errorMessage = "Failed to get apartment information";
                    if (error.networkResponse != null) {
                        errorMessage += " (Error " + error.networkResponse.statusCode + ")";
                    }
                    Toast.makeText(SubmitIssueActivity.this, errorMessage, Toast.LENGTH_SHORT).show();
                    btnSubmit.setEnabled(true);
                    btnSubmit.setText("Submit Issue");
                }
        );

        requestQueue.add(apartmentRequest);
    }

    private void submitIssueWithApartmentId(String title, String description, String category, String priority, long apartmentId) {
        // Use the new Issue Report API endpoint
        String url = ApiConfig.getIssueReportsUrl();

        try {
            JSONObject jsonBody = new JSONObject();
            jsonBody.put("apartmentId", apartmentId);
            jsonBody.put("title", title);
            jsonBody.put("description", description);
            jsonBody.put("category", category);
            jsonBody.put("priority", priority);

            Log.d(TAG, "Submitting issue report: " + jsonBody);
            Log.d(TAG, "Request URL: " + url);
            Log.d(TAG, "Request body - title: " + title);
            Log.d(TAG, "Request body - description: " + description);
            Log.d(TAG, "Request body - category: " + category);
            Log.d(TAG, "Request body - priority: " + priority);
            Log.d(TAG, "Request body - apartmentId: " + apartmentId);

            JsonObjectRequest request = new JsonObjectRequest(
                    Request.Method.POST,
                    url,
                    jsonBody,
                    response -> {
                        Log.d(TAG, "Issue report submitted successfully: " + response.toString());
                        Toast.makeText(this, "Issue submitted successfully!", Toast.LENGTH_SHORT).show();
                        finish();
                    },
                    error -> {
                        Log.e(TAG, "Error submitting issue report", error);
                        String errorMessage = "Failed to submit issue";
                        if (error.networkResponse != null) {
                            errorMessage += " (Error " + error.networkResponse.statusCode + ")";
                            try {
                                String responseBody = new String(error.networkResponse.data, "UTF-8");
                                Log.e(TAG, "Response body: " + responseBody);
                                errorMessage += " - " + responseBody;
                            } catch (Exception e) {
                                Log.e(TAG, "Could not parse error response", e);
                            }
                        } else if (error.getMessage() != null) {
                            errorMessage += " - " + error.getMessage();
                        }
                        Log.e(TAG, "Full error: " + errorMessage);
                        Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show();
                        btnSubmit.setEnabled(true);
                        btnSubmit.setText("Submit Issue");
                    }
            ) {
                @Override
                public Map<String, String> getHeaders() {
                    Map<String, String> headers = new HashMap<>();
                    headers.put("Content-Type", "application/json");
                    String token = tokenManager.getToken();
                    if (token != null) {
                        headers.put("Authorization", "Bearer " + token);
                    }
                    Log.d(TAG, "Headers: Content-Type=application/json, Authorization=Bearer " + (token != null ? "***" : "null"));
                    return headers;
                }
            };
            Log.d(TAG, "Sending request to: " + url);

            requestQueue.add(request);

        } catch (JSONException e) {
            Log.e(TAG, "Error creating JSON body", e);
            Toast.makeText(this, "Error creating request", Toast.LENGTH_SHORT).show();
            btnSubmit.setEnabled(true);
            btnSubmit.setText("Submit Issue");
        }
    }
}

