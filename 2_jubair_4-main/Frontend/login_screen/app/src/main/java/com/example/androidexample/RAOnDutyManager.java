package com.example.androidexample;

import android.content.Context;
import android.util.Log;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/**
 * Manager class for handling RA on-duty assignments.
 * Handles all HTTP API calls related to on-duty status management.
 */
public class RAOnDutyManager {
    private static final String TAG = "RAOnDutyManager";
    private static final String BASE_URL = ApiConfig.BASE_URL;
    private static final String RA_DUTY_ENDPOINT = BASE_URL + "/api/ra-on-duty";

    private RequestQueue requestQueue;
    private TokenManager tokenManager;

    /**
     * Listener interface for on-duty status callbacks.
     */
    public interface OnDutyCallback {
        void onSuccess(JSONObject response);
        void onError(String error);
    }

    /**
     * Listener interface for boolean status checks.
     */
    public interface OnDutyStatusCallback {
        void onStatusReceived(boolean isOnDuty);
        void onError(String error);
    }

    /**
     * Listener interface for on-duty assignment callbacks.
     */
    public interface OnDutyAssignmentCallback {
        void onAssignmentReceived(JSONObject assignment);
        void onError(String error);
    }

    /**
     * Constructs a RAOnDutyManager instance.
     *
     * @param context the application context
     */
    public RAOnDutyManager(Context context) {
        this.requestQueue = Volley.newRequestQueue(context);
        this.tokenManager = new TokenManager(context);
    }

    /**
     * Starts an RA on-duty assignment.
     *
     * @param raEmail the RA's email
     * @param endTime the end time for the duty assignment (ISO 8601 format)
     * @param apartmentIds list of apartment IDs to cover (optional)
     * @param callback callback for success/error responses
     */
    public void startOnDuty(String raEmail, String endTime, int[] apartmentIds, OnDutyCallback callback) {
        JSONObject body = new JSONObject();
        try {
            body.put("raEmail", raEmail);

            // Calculate start time as now (ISO 8601 format)
            Calendar calendar = Calendar.getInstance();
            SimpleDateFormat isoFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
            String startTime = isoFormat.format(calendar.getTime());
            body.put("startTime", startTime);

            body.put("endTime", endTime);

            // Add apartment IDs if provided
            if (apartmentIds != null && apartmentIds.length > 0) {
                org.json.JSONArray apartmentArray = new org.json.JSONArray();
                for (int id : apartmentIds) {
                    apartmentArray.put(id);
                }
                body.put("apartmentIds", apartmentArray);
            }

            Log.d(TAG, "Request body: " + body.toString());
        } catch (JSONException e) {
            Log.e(TAG, "Error creating request body", e);
            callback.onError("Error creating request: " + e.getMessage());
            return;
        }

        Log.d(TAG, "Sending POST request to: " + RA_DUTY_ENDPOINT);
        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.POST,
                RA_DUTY_ENDPOINT,
                body,
                response -> {
                    Log.d(TAG, "Start on-duty success: " + response.toString());
                    callback.onSuccess(response);
                },
                error -> {
                    String errorMsg = "Failed to start on-duty";
                    if (error.networkResponse != null) {
                        errorMsg += " (Status: " + error.networkResponse.statusCode + ")";
                        try {
                            String responseBody = new String(error.networkResponse.data, "UTF-8");
                            errorMsg += " - " + responseBody;
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing error response", e);
                        }
                    } else {
                        errorMsg += ": " + error.toString();
                    }
                    Log.e(TAG, errorMsg);
                    callback.onError(errorMsg);
                }
        ) {
            @Override
            public java.util.Map<String, String> getHeaders() {
                java.util.Map<String, String> headers = new java.util.HashMap<>();
                String token = tokenManager.getToken();
                if (token != null) {
                    headers.put("Authorization", "Bearer " + token);
                    Log.d(TAG, "Adding Authorization header with token");
                } else {
                    Log.w(TAG, "No token found in TokenManager!");
                }
                headers.put("Content-Type", "application/json");
                return headers;
            }
        };

