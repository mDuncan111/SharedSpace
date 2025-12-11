package com.example.androidexample;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Adapter for displaying maintenance requests in a RecyclerView for roommates.
 * Provides read-only view of maintenance request status and details.
 */
public class MaintenanceRequestAdapter extends RecyclerView.Adapter<MaintenanceRequestAdapter.MaintenanceViewHolder> {
    private final List<MaintenanceRequest> requests;

    /**
     * Constructs a MaintenanceRequestAdapter.
     *
     * @param requests the list of maintenance requests to display
     */
    public MaintenanceRequestAdapter(List<MaintenanceRequest> requests) {
        this.requests = requests;
    }

    @NonNull
    @Override
    public MaintenanceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_maintenance_request, parent, false);
        return new MaintenanceViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MaintenanceViewHolder holder, int position) {
        MaintenanceRequest request = requests.get(position);
        holder.tvRequestTitle.setText(request.getTitle());
        holder.tvApartmentNumber.setText(holder.itemView.getContext()
                .getString(R.string.apartment_label, request.getApartmentNumber()));
        holder.tvDescription.setText(request.getDescription());
        holder.tvPriority.setText(holder.itemView.getContext()
                .getString(R.string.priority_label, request.getPriority()));
        holder.tvStatus.setText(request.getStatus());

        // Format and display creation date
        String createdAt = formatDate(request.getCreatedAt());
        if (!createdAt.isEmpty()) {
            holder.tvCreatedAt.setText("Created: " + createdAt);
            holder.tvCreatedAt.setVisibility(View.VISIBLE);
        } else {
            holder.tvCreatedAt.setVisibility(View.GONE);
        }

        // Set status background color
        setStatusColor(holder.tvStatus, request.getStatus());

    /**
     * Sets the background color of the status view based on the request status.
     *
     * @param statusView the TextView displaying the status
     * @param status the status string (PENDING, IN_PROGRESS, COMPLETED, CANCELLED)
     */
        // Set priority background color
        setPriorityColor(holder.tvPriority, request.getPriority());
    }

    @Override
    public int getItemCount() {
        return requests.size();
    }

    private void setStatusColor(TextView statusView, String status) {
        // Normalize status for comparison (handle both "IN_PROGRESS" and "IN PROGRESS")
        String normalizedStatus = status.replace("_", " ").toUpperCase();

        switch (normalizedStatus) {
            case "PENDING":
                statusView.setBackgroundColor(Color.parseColor("#FFA500")); // Orange
                break;
    /**
     * Sets the background and text color of the priority view based on priority level.
     *
     * @param priorityView the TextView displaying the priority
     * @param priority the priority level (HIGH, MEDIUM, LOW)
     */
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

    static class MaintenanceViewHolder extends RecyclerView.ViewHolder {
        final TextView tvRequestTitle;
        final TextView tvApartmentNumber;
        final TextView tvDescription;
        final TextView tvPriority;
        final TextView tvStatus;
        final TextView tvCreatedAt;

        MaintenanceViewHolder(View itemView) {
            super(itemView);
            tvRequestTitle = itemView.findViewById(R.id.tvRequestTitle);
            tvApartmentNumber = itemView.findViewById(R.id.tvApartmentNumber);
            tvDescription = itemView.findViewById(R.id.tvDescription);
            tvPriority = itemView.findViewById(R.id.tvPriority);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvCreatedAt = itemView.findViewById(R.id.tvCreatedAt);
        }
    }
}
