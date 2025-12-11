package com.example.androidexample;

import android.app.AlertDialog;
import android.graphics.Color;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import org.json.JSONException;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Adapter for displaying maintenance requests in a RecyclerView for RAs.
 * Allows RAs to update the status of maintenance requests.
 */
public class RAMaintenanceAdapter extends RecyclerView.Adapter<RAMaintenanceAdapter.RAMaintenanceViewHolder> {
    private static final String TAG = "RAMaintenanceAdapter";
    private static final String BASE_URL = "http://coms-3090-029.class.las.iastate.edu:8080";

    private final List<MaintenanceRequest> requests;
    private final RequestQueue requestQueue;

    /**
     * Constructs a RAMaintenanceAdapter.
     *
     * @param requests the list of maintenance requests to display
     * @param requestQueue the Volley request queue for network operations
     */
    public RAMaintenanceAdapter(List<MaintenanceRequest> requests, RequestQueue requestQueue) {
        this.requests = requests;
        this.requestQueue = requestQueue;
    }

    @NonNull
    @Override
    public RAMaintenanceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_ra_maintenance_request, parent, false);
        return new RAMaintenanceViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RAMaintenanceViewHolder holder, int position) {
        MaintenanceRequest request = requests.get(position);

        holder.tvRequestTitle.setText(request.getTitle());
        holder.tvApartmentNumber.setText("Apartment: " + request.getApartmentNumber());
        holder.tvCreatedBy.setText("Created by: " + request.getCreatedByName());
        holder.tvDescription.setText(request.getDescription());
        holder.tvPriority.setText(request.getPriority());
        holder.tvStatus.setText(request.getStatus());

        // Format and display creation date
        String createdAt = formatDate(request.getCreatedAt());
        holder.tvCreatedAt.setText(createdAt);

    /**
     * Sets the background color of the status view based on the request status.
     *
     * @param statusView the TextView displaying the status
     * @param status the status string (PENDING, IN_PROGRESS, COMPLETED, CANCELLED)
     */
        // Set status background color
        setStatusColor(holder.tvStatus, request.getStatus());

        // Set priority background color
        setPriorityColor(holder.tvPriority, request.getPriority());

        // Handle update status button click
        holder.btnUpdateStatus.setOnClickListener(v -> showStatusDialog(holder.itemView, request, position));
    }

    private void setStatusColor(TextView statusView, String status) {
        // Normalize status for comparison (handle both "IN_PROGRESS" and "IN PROGRESS")
        String normalizedStatus = status.replace("_", " ").toUpperCase();

        switch (normalizedStatus) {
            case "PENDING":
                statusView.setBackgroundColor(Color.parseColor("#FFA500")); // Orange
    /**
     * Sets the background and text color of the priority view based on priority level.
     *
     * @param priorityView the TextView displaying the priority
     * @param priority the priority level (HIGH, MEDIUM, LOW)
     */
                break;
            case "IN PROGRESS":
                statusView.setBackgroundColor(Color.parseColor("#2196F3")); // Blue
                break;
            case "COMPLETED":
                statusView.setBackgroundColor(Color.parseColor("#4CAF50")); // Green
                break;
            case "CANCELLED":
                statusView.setBackgroundColor(Color.parseColor("#F44336")); // Red
                break;
            default:
                statusView.setBackgroundColor(Color.parseColor("#9E9E9E")); // Gray
                break;
        }
    }

    private void setPriorityColor(TextView priorityView, String priority) {
        switch (priority.toUpperCase()) {
            case "HIGH":
                priorityView.setBackgroundColor(Color.parseColor("#FFCDD2")); // Light red
                priorityView.setTextColor(Color.parseColor("#D32F2F")); // Dark red
                break;
            case "MEDIUM":
                priorityView.setBackgroundColor(Color.parseColor("#FFF9C4")); // Light yellow
                priorityView.setTextColor(Color.parseColor("#F57C00")); // Dark orange
                break;
            case "LOW":
                priorityView.setBackgroundColor(Color.parseColor("#C8E6C9")); // Light green
                priorityView.setTextColor(Color.parseColor("#388E3C")); // Dark green
                break;
            default:
                priorityView.setBackgroundColor(Color.parseColor("#EEEEEE"));
                priorityView.setTextColor(Color.parseColor("#000000"));
                break;
        }
    }

    private String formatDate(String dateString) {
        if (dateString == null || dateString.equals("N/A") || dateString.isEmpty()) {
            return "";
        }
        try {
            // Parse ISO date format
            SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault());
            SimpleDateFormat outputFormat = new SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault());
            Date date = inputFormat.parse(dateString);
            return date != null ? outputFormat.format(date) : dateString;
        } catch (Exception e) {
            return dateString;
        }
    }

    private void showStatusDialog(View view, MaintenanceRequest request, int position) {
        String[] statuses = {"PENDING", "IN PROGRESS", "COMPLETED", "CANCELLED"};
        int currentIndex = 0;

        // Find current status index - normalize for comparison
        String currentStatus = request.getStatus().replace("_", " ").toUpperCase();
        for (int i = 0; i < statuses.length; i++) {
            if (statuses[i].equalsIgnoreCase(currentStatus)) {
                currentIndex = i;
                break;
            }
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(view.getContext());
        builder.setTitle("Update Status for: " + request.getTitle());
        builder.setSingleChoiceItems(statuses, currentIndex, (dialog, which) -> {
            String newStatus = statuses[which];
            updateRequestStatus(view, request.getId(), newStatus, position);
            dialog.dismiss();
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.create().show();
    }

    private void updateRequestStatus(View view, long requestId, String newStatus, int position) {
        String url = BASE_URL + "/maintenance-requests/" + requestId + "/status";

        // Convert "IN PROGRESS" to "IN_PROGRESS" for backend compatibility
        String backendStatus = newStatus.replace(" ", "_");

        Log.d(TAG, "Updating request ID: " + requestId + " to status: " + backendStatus);
        Log.d(TAG, "Update URL: " + url);

        JSONObject jsonBody = new JSONObject();
        try {
            jsonBody.put("status", backendStatus);
            Log.d(TAG, "Request body: " + jsonBody.toString());
        } catch (JSONException e) {
            Log.e(TAG, "Error creating JSON body", e);
            Toast.makeText(view.getContext(), "Error creating request", Toast.LENGTH_SHORT).show();
            return;
        }

        JsonObjectRequest request = new JsonObjectRequest(
            Request.Method.PUT,
            url,
            jsonBody,
            response -> {
                Log.d(TAG, "Status updated successfully: " + response.toString());
                Toast.makeText(view.getContext(), "Status updated to " + newStatus, Toast.LENGTH_SHORT).show();

                // Update the local request object
                try {
                    MaintenanceRequest updatedRequest = requests.get(position);

                    // Get the updated status from response, or use what we sent
                    String responseStatus = response.optString("status", backendStatus);
                    String updatedAt = response.optString("updatedAt", "N/A");

                    // Create a new MaintenanceRequest with updated values
                    MaintenanceRequest newRequest = new MaintenanceRequest(
                        updatedRequest.getId(),
                        updatedRequest.getTitle(),
                        updatedRequest.getDescription(),
                        responseStatus,
                        updatedRequest.getPriority(),
                        updatedRequest.getApartmentNumber(),
                        updatedRequest.getCreatedAt(),
                        updatedAt,
                        response.optString("completedAt", "N/A"),
                        updatedRequest.getCreatedByName()
                    );

                    // If status is COMPLETED or CANCELLED, remove it from the list
                    if ("COMPLETED".equalsIgnoreCase(newStatus) || "CANCELLED".equalsIgnoreCase(newStatus)) {
                        requests.remove(position);
                        notifyItemRemoved(position);
                        notifyItemRangeChanged(position, requests.size());
                        Toast.makeText(view.getContext(), "Request marked as " + newStatus + " and removed from list", Toast.LENGTH_SHORT).show();
                    } else {
                        // Otherwise update it in place
                        requests.set(position, newRequest);
                        notifyItemChanged(position);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error updating local data", e);
                    notifyItemChanged(position);
                }
            },
            error -> {
                Log.e(TAG, "Error updating status: " + error.toString(), error);
                if (error.networkResponse != null) {
                    Log.e(TAG, "Error code: " + error.networkResponse.statusCode);
                    String errorBody = new String(error.networkResponse.data);
                    Log.e(TAG, "Error response body: " + errorBody);
                    Toast.makeText(view.getContext(), "Error " + error.networkResponse.statusCode + ": " + errorBody, Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(view.getContext(), "Network error", Toast.LENGTH_SHORT).show();
                }
            }
        );

        requestQueue.add(request);
    }

    @Override
    public int getItemCount() {
        return requests.size();
    }

    static class RAMaintenanceViewHolder extends RecyclerView.ViewHolder {
        final TextView tvRequestTitle;
        final TextView tvApartmentNumber;
        final TextView tvCreatedBy;
        final TextView tvDescription;
        final TextView tvPriority;
        final TextView tvStatus;
        final TextView tvCreatedAt;
        final Button btnUpdateStatus;

        RAMaintenanceViewHolder(View itemView) {
            super(itemView);
            tvRequestTitle = itemView.findViewById(R.id.tvRequestTitle);
            tvApartmentNumber = itemView.findViewById(R.id.tvApartmentNumber);
            tvCreatedBy = itemView.findViewById(R.id.tvCreatedBy);
            tvDescription = itemView.findViewById(R.id.tvDescription);
            tvPriority = itemView.findViewById(R.id.tvPriority);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvCreatedAt = itemView.findViewById(R.id.tvCreatedAt);
            btnUpdateStatus = itemView.findViewById(R.id.btnUpdateStatus);
        }
    }
}

