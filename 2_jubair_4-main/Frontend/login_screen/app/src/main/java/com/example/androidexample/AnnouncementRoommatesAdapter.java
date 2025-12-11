package com.example.androidexample;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Adapter for displaying announcements in a read-only view for roommates.
 * Shows announcement details and pin indicators without edit/delete capabilities.
 */
public class AnnouncementRoommatesAdapter extends RecyclerView.Adapter<AnnouncementRoommatesAdapter.AnnouncementViewHolder> {
    private static final String TAG = "AnnouncementRoommatesAdapter";

    private final List<Announcement> announcements;
    private final Context context;

    /**
     * Constructs an AnnouncementRoommatesAdapter.
     *
     * @param announcements the list of announcements to display
     * @param context the application context
     */
    public AnnouncementRoommatesAdapter(List<Announcement> announcements, Context context) {
        this.announcements = announcements;
        this.context = context;
    }

    @NonNull
    @Override
    public AnnouncementViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_announcement_roommates, parent, false);
        return new AnnouncementViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AnnouncementViewHolder holder, int position) {
        Announcement announcement = announcements.get(position);

        holder.tvTitle.setText(announcement.getTitle());
        holder.tvContent.setText(announcement.getContent());

        String expiryDate = formatDate(announcement.getExpiryDate());
        holder.tvExpiryDate.setText("Expires: " + expiryDate);

        // Show pin indicator if announcement is pinned
        if (announcement.isPinned()) {
            holder.ivPinIndicator.setVisibility(View.VISIBLE);
        } else {
            holder.ivPinIndicator.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return announcements.size();
    }

    /**
     * Formats a date string from ISO format to a user-friendly display format.
     *
     * @param dateString the date string in ISO 8601 format (yyyy-MM-dd'T'HH:mm:ss)
     * @return formatted date string in "MMM dd, yyyy" format, or the original string if parsing fails
     */
    private String formatDate(String dateString) {
        if (dateString == null || dateString.isEmpty()) {
            return "Not specified";
        }
        try {
            // Parse the ISO format date
            SimpleDateFormat isoFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault());
            Date date = isoFormat.parse(dateString);
            SimpleDateFormat displayFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
            return displayFormat.format(date);
        } catch (Exception e) {
            return dateString;
        }
    }

    /**
     * ViewHolder for displaying announcement items in the RecyclerView.
     */
    public static class AnnouncementViewHolder extends RecyclerView.ViewHolder {
        public TextView tvTitle;
        public TextView tvContent;
        public TextView tvExpiryDate;
        public ImageView ivPinIndicator;

        public AnnouncementViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvAnnouncementRoommatesTitle);
            tvContent = itemView.findViewById(R.id.tvAnnouncementRoommatesContent);
            tvExpiryDate = itemView.findViewById(R.id.tvAnnouncementRoommatesExpiryDate);
            ivPinIndicator = itemView.findViewById(R.id.ivPinIndicator);
        }
    }
}

