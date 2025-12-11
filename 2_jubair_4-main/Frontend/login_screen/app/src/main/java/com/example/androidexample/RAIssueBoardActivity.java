package com.example.androidexample;

import android.app.AlertDialog;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Activity for RAs to view and manage issues when on duty.
 * RAs can see all issues from residents in their assigned building(s).
 * Includes an "on duty" toggle to enable/disable issue visibility.
 */
public class RAIssueBoardActivity extends AppCompatActivity implements IssueAdapter.OnIssueActionListener {

    private static final String TAG = "RAIssueBoard";
    private static final String BASE_URL = "http://coms-3090-029.class.las.iastate.edu:8080";

    private RecyclerView recyclerView;
    private IssueAdapter adapter;
    private List<Issue> issueList;
    private TextView tvNoIssues;
    private TextView tvOnDutyStatus;
    private SwitchCompat switchOnDuty;
    private Button btnBack;
    private Button btnRefresh;

    private TokenManager tokenManager;
    private RequestQueue requestQueue;
    private boolean isOnDuty = false;
    private long currentAssignmentId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ra_issue_board);

        tokenManager = new TokenManager(this);
        requestQueue = Volley.newRequestQueue(this);

        if (!tokenManager.isLoggedIn()) {
            Toast.makeText(this, "Please log in first", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        String role = tokenManager.getRole();
        if (role == null || (!role.equalsIgnoreCase("RA") && !role.equalsIgnoreCase("RESIDENT_ASSISTANT"))) {
            Toast.makeText(this, "Only RAs can access this feature", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initializeViews();
        setupRecyclerView();
        setupListeners();
        checkCurrentDutyStatus();
    }

    private void initializeViews() {
        recyclerView = findViewById(R.id.recyclerViewRAIssues);
        tvNoIssues = findViewById(R.id.tvNoRAIssues);
        tvOnDutyStatus = findViewById(R.id.tvOnDutyStatus);
        switchOnDuty = findViewById(R.id.switchOnDuty);
        btnBack = findViewById(R.id.btnBackFromRAIssues);
        btnRefresh = findViewById(R.id.btnRefreshRAIssues);
    }

    private void setupRecyclerView() {
        issueList = new ArrayList<>();
        adapter = new IssueAdapter(issueList, true, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());

        btnRefresh.setOnClickListener(v -> {
            if (isOnDuty) {
                fetchBuildingIssues();
            }
        });

        switchOnDuty.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked && !isOnDuty) {
                // Going on duty - create assignment
                createOnDutyAssignment();
            } else if (!isChecked && isOnDuty) {
                // Going off duty - cancel assignment
                cancelOnDutyAssignment();
            }
        });
    }

    private void checkCurrentDutyStatus() {
        String raEmail = tokenManager.getEmail();
        if (raEmail == null) return;

        String url = BASE_URL + "/api/ra-on-duty/check/email/" + raEmail;
        Log.d(TAG, "Checking duty status: " + url);

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    // Response format: { "isOnDuty": true/false, "email": "..." }
                    boolean onDuty = response.optBoolean("isOnDuty", false);
                    isOnDuty = onDuty;
                    switchOnDuty.setChecked(onDuty);
                    updateOnDutyStatus();
                    if (onDuty) {
                        fetchBuildingIssues();
                    }
                },
                error -> {
                    Log.e(TAG, "Error checking duty status", error);
                    // Default to off duty
                    isOnDuty = false;
                    updateOnDutyStatus();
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

    private void createOnDutyAssignment() {
        String url = BASE_URL + "/api/ra-on-duty";

        try {
            JSONObject jsonBody = new JSONObject();
            jsonBody.put("raEmail", tokenManager.getEmail());
            // The backend should handle start/end times

            Log.d(TAG, "Creating on-duty assignment");

            JsonObjectRequest request = new JsonObjectRequest(
                    Request.Method.POST,
                    url,
                    jsonBody,
                    response -> {
                        Log.d(TAG, "On-duty assignment created: " + response.toString());
                        currentAssignmentId = response.optLong("id", -1);
                        isOnDuty = true;
                        updateOnDutyStatus();
                        fetchBuildingIssues();
                        Toast.makeText(this, "You are now on duty", Toast.LENGTH_SHORT).show();
                    },
                    error -> {
                        Log.e(TAG, "Error creating on-duty assignment", error);
                        switchOnDuty.setChecked(false);
                        isOnDuty = false;
                        Toast.makeText(this, "Failed to go on duty", Toast.LENGTH_SHORT).show();
                    }
            ) {
                @Override
                public Map<String, String> getHeaders() {
                    Map<String, String> headers = new HashMap<>();
                    headers.put("Content-Type", "application/json");
                    String token = tokenManager.getToken();
                    if (token != null) {
                        headers.put("Authorization", "Bearer " + token);
                    }
                    return headers;
                }
            };

            requestQueue.add(request);

        } catch (JSONException e) {
            Log.e(TAG, "Error creating on-duty request", e);
        }
    }

    private void cancelOnDutyAssignment() {
        if (currentAssignmentId == -1) {
            isOnDuty = false;
            updateOnDutyStatus();
            issueList.clear();
            adapter.notifyDataSetChanged();
            updateEmptyState();
            return;
        }

        String url = BASE_URL + "/api/ra-on-duty/" + currentAssignmentId + "/cancel";

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.POST,
                url,
                null,
                response -> {
                    Log.d(TAG, "On-duty assignment cancelled");
                    isOnDuty = false;
                    currentAssignmentId = -1;
                    updateOnDutyStatus();
                    issueList.clear();
                    adapter.notifyDataSetChanged();
                    updateEmptyState();
                    Toast.makeText(this, "You are now off duty", Toast.LENGTH_SHORT).show();
                },
                error -> {
                    Log.e(TAG, "Error cancelling on-duty assignment", error);
                    switchOnDuty.setChecked(true);
                    Toast.makeText(this, "Failed to go off duty", Toast.LENGTH_SHORT).show();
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

    private void updateOnDutyStatus() {
        if (isOnDuty) {
            tvOnDutyStatus.setText("You are ON DUTY");
            tvOnDutyStatus.setTextColor(getResources().getColor(android.R.color.holo_green_light));
            btnRefresh.setVisibility(View.VISIBLE);
        } else {
            tvOnDutyStatus.setText("You are OFF DUTY");
            tvOnDutyStatus.setTextColor(getResources().getColor(android.R.color.holo_red_light));
            btnRefresh.setVisibility(View.GONE);
        }
    }

    private void fetchBuildingIssues() {
        String raEmail = tokenManager.getEmail();
        if (raEmail == null) {
            Toast.makeText(this, "User email not found", Toast.LENGTH_SHORT).show();
            return;
        }

        // Use the new Issue Report API - fetch active issues (assigned to me)
        String url = ApiConfig.getIssueReportsAssignedToMeUrl();
        Log.d(TAG, "Fetching assigned issues from: " + url);

        JsonArrayRequest request = new JsonArrayRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    issueList.clear();
                    Log.d(TAG, "Received " + response.length() + " assigned issues");

                    try {
                        for (int i = 0; i < response.length(); i++) {
                            JSONObject obj = response.getJSONObject(i);
                            Issue issue = parseIssue(obj);
                            if (!"CLOSED".equalsIgnoreCase(issue.getStatus())) {
                                issueList.add(issue);
                            }
                        }

                        // Also fetch active issues if none assigned
                        if (issueList.isEmpty()) {
                            fetchActiveIssues();
                        } else {
                            adapter.notifyDataSetChanged();
                            updateEmptyState();
                        }

                    } catch (JSONException e) {
                        Log.e(TAG, "Error parsing issues", e);
                        Toast.makeText(this, "Error loading issues", Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    Log.e(TAG, "Error fetching assigned issues, trying active issues", error);
                    // Fallback to fetching all active issues
                    fetchActiveIssues();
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

    private void fetchActiveIssues() {
        // Use the new Issue Report API - fetch all active issues (OPEN + IN_PROGRESS)
        String url = ApiConfig.getActiveIssueReportsUrl();
        Log.d(TAG, "Fetching active issues from: " + url);

        JsonArrayRequest request = new JsonArrayRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    issueList.clear();
                    Log.d(TAG, "Received " + response.length() + " active issues");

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
                    Log.e(TAG, "Error fetching active issues", error);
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
        if (!isOnDuty) {
            tvNoIssues.setText("Toggle 'On Duty' to view issues");
            tvNoIssues.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else if (issueList.isEmpty()) {
            tvNoIssues.setText("No open issues in your building");
            tvNoIssues.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            tvNoIssues.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onStatusChange(Issue issue, String newStatus) {
        if ("CLOSED".equalsIgnoreCase(newStatus)) {
            // Show resolution dialog for closing issues
            closeIssue(issue.getId());
        } else {
            updateIssueStatus(issue.getId(), newStatus, null);
        }
    }

    private void showResolutionDialog(Issue issue) {
        // This method is no longer used - resolution happens in closeIssue
    }

    private void resolveIssue(long issueId, String resolutionNotes) {
        // This method is no longer used - resolution happens in closeIssue
    }

    private void closeIssue(long issueId) {
        // Show dialog to get resolution notes using custom layout
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Resolve Issue");

        // Inflate custom layout for resolution notes
        android.view.LayoutInflater inflater = android.view.LayoutInflater.from(this);
        android.view.View dialogView = inflater.inflate(R.layout.dialog_resolution_notes, null);
        builder.setView(dialogView);

        final EditText etResolutionNotes = dialogView.findViewById(R.id.etResolutionNotes);

        builder.setPositiveButton("Resolve", (dialog, which) -> {
            String resolution = etResolutionNotes.getText().toString().trim();
            if (resolution.isEmpty()) {
                Toast.makeText(this, "Please enter resolution notes", Toast.LENGTH_SHORT).show();
                return;
            }

            // Use the resolve endpoint: POST /api/issue-reports/{id}/resolve
            String url = ApiConfig.getResolveIssueReportUrl(issueId);

            Log.d(TAG, "Resolving issue " + issueId + " with notes: " + resolution);

            try {
                JSONObject jsonBody = new JSONObject();
                jsonBody.put("resolution", resolution);

                JsonObjectRequest request = new JsonObjectRequest(
                        Request.Method.POST,
                        url,
                        jsonBody,
                        response -> {
                            Log.d(TAG, "Issue resolved successfully");
                            Toast.makeText(RAIssueBoardActivity.this, "Issue resolved", Toast.LENGTH_SHORT).show();
                            fetchBuildingIssues();
                        },
                        error -> {
                            Log.e(TAG, "Error resolving issue", error);
                            Toast.makeText(RAIssueBoardActivity.this, "Failed to resolve issue", Toast.LENGTH_SHORT).show();
                        }
                ) {
                    @Override
                    public Map<String, String> getHeaders() {
                        Map<String, String> headers = new HashMap<>();
                        headers.put("Content-Type", "application/json");
                        String token = tokenManager.getToken();
                        if (token != null) {
                            headers.put("Authorization", "Bearer " + token);
                        }
                        return headers;
                    }
                };

                requestQueue.add(request);

            } catch (JSONException e) {
                Log.e(TAG, "Error creating resolve request", e);
                Toast.makeText(this, "Error resolving issue", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());

        builder.show();
    }

    private void updateIssueStatus(long issueId, String newStatus, String resolutionNotes) {
        // Use the update endpoint for general status updates: PUT /api/issue-reports/{id}
        String url = ApiConfig.getUpdateIssueReportUrl(issueId);

        try {
            JSONObject jsonBody = new JSONObject();
            jsonBody.put("status", newStatus);
            jsonBody.put("assignedRAEmail", tokenManager.getEmail());
            if (resolutionNotes != null) {
                jsonBody.put("resolutionNotes", resolutionNotes);
            }

            Log.d(TAG, "Updating issue " + issueId + " to status: " + newStatus);

            JsonObjectRequest request = new JsonObjectRequest(
                    Request.Method.PUT,
                    url,
                    jsonBody,
                    response -> {
                        Log.d(TAG, "Issue status updated successfully");
                        Toast.makeText(this, "Issue updated", Toast.LENGTH_SHORT).show();
                        fetchBuildingIssues();
                    },
                    error -> {
                        Log.e(TAG, "Error updating issue status", error);
                        Toast.makeText(this, "Failed to update issue", Toast.LENGTH_SHORT).show();
                    }
            ) {
                @Override
                public Map<String, String> getHeaders() {
                    Map<String, String> headers = new HashMap<>();
                    headers.put("Content-Type", "application/json");
                    String token = tokenManager.getToken();
                    if (token != null) {
                        headers.put("Authorization", "Bearer " + token);
                    }
                    return headers;
                }
            };

            requestQueue.add(request);

        } catch (JSONException e) {
            Log.e(TAG, "Error creating status update request", e);
            Toast.makeText(this, "Error updating issue", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onViewDetails(Issue issue) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(issue.getTitle());

        StringBuilder details = new StringBuilder();
        details.append("Category: ").append(issue.getFormattedCategory()).append("\n\n");
        details.append("Description:\n").append(issue.getDescription()).append("\n\n");
        details.append("Priority: ").append(issue.getPriority()).append("\n");
        details.append("Status: ").append(issue.getFormattedStatus()).append("\n\n");
        details.append("Apartment: ").append(issue.getApartmentNumber()).append("\n");
        details.append("Submitted by: ").append(issue.getCreatedByName()).append("\n");
        details.append("Submitted: ").append(issue.getCreatedAt()).append("\n");

        if (issue.getAssignedRAName() != null && !issue.getAssignedRAName().isEmpty()) {
            details.append("\nAssigned to: ").append(issue.getAssignedRAName());
        }

        if (issue.getResolutionNotes() != null && !issue.getResolutionNotes().isEmpty()) {
            details.append("\n\nResolution: ").append(issue.getResolutionNotes());
        }

        builder.setMessage(details.toString());
        builder.setPositiveButton("Close", (dialog, which) -> dialog.dismiss());
        builder.show();
    }
}

