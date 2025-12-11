package com.example.androidexample;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import org.json.JSONObject;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.util.Date;
import android.util.Base64;

/**
 * Manages JWT authentication tokens and user session data.
 * Stores and retrieves user credentials, tokens, and apartment information using SharedPreferences.
 */
public class TokenManager {
    private static final String PREF_NAME = "AuthPrefs";
    private static final String KEY_TOKEN = "jwt_token";
    private static final String KEY_EMAIL = "user_email";
    private static final String KEY_NAME = "user_name";
    private static final String KEY_ROLE = "user_role";
    private static final String KEY_APARTMENT = "user_apartment";
    private static final String KEY_APARTMENT_ID = "user_apartment_id";
    private static final String VALIDATE_TOKEN_URL = "http://coms-3090-029.class.las.iastate.edu:8080/validate-token";
    private static final String APARTMENT_URL = "http://coms-3090-029.class.las.iastate.edu:8080/users/";

    private SharedPreferences prefs;
    private Context context;
    private RequestQueue requestQueue;

    /**
     * Constructs a TokenManager instance.
     *
     * @param context the application context
     */
    public TokenManager(Context context) {
        this.context = context;
        this.prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        this.requestQueue = Volley.newRequestQueue(context);
    }

    /**
     * Saves the JWT token and user information to SharedPreferences.
     *
     * @param token the JWT authentication token
     * @param email the user's email address
     * @param name the user's name
     * @param role the user's role (e.g., "ROOMMATE", "RA", "ADMIN")
     */
    public void saveToken(String token, String email, String name, String role) {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(KEY_TOKEN, token);
        editor.putString(KEY_EMAIL, email);
        editor.putString(KEY_NAME, name);
        editor.putString(KEY_ROLE, role);
        editor.apply();
    }

    /**
     * Retrieves the stored JWT token.
     *
     * @return the JWT token, or null if not found
     */
    public String getToken() {
        return prefs.getString(KEY_TOKEN, null);
    }

    /**
     * Retrieves the stored user email.
     *
     * @return the user's email, or null if not found
     */
    public String getEmail() {
        return prefs.getString(KEY_EMAIL, null);
    }

    /**
     * Retrieves the stored user name.
     *
     * @return the user's name, or null if not found
     */
    public String getName() {
        return prefs.getString(KEY_NAME, null);
    }

    /**
     * Retrieves the stored user role.
     *
     * @return the user's role, or null if not found
     */
    public String getRole() {
        return prefs.getString(KEY_ROLE, null);
    }

    /**
     * Saves the user's apartment number to SharedPreferences.
     *
     * @param apartment the apartment number
     */
    public void saveApartment(String apartment) {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(KEY_APARTMENT, apartment);
        editor.apply();
    }

    /**
     * Retrieves the stored apartment number.
     *
     * @return the apartment number, or null if not found
     */
    public String getApartment() {
        return prefs.getString(KEY_APARTMENT, null);
    }

    /**
     * Alias for getApartment().
     *
     * @return the apartment number, or null if not found
     */
    public String getApartmentNumber() {
        return getApartment();
    }

    /**
     * Saves the user's apartment ID to SharedPreferences.
     *
     * @param apartmentId the apartment ID
     */
    public void saveApartmentId(long apartmentId) {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putLong(KEY_APARTMENT_ID, apartmentId);
        editor.apply();
    }

    /**
     * Retrieves the stored apartment ID.
     *
     * @return the apartment ID, or 0 if not found
     */
    public long getApartmentId() {
        return prefs.getLong(KEY_APARTMENT_ID, 0);
    }

    /**
     * Checks if the user has a room assignment.
     *
     * @return true if the user has a valid apartment assignment, false otherwise
     */
    public boolean hasRoomAssignment() {
        String apartment = getApartment();
        return apartment != null && !apartment.isEmpty() && !apartment.equals("null");
    }

    /**
     * Callback interface for apartment number fetch operations.
     */
    public interface ApartmentCallback {
        /**
         * Called when apartment number fetch completes.
         *
         * @param apartment the apartment number, or null if not found/error occurred
         */
        void onResult(String apartment);
    }

    /**
     * Fetches the user's apartment number from the backend API.
     *
     * @param callback callback to receive the apartment number result
     */
    public void fetchApartmentNumber(ApartmentCallback callback) {
        String email = getEmail();
        if (email == null) {
            callback.onResult(null);
            return;
        }

        String url = APARTMENT_URL + email + "/apartment-number";
        Log.d("EMAIL", email);

        com.android.volley.toolbox.StringRequest request = new com.android.volley.toolbox.StringRequest(
            Request.Method.GET,
            url,
            response -> {
                // Save the apartment number
                saveApartment(response);
                callback.onResult(response);
            },
            error -> {
                Log.e("TokenManager", "Error fetching apartment number", error);
                // If error, consider no room assigned
                saveApartment(null);
                callback.onResult(null);
            }
        );

        requestQueue.add(request);
    }

