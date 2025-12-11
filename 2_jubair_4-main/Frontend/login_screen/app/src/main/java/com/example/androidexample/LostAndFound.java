package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.Volley;

import java.util.HashMap;
import java.util.Map;

/**
 * Activity for creating and editing Lost and Found posts
 */
public class LostAndFound extends AppCompatActivity {
    private static final String TAG = "LostAndFound";

    private TextView tvPageTitle;
    private RadioGroup rgStatus;
    private RadioButton rbLost, rbFound;
    private EditText etTitle, etDescription, etLocation;
    private Button btnSubmit, btnCancel;

    private RequestQueue requestQueue;
    private String currentUserEmail;
    private TokenManager tokenManager;
    private String mode; // "create" or "edit"
    private LostAndFoundPost existingPost;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lost_and_found);

        // Get current user email
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        tokenManager = new TokenManager(this);
        currentUserEmail = tokenManager.getEmail();

        Log.d(TAG, "onCreate - Current user email: " + currentUserEmail);

        // Initialize views
        tvPageTitle = findViewById(R.id.tvPageTitle);
        rgStatus = findViewById(R.id.rgStatus);
        rbLost = findViewById(R.id.rbLost);
        rbFound = findViewById(R.id.rbFound);
        etTitle = findViewById(R.id.etTitle);
        etDescription = findViewById(R.id.etDescription);
        etLocation = findViewById(R.id.etLocation);
        btnSubmit = findViewById(R.id.btnSubmit);
        btnCancel = findViewById(R.id.btnCancel);

        requestQueue = Volley.newRequestQueue(this);

        // Get mode and existing post if editing
        Intent intent = getIntent();
        mode = intent.getStringExtra("mode");

        Log.d(TAG, "Mode: " + mode);

        if ("edit".equals(mode)) {
            existingPost = (LostAndFoundPost) intent.getSerializableExtra("post");
            populateFields();
            tvPageTitle.setText("Edit Post");
            btnSubmit.setText("Update Post");
        } else {
            tvPageTitle.setText("Create Lost and Found Post");
            btnSubmit.setText("Create Post");
        }

        // Set up button listeners

        btnSubmit.setOnClickListener(v -> {
            Log.d(TAG, "Submit button clicked");
            if (validateInputs()) {
                if ("edit".equals(mode)) {
                    updatePost();
                } else {
                    createPost();
                }
            }
        });

        btnCancel.setOnClickListener(v -> finish());
    }

    private void populateFields() {
        if (existingPost != null) {
            if ("LOST".equals(existingPost.getStatus())) {
                rbLost.setChecked(true);
            } else {
                rbFound.setChecked(true);
            }
            etTitle.setText(existingPost.getTitle());
            etDescription.setText(existingPost.getDescription());
            etLocation.setText(existingPost.getLocation());
        }
    }

    private boolean validateInputs() {
        String title = etTitle.getText().toString().trim();
        String description = etDescription.getText().toString().trim();
        String location = etLocation.getText().toString().trim();

        Log.d(TAG, "Validating inputs - Title: '" + title + "', Description length: " + description.length() + ", Location: '" + location + "'");

        if (title.isEmpty()) {
            Toast.makeText(this, "Please enter a title", Toast.LENGTH_SHORT).show();
            etTitle.requestFocus();
            return false;
        }
        if (description.isEmpty()) {
            Toast.makeText(this, "Please enter a description", Toast.LENGTH_SHORT).show();
            etDescription.requestFocus();
            return false;
        }
        if (location.isEmpty()) {
            Toast.makeText(this, "Please enter a location", Toast.LENGTH_SHORT).show();
            etLocation.requestFocus();
            return false;
        }

        Log.d(TAG, "Validation passed");
        return true;
    }

    private void createPost() {
        String url = ApiConfig.LOST_AND_FOUND_CREATE;
        String status = rbLost.isChecked() ? "LOST" : "FOUND";
        String title = etTitle.getText().toString().trim();
        String description = etDescription.getText().toString().trim();
        String location = etLocation.getText().toString().trim();

        Log.d(TAG, "Creating post...");
        Log.d(TAG, "URL: " + url);
        Log.d(TAG, "User Email: " + currentUserEmail);
        Log.d(TAG, "Status: " + status);
        Log.d(TAG, "Title: " + title);
        Log.d(TAG, "Description: " + description);
        Log.d(TAG, "Location: " + location);

        VolleyMultipartRequest multipartRequest = new VolleyMultipartRequest(
                Request.Method.POST,
                url,
                response -> {
                    Log.d(TAG, "Post created successfully!");
                    Log.d(TAG, "Response code: " + response.statusCode);
                    Log.d(TAG, "Response data: " + new String(response.data));
                    Toast.makeText(this, "Post created successfully", Toast.LENGTH_SHORT).show();
                    finish();
                },
                error -> {
                    Log.e(TAG, "Error creating post", error);
                    if (error.networkResponse != null) {
                        Log.e(TAG, "Error response code: " + error.networkResponse.statusCode);
                        Log.e(TAG, "Error response: " + new String(error.networkResponse.data));
                    } else {
                        Log.e(TAG, "Network error: " + error.getMessage());
                    }
                    String errorMsg = "Failed to create post";
                    if (error.networkResponse != null) {
                        errorMsg += " (Code: " + error.networkResponse.statusCode + ")";
                    }
                    Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show();
                }
        ) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("userEmail", currentUserEmail);
                params.put("title", title);
                params.put("description", description);
                params.put("status", status);
                params.put("location", location);

                Log.d(TAG, "Request params: " + params.toString());
                return params;
            }
        };

        Log.d(TAG, "Adding request to queue...");
        requestQueue.add(multipartRequest);
    }

    private void updatePost() {
        if (existingPost == null) {
            Log.e(TAG, "Cannot update: existingPost is null");
            Toast.makeText(this, "Error: No post to update", Toast.LENGTH_SHORT).show();
            return;
        }

        String url = ApiConfig.getLostAndFoundUpdateUrl(existingPost.getId());
        String title = etTitle.getText().toString().trim();
        String description = etDescription.getText().toString().trim();
        String location = etLocation.getText().toString().trim();

        Log.d(TAG, "Updating post ID: " + existingPost.getId());
        Log.d(TAG, "URL: " + url);

        VolleyMultipartRequest multipartRequest = new VolleyMultipartRequest(
                Request.Method.PUT,
                url,
                response -> {
                    Log.d(TAG, "Post updated successfully");
                    Toast.makeText(this, "Post updated successfully", Toast.LENGTH_SHORT).show();
                    finish();
                },
                error -> {
                    Log.e(TAG, "Error updating post", error);
                    if (error.networkResponse != null) {
                        Log.e(TAG, "Error response: " + new String(error.networkResponse.data));
                    }
                    Toast.makeText(this, "Failed to update post", Toast.LENGTH_SHORT).show();
                }
        ) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("title", title);
                params.put("description", description);
                params.put("location", location);
                return params;
            }
        };

        requestQueue.add(multipartRequest);
    }
}

