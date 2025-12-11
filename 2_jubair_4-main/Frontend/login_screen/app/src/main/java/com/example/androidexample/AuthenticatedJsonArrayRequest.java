package com.example.androidexample;

import com.android.volley.NetworkResponse;
import com.android.volley.toolbox.HttpHeaderParser;
import com.android.volley.AuthFailureError;
import com.android.volley.Response;
import com.android.volley.toolbox.JsonArrayRequest;

import org.json.JSONArray;

import java.util.HashMap;
import java.util.Map;

/**
 * Small convenience subclass of JsonArrayRequest that adds an Authorization header
 * using a TokenManager instance passed in by callers.
 */
public class AuthenticatedJsonArrayRequest extends JsonArrayRequest {

    private final TokenManager tokenManager;

    /**
     * Constructs an AuthenticatedJsonArrayRequest with specified HTTP method.
     *
     * @param method the HTTP method (e.g., GET, POST, PUT, DELETE)
     * @param url the URL to make the request to
     * @param listener response listener for successful requests
     * @param errorListener error listener for failed requests
     * @param tokenManager token manager for retrieving JWT authentication token
     */
    public AuthenticatedJsonArrayRequest(int method, String url, Response.Listener<JSONArray> listener, Response.ErrorListener errorListener, TokenManager tokenManager) {
        super(method, url, null, listener, errorListener);
        this.tokenManager = tokenManager;
    }

    /**
     * Constructs an AuthenticatedJsonArrayRequest with GET method by default.
     *
     * @param url the URL to make the request to
     * @param listener response listener for successful requests
     * @param errorListener error listener for failed requests
     * @param tokenManager token manager for retrieving JWT authentication token
     */
    public AuthenticatedJsonArrayRequest(String url, Response.Listener<JSONArray> listener, Response.ErrorListener errorListener, TokenManager tokenManager) {
        super(url, listener, errorListener);
        this.tokenManager = tokenManager;
    }

    /**
     * Adds JWT authorization header to the request.
     *
     * @return map of HTTP headers including Authorization bearer token
     * @throws AuthFailureError if authentication fails
     */
    @Override
    public Map<String, String> getHeaders() throws AuthFailureError {
        Map<String, String> headers = new HashMap<>();
        if (tokenManager != null) {
            String token = tokenManager.getToken();
            if (token != null && !token.isEmpty()) {
                headers.put("Authorization", "Bearer " + token);
            }
        }
        return headers;
    }
}