    /**
     * Callback interface for checking if RA has rooms assigned.
     */
    public interface RoomsCallback {
        /**
         * Called when room check completes.
         *
         * @param hasRooms true if the RA has rooms assigned, false otherwise
         */
        void onResult(boolean hasRooms);
    }

    /**
     * Checks if the RA user has any apartments assigned to them.
     *
     * @param callback callback to receive the result
     */
    public void checkRAHasRooms(RoomsCallback callback) {
        String email = getEmail();
        if (email == null) {
            callback.onResult(false);
            return;
        }

        String url = "http://coms-3090-029.class.las.iastate.edu:8080/apartments/ra/" + email;
        Log.d("TokenManager", "Checking RA rooms: " + url);

        com.android.volley.toolbox.JsonArrayRequest request = new com.android.volley.toolbox.JsonArrayRequest(
            Request.Method.GET,
            url,
            null,
            response -> {
                // Check if the RA has any apartments assigned
                boolean hasRooms = response.length() > 0;
                Log.d("TokenManager", "RA has " + response.length() + " rooms");
                callback.onResult(hasRooms);
            },
            error -> {
                Log.e("TokenManager", "Error fetching RA rooms", error);
                // If error, assume no rooms for safety
                callback.onResult(false);
            }
        );

        requestQueue.add(request);
    }

    /**
     * Checks if the stored JWT token is expired by decoding and examining the expiration claim.
     *
     * @return true if the token is expired or invalid, false otherwise
     */
    public boolean isTokenExpired() {
        String token = getToken();
        if (token == null) {
            return true;
        }

        try {
            // Split the token
            String[] parts = token.split("\\.");
            if (parts.length < 2) {
                return true;
            }

            // Decode the payload
            String payload = new String(Base64.decode(parts[1], Base64.URL_SAFE));
            JSONObject claims = new JSONObject(payload);

            // Get expiration time
            long exp = claims.optLong("exp", 0) * 1000; // Convert to milliseconds
            Date expiration = new Date(exp);
            Date now = new Date();

            return now.after(expiration);
        } catch (Exception e) {
            Log.e("TokenManager", "Error parsing token", e);
            return true;
        }
    }

    /**
     * Checks if the user is currently logged in with a valid, non-expired token.
     *
     * @return true if the user is logged in with valid credentials, false otherwise
     */
    public boolean isLoggedIn() {
        String token = getToken();
        String email = getEmail();
        String name = getName();
        return token != null && email != null && name != null && !isTokenExpired();
    }

    /**
     * Clears all stored authentication data from SharedPreferences.
     */
    public void clearToken() {
        SharedPreferences.Editor editor = prefs.edit();
        editor.clear();
        editor.apply();
    }

    /**
     * Callback interface for token validation operations.
     */
    public interface TokenValidationCallback {
        /**
         * Called when token validation completes.
         *
         * @param isValid true if the token is valid, false otherwise
         */
        void onResult(boolean isValid);
    }

    /**
     * Validates the stored JWT token with the backend server.
     * First checks local expiration, then verifies with the server.
     *
     * @param callback callback to receive the validation result
     */
    public void validateToken(TokenValidationCallback callback) {
        // First check if token is expired locally
        if (isTokenExpired()) {
            clearToken();
            callback.onResult(false);
            return;
        }

        String token = getToken();
        if (token == null) {
            callback.onResult(false);
            return;
        }

        // If not expired, verify with server
        try {
            JSONObject jsonBody = new JSONObject();
            jsonBody.put("token", token);

            JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.POST,
                VALIDATE_TOKEN_URL,
                jsonBody,
                response -> {
                    try {
                        boolean isValid = response.getBoolean("valid");
                        if (!isValid) {
                            clearToken();
                        }
                        callback.onResult(isValid);
                    } catch (Exception e) {
                        Log.e("TokenManager", "Error parsing validation response", e);
                        clearToken();
                        callback.onResult(false);
                    }
                },
                error -> {
                    // If server is unreachable, use local expiration check
                    boolean isValid = !isTokenExpired();
                    if (!isValid) {
                        clearToken();
                    }
                    callback.onResult(isValid);
                }
            ) {
                @Override
                public java.util.Map<String, String> getHeaders() {
                    java.util.Map<String, String> headers = new java.util.HashMap<>();
                    headers.put("Authorization", "Bearer " + token);
                    return headers;
                }
            };

            requestQueue.add(request);
        } catch (Exception e) {
            Log.e("TokenManager", "Error creating validation request", e);
            clearToken();
            callback.onResult(false);
        }
    }
}
