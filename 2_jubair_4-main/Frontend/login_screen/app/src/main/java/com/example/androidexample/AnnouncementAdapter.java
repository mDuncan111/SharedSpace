package com.example.androidexample;

import android.app.AlertDialog;
import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.NumberPicker;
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
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Adapter for displaying announcements in a RecyclerView for RA users.
 * Provides functionality to pin, edit, and delete announcements.
 */
public class AnnouncementAdapter extends RecyclerView.Adapter<AnnouncementAdapter.AnnouncementViewHolder> {
    private static final String TAG = "AnnouncementAdapter";
    private static final String BASE_URL = "http://coms-3090-029.class.las.iastate.edu:8080";

    private final List<Announcement> announcements;
    private final RequestQueue requestQueue;
    private final Context context;
    private final String raEmail;
    private final OnAnnouncementChangedListener listener;

    /**
     * Listener interface for announcement change events.
     */
    public interface OnAnnouncementChangedListener {
        /**
         * Called when an announcement has been modified (pinned, edited, or deleted).
         */
        void onAnnouncementChanged();
    }

    /**
     * Constructs an AnnouncementAdapter.
     *
     * @param announcements the list of announcements to display
     * @param requestQueue the Volley request queue for network operations
     * @param context the application context
     * @param raEmail the email of the RA viewing the announcements
     * @param listener listener for announcement change events
     */
    public AnnouncementAdapter(List<Announcement> announcements, RequestQueue requestQueue,
                               Context context, String raEmail, OnAnnouncementChangedListener listener) {
        this.announcements = announcements;
        this.requestQueue = requestQueue;
        this.context = context;
        this.raEmail = raEmail;
        this.listener = listener;
    }

