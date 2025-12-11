package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Activity for managing user profile.
 * Allows users to view and update their profile information, delete account, and logout.
 */
public class ProfileScreen extends AppCompatActivity {

    private TextView usernameTextView;
    private EditText nameEditText;
    private EditText passwordEditText;
    private Button updateButton;
    private Button deleteAccount;
    private Button logoutButton;
    private TextView role_tv;
    private String username;
    private TokenManager tokenManager;

    private static final String UPDATE_PROFILE_URL = "http://coms-3090-029.class.las.iastate.edu:8080/users";
    private static final String LOGOUT_URL = "http://coms-3090-029.class.las.iastate.edu:8080/logout";

    /**
     * Initializes the profile screen and sets up UI elements.
     *
     * @param savedInstanceState saved state bundle
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        tokenManager = new TokenManager(this);

        usernameTextView = findViewById(R.id.profile_username_tv);
        nameEditText = findViewById(R.id.profile_name_edt);
        passwordEditText = findViewById(R.id.profile_email_edt);
        updateButton = findViewById(R.id.profile_update_btn);
        deleteAccount = findViewById(R.id.profile_delete_btn);
        logoutButton = findViewById(R.id.profile_logout_btn);
        role_tv = findViewById(R.id.role_tv);

        role_tv.setText(String.format("Role: %s", tokenManager.getRole()));


        username = getIntent().getStringExtra("EMAIL");
        if (username != null) {
            usernameTextView.setText("Welcome, " + username + "!");
        }

        updateButton.setOnClickListener(v -> {
            String name = nameEditText.getText().toString().trim();
            String password = passwordEditText.getText().toString().trim();

            if (name.isEmpty() || password.isEmpty()) {
                Toast.makeText(ProfileScreen.this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            } else {
                updateProfile(name, password);
            }
        });

        deleteAccount.setOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View v){
                deleteProfile();
            }
        });

        logoutButton.setOnClickListener(v -> logout());
    }

    /**
     * Deletes the user's account from the backend and clears local session data.
     */
    private void deleteProfile(){
        RequestQueue queue = Volley.newRequestQueue(this);
        String url = UPDATE_PROFILE_URL + "/" + username;

        Log.d("ProfileScreen", "DELETE URL: " + url);

        StringRequest stringRequest = new StringRequest(
                Request.Method.DELETE,
                url,
                response -> {
                    Log.d("ProfileScreen", "Delete Response: " + response);
                    // Clear the token before redirecting
                    tokenManager.clearToken();
                    Toast.makeText(ProfileScreen.this, "Account Deleted Successfully", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(ProfileScreen.this, MainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                },
                error -> {
                    Log.e("ProfileScreen", "Delete Error: " + error.toString());
                    if (error.networkResponse != null) {
                        Log.e("ProfileScreen", "Status Code: " + error.networkResponse.statusCode);
                        if (error.networkResponse.data != null) {
                            String resp = new String(error.networkResponse.data, StandardCharsets.UTF_8);
                            Log.e("ProfileScreen", "Error Body: " + resp);
                        }
                    }
                    Toast.makeText(ProfileScreen.this, "Delete Failed: " + (error.getMessage() != null ? error.getMessage() : "Unknown error"), Toast.LENGTH_LONG).show();
                }
        );

        queue.add(stringRequest);
    }

    private void updateProfile(String name, String password) {
        RequestQueue queue = Volley.newRequestQueue(this);

        JSONObject jsonBody = new JSONObject();
        try {
            jsonBody.put("name", name);
            jsonBody.put("password", password);
        } catch (JSONException e) {
            e.printStackTrace();
            return;
        }

        String url = UPDATE_PROFILE_URL + "/" + username;

        Log.d("ProfileScreen", "PUT URL: " + url);
        Log.d("ProfileScreen", "PUT Body: " + jsonBody.toString());

        JsonObjectRequest jsonRequest = new JsonObjectRequest(
                Request.Method.PUT,
                url,
                jsonBody,
                response -> {
                    Log.d("ProfileScreen", "Update Response: " + response.toString());
                    Toast.makeText(ProfileScreen.this, "Profile Updated Successfully", Toast.LENGTH_SHORT).show();
                    finish();
                },
                error -> {
                    Log.e("ProfileScreen", "Update Error: " + error.toString());
                    if (error.networkResponse != null) {
                        Log.e("ProfileScreen", "Status Code: " + error.networkResponse.statusCode);
                        if (error.networkResponse.data != null) {
                            String resp = new String(error.networkResponse.data, StandardCharsets.UTF_8);
                            Log.e("ProfileScreen", "Error Body: " + resp);
                        }
                    }
                    Toast.makeText(ProfileScreen.this, "Update Failed: " + (error.getMessage() != null ? error.getMessage() : "Unknown error"), Toast.LENGTH_LONG).show();
                }
        );

        queue.add(jsonRequest);
    }

    private void logout() {
        // Simply clear the token locally
        tokenManager.clearToken();

        // Redirect to MainActivity and clear activity stack
        Intent intent = new Intent(ProfileScreen.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}