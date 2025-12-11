package com.example.androidexample;

import android.app.AlertDialog;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.NumberPicker;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Activity for RAs to manage announcements.
 * Allows creating, editing, deleting, and pinning announcements for their apartments.
 */
public class AnnouncementsRA extends AppCompatActivity implements AnnouncementAdapter.OnAnnouncementChangedListener {
    private static final String TAG = "AnnouncementsRA";
    private static final String BASE_URL = "http://coms-3090-029.class.las.iastate.edu:8080";

    private AnnouncementAdapter adapter;
    private final List<Announcement> announcementsList = new ArrayList<>();
    private RequestQueue requestQueue;
    private String raEmail;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_announcements_ra);

        TokenManager tokenManager = new TokenManager(this);
        requestQueue = Volley.newRequestQueue(this);
        raEmail = tokenManager.getEmail();

        RecyclerView recyclerView = findViewById(R.id.recyclerViewAnnouncements);
        Button btnCreateAnnouncement = findViewById(R.id.btnCreateAnnouncement);
        Button btnBackToMain = findViewById(R.id.btnAnnouncementsBackToMain);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AnnouncementAdapter(announcementsList, requestQueue, this, raEmail, this);
        recyclerView.setAdapter(adapter);

        btnCreateAnnouncement.setOnClickListener(v -> showCreateAnnouncementDialog());
        btnBackToMain.setOnClickListener(v -> finish());

        fetchAnnouncements();
    }

    /**
     * Fetches all announcements created by the RA from the backend API.
     * Announcements are automatically sorted to show pinned items first.
     */
    private void fetchAnnouncements() {
        if (raEmail == null || raEmail.isEmpty()) {
            Toast.makeText(this, "User email not found", Toast.LENGTH_SHORT).show();
            Log.e(TAG, "User email is null or empty");
            return;
        }

        String url = BASE_URL + "/announcements/ra/" + raEmail;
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
                            obj.optString("raEmail", raEmail),
                            obj.optString("apartmentNumber", "N/A"),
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

    /**
     * Displays a dialog for creating a new announcement with date/time pickers.
     */
    private void showCreateAnnouncementDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Create Announcement");

        View viewInflated = LayoutInflater.from(this).inflate(R.layout.dialog_announcement, null);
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

        // Set current date/time as default
        Calendar calendar = Calendar.getInstance();
        pickerMonth.setValue(calendar.get(Calendar.MONTH) + 1);
        pickerDay.setValue(calendar.get(Calendar.DAY_OF_MONTH));
        pickerYear.setValue(calendar.get(Calendar.YEAR));

        int hour12 = calendar.get(Calendar.HOUR);
        if (hour12 == 0) hour12 = 12; // Convert 0 to 12 for midnight
        pickerHour.setValue(hour12);
        pickerMinute.setValue(0);
        pickerAMPM.setValue(calendar.get(Calendar.AM_PM)); // 0=AM, 1=PM

        builder.setView(viewInflated);
        builder.setPositiveButton("Create", (dialog, which) -> {
            String title = inputTitle.getText().toString().trim();
            String content = inputContent.getText().toString().trim();

            if (title.isEmpty() || content.isEmpty()) {
                Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show();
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
            String expiryDate = String.format(Locale.US, "%04d-%02d-%02dT%02d:%02d:00",
                selectedYear, selectedMonth, selectedDay, selectedHour24, selectedMinute);

            createAnnouncement(title, content, expiryDate);
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    /**
     * Configures a NumberPicker for month selection with abbreviated month names.
     *
     * @param picker the NumberPicker to configure
     */
    private void setupMonthPicker(NumberPicker picker) {
        picker.setMinValue(1);
        picker.setMaxValue(12);
        picker.setDisplayedValues(new String[]{"Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"});
        picker.setWrapSelectorWheel(true);
    }

    /**
     * Configures a NumberPicker for day selection (1-31).
     *
     * @param picker the NumberPicker to configure
     */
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

    //...existing code...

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

    private void createAnnouncement(String title, String content, String expiryDate) {
        String url = BASE_URL + "/announcements/user/" + raEmail;

        JSONObject jsonBody = new JSONObject();
        try {
            jsonBody.put("title", title);
            jsonBody.put("content", content);
            jsonBody.put("expiryDate", expiryDate);
        } catch (JSONException e) {
            Log.e(TAG, "JSON Exception: " + e.getMessage());
        }

        JsonObjectRequest request = new JsonObjectRequest(
            Request.Method.POST,
            url,
            jsonBody,
            response -> {
                Toast.makeText(this, "Announcement created successfully", Toast.LENGTH_SHORT).show();
                Log.d(TAG, "Announcement created: " + response.toString());
                fetchAnnouncements();
            },
            error -> {
                Log.e(TAG, "Error creating announcement: " + error.getMessage());
                Toast.makeText(this, "Failed to create announcement", Toast.LENGTH_SHORT).show();
            }
        );

        requestQueue.add(request);
    }

    @Override
    public void onAnnouncementChanged() {
        fetchAnnouncements();
    }
}
