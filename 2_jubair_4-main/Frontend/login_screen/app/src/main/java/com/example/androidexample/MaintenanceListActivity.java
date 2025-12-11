package com.example.androidexample;

import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.Volley;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

/**
 * Activity for roommates to view their maintenance requests.
 * Displays all maintenance requests for the user's apartment.
 */
public class MaintenanceListActivity extends AppCompatActivity {
    private static final String TAG = "MaintenanceListActivity";
    private MaintenanceRequestAdapter adapter;
    private final List<MaintenanceRequest> requestsList = new ArrayList<>();

    /**
     * Initializes the maintenance list activity and loads requests.
     *
     * @param savedInstanceState saved state bundle
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_maintenance_list);

        RecyclerView recyclerView = findViewById(R.id.recyclerViewRequests);
        Button btnBackToMain = findViewById(R.id.btnBackToMain);

    /**
     * Fetches the user's apartment number and then loads maintenance requests.
     */
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new MaintenanceRequestAdapter(requestsList);
        recyclerView.setAdapter(adapter);

        btnBackToMain.setOnClickListener(v -> finish());

        fetchMaintenanceRequests();
    }

    private void fetchMaintenanceRequests() {
        String userEmail = getIntent().getStringExtra("EMAIL");

        // Validate email
        if (userEmail == null || userEmail.trim().isEmpty()) {
            Log.e(TAG, "User email is null or empty");
            Toast.makeText(this, "User email not found. Please log in again.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        Log.d(TAG, "Fetching apartment number for email: " + userEmail);
        String apartUrl = "http://coms-3090-029.class.las.iastate.edu:8080/users/" + userEmail + "/apartment-number";

        RequestQueue queue = Volley.newRequestQueue(this);

        // First get the apartment number using StringRequest since it returns a direct string
        StringRequest apartRequest = new StringRequest(
            Request.Method.GET,
            apartUrl,
            response -> {
                // Trim whitespace from response
                String apartmentNumber = response.trim();
                Log.d(TAG, "Received apartment number: '" + apartmentNumber + "'");

                if (apartmentNumber.isEmpty()) {
                    Log.e(TAG, "Apartment number is empty");
                    Toast.makeText(this, "No apartment assigned to this user", Toast.LENGTH_LONG).show();
                    return;
                }

                fetchRequestsForApartment(apartmentNumber);
            },
            error -> {
                Log.e(TAG, "Error fetching apartment number", error);
                if (error.networkResponse != null) {
    /**
     * Fetches maintenance requests for a specific apartment.
     *
     * @param apartmentNumber the apartment number to fetch requests for
     */
                    Log.e(TAG, "Error code: " + error.networkResponse.statusCode);
                    String errorMsg = new String(error.networkResponse.data);
                    Log.e(TAG, "Error message: " + errorMsg);
                    Toast.makeText(this, "Error: " + error.networkResponse.statusCode + " - Cannot get apartment number", Toast.LENGTH_LONG).show();
    /**
     * Fetches maintenance requests from the specified URL.
     *
     * @param url the API endpoint URL
     * @param apartmentNumber the apartment number
     * @param isRetry whether this is a retry attempt
     */
                } else {
                    Toast.makeText(this, "Network error getting apartment number", Toast.LENGTH_LONG).show();
                }
            }
        );
        queue.add(apartRequest);
    }

    private void fetchRequestsForApartment(String apartmentNumber) {
        Log.d(TAG, "Fetching maintenance requests for apartment: " + apartmentNumber);
        // Try the 'apartment' endpoint path which is more RESTful
        String url = "http://coms-3090-029.class.las.iastate.edu:8080/maintenance-requests/apartment/" + apartmentNumber;
        Log.d(TAG, "Request URL: " + url);

        fetchRequestsFromUrl(url, apartmentNumber, false);
    }

    private void fetchRequestsFromUrl(String url, String apartmentNumber, boolean isRetry) {
        RequestQueue queue = Volley.newRequestQueue(this);
        JsonArrayRequest request = new JsonArrayRequest(
            Request.Method.GET,
            url,
            null,
            response -> {
                requestsList.clear();
                Log.d(TAG, "Received " + response.length() + " maintenance requests");
                Log.d(TAG, "Response: " + response.toString());

                try {
                    if (response.length() == 0) {
                        Toast.makeText(this, "No maintenance requests found for your apartment", Toast.LENGTH_SHORT).show();
                        adapter.notifyDataSetChanged();
                        return;
                    }

                    for (int i = 0; i < response.length(); i++) {
                        JSONObject obj = response.getJSONObject(i);

                        // Handle both flat and nested JSON structures
                        String requestApartmentNumber;
                        String createdByName;

                        if (obj.has("apartmentNumber")) {
                            // Flat structure
                            requestApartmentNumber = obj.getString("apartmentNumber");
                            createdByName = obj.optString("createdByName", "Unknown");
                        } else {
                            // Nested structure (legacy)
                            JSONObject apartment = obj.getJSONObject("apartment");
                            JSONObject createdBy = obj.getJSONObject("createdBy");
                            requestApartmentNumber = apartment.getString("apartmentNumber");
                            createdByName = createdBy.getString("name");
                        }

                        MaintenanceRequest request1 = new MaintenanceRequest(
                            obj.getLong("id"),
                            obj.getString("title"),
                            obj.getString("description"),
                            obj.getString("status"),
                            obj.getString("priority"),
                            requestApartmentNumber,
                            obj.optString("createdAt"),
                            obj.optString("updatedAt"),
                            obj.optString("completedAt"),
                            createdByName
                        );
                        requestsList.add(request1);
                    }
                    adapter.notifyDataSetChanged();
                    Toast.makeText(this, "Loaded " + requestsList.size() + " request(s)", Toast.LENGTH_SHORT).show();
                } catch (JSONException e) {
                    Log.e(TAG, "Error parsing maintenance request data: " + e.getMessage(), e);
                    e.printStackTrace();
                    Toast.makeText(this, "Error parsing data: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            },
            error -> {
                Log.e(TAG, "Error fetching maintenance requests", error);
                if (error.networkResponse != null) {
                    Log.e(TAG, "Error code: " + error.networkResponse.statusCode);
                    String errorMsg = new String(error.networkResponse.data);
                    Log.e(TAG, "Error response: " + errorMsg);

                    // If we get a 400 error and haven't retried, try the alternative endpoint
                    if (error.networkResponse.statusCode == 400 && !isRetry) {
                        Log.d(TAG, "Got 400 error, trying alternative endpoint without 'apartment' prefix");
                        String altUrl = "http://coms-3090-029.class.las.iastate.edu:8080/maintenance-requests/" + apartmentNumber;
                        fetchRequestsFromUrl(altUrl, apartmentNumber, true);
                        return;
                    }

                    Toast.makeText(this, "Error " + error.networkResponse.statusCode + " fetching requests", Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(this, "Network error fetching requests", Toast.LENGTH_LONG).show();
                }
            }
        );
        queue.add(request);
    }
}
