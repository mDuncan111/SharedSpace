package com.example.androidexample;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

/**
 * RecyclerView adapter for displaying issues.
 * Used by both roommates (viewing their own issues) and RAs (viewing all building issues).
 */
public class IssueAdapter extends RecyclerView.Adapter<IssueAdapter.IssueViewHolder> {

    private final List<Issue> issueList;
    private final boolean isRAView;
    private final OnIssueActionListener listener;

    /**
     * Interface for handling issue actions (for RA functionality).
     */
    public interface OnIssueActionListener {
        void onStatusChange(Issue issue, String newStatus);
        void onViewDetails(Issue issue);
    }

    /**
     * Constructs an IssueAdapter.
     *
     * @param issueList the list of issues to display
     * @param isRAView true if this is the RA view (shows more options), false for roommate view
     * @param listener callback for issue actions
     */
    public IssueAdapter(List<Issue> issueList, boolean isRAView, OnIssueActionListener listener) {
        this.issueList = issueList;
        this.isRAView = isRAView;
        this.listener = listener;
    }

    @NonNull
    @Override
    public IssueViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_issue, parent, false);
        return new IssueViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull IssueViewHolder holder, int position) {
        Issue issue = issueList.get(position);

        holder.tvTitle.setText(issue.getTitle());
        holder.tvDescription.setText(issue.getDescription());
        holder.tvCategory.setText(issue.getFormattedCategory());
        holder.tvStatus.setText(issue.getFormattedStatus());
        holder.tvCreatedAt.setText("Submitted: " + formatDate(issue.getCreatedAt()));

        // Set status background color
        setStatusColor(holder.tvStatus, issue.getStatus());

        // Set priority indicator color
        setPriorityColor(holder.tvPriority, issue.getPriority());
        holder.tvPriority.setText(issue.getPriority());

        // Show/hide RA-specific elements
        if (isRAView) {
            holder.tvApartmentNumber.setVisibility(View.VISIBLE);
            holder.tvApartmentNumber.setText("Apt: " + issue.getApartmentNumber());

            holder.tvSubmittedBy.setVisibility(View.VISIBLE);
            holder.tvSubmittedBy.setText("Submitted by: " + issue.getCreatedByName());

            holder.btnUpdateStatus.setVisibility(View.VISIBLE);

            // Update button text FIRST based on current status
            updateButtonText(holder.btnUpdateStatus, issue.getStatus());

            // Then set click listener
            holder.btnUpdateStatus.setOnClickListener(v -> {
                if (listener != null) {
                    String currentStatus = issue.getStatus();
                    String newStatus;
                    if ("OPEN".equalsIgnoreCase(currentStatus)) {
                        // For OPEN status, pass CLOSED to trigger the resolve dialog
                        newStatus = "CLOSED";
                    } else {
                        newStatus = "CLOSED";
                    }
                    listener.onStatusChange(issue, newStatus);
                }
            });
        } else {
            holder.tvApartmentNumber.setVisibility(View.GONE);
            holder.tvSubmittedBy.setVisibility(View.GONE);
            holder.btnUpdateStatus.setVisibility(View.GONE);
        }

        // Show assigned RA if available
        if (issue.getAssignedRAName() != null && !issue.getAssignedRAName().isEmpty()) {
            holder.tvAssignedRA.setVisibility(View.VISIBLE);
            holder.tvAssignedRA.setText("Assigned to: " + issue.getAssignedRAName());
        } else {
            holder.tvAssignedRA.setVisibility(View.GONE);
        }

        // Show resolution notes if resolved
        if (issue.getResolutionNotes() != null && !issue.getResolutionNotes().isEmpty()) {
            holder.tvResolutionNotes.setVisibility(View.VISIBLE);
            holder.tvResolutionNotes.setText("Resolution: " + issue.getResolutionNotes());
        } else {
            holder.tvResolutionNotes.setVisibility(View.GONE);
        }

        // Click listener for details
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onViewDetails(issue);
            }
        });
    }

    @Override
    public int getItemCount() {
        return issueList.size();
    }

    private void setStatusColor(TextView textView, String status) {
        if (status == null) {
            textView.setBackgroundColor(Color.parseColor("#2196F3"));
            return;
        }
        switch (status.toUpperCase()) {
            case "OPEN":
                textView.setBackgroundColor(Color.parseColor("#2196F3"));
                break;
            case "IN_PROGRESS":
                textView.setBackgroundColor(Color.parseColor("#FF9800"));
                break;
            case "RESOLVED":
                textView.setBackgroundColor(Color.parseColor("#4CAF50"));
                break;
            case "CLOSED":
                textView.setBackgroundColor(Color.parseColor("#9E9E9E"));
                break;
            default:
                textView.setBackgroundColor(Color.parseColor("#2196F3"));
        }
    }

    private void setPriorityColor(TextView textView, String priority) {
        if (priority == null) {
            textView.setBackgroundColor(Color.parseColor("#4CAF50"));
            return;
        }
        switch (priority.toUpperCase()) {
            case "LOW":
                textView.setBackgroundColor(Color.parseColor("#4CAF50"));
                break;
            case "MEDIUM":
                textView.setBackgroundColor(Color.parseColor("#FF9800"));
                break;
            case "HIGH":
                textView.setBackgroundColor(Color.parseColor("#F44336"));
                break;
            case "URGENT":
                textView.setBackgroundColor(Color.parseColor("#9C27B0"));
                break;
            default:
                textView.setBackgroundColor(Color.parseColor("#4CAF50"));
        }
    }

    private void updateButtonText(Button button, String status) {
        if (status == null) {
            button.setText("Resolve");
            button.setEnabled(true);
            return;
        }
        switch (status.toUpperCase()) {
            case "OPEN":
                button.setText("Resolve");
                button.setEnabled(true);
                break;
            case "CLOSED":
                button.setText("Closed");
                button.setEnabled(false);
                break;
            default:
                button.setText("Resolve");
                button.setEnabled(true);
        }
    }

    private String formatDate(String dateString) {
        if (dateString == null) return "Unknown";
        if (dateString.length() >= 10) {
            return dateString.substring(0, 10);
        }
        return dateString;
    }

    /**
     * ViewHolder for issue items.
     */
    static class IssueViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle;
        TextView tvDescription;
        TextView tvCategory;
        TextView tvStatus;
        TextView tvPriority;
        TextView tvApartmentNumber;
        TextView tvSubmittedBy;
        TextView tvAssignedRA;
        TextView tvCreatedAt;
        TextView tvResolutionNotes;
        Button btnUpdateStatus;

        IssueViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvIssueTitle);
            tvDescription = itemView.findViewById(R.id.tvIssueDescription);
            tvCategory = itemView.findViewById(R.id.tvIssueCategory);
            tvStatus = itemView.findViewById(R.id.tvIssueStatus);
            tvPriority = itemView.findViewById(R.id.tvIssuePriority);
            tvApartmentNumber = itemView.findViewById(R.id.tvIssueApartment);
            tvSubmittedBy = itemView.findViewById(R.id.tvIssueSubmittedBy);
            tvAssignedRA = itemView.findViewById(R.id.tvIssueAssignedRA);
            tvCreatedAt = itemView.findViewById(R.id.tvIssueCreatedAt);
            tvResolutionNotes = itemView.findViewById(R.id.tvIssueResolution);
            btnUpdateStatus = itemView.findViewById(R.id.btnIssueUpdateStatus);
        }
    }
}

