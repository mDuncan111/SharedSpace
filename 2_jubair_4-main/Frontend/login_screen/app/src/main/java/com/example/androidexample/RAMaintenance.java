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
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.Volley;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

/**
 * Activity for RAs to view and manage maintenance requests.
 * Displays pending and in-progress maintenance requests assigned to the RA.
 */
public class RAMaintenance extends AppCompatActivity {
    private static final String TAG = "RAMaintenance";
    private static final String BASE_URL = "http://coms-3090-029.class.las.iastate.edu:8080";

    private RAMaintenanceAdapter adapter;
    private final List<MaintenanceRequest> requestsList = new ArrayList<>();
    private TokenManager tokenManager;
    private RequestQueue requestQueue;

    /**
     * Initializes the RA maintenance activity and loads maintenance requests.
     *
     * @param savedInstanceState saved state bundle
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ra_maintenance);

        tokenManager = new TokenManager(this);
        requestQueue = Volley.newRequestQueue(this);

        RecyclerView recyclerView = findViewById(R.id.recyclerViewRARequests);
        Button btnBackToMain = findViewById(R.id.btnRABackToMain);

    /**
     * Fetches maintenance requests assigned to the RA from the backend API.
     * Filters out completed and cancelled requests.
     */
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new RAMaintenanceAdapter(requestsList, requestQueue);
        recyclerView.setAdapter(adapter);

        btnBackToMain.setOnClickListener(v -> finish());

        fetchMaintenanceRequests();
    }

    private void fetchMaintenanceRequests() {
        String userEmail = tokenManager.getEmail();

        if (userEmail == null || userEmail.isEmpty()) {
            Toast.makeText(this, "User email not found", Toast.LENGTH_SHORT).show();
            Log.e(TAG, "User email is null or empty");
            return;
        }

        String url = BASE_URL + "/maintenance-requests/user/" + userEmail;
        Log.d(TAG, "Fetching maintenance requests from: " + url);

        JsonArrayRequest request = new JsonArrayRequest(
            Request.Method.GET,
            url,
            null,
            response -> {
                requestsList.clear();
                Log.d(TAG, "Response received: " + response.toString());

                try {
                    int filteredCount = 0;
                    for (int i = 0; i < response.length(); i++) {
                        JSONObject obj = response.getJSONObject(i);
                        String status = obj.getString("status");

                        // Only add requests that are not COMPLETED or CANCELLED
                        if (!"COMPLETED".equalsIgnoreCase(status) && !"CANCELLED".equalsIgnoreCase(status)) {
                            // Handle both flat and nested JSON structures
                            String apartmentNumber;
                            String createdByName;

                            if (obj.has("apartmentNumber")) {
                                // Flat structure
                                apartmentNumber = obj.getString("apartmentNumber");
                                createdByName = obj.optString("createdByName", "Unknown");
                            } else {
                                // Nested structure (legacy)
                                JSONObject apartment = obj.getJSONObject("apartment");
                                JSONObject createdBy = obj.getJSONObject("createdBy");
                                apartmentNumber = apartment.getString("apartmentNumber");
                                createdByName = createdBy.getString("name");
                            }

                            MaintenanceRequest maintenanceRequest = new MaintenanceRequest(
                                obj.getLong("id"),
                                obj.getString("title"),
                                obj.getString("description"),
                                status,
                                obj.getString("priority"),
                                apartmentNumber,
                                obj.optString("createdAt", "N/A"),
                                obj.optString("updatedAt", "N/A"),
                                obj.optString("completedAt", "N/A"),
                                createdByName
                            );
                            requestsList.add(maintenanceRequest);
                        } else {
                            filteredCount++;
                        }
                    }

                    adapter.notifyDataSetChanged();

                    if (requestsList.isEmpty()) {
                        String message = filteredCount > 0 ?
                            "All requests are completed or cancelled" :
                            "No maintenance requests found";
                        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                    } else {
                        String message = "Loaded " + requestsList.size() + " active request" +
                            (requestsList.size() != 1 ? "s" : "");
                        if (filteredCount > 0) {
                            message += " (" + filteredCount + " completed/cancelled request" +
                                (filteredCount != 1 ? "s" : "") + " hidden)";
                        }
                        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                    }

                } catch (JSONException e) {
                    Log.e(TAG, "Error parsing maintenance request data: " + e.getMessage(), e);
                    Toast.makeText(this, "Error parsing data", Toast.LENGTH_SHORT).show();
                }
            },
            error -> {
                Log.e(TAG, "Error fetching maintenance requests: " + error.toString(), error);
                if (error.networkResponse != null) {
                    Log.e(TAG, "Error code: " + error.networkResponse.statusCode);
                    Toast.makeText(this, "Error: " + error.networkResponse.statusCode, Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show();
                }
            }
        );

        requestQueue.add(request);
    }
}