    @NonNull
    @Override
    public AnnouncementViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_announcement, parent, false);
        return new AnnouncementViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AnnouncementViewHolder holder, int position) {
        Announcement announcement = announcements.get(position);

        holder.tvTitle.setText(announcement.getTitle());
        holder.tvContent.setText(announcement.getContent());
        holder.tvApartmentNumber.setText("Apartment: " + announcement.getApartmentNumber());

        String expiryDate = formatDate(announcement.getExpiryDate());
        holder.tvExpiryDate.setText("Expires: " + expiryDate);

        // Update pin button appearance
        updatePinButton(holder.btnPin, announcement.isPinned());

        // Set click listeners
        holder.btnPin.setOnClickListener(v -> togglePin(announcement, holder));
        holder.btnEdit.setOnClickListener(v -> showEditDialog(announcement, position));
        holder.btnDelete.setOnClickListener(v -> showDeleteDialog(announcement, position));
    }

    @Override
    public int getItemCount() {
        return announcements.size();
    }

    /**
     * Updates the visual appearance of the pin button based on pin status.
     *
     * @param btnPin the pin button to update
     * @param isPinned true if announcement is pinned, false otherwise
     */
    private void updatePinButton(ImageButton btnPin, boolean isPinned) {
        if (isPinned) {
            btnPin.setColorFilter(androidx.core.content.ContextCompat.getColor(context, android.R.color.holo_orange_dark));
        } else {
            btnPin.setColorFilter(androidx.core.content.ContextCompat.getColor(context, android.R.color.darker_gray));
        }
    }

    /**
     * Toggles the pin status of an announcement by making an API call.
     *
     * @param announcement the announcement to pin/unpin
     * @param holder the view holder containing the UI elements
     */
    private void togglePin(Announcement announcement, AnnouncementViewHolder holder) {
        String url = BASE_URL + "/announcements/id/" + announcement.getId() +
                     "/pin/user/" + raEmail;

        JsonObjectRequest request = new JsonObjectRequest(
            Request.Method.PUT,
            url,
            null,
            response -> {
                try {
                    announcement.setPinned(!announcement.isPinned());
                    updatePinButton(holder.btnPin, announcement.isPinned());
                    Toast.makeText(context,
                        announcement.isPinned() ? "Announcement pinned" : "Announcement unpinned",
                        Toast.LENGTH_SHORT).show();
                    if (listener != null) {
                        listener.onAnnouncementChanged();
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error toggling pin: " + e.getMessage());
                }
            },
            error -> {
                Log.e(TAG, "Error toggling pin: " + error.getMessage());
                Toast.makeText(context, "Failed to toggle pin", Toast.LENGTH_SHORT).show();
            }
        );

        requestQueue.add(request);
    }

    /**
     * Shows a dialog for editing an existing announcement.
     *
     * @param announcement the announcement to edit
     * @param position the position of the announcement in the list
     */
    private void showEditDialog(Announcement announcement, int position) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("Edit Announcement");

        View viewInflated = LayoutInflater.from(context).inflate(R.layout.dialog_announcement, null);
        EditText inputTitle = viewInflated.findViewById(R.id.editTextAnnouncementTitle);
        EditText inputContent = viewInflated.findViewById(R.id.editTextAnnouncementContent);

        // Get NumberPickers for date
        NumberPicker pickerMonth = viewInflated.findViewById(R.id.pickerMonth);
        NumberPicker pickerDay = viewInflated.findViewById(R.id.pickerDay);
        NumberPicker pickerYear = viewInflated.findViewById(R.id.pickerYear);

        // Get NumberPickers for time
        NumberPicker pickerHour = viewInflated.findViewById(R.id.pickerHour);
        NumberPicker pickerMinute = viewInflated.findViewById(R.id.pickerMinute);
        NumberPicker pickerAMPM = viewInflated.findViewById(R.id.pickerAMPM);

        // Setup date pickers
        setupMonthPicker(pickerMonth);
        setupDayPicker(pickerDay);
        setupYearPicker(pickerYear);

        // Setup time pickers
        setupHourPicker(pickerHour);
        setupMinutePicker(pickerMinute);
        setupAMPMPicker(pickerAMPM);

        inputTitle.setText(announcement.getTitle());
        inputContent.setText(announcement.getContent());

        // Parse existing expiry date and set pickers
        parseAndSetExpiryDate(announcement.getExpiryDate(), pickerMonth, pickerDay, pickerYear,
                pickerHour, pickerMinute, pickerAMPM);

        builder.setView(viewInflated);
        builder.setPositiveButton("Update", (dialog, which) -> {
            String newTitle = inputTitle.getText().toString().trim();
            String newContent = inputContent.getText().toString().trim();

            if (newTitle.isEmpty() || newContent.isEmpty()) {
                Toast.makeText(context, "Title and content cannot be empty", Toast.LENGTH_SHORT).show();
                return;
            }

            // Get selected date and time values
            int selectedMonth = pickerMonth.getValue();
            int selectedDay = pickerDay.getValue();
            int selectedYear = pickerYear.getValue();
            int selectedHour12 = pickerHour.getValue();
            int selectedMinute = pickerMinute.getValue();
            int selectedAMPM = pickerAMPM.getValue(); // 0=AM, 1=PM

            // Convert 12-hour to 24-hour format
            int selectedHour24 = selectedHour12;
            if (selectedAMPM == 0) { // AM
                if (selectedHour12 == 12) selectedHour24 = 0; // 12 AM = 00:00
            } else { // PM
                if (selectedHour12 != 12) selectedHour24 = selectedHour12 + 12; // 1-11 PM = 13-23
            }

            // Format as ISO 8601: YYYY-MM-DDTHH:mm:ss (seconds always 00)
            String newExpiryDate = String.format(Locale.US, "%04d-%02d-%02dT%02d:%02d:00",
                selectedYear, selectedMonth, selectedDay, selectedHour24, selectedMinute);

            updateAnnouncement(announcement, newTitle, newContent, newExpiryDate, position);
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private void parseAndSetExpiryDate(String expiryDate, NumberPicker pickerMonth, NumberPicker pickerDay,
                                       NumberPicker pickerYear, NumberPicker pickerHour, NumberPicker pickerMinute,
                                       NumberPicker pickerAMPM) {
        try {
            // Parse ISO 8601 format: YYYY-MM-DDTHH:mm:ss
            String[] parts = expiryDate.split("T");
            if (parts.length == 2) {
                String[] dateParts = parts[0].split("-");
                String[] timeParts = parts[1].split(":");

                if (dateParts.length == 3) {
                    int year = Integer.parseInt(dateParts[0]);
                    int month = Integer.parseInt(dateParts[1]);
                    int day = Integer.parseInt(dateParts[2]);

                    pickerMonth.setValue(month);
                    pickerDay.setValue(day);
                    pickerYear.setValue(year);
                }

                if (timeParts.length >= 2) {
                    int hour24 = Integer.parseInt(timeParts[0]);
                    int minute = Integer.parseInt(timeParts[1]);

                    // Convert 24-hour to 12-hour format
                    int hour12 = hour24;
                    int ampm = 0; // 0=AM, 1=PM

                    if (hour24 == 0) {
                        hour12 = 12; // 00:00 = 12 AM
                        ampm = 0;
                    } else if (hour24 < 12) {
                        hour12 = hour24; // 1-11 = same in AM
                        ampm = 0;
                    } else if (hour24 == 12) {
                        hour12 = 12; // 12:00 = 12 PM
                        ampm = 1;
                    } else {
                        hour12 = hour24 - 12; // 13-23 = 1-11 PM
                        ampm = 1;
                    }

                    pickerHour.setValue(hour12);
                    pickerMinute.setValue(minute);
                    pickerAMPM.setValue(ampm);
                }
            }
        } catch (Exception e) {
            Log.e("AnnouncementAdapter", "Error parsing expiry date: " + e.getMessage());
            // Set default to end of day (11:59 PM)
            pickerHour.setValue(11);
            pickerMinute.setValue(59);
            pickerAMPM.setValue(1); // PM
        }
    }

    private void setupMonthPicker(NumberPicker picker) {
        picker.setMinValue(1);
        picker.setMaxValue(12);
        picker.setDisplayedValues(new String[]{"Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"});
        picker.setWrapSelectorWheel(true);
    }

    private void setupDayPicker(NumberPicker picker) {
        picker.setMinValue(1);
        picker.setMaxValue(31);
        picker.setWrapSelectorWheel(true);
    }

    private void setupYearPicker(NumberPicker picker) {
        int currentYear = Calendar.getInstance().get(Calendar.YEAR);
        picker.setMinValue(currentYear);
        picker.setMaxValue(currentYear + 10);
        picker.setWrapSelectorWheel(false);
    }

    private void setupHourPicker(NumberPicker picker) {
        picker.setMinValue(1);
        picker.setMaxValue(12);
        picker.setWrapSelectorWheel(true);
        picker.setFormatter(value -> String.format(Locale.US, "%02d", value));
    }

    private void setupAMPMPicker(NumberPicker picker) {
        picker.setMinValue(0);
        picker.setMaxValue(1);
        picker.setDisplayedValues(new String[]{"AM", "PM"});
        picker.setWrapSelectorWheel(true);
    }

    private void setupMinutePicker(NumberPicker picker) {
        picker.setMinValue(0);
        picker.setMaxValue(59);
        picker.setWrapSelectorWheel(true);
        picker.setFormatter(value -> String.format(Locale.US, "%02d", value));
    }

    private void updateAnnouncement(Announcement announcement, String title, String content, String expiryDate, int position) {
        String url = BASE_URL + "/announcements/id/" + announcement.getId() +
                     "/user/" + raEmail;

        JSONObject jsonBody = new JSONObject();
        try {
            jsonBody.put("title", title);
            jsonBody.put("content", content);
            jsonBody.put("expiryDate", expiryDate);
        } catch (JSONException e) {
            Log.e(TAG, "JSON Exception: " + e.getMessage());
        }

        JsonObjectRequest request = new JsonObjectRequest(
            Request.Method.PUT,
            url,
            jsonBody,
            response -> {
                announcement.setTitle(title);
                announcement.setContent(content);
                announcement.setExpiryDate(expiryDate);
                notifyItemChanged(position);
                Toast.makeText(context, "Announcement updated successfully", Toast.LENGTH_SHORT).show();
                if (listener != null) {
                    listener.onAnnouncementChanged();
                }
            },
            error -> {
                Log.e(TAG, "Error updating announcement: " + error.getMessage());
                Toast.makeText(context, "Failed to update announcement", Toast.LENGTH_SHORT).show();
            }
        );

        requestQueue.add(request);
    }

    private void showDeleteDialog(Announcement announcement, int position) {
        new AlertDialog.Builder(context)
            .setTitle("Delete Announcement")
            .setMessage("Are you sure you want to delete this announcement?")
            .setPositiveButton("Delete", (dialog, which) -> deleteAnnouncement(announcement, position))
            .setNegativeButton("Cancel", (dialog, which) -> dialog.cancel())
            .show();
    }

    private void deleteAnnouncement(Announcement announcement, int position) {
        String url = BASE_URL + "/announcements/id/" + announcement.getId() +
                     "/user/" + raEmail;

        JsonObjectRequest request = new JsonObjectRequest(
            Request.Method.DELETE,
            url,
            null,
            response -> {
                announcements.remove(position);
                notifyItemRemoved(position);
                Toast.makeText(context, "Announcement deleted", Toast.LENGTH_SHORT).show();
                if (listener != null) {
                    listener.onAnnouncementChanged();
                }
            },
            error -> {
                Log.e(TAG, "Error deleting announcement: " + error.getMessage());
                announcements.remove(position);
                notifyItemRemoved(position);
            }
        );

        requestQueue.add(request);
    }

    private String formatDate(String dateString) {
        try {
            SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
            Date date = inputFormat.parse(dateString);
            if (date != null) {
                SimpleDateFormat outputFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.US);
                return outputFormat.format(date);
            }
            return dateString;
        } catch (Exception e) {
            return dateString;
        }
    }

    static class AnnouncementViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle;
        TextView tvContent;
        TextView tvApartmentNumber;
        TextView tvExpiryDate;
        ImageButton btnPin;
        Button btnEdit;
        Button btnDelete;

        AnnouncementViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvAnnouncementTitle);
            tvContent = itemView.findViewById(R.id.tvAnnouncementContent);
            tvApartmentNumber = itemView.findViewById(R.id.tvAnnouncementApartment);
            tvExpiryDate = itemView.findViewById(R.id.tvAnnouncementExpiry);
            btnPin = itemView.findViewById(R.id.btnAnnouncementPin);
            btnEdit = itemView.findViewById(R.id.btnAnnouncementEdit);
            btnDelete = itemView.findViewById(R.id.btnAnnouncementDelete);
        }
    }
}

