package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;
import android.util.Log;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Activity for user login.
 * Handles user authentication via JWT tokens and redirects to HomeScreen on successful login.
 */
public class LoginActivity extends AppCompatActivity {

    private EditText usernameEditText;  // define username edittext variable
    private EditText passwordEditText;  // define password edittext variable
    private Button loginButton;         // define login button variable
    private static final String LOGIN_URL = "http://coms-3090-029.class.las.iastate.edu:8080/login";
    private TokenManager tokenManager;

    /**
     * Initializes the login activity, checks for existing valid tokens,
     * and sets up UI elements and click listeners.
     *
     * @param savedInstanceState saved state bundle
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Initialize TokenManager and check for existing valid token
        tokenManager = new TokenManager(this);
        if (tokenManager.isLoggedIn()) {
            tokenManager.validateToken(isValid -> {
                if (isValid) {
                    // Token is valid, redirect to HomeScreen
                    Intent intent = new Intent(LoginActivity.this, HomeScreen.class);
                    intent.putExtra("EMAIL", tokenManager.getEmail());
                    intent.putExtra("NAME", tokenManager.getName());
                    intent.putExtra("ROLE", tokenManager.getRole());
                    startActivity(intent);
                    finish();
                    return;
                }
            });
        }

        setContentView(R.layout.activity_login);            // link to Login activity XML

        /* initialize UI elements */
        usernameEditText = findViewById(R.id.login_username_edt);
        passwordEditText = findViewById(R.id.login_password_edt);
        loginButton = findViewById(R.id.login_login_btn);    // link to login button in the Login activity XML

        // login_signup_btn is now a TextView in the new layout
        View signupView = findViewById(R.id.login_signup_btn);
        if (signupView == null) {
            signupView = findViewById(R.id.login_signup_btn);
        }
        final View signupViewFinal = signupView;

        /* click listener on login button pressed */
        if (loginButton != null) {
            loginButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {

                    /* grab strings from user inputs */
                    String username = usernameEditText.getText().toString();
                    String password = passwordEditText.getText().toString();

                    if (password.isEmpty() || username.isEmpty()){
                        Toast.makeText(LoginActivity.this, "Username or Password cannot be empty", Toast.LENGTH_SHORT).show();
                    } else {
                        loginUser(username, password);
                    }
                }
            });
        }

        /* click listener on signup text pressed */
        if (signupViewFinal != null) {
            signupViewFinal.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {

                    /* when signup button is pressed, use intent to switch to Signup Activity */
                    Intent intent = new Intent(LoginActivity.this, SignupActivity.class);
                    startActivity(intent);  // go to SignupActivity
                }
            });
        }
    }

    /**
     * Performs user login by sending credentials to the backend API.
     * On success, saves the JWT token and navigates to HomeScreen.
     *
     * @param username the user's email address
     * @param password the user's password
     */
    private void loginUser(String username, String password) {
        RequestQueue queue = Volley.newRequestQueue(this);

        JSONObject jsonBody = new JSONObject();
        try {
            jsonBody.put("email", username);
            jsonBody.put("password", password);
        } catch (JSONException e) {
            e.printStackTrace();
            return;
        }

        JsonObjectRequest jsonObjectRequest = new JsonObjectRequest(
                Request.Method.POST,
                LOGIN_URL,
                jsonBody,
                response -> {
                    try {
                        Log.d("LoginResponse", response.toString());

                        // Extract JWT token and user info from response
                        String token = response.getString("token");
                        String email = response.getString("email");
                        String name = response.getString("name");
                        String role = response.getString("role");
                        String message = response.getString("message");
                        
                        // Save token using TokenManager
                        tokenManager.saveToken(token, email, name, role);

                        // Fetch apartment number immediately after login for roommates
                        if (role.equalsIgnoreCase("ROOMMATE")) {
                            tokenManager.fetchApartmentNumber(apartment -> {
                                Log.d("LoginActivity", "Apartment number fetched: " + apartment);
                                // Navigate to HomeScreen after fetching apartment
                                navigateToHomeScreen(email, name, role, message);
                            });
                        } else {
                            // For non-roommates, navigate directly
                            navigateToHomeScreen(email, name, role, message);
                        }
                    } catch (JSONException e) {
                        e.printStackTrace();
                        Toast.makeText(LoginActivity.this, "Error parsing login response", Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    error.printStackTrace();
                    if (error.networkResponse != null && error.networkResponse.data != null) {
                        String resp = new String(error.networkResponse.data, StandardCharsets.UTF_8);
                        Log.d("VolleyErrorBody", resp);
                        Toast.makeText(LoginActivity.this, resp, Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(LoginActivity.this, "Login Failed", Toast.LENGTH_LONG).show();
                        Log.d("JSON", jsonBody.toString());
                    }
                }
        );

        queue.add(jsonObjectRequest);
    }

    /**
     * Navigates to the HomeScreen activity with user information.
     *
     * @param email the user's email address
     * @param name the user's name
     * @param role the user's role
     * @param message the login success message
     */
    private void navigateToHomeScreen(String email, String name, String role, String message) {
        // Navigate to HomeScreen
        Intent intent = new Intent(LoginActivity.this, HomeScreen.class);
        intent.putExtra("EMAIL", email);
        intent.putExtra("NAME", name);
        intent.putExtra("ROLE", role);
        startActivity(intent);
        finish();
    }
}