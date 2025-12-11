package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;

/**
 * Activity for role selection during user registration.
 * Allows users to choose between ROOMMATE, RESIDENT_ASSISTANT, or RESIDENT_MANAGER roles.
 */
public class WhoAreYouActivity extends AppCompatActivity {

    private EditText nameEditText;
    private Button studentBtn;
    private Button raBtn;
    private Button managerBtn;
    private Button registerBtn;
    private String selectedRole = null;
    private String email = null;
    private String password = null;
    private static final String TAG = "WhoAreYouActivity";
    private static final String SIGNUP_URL = "http://coms-3090-029.class.las.iastate.edu:8080/signup";

    /**
     * Initializes the role selection activity and sets up role button listeners.
     *
     * @param savedInstanceState saved state bundle
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            setContentView(R.layout.activity_who_are_you);

            // Retrieve email and password from intent extras
            email = getIntent().getStringExtra("email");
            password = getIntent().getStringExtra("password");

            Log.d(TAG, "Email: " + email + ", Password: " + (password != null ? "***" : "null"));

            nameEditText = findViewById(R.id.name_edt);
            studentBtn = findViewById(R.id.role_student);
            raBtn = findViewById(R.id.role_ra);
            managerBtn = findViewById(R.id.role_manager);
            registerBtn = findViewById(R.id.register_btn);

            if (nameEditText == null || studentBtn == null || raBtn == null || managerBtn == null || registerBtn == null) {
                Log.e(TAG, "One or more views not found in layout");
                finish();
                return;
            }

            // start disabled
            registerBtn.setEnabled(false);
            registerBtn.setAlpha(0.6f);

            View.OnClickListener roleClick = v -> {
                int id = v.getId();
                // radio behavior
                if (id == R.id.role_student) {
                    selectedRole = "ROOMMATE";
                    studentBtn.setBackgroundColor(0xFF00E5FF);
                    studentBtn.setTextColor(0xFF000000);

                    raBtn.setBackgroundColor(0x00000000);
                    raBtn.setTextColor(0xFFFFFFFF);

                    managerBtn.setBackgroundColor(0x00000000);
                    managerBtn.setTextColor(0xFFFFFFFF);
                } else if (id == R.id.role_ra) {
                    selectedRole = "RESIDENT_ASSISTANT";
                    raBtn.setBackgroundColor(0xFF00E5FF);
                    raBtn.setTextColor(0xFF000000);

                    studentBtn.setBackgroundColor(0x00000000);
                    studentBtn.setTextColor(0xFFFFFFFF);

                    managerBtn.setBackgroundColor(0x00000000);
                    managerBtn.setTextColor(0xFFFFFFFF);
                } else if (id == R.id.role_manager) {
                    selectedRole = "RESIDENT_MANAGER";
                    managerBtn.setBackgroundColor(0xFF00E5FF);
                    managerBtn.setTextColor(0xFF000000);

                    studentBtn.setBackgroundColor(0x00000000);
                    studentBtn.setTextColor(0xFFFFFFFF);

                    raBtn.setBackgroundColor(0x00000000);
                    raBtn.setTextColor(0xFFFFFFFF);
                }
                checkEnableRegister();
            };

            studentBtn.setOnClickListener(roleClick);
            raBtn.setOnClickListener(roleClick);
            managerBtn.setOnClickListener(roleClick);

            nameEditText.addTextChangedListener(new android.text.TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) { checkEnableRegister(); }

                @Override
                public void afterTextChanged(android.text.Editable s) { }
            });

            registerBtn.setOnClickListener(v -> {
                // Call the signup API with email, password, name, and role
                String name = nameEditText.getText().toString();
                if (name.isEmpty() || selectedRole == null || email == null || password == null) {
                    Toast.makeText(WhoAreYouActivity.this, "Missing required information", Toast.LENGTH_SHORT).show();
                    return;
                }
                completeSignup(email, password, name, selectedRole);
            });

            // Back navigation
            try {
                View backBtn = findViewById(R.id.who_back_btn);
                if (backBtn != null) {
                    backBtn.setOnClickListener(v -> finish());
                }
            } catch (Exception e) {
                Log.e(TAG, "Back button not found: " + e.getMessage());
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in onCreate: " + e.getMessage(), e);
            finish();
        }
    /**
     * Completes the signup process by sending user data to the backend API.
     * On success, saves the JWT token and navigates to HomeScreen.
     *
     * @param email the user's email address
     * @param password the user's password
     * @param name the user's full name
     * @param role the selected role (ROOMMATE, RESIDENT_ASSISTANT, or RESIDENT_MANAGER)
     */
    }

    /**
     * Checks if all required fields are filled and enables/disables the register button accordingly.
     */
    private void checkEnableRegister(){
        if (nameEditText == null || registerBtn == null) return;
        boolean enabled = selectedRole != null && !nameEditText.getText().toString().trim().isEmpty();
        registerBtn.setEnabled(enabled);
        registerBtn.setAlpha(enabled ? 1f : 0.6f);
    }

    private void completeSignup(String email, String password, String name, String role) {
        registerBtn.setEnabled(false);
        Toast.makeText(this, "Signing up...", Toast.LENGTH_SHORT).show();

        RequestQueue queue = Volley.newRequestQueue(this);

        JSONObject jsonBody = new JSONObject();
        try {
            jsonBody.put("email", email);
            jsonBody.put("password", password);
            jsonBody.put("name", name);
            jsonBody.put("role", role);
        } catch (JSONException e) {
            Log.e(TAG, "Error building JSON: " + e.getMessage());
            registerBtn.setEnabled(true);
            return;
        }

        Log.d(TAG, "Signup JSON: " + jsonBody);

        JsonObjectRequest jsonObjectRequest = new JsonObjectRequest(
                Request.Method.POST,
                SIGNUP_URL,
                jsonBody,
                response -> {
                    try {
                        Log.d(TAG, "SignupResponse: " + response.toString());

                        // Extract JWT token and user info from response
                        String token = response.getString("token");
                        String userEmail = response.getString("email");
                        String userName = response.getString("name");
                        String userRole = response.getString("role");

                        // Save token using TokenManager
                        TokenManager tokenManager = new TokenManager(WhoAreYouActivity.this);
                        tokenManager.saveToken(token, userEmail, userName, userRole);

                        Toast.makeText(WhoAreYouActivity.this, "Signup successful!", Toast.LENGTH_SHORT).show();

                        // Navigate to HomeScreen
                        Intent intent = new Intent(WhoAreYouActivity.this, HomeScreen.class);
                        intent.putExtra("EMAIL", userEmail);
                        intent.putExtra("NAME", userName);
                        intent.putExtra("ROLE", userRole);
                        startActivity(intent);
                        finish();
                    } catch (JSONException e) {
                        Log.e(TAG, "Error parsing response: " + e.getMessage());
                        Toast.makeText(WhoAreYouActivity.this, "Error parsing response", Toast.LENGTH_SHORT).show();
                        registerBtn.setEnabled(true);
                    }
                },
                error -> {
                    Log.e(TAG, "Signup error: " + error.toString());
                    if (error.networkResponse != null && error.networkResponse.data != null) {
                        String resp = new String(error.networkResponse.data, StandardCharsets.UTF_8);
                        Log.e(TAG, "Error response: " + resp);
                        Toast.makeText(WhoAreYouActivity.this, resp, Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(WhoAreYouActivity.this, "Signup failed", Toast.LENGTH_SHORT).show();
                    }
                    registerBtn.setEnabled(true);
                }
        );

        queue.add(jsonObjectRequest);
    }
}
