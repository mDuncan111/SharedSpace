package com.example.androidexample;

import android.content.Context;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.Response;
import com.android.volley.toolbox.JsonObjectRequest;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/**
 * Helper class for making authenticated API requests with JWT token
 */
public class AuthenticatedJsonRequest extends JsonObjectRequest {

    private TokenManager tokenManager;

    /**
     * Constructs an AuthenticatedJsonRequest with specified HTTP method.
     *
     * @param context the application context
     * @param method the HTTP method (e.g., GET, POST, PUT, DELETE)
     * @param url the URL to make the request to
     * @param jsonRequest the JSON request body
     * @param listener response listener for successful requests
     * @param errorListener error listener for failed requests
     */
    public AuthenticatedJsonRequest(
            Context context,
            int method,
            String url,
            JSONObject jsonRequest,
            Response.Listener<JSONObject> listener,
            Response.ErrorListener errorListener) {
        super(method, url, jsonRequest, listener, errorListener);
        this.tokenManager = new TokenManager(context);
    }

    /**
     * Constructs an AuthenticatedJsonRequest with POST method by default.
     *
     * @param context the application context
     * @param url the URL to make the request to
     * @param jsonRequest the JSON request body
     * @param listener response listener for successful requests
     * @param errorListener error listener for failed requests
     */
    public AuthenticatedJsonRequest(
            Context context,
            String url,
            JSONObject jsonRequest,
            Response.Listener<JSONObject> listener,
            Response.ErrorListener errorListener) {
        super(url, jsonRequest, listener, errorListener);
        this.tokenManager = new TokenManager(context);
    }

    /**
     * Adds JWT authorization header and content type to the request.
     *
     * @return map of HTTP headers including Authorization bearer token and Content-Type
     * @throws AuthFailureError if authentication fails
     */
    @Override
    public Map<String, String> getHeaders() throws AuthFailureError {
        Map<String, String> headers = new HashMap<>();
        String token = tokenManager.getToken();
        
        if (token != null) {
            headers.put("Authorization", "Bearer " + token);
        }
        headers.put("Content-Type", "application/json");
        
        return headers;
    }
}
