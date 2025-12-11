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
 * Activity for roommates to view announcements from their RA.
 * Displays announcements in read-only mode with pinned items shown first.
 */
public class AnnouncementsRoommates extends AppCompatActivity {
    private static final String TAG = "AnnouncementsRoommates";
    private static final String BASE_URL = "http://coms-3090-029.class.las.iastate.edu:8080";

    private RecyclerView recyclerView;
    private AnnouncementRoommatesAdapter adapter;
    private final List<Announcement> announcementsList = new ArrayList<>();
    private RequestQueue requestQueue;
    private String apartmentNumber;

    /**
     * Initializes the announcements view for roommates.
     *
     * @param savedInstanceState saved state bundle
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_announcements_roommates);

        // Get apartment number and email from token manager
        TokenManager tokenManager = new TokenManager(this);
        apartmentNumber = tokenManager.getApartmentNumber();

        requestQueue = Volley.newRequestQueue(this);

        // Setup RecyclerView
        recyclerView = findViewById(R.id.recyclerViewRoommateAnnouncements);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AnnouncementRoommatesAdapter(announcementsList, this);
        recyclerView.setAdapter(adapter);

        // Setup back button
        Button btnBack = findViewById(R.id.btnAnnouncementsRoommatesBack);
        btnBack.setOnClickListener(v -> finish());
    /**
     * Fetches announcements for the user's apartment from the backend API.
     * Sorts announcements to display pinned items first.
     */

        if (apartmentNumber != null && !apartmentNumber.isEmpty()) {
            fetchAnnouncements();
        } else {
            Toast.makeText(this, "Apartment number not found", Toast.LENGTH_SHORT).show();
            Log.e(TAG, "Apartment number is null or empty");
        }
    }

    private void fetchAnnouncements() {
        String url = BASE_URL + "/announcements/" + apartmentNumber;
        Log.d(TAG, "Fetching announcements from: " + url);

        JsonArrayRequest request = new JsonArrayRequest(
            Request.Method.GET,
            url,
            null,
            response -> {
                announcementsList.clear();
                Log.d(TAG, "Response received: " + response.toString());

                try {
                    for (int i = 0; i < response.length(); i++) {
                        JSONObject obj = response.getJSONObject(i);
                        Announcement announcement = new Announcement(
                            obj.getLong("id"),
                            obj.getString("title"),
                            obj.getString("content"),
                            obj.optString("raEmail", ""),
                            obj.optString("apartmentNumber", apartmentNumber),
                            obj.optString("expiryDate", ""),
                            obj.optBoolean("pinned", false),
                            obj.optString("createdAt", ""),
                            obj.optString("updatedAt", "")
                        );
                        announcementsList.add(announcement);
                    }
                    // Sort to show pinned announcements first
                    announcementsList.sort((a, b) -> Boolean.compare(b.isPinned(), a.isPinned()));
                    adapter.notifyDataSetChanged();
                    Log.d(TAG, "Loaded " + announcementsList.size() + " announcements");
                } catch (JSONException e) {
                    Log.e(TAG, "Error parsing announcements: " + e.getMessage());
                    Toast.makeText(this, "Error loading announcements", Toast.LENGTH_SHORT).show();
                }
            },
            error -> {
                Log.e(TAG, "Error fetching announcements: " + error.getMessage());
                Toast.makeText(this, "Failed to load announcements", Toast.LENGTH_SHORT).show();
            }
        );

        requestQueue.add(request);
    }
}
