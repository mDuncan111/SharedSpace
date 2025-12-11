package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Activity for creating and editing Community Board posts.
 */
public class CommunityBoardCreate extends AppCompatActivity {
    private static final String TAG = "CommunityBoardCreate";

    private TextView tvPageTitle;
    private Spinner spinnerCategory;
    private EditText etTitle, etDescription, etImageUrl;
    private Button btnSubmit, btnCancel;

    private RequestQueue requestQueue;
    private String currentUserEmail;
    private TokenManager tokenManager;
    private String mode; // "create" or "edit"
    private CommunityBoardPost existingPost;

    private static final String[] CATEGORIES = {"HELP_NEEDED", "EVENT", "GENERAL"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_community_board_create);

        // Get current user email
        tokenManager = new TokenManager(this);
        currentUserEmail = tokenManager.getEmail();

        Log.d(TAG, "onCreate - Current user email: " + currentUserEmail);

        // Initialize views
        tvPageTitle = findViewById(R.id.tvPageTitle);
        spinnerCategory = findViewById(R.id.spinnerCategory);
        etTitle = findViewById(R.id.etTitle);
        etDescription = findViewById(R.id.etDescription);
        etImageUrl = findViewById(R.id.etImageUrl);
        btnSubmit = findViewById(R.id.btnSubmit);
        btnCancel = findViewById(R.id.btnCancel);

        // Set up category spinner
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                CATEGORIES
        );
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(categoryAdapter);

        requestQueue = Volley.newRequestQueue(this);

        // Get mode and existing post if editing
        Intent intent = getIntent();
        mode = intent.getStringExtra("mode");

        Log.d(TAG, "Mode: " + mode);

        if ("edit".equals(mode)) {
            existingPost = (CommunityBoardPost) intent.getSerializableExtra("post");
            populateFields();
            tvPageTitle.setText("Edit Post");
            btnSubmit.setText("Update Post");
        } else {
            tvPageTitle.setText("Create Community Post");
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
            // Set category spinner
            String category = existingPost.getCategory();
            for (int i = 0; i < CATEGORIES.length; i++) {
                if (CATEGORIES[i].equals(category)) {
                    spinnerCategory.setSelection(i);
                    break;
                }
            }

            etTitle.setText(existingPost.getTitle());
            etDescription.setText(existingPost.getDescription());
            if (existingPost.getImageUrl() != null) {
                etImageUrl.setText(existingPost.getImageUrl());
            }
        }
    }

    private boolean validateInputs() {
        String title = etTitle.getText().toString().trim();
        String description = etDescription.getText().toString().trim();

        Log.d(TAG, "Validating inputs - Title: '" + title + "', Description length: " + description.length());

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

        Log.d(TAG, "Validation passed");
        return true;
    }

    private void createPost() {
        String url = ApiConfig.COMMUNITY_BOARD_BASE;
        String category = CATEGORIES[spinnerCategory.getSelectedItemPosition()];
        String title = etTitle.getText().toString().trim();
        String description = etDescription.getText().toString().trim();
        String imageUrl = etImageUrl.getText().toString().trim();

        Log.d(TAG, "Creating post...");
        Log.d(TAG, "URL: " + url);
        Log.d(TAG, "User Email: " + currentUserEmail);
        Log.d(TAG, "Category: " + category);
        Log.d(TAG, "Title: " + title);

        JSONObject requestBody = new JSONObject();
        try {
            requestBody.put("userEmail", currentUserEmail);
            requestBody.put("category", category);
            requestBody.put("title", title);
            requestBody.put("description", description);
            if (!imageUrl.isEmpty()) {
                requestBody.put("imageUrl", imageUrl);
            }
        } catch (JSONException e) {
            Log.e(TAG, "Error creating request body", e);
            Toast.makeText(this, "Error creating request", Toast.LENGTH_SHORT).show();
            return;
        }

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.POST,
                url,
                requestBody,
                response -> {
                    Log.d(TAG, "Post created successfully!");
                    Log.d(TAG, "Response: " + response.toString());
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
        );

        Log.d(TAG, "Adding request to queue...");
        requestQueue.add(request);
    }

    private void updatePost() {
        if (existingPost == null) {
            Log.e(TAG, "Cannot update: existingPost is null");
            Toast.makeText(this, "Error: No post to update", Toast.LENGTH_SHORT).show();
            return;
        }

        String url = ApiConfig.getCommunityBoardByIdUrl(existingPost.getId());
        String category = CATEGORIES[spinnerCategory.getSelectedItemPosition()];
        String title = etTitle.getText().toString().trim();
        String description = etDescription.getText().toString().trim();
        String imageUrl = etImageUrl.getText().toString().trim();

        Log.d(TAG, "Updating post ID: " + existingPost.getId());
        Log.d(TAG, "URL: " + url);

        JSONObject requestBody = new JSONObject();
        try {
            requestBody.put("userEmail", currentUserEmail);
            requestBody.put("category", category);
            requestBody.put("title", title);
            requestBody.put("description", description);
            if (!imageUrl.isEmpty()) {
                requestBody.put("imageUrl", imageUrl);
            }
        } catch (JSONException e) {
            Log.e(TAG, "Error creating request body", e);
            Toast.makeText(this, "Error creating request", Toast.LENGTH_SHORT).show();
            return;
        }

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.PUT,
                url,
                requestBody,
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
        );

        requestQueue.add(request);
    }
}

