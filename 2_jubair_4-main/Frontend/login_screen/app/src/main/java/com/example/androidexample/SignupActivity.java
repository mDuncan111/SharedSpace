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
 * Activity for new user registration.
 * Collects email and password, then proceeds to WhoAreYouActivity for role selection.
 */
public class SignupActivity extends AppCompatActivity {

    private EditText usernameEditText;
    private EditText passwordEditText;
    private EditText confirmEditText;
    // nextButton and loginView converted to local variables in onCreate

    private static final String SIGNUP_URL = "http://coms-3090-029.class.las.iastate.edu:8080/signup";

    /**
     * Initializes the signup activity and sets up UI elements and validation.
     *
     * @param savedInstanceState saved state bundle
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        /* initialize UI elements */
        usernameEditText = findViewById(R.id.signup_username_edt);
        passwordEditText = findViewById(R.id.signup_password_edt);
        confirmEditText = findViewById(R.id.signup_confirm_edt);
        View loginView = findViewById(R.id.signup_login_btn);
        Button nextButton = findViewById(R.id.signup_next_btn);

        // click listener on login text pressed (Already have an account?)
        loginView.setOnClickListener(v -> {
            Intent intent = new Intent(SignupActivity.this, LoginActivity.class);
            startActivity(intent);
        });

        // Next button moves to WhoAreYouActivity after basic validation
        nextButton.setOnClickListener(v -> {
            String email = usernameEditText.getText().toString();
            String password = passwordEditText.getText().toString();
            String confirm = confirmEditText.getText().toString();

            if (email.isEmpty() || password.isEmpty() || confirm.isEmpty()) {
                Toast.makeText(SignupActivity.this, "All fields are required", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!password.equals(confirm)) {
                Toast.makeText(SignupActivity.this, "Passwords do not match", Toast.LENGTH_SHORT).show();
                return;
            }

            // Pass entered email/password to next step
            Intent intent = new Intent(SignupActivity.this, WhoAreYouActivity.class);
            intent.putExtra("email", email);
            intent.putExtra("password", password);
            startActivity(intent);
        });
    }

    /**
     * Creates a new user account by sending registration data to the backend API.
     *
     * @param email the user's email address
     * @param password the user's password
     * @param name the user's name
     * @param role the user's role (e.g., "ROOMMATE", "RA")
     */
    private void createUser(String email, String password, String name, String role){
        RequestQueue queue = Volley.newRequestQueue(this);

        JSONObject jsonBody = new JSONObject();
        try {
            jsonBody.put("email", email);
            jsonBody.put("password", password);
            jsonBody.put("name", name);
            jsonBody.put("role", role);
        } catch (JSONException e) {
            e.printStackTrace();
        }

        Log.d("JSON", jsonBody.toString());

        JsonObjectRequest jsonObjectRequest = new JsonObjectRequest(
                Request.Method.POST,
                SIGNUP_URL,
                jsonBody,
                response -> {
                    try {
                        Log.d("SignupResponse", response.toString());

                        // Extract JWT token and user info from response
                        String token = response.getString("token");
                        String userEmail = response.getString("email");
                        String userName = response.getString("name");
                        String userRole = response.getString("role");
                        String message = response.getString("message");

                        // Save token using TokenManager
                        TokenManager tokenManager = new TokenManager(SignupActivity.this);
                        tokenManager.saveToken(token, userEmail, userName, userRole);

                        Toast.makeText(SignupActivity.this, message, Toast.LENGTH_SHORT).show();

                        // Navigate to HomeScreen
                        Intent intent = new Intent(SignupActivity.this, HomeScreen.class);
                        intent.putExtra("EMAIL", userEmail);
                        intent.putExtra("NAME", userName);
                        intent.putExtra("ROLE", userRole);
                        startActivity(intent);
                        finish();
                    } catch (JSONException e) {
                        e.printStackTrace();
                        Toast.makeText(SignupActivity.this, "Error parsing response", Toast.LENGTH_LONG).show();
                    }
                },
                error -> {
                    error.printStackTrace();
                    if (error.networkResponse != null && error.networkResponse.data != null) {
                        String resp = new String(error.networkResponse.data, StandardCharsets.UTF_8);
                        Log.d("VolleyErrorBody", resp);
                        Toast.makeText(SignupActivity.this, resp, Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(SignupActivity.this, "Signup Failed", Toast.LENGTH_LONG).show();
                    }
                }
        );

        queue.add(jsonObjectRequest);
    }
}