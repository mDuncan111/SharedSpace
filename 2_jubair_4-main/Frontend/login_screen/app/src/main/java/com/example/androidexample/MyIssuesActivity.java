package com.example.androidexample;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Activity for roommates to view their submitted issues.
 * Roommates can only see issues they have submitted.
 */
public class MyIssuesActivity extends AppCompatActivity implements IssueAdapter.OnIssueActionListener {

    private static final String TAG = "MyIssues";

    private RecyclerView recyclerView;
    private IssueAdapter adapter;
    private List<Issue> issueList;
    private TextView tvNoIssues;
    private Button btnBack;

    private TokenManager tokenManager;
    private RequestQueue requestQueue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_issues);

        tokenManager = new TokenManager(this);
        requestQueue = Volley.newRequestQueue(this);

        if (!tokenManager.isLoggedIn()) {
            Toast.makeText(this, "Please log in first", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initializeViews();
        setupRecyclerView();
        fetchMyIssues();
    }

    @Override
    protected void onResume() {
        super.onResume();
        fetchMyIssues();
    }

    private void initializeViews() {
        recyclerView = findViewById(R.id.recyclerViewMyIssues);
        tvNoIssues = findViewById(R.id.tvNoIssues);
        btnBack = findViewById(R.id.btnBackFromMyIssues);

        btnBack.setOnClickListener(v -> finish());
    }

    private void setupRecyclerView() {
        issueList = new ArrayList<>();
        adapter = new IssueAdapter(issueList, false, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    private void fetchMyIssues() {
        String userEmail = tokenManager.getEmail();
        if (userEmail == null) {
            Toast.makeText(this, "User email not found", Toast.LENGTH_SHORT).show();
            return;
        }

        // Use the new Issue Report API - fetch issues reported by the current user
        String url = ApiConfig.getIssueReportsReportedByMeUrl();
        Log.d(TAG, "Fetching my issues from: " + url);

        JsonArrayRequest request = new JsonArrayRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    issueList.clear();
                    Log.d(TAG, "Received " + response.length() + " issues");

                    try {
                        for (int i = 0; i < response.length(); i++) {
                            JSONObject obj = response.getJSONObject(i);
                            Issue issue = parseIssue(obj);
                            issueList.add(issue);
                        }

                        adapter.notifyDataSetChanged();
                        updateEmptyState();

                    } catch (JSONException e) {
                        Log.e(TAG, "Error parsing issues", e);
                        Toast.makeText(this, "Error loading issues", Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    Log.e(TAG, "Error fetching issues", error);
                    Toast.makeText(this, "Failed to load issues", Toast.LENGTH_SHORT).show();
                    updateEmptyState();
                }
        ) {
            @Override
            public Map<String, String> getHeaders() {
                Map<String, String> headers = new HashMap<>();
                String token = tokenManager.getToken();
                if (token != null) {
                    headers.put("Authorization", "Bearer " + token);
                }
                return headers;
            }
        };

        requestQueue.add(request);
    }

    private Issue parseIssue(JSONObject obj) throws JSONException {
        return new Issue(
                obj.optLong("id", 0),
                obj.optString("title", ""),
                obj.optString("description", ""),
                obj.optString("category", "OTHER"),
                obj.optString("status", "OPEN"),
                obj.optString("priority", "LOW"),
                obj.optLong("apartmentId", 0),
                obj.optString("apartmentNumber", ""),
                obj.optString("buildingName", ""),
                obj.optString("createdByEmail", ""),
                obj.optString("createdByName", ""),
                obj.optString("assignedRAEmail", ""),
                obj.optString("assignedRAName", ""),
                obj.optLong("assignedToId", 0),
                obj.optString("createdAt", ""),
                obj.optString("updatedAt", ""),
                obj.optString("resolvedAt", ""),
                obj.optString("resolutionNotes", "")
        );
    }

    private void updateEmptyState() {
        if (issueList.isEmpty()) {
            tvNoIssues.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            tvNoIssues.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onStatusChange(Issue issue, String newStatus) {
        // Roommates cannot change status
    }

    @Override
    public void onViewDetails(Issue issue) {
        Toast.makeText(this, "Issue: " + issue.getTitle(), Toast.LENGTH_SHORT).show();
    }
}

