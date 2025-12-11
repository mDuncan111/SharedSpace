package com.example.androidexample;

import android.app.Dialog;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.CalendarView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.google.android.material.textfield.TextInputEditText;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Announcements - Displays a calendar for RAs to manage building events
 *
 * Features:
 * - View calendar and select dates
 * - Add RA EVENT items for selected dates
 * - View all RA events for selected dates
 * - Edit and delete RA events
 * - RAs do NOT see chores or groceries (those are for roommates only)
 */
public class RAEvents extends AppCompatActivity {

    private static final String BASE_URL = "http://coms-3090-029.class.las.iastate.edu:8080";
    private static final String TAG = "Announcements";

    private CalendarView calendarView;
    private TextView tvCalendarTitle;
    private TextView tvSelectedDate;
    private Button btnAddEvent, btnBackToHome;
    private RecyclerView rvEvents;
    private TextView tvEmptyEvents;

    private CalendarEventAdapter eventAdapter;
    private String selectedDate;
    private TokenManager tokenManager;

    // Local storage for events (replace with backend API calls later)
    private Map<String, List<CalendarEvent>> eventsMap;
    private List<CalendarEvent> allEvents; // All events from the API

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_calendar);

        // Initialize TokenManager
        tokenManager = new TokenManager(this);

        // Initialize local storage
        eventsMap = new HashMap<>();
        allEvents = new ArrayList<>();

        // Set initial selected date to today
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        selectedDate = sdf.format(java.util.Calendar.getInstance().getTime());

        initializeViews();
        setupCalendar();
        setupRecyclerView();
        setupButtons();

        // Fetch events from API
        fetchEventsFromAPI();
    }

    private void initializeViews() {
        calendarView = findViewById(R.id.calendarView);
        tvSelectedDate = findViewById(R.id.tvSelectedDate);
        tvCalendarTitle = findViewById(R.id.tvCalendarTitle);
        btnAddEvent = findViewById(R.id.btnAddEvent);
        btnBackToHome = findViewById(R.id.btnBackToHome);
        rvEvents = findViewById(R.id.rvEvents);
        tvEmptyEvents = findViewById(R.id.tvEmptyEvents);
        tvCalendarTitle.setText("RA Events Calendar");
    }

    private void setupCalendar() {
        // Update selected date display
        updateSelectedDateDisplay();

        // Calendar date change listener
        calendarView.setOnDateChangeListener((view, year, month, dayOfMonth) -> {
            // Format date as yyyy-MM-dd
            selectedDate = String.format(Locale.getDefault(), "%d-%02d-%02d",
                    year, month + 1, dayOfMonth);
            updateSelectedDateDisplay();
            loadEventsForDate(selectedDate);
        });
    }

    private void setupRecyclerView() {
        eventAdapter = new CalendarEventAdapter(
                (event, position) -> {
                    // Handle event deletion
                    deleteEvent(event, position);
                },
                (event, position) -> {
                    // Handle event editing
                    showEditEventDialog(event, position);
                },
                event -> {
                    // RAs don't interact with chores/groceries
                    handleItemClick(event);
                },
                true // isRA = true
        );

        rvEvents.setLayoutManager(new LinearLayoutManager(this));
        rvEvents.setAdapter(eventAdapter);
    }

    private void setupButtons() {
        // Back button
        btnBackToHome.setOnClickListener(v -> finish());

        // Add event button
        btnAddEvent.setOnClickListener(v -> showAddEventDialog());
    }

    /**
     * RAs don't interact with chores or groceries, so this method does nothing
     */
    private void handleItemClick(CalendarEvent event) {
        // RAs only manage building events, not chores or groceries
    }

    private void updateSelectedDateDisplay() {
        // Parse and format the date for display
        try {
            SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            SimpleDateFormat outputFormat = new SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault());
            java.util.Date date = inputFormat.parse(selectedDate);
            String formattedDate = outputFormat.format(date);
            tvSelectedDate.setText("Building Events for " + formattedDate);
        } catch (Exception e) {
            tvSelectedDate.setText("Building Events for " + selectedDate);
        }
    }

    /**
     * Load events for the selected date
     * TODO: Replace with API call to backend
     */
    private void loadEventsForDate(String date) {
        List<CalendarEvent> events = eventsMap.get(date);

        if (events == null || events.isEmpty()) {
            // No events for this date
            rvEvents.setVisibility(View.GONE);
            tvEmptyEvents.setVisibility(View.VISIBLE);
            eventAdapter.setEvents(new ArrayList<>());
        } else {
            // Show events
            rvEvents.setVisibility(View.VISIBLE);
            tvEmptyEvents.setVisibility(View.GONE);
            eventAdapter.setEvents(events);
        }
    }

    /**
     * Show dialog to add a new event
     */
    private void showAddEventDialog() {
        showEventDialog(null, -1);
    }

    /**
     * Show dialog to edit an existing event
     */
    private void showEditEventDialog(CalendarEvent event, int position) {
        showEventDialog(event, position);
    }

    /**
     * Show dialog to add or edit an event
     * @param existingEvent - null for add mode, event object for edit mode
     * @param position - position in the list (-1 for add mode)
     */
    private void showEventDialog(CalendarEvent existingEvent, int position) {
        boolean isEditMode = existingEvent != null;

        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_add_event);
        dialog.getWindow().setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );

        TextView tvTitle = dialog.findViewById(R.id.tvDialogTitle);
        TextInputEditText etTitle = dialog.findViewById(R.id.etEventTitle);
        android.widget.DatePicker datePicker = dialog.findViewById(R.id.datePickerEvent);
        android.widget.TimePicker timePicker = dialog.findViewById(R.id.timePickerEvent);
        TextInputEditText etDescription = dialog.findViewById(R.id.etEventDescription);
        Button btnSave = dialog.findViewById(R.id.btnSaveEvent);
        Button btnCancel = dialog.findViewById(R.id.btnCancelEvent);

        // Set dialog title
        tvTitle.setText(isEditMode ? "Edit Event" : "Add New Event");

        // Pre-fill fields if editing
        if (isEditMode) {
            etTitle.setText(existingEvent.getTitle());
            etDescription.setText(existingEvent.getDescription());

            // Parse date and set date picker
            String dateStr = existingEvent.getDate();
            if (dateStr != null && !dateStr.isEmpty()) {
                try {
                    // Parse date (yyyy-MM-dd format)
                    SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                    java.util.Date parsedDate = dateFormat.parse(dateStr);
                    if (parsedDate != null) {
                        java.util.Calendar cal = java.util.Calendar.getInstance();
                        cal.setTime(parsedDate);
                        datePicker.updateDate(
                                cal.get(java.util.Calendar.YEAR),
                                cal.get(java.util.Calendar.MONTH),
                                cal.get(java.util.Calendar.DAY_OF_MONTH)
                        );
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }

            // Parse time and set time picker
            String timeStr = existingEvent.getTime();
            if (timeStr != null && !timeStr.equals("All day")) {
                try {
                    // Parse time (assuming format like "10:00 AM" or "14:30")
                    java.text.SimpleDateFormat displayFormat = new java.text.SimpleDateFormat("h:mm a", Locale.getDefault());
                    java.text.SimpleDateFormat militaryFormat = new java.text.SimpleDateFormat("HH:mm", Locale.getDefault());

                    java.util.Date date = null;
                    try {
                        date = displayFormat.parse(timeStr);
                    } catch (Exception e) {
                        date = militaryFormat.parse(timeStr);
                    }

                    if (date != null) {
                        java.util.Calendar cal = java.util.Calendar.getInstance();
                        cal.setTime(date);
                        timePicker.setHour(cal.get(java.util.Calendar.HOUR_OF_DAY));
                        timePicker.setMinute(cal.get(java.util.Calendar.MINUTE));
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        } else {
            // For new events, set date picker to currently selected date
            try {
                SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                java.util.Date parsedDate = dateFormat.parse(selectedDate);
                if (parsedDate != null) {
                    java.util.Calendar cal = java.util.Calendar.getInstance();
                    cal.setTime(parsedDate);
                    datePicker.updateDate(
                            cal.get(java.util.Calendar.YEAR),
                            cal.get(java.util.Calendar.MONTH),
                            cal.get(java.util.Calendar.DAY_OF_MONTH)
                    );
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSave.setOnClickListener(v -> {
            String title = etTitle.getText().toString().trim();
            String description = etDescription.getText().toString().trim();

            if (title.isEmpty()) {
                Toast.makeText(this, "Please enter an event title", Toast.LENGTH_SHORT).show();
                return;
            }

            if (description.isEmpty()) {
                description = "N/A";
            }

            // Get date from DatePicker
            int year = datePicker.getYear();
            int month = datePicker.getMonth();
            int day = datePicker.getDayOfMonth();
            String eventDate = String.format(Locale.getDefault(), "%d-%02d-%02d", year, month + 1, day);

            // Get time from TimePicker
            int hour = timePicker.getHour();
            int minute = timePicker.getMinute();

            // Create datetime string in ISO format: 2025-11-06T19:00:00
            String eventDateTime = String.format(Locale.getDefault(), "%sT%02d:%02d:00", eventDate, hour, minute);

            if (isEditMode) {
                // Update existing event - preserve its type (could be CHORE, GROCERY, or EVENT from backend)
                String eventType = existingEvent.getType() != null ? existingEvent.getType() : "EVENT";
                updateEvent(existingEvent, title, eventDateTime, description, eventType, position);
            } else {
                // Create new event - always EVENT type from calendar
                addNewEvent(title, eventDateTime, description, "EVENT");
            }

            dialog.dismiss();
        });

        dialog.show();
    }

    /**
     * Add a new event and send to backend API
     */
    private void addNewEvent(String title, String eventDateTime, String description, String eventType) {
        String userEmail = tokenManager.getEmail();
        if (userEmail == null || userEmail.isEmpty()) {
            Toast.makeText(this, "User email not found. Please log in again.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Build JSON request body matching backend API format
        JSONObject jsonBody = new JSONObject();
        try {
            jsonBody.put("name", title);
            jsonBody.put("description", description);
            jsonBody.put("eventDateTime", eventDateTime);
            jsonBody.put("raEmail", userEmail);
        } catch (JSONException e) {
            e.printStackTrace();
            Toast.makeText(this, "Error creating event", Toast.LENGTH_SHORT).show();
            return;
        }

        String url = BASE_URL + "/calendar/ra/event";
        Log.d(TAG, "Adding event to: " + url);
        Log.d(TAG, "Request body: " + jsonBody.toString());

        RequestQueue queue = Volley.newRequestQueue(this);
        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.POST,
                url,
                jsonBody,
                response -> {
                    Log.d(TAG, "Event added response: " + response.toString());
                    try {
                        // Parse the returned event object
                        if (response.has("id")) {
                            Log.d(TAG, "Event created with ID: " + response.getInt("id"));
                        }
                    } catch (JSONException e) {
                        Log.e(TAG, "Error parsing response", e);
                    }
                    Toast.makeText(this, "Building event added successfully", Toast.LENGTH_SHORT).show();
                    // Refresh events from backend
                    fetchEventsFromAPI();
                },
                error -> {
                    error.printStackTrace();
                    Log.e(TAG, "Error adding event: " + error.toString());
                    if (error.networkResponse != null && error.networkResponse.data != null) {
                        String errorBody = new String(error.networkResponse.data, StandardCharsets.UTF_8);
                        Log.e(TAG, "Error body: " + errorBody);
                    }
                    Toast.makeText(this, "Failed to add building event", Toast.LENGTH_SHORT).show();
                });

        queue.add(request);
    }

    /**
     * Update an existing event and send to backend API
     */
    private void updateEvent(CalendarEvent existingEvent, String title, String eventDateTime, String description, String eventType, int position) {
        // Only allow editing RA_EVENT types
        if (!"RA_EVENT".equals(existingEvent.getType()) && !"EVENT".equals(existingEvent.getType())) {
            Toast.makeText(this, "Only RA building events can be edited here", Toast.LENGTH_LONG).show();
            return;
        }

        if (existingEvent.getId() <= 0) {
            Toast.makeText(this, "Cannot update local event", Toast.LENGTH_SHORT).show();
            return;
        }

        String userEmail = tokenManager.getEmail();
        if (userEmail == null || userEmail.isEmpty()) {
            Toast.makeText(this, "User email not found. Please log in again.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Build JSON request body matching backend API format
        JSONObject jsonBody = new JSONObject();
        try {
            jsonBody.put("name", title);
            jsonBody.put("description", description);
            jsonBody.put("eventDateTime", eventDateTime);
            jsonBody.put("raEmail", userEmail);
        } catch (JSONException e) {
            e.printStackTrace();
            Toast.makeText(this, "Error updating event", Toast.LENGTH_SHORT).show();
            return;
        }

        String url = BASE_URL + "/calendar/ra/event/" + existingEvent.getId();
        Log.d(TAG, "Updating event at: " + url);
        Log.d(TAG, "Request body: " + jsonBody);

        RequestQueue queue = Volley.newRequestQueue(this);
        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.PUT,
                url,
                jsonBody,
                response -> {
                    Log.d(TAG, "Event updated response: " + response.toString());
                    try {
                        // Parse the returned event object
                        if (response.has("id")) {
                            Log.d(TAG, "Event updated with ID: " + response.getInt("id"));
                        }
                    } catch (JSONException e) {
                        Log.e(TAG, "Error parsing response", e);
                    }
                    Toast.makeText(this, "Building event updated successfully", Toast.LENGTH_SHORT).show();
                    // Refresh events from backend
                    fetchEventsFromAPI();
                },
                error -> {
                    error.printStackTrace();
                    Log.e(TAG, "Error updating event: " + error.toString());
                    if (error.networkResponse != null && error.networkResponse.data != null) {
                        String errorBody = new String(error.networkResponse.data, StandardCharsets.UTF_8);
                        Log.e(TAG, "Error body: " + errorBody);
                    }
                    Toast.makeText(this, "Failed to update building event", Toast.LENGTH_SHORT).show();
                });

        queue.add(request);
    }

    /**
     * Delete an event and send to backend API
     */
    private void deleteEvent(CalendarEvent event, int position) {
        // Only allow deleting RA_EVENT types
        if (!"RA_EVENT".equals(event.getType()) && !"EVENT".equals(event.getType())) {
            Toast.makeText(this, "Only RA building events can be deleted here", Toast.LENGTH_LONG).show();
            return;
        }

        if (event.getId() <= 0) {
            Toast.makeText(this, "Cannot delete local event", Toast.LENGTH_SHORT).show();
            return;
        }

        String userEmail = tokenManager.getEmail();
        if (userEmail == null || userEmail.isEmpty()) {
            Toast.makeText(this, "User email not found. Please log in again.", Toast.LENGTH_SHORT).show();
            return;
        }

        String url = BASE_URL + "/calendar/ra/event/" + event.getId() + "?raEmail=" + userEmail;
        Log.d(TAG, "Deleting event at: " + url);

        RequestQueue queue = Volley.newRequestQueue(this);
        StringRequest request = new StringRequest(
                Request.Method.DELETE,
                url,
                response -> {
                    Log.d(TAG, "Event deleted: " + response);
                    Toast.makeText(this, "Building event deleted", Toast.LENGTH_SHORT).show();
                    // Refresh events from backend
                    fetchEventsFromAPI();
                },
                error -> {
                    error.printStackTrace();
                    Log.e(TAG, "Error deleting event: " + error.toString());
                    if (error.networkResponse != null && error.networkResponse.data != null) {
                        String errorBody = new String(error.networkResponse.data, StandardCharsets.UTF_8);
                        Log.e(TAG, "Error body: " + errorBody);
                    }
                    Toast.makeText(this, "Failed to delete building event", Toast.LENGTH_SHORT).show();
                });

        queue.add(request);
    }

    /**
     * Convert 12-hour time format (h:mm AM/PM) to 24-hour format (HH:mm)
     */
    private String convertTo24Hour(String time12Hour) {
        try {
            SimpleDateFormat inputFormat = new SimpleDateFormat("h:mm a", Locale.getDefault());
            SimpleDateFormat outputFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
            java.util.Date date = inputFormat.parse(time12Hour);
            return outputFormat.format(date);
        } catch (Exception e) {
            e.printStackTrace();
            // Default to noon if parsing fails
            return "12:00";
        }
    }

    /**
     * Fetch all events from the backend API for the RA
     */
    private void fetchEventsFromAPI() {
        String userEmail = tokenManager.getEmail();
        if (userEmail == null || userEmail.isEmpty()) {
            Log.e(TAG, "No user email found");
            Toast.makeText(this, "Unable to load calendar: User not logged in", Toast.LENGTH_SHORT).show();
            loadEventsForDate(selectedDate);
            return;
        }

        String url = BASE_URL + "/calendar/ra/events?raEmail=" + userEmail;
        Log.d(TAG, "Fetching events from: " + url);

        RequestQueue queue = Volley.newRequestQueue(this);

        StringRequest request = new StringRequest(
                Request.Method.GET,
                url,
                response -> {
                    Log.d(TAG, "API Response: " + response);
                    parseEventsResponse(response);
                    loadEventsForDate(selectedDate);
                },
                error -> {
                    error.printStackTrace();
                    if (error.networkResponse != null) {
                        Log.e(TAG, "Error fetching events: " + error.networkResponse.statusCode);
                        if (error.networkResponse.data != null) {
                            String errorBody = new String(error.networkResponse.data);
                            Log.e(TAG, "Error body: " + errorBody);
                        }
                    }
                    loadEventsForDate(selectedDate);
                }
        );

        queue.add(request);
    }

    /**
     * Parse the JSON response from the API and populate the events map
     * Filter out CHORE and GROCERY events - RAs should only see building events
     */
    private void parseEventsResponse(String response) {
        try {
            // Parse the response which has format: { "events": [...] }
            JSONObject jsonResponse = new JSONObject(response);
            JSONArray jsonArray = jsonResponse.getJSONArray("events");

            allEvents.clear();
            eventsMap.clear();

            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject jsonObject = jsonArray.getJSONObject(i);
                CalendarEvent event = parseEventFromJSON(jsonObject);

                // Filter out chores and groceries - RAs should NOT see these
                if (event != null && event.getDate() != null && !event.getDate().isEmpty()) {
                    String eventType = event.getType();

                    // Skip chores and groceries
                    if ("CHORE".equals(eventType) || "GROCERY".equals(eventType)) {
                        Log.d(TAG, "Filtering out " + eventType + " event for RA");
                        continue;
                    }

                    allEvents.add(event);

                    // Add to eventsMap grouped by date
                    String eventDate = event.getDate();
                    if (!eventsMap.containsKey(eventDate)) {
                        eventsMap.put(eventDate, new ArrayList<>());
                    }
                    eventsMap.get(eventDate).add(event);
                }
            }

            Log.d(TAG, "Parsed " + allEvents.size() + " RA events from API");
        } catch (JSONException e) {
            e.printStackTrace();
            Log.e(TAG, "Error parsing events response", e);
            Toast.makeText(this, "Error parsing calendar events", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Parse a single event from JSON object
     */
    private CalendarEvent parseEventFromJSON(JSONObject json) {
        try {
            CalendarEvent event = new CalendarEvent();

            // Parse common fields
            if (json.has("id")) event.setId(json.getInt("id"));
            if (json.has("type")) event.setType(json.getString("type"));
            if (json.has("title")) event.setTitle(json.getString("title"));
            if (json.has("description") && !json.isNull("description")) {
                event.setDescription(json.getString("description"));
            }
            if (json.has("dueDate") && !json.isNull("dueDate")) {
                event.setDueDate(json.getString("dueDate"));
            }
            if (json.has("createdDate")) event.setCreatedDate(json.getString("createdDate"));
            if (json.has("status")) event.setStatus(json.getString("status"));
            if (json.has("addedByEmail") && !json.isNull("addedByEmail")) {
                event.setAddedByEmail(json.getString("addedByEmail"));
            }
            if (json.has("addedByName") && !json.isNull("addedByName")) {
                event.setAddedByName(json.getString("addedByName"));
            }

            // Parse CHORE specific fields
            if (json.has("points") && !json.isNull("points")) {
                event.setPoints(json.getInt("points"));
            }
            if (json.has("completedDate") && !json.isNull("completedDate")) {
                event.setCompletedDate(json.getString("completedDate"));
            }

            // Parse GROCERY specific fields
            if (json.has("itemName") && !json.isNull("itemName")) {
                event.setItemName(json.getString("itemName"));
            }
            if (json.has("quantity") && !json.isNull("quantity")) {
                event.setQuantity(json.getInt("quantity"));
            }
            if (json.has("unit") && !json.isNull("unit")) {
                event.setUnit(json.getString("unit"));
            }
            if (json.has("purchased") && !json.isNull("purchased")) {
                event.setPurchased(json.getBoolean("purchased"));
            }
            if (json.has("price") && !json.isNull("price")) {
                event.setPrice(json.getDouble("price"));
            }
            if (json.has("purchasedDate") && !json.isNull("purchasedDate")) {
                event.setPurchasedDate(json.getString("purchasedDate"));
            }
            if (json.has("notes") && !json.isNull("notes")) {
                event.setNotes(json.getString("notes"));
            }

            return event;
        } catch (JSONException e) {
            e.printStackTrace();
            Log.e(TAG, "Error parsing single event", e);
            return null;
        }
    }

    // ...existing code...
}