        requestQueue.add(request);
    }

    /**
     * Ends an RA on-duty assignment.
     *
     * @param assignmentId the ID of the assignment to cancel
     * @param callback callback for success/error responses
     */
    public void endOnDuty(Long assignmentId, OnDutyCallback callback) {
        String url = RA_DUTY_ENDPOINT + "/" + assignmentId + "/cancel";

        StringRequest request = new StringRequest(
                Request.Method.PUT,
                url,
                response -> {
                    Log.d(TAG, "End on-duty success");
                    try {
                        JSONObject json = new JSONObject(response);
                        callback.onSuccess(json);
                    } catch (JSONException e) {
                        callback.onSuccess(new JSONObject());
                    }
                },
                error -> {
                    String errorMsg = "Failed to end on-duty: " + error.toString();
                    Log.e(TAG, errorMsg);
                    callback.onError(errorMsg);
                }
        ) {
            @Override
            public java.util.Map<String, String> getHeaders() {
                java.util.Map<String, String> headers = new java.util.HashMap<>();
                String token = tokenManager.getToken();
                if (token != null) {
                    headers.put("Authorization", "Bearer " + token);
                }
                headers.put("Content-Type", "application/json");
                return headers;
            }
        };

        requestQueue.add(request);
    }

    /**
     * Checks if an RA is currently on duty.
     *
     * @param raEmail the RA's email
     * @param callback callback for status response
     */
    public void isCurrentlyOnDuty(String raEmail, OnDutyStatusCallback callback) {
        String url = RA_DUTY_ENDPOINT + "/check/email/" + raEmail;
        Log.d(TAG, "Checking on-duty status at: " + url);

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    try {
                        Log.d(TAG, "Check on-duty response: " + response.toString());
                        // Parse the JSON response which contains { "isOnDuty": true/false, "email": "..." }
                        boolean isOnDuty = response.optBoolean("isOnDuty", false);
                        Log.d(TAG, "Is on-duty parsed as: " + isOnDuty);
                        callback.onStatusReceived(isOnDuty);
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing on-duty response: " + e.getMessage());
                        callback.onStatusReceived(false);
                    }
                },
                error -> {
                    String errorMsg = "Failed to check on-duty status: " + error.toString();
                    Log.e(TAG, errorMsg);
                    // Assume false if there's an error
                    callback.onStatusReceived(false);
                }
        ) {
            @Override
            public java.util.Map<String, String> getHeaders() {
                java.util.Map<String, String> headers = new java.util.HashMap<>();
                String token = tokenManager.getToken();
                if (token != null) {
                    headers.put("Authorization", "Bearer " + token);
                    Log.d(TAG, "Adding Authorization header");
                }
                return headers;
            }
        };

        requestQueue.add(request);
    }

    /**
     * Gets the current on-duty assignment for an RA (by email).
     *
     * @param raEmail the RA's email
     * @param callback callback for assignment response
     */
    public void getCurrentAssignment(String raEmail, OnDutyAssignmentCallback callback) {
        String url = RA_DUTY_ENDPOINT + "/ra/email/" + raEmail;
        Log.d(TAG, "Fetching current assignment from: " + url);

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    Log.d(TAG, "Current assignment: " + response.toString());
                    if (response != null && response.length() > 0) {
                        callback.onAssignmentReceived(response);
                    } else {
                        callback.onError("Empty response");
                    }
                },
                error -> {
                    String errorMsg = "No active assignment or error: " + error.toString();
                    Log.d(TAG, errorMsg);
                    callback.onError(errorMsg);
                }
        ) {
            @Override
            public java.util.Map<String, String> getHeaders() {
                java.util.Map<String, String> headers = new java.util.HashMap<>();
                String token = tokenManager.getToken();
                if (token != null) {
                    headers.put("Authorization", "Bearer " + token);
                }
                return headers;
            }
        };

        requestQueue.add(request);
    }

    /**
     * Gets all currently on-duty RAs (system-wide).
     *
     * @param callback callback for list of on-duty RAs
     */
    public void getCurrentOnDutyRAs(OnDutyCallback callback) {
        String url = RA_DUTY_ENDPOINT + "/current";

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    Log.d(TAG, "Current on-duty RAs: " + response.toString());
                    callback.onSuccess(response);
                },
                error -> {
                    String errorMsg = "Failed to get on-duty RAs: " + error.toString();
                    Log.e(TAG, errorMsg);
                    callback.onError(errorMsg);
                }
        ) {
            @Override
            public java.util.Map<String, String> getHeaders() {
                java.util.Map<String, String> headers = new java.util.HashMap<>();
                String token = tokenManager.getToken();
                if (token != null) {
                    headers.put("Authorization", "Bearer " + token);
                }
                return headers;
            }
        };

        requestQueue.add(request);
    }

    /**
     * Sets the current RA as on-duty (auto-fills raEmail from current user).
     * Uses the POST /api/ra-on-duty/self endpoint.
     *
     * @param startTime the start time for the duty assignment (ISO 8601 format) - if null, uses current time
     * @param endTime the end time for the duty assignment (ISO 8601 format)
     * @param apartmentId the apartment ID this RA is responsible for
     * @param callback callback for success/error responses
     */
    public void setOnDutySelf(String startTime, String endTime, int apartmentId, OnDutyCallback callback) {
        String url = RA_DUTY_ENDPOINT + "/self";

        JSONObject body = new JSONObject();
        try {
            // raEmail is auto-filled by the backend based on the JWT token
            // But we can include it for reference purposes (will be ignored by backend)
            String raEmail = tokenManager.getEmail();
            if (raEmail != null && !raEmail.isEmpty()) {
                body.put("raEmail", raEmail);
            }

            // If startTime is not provided or is empty, use current time + 1 minute
            // This accounts for network latency and ensures the backend doesn't reject it as "past"
            String finalStartTime = startTime;
            if (startTime == null || startTime.isEmpty()) {
                Calendar calendar = Calendar.getInstance();
                calendar.add(Calendar.MINUTE, 1); // Add 1 minute to avoid "past" error
                SimpleDateFormat isoFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
                finalStartTime = isoFormat.format(calendar.getTime());
                Log.d(TAG, "startTime was null, using current time + 1 minute: " + finalStartTime);
            }

            body.put("startTime", finalStartTime);
            body.put("endTime", endTime);
            body.put("apartmentId", apartmentId);

            Log.d(TAG, "Request body for setOnDutySelf: " + body);
        } catch (JSONException e) {
            Log.e(TAG, "Error creating request body for setOnDutySelf", e);
            callback.onError("Error creating request: " + e.getMessage());
            return;
        }

        Log.d(TAG, "Sending POST request to: " + url);
        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.POST,
                url,
                body,
                response -> {
                    Log.d(TAG, "Set on-duty self success: " + response.toString());
                    callback.onSuccess(response);
                },
                error -> {
                    String errorMsg = "Failed to set on-duty";
                    if (error.networkResponse != null) {
                        errorMsg += " (Status: " + error.networkResponse.statusCode + ")";
                        try {
                            String responseBody = new String(error.networkResponse.data, "UTF-8");
                            errorMsg += " - " + responseBody;
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing error response", e);
                        }
                    } else {
                        errorMsg += ": " + error.toString();
                    }
                    Log.e(TAG, errorMsg);
                    callback.onError(errorMsg);
                }
        ) {
            @Override
            public java.util.Map<String, String> getHeaders() {
                java.util.Map<String, String> headers = new java.util.HashMap<>();
                String token = tokenManager.getToken();
                if (token != null) {
                    headers.put("Authorization", "Bearer " + token);
                    Log.d(TAG, "Adding Authorization header with token");
                } else {
                    Log.w(TAG, "No token found in TokenManager!");
                }
                headers.put("Content-Type", "application/json");
                return headers;
            }
        };

        requestQueue.add(request);
    }
}

