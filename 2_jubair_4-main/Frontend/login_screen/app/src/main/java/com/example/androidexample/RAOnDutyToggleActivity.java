package com.example.androidexample;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/**
 * RA On-Duty Toggle Activity - Allows RAs to start/end their on-duty shift
 * <p>
 * This screen allows RAs to:
 * - View their current on-duty status
 * - Toggle on-duty status on/off
 * - Set end time for on-duty shift
 * - Access on-duty chat
 */
public class RAOnDutyToggleActivity extends AppCompatActivity {
    private static final String TAG = "RAOnDutyToggle";

    private Switch switchOnDuty;
    private Button btnSetEndTime;
    private Button btnAccessChat;
    private Button btnBackToHome;
    private TextView tvShiftInfo;

    private TokenManager tokenManager;
    private RAOnDutyManager onDutyManager;
    private String currentUserEmail;
    private Long currentAssignmentId;
    private boolean isCurrentlyOnDuty = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ra_on_duty_toggle);

        // Initialize managers
        tokenManager = new TokenManager(this);
        onDutyManager = new RAOnDutyManager(this);
        currentUserEmail = tokenManager.getEmail();

        if (currentUserEmail == null || currentUserEmail.isEmpty()) {
            Toast.makeText(this, "User email not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Initialize views
        initializeViews();
        setupListeners();
        checkCurrentStatus();
    }

    private void initializeViews() {
        switchOnDuty = findViewById(R.id.switchOnDuty);
        btnSetEndTime = findViewById(R.id.btnSetEndTime);
        btnAccessChat = findViewById(R.id.btnAccessChat);
        btnBackToHome = findViewById(R.id.btnBackToHome);
        tvShiftInfo = findViewById(R.id.tvShiftInfo);
    }

    private void setupListeners() {
        // On-duty toggle switch
        switchOnDuty.setOnCheckedChangeListener((buttonView, isChecked) -> {
            // Prevent listener from firing during programmatic updates
            if (!buttonView.isPressed()) {
                return;
            }

            if (isChecked) {
                // Check if already on duty before showing time picker
                if (isCurrentlyOnDuty) {
                    Log.w(TAG, "User is already on duty, preventing duplicate attempt");
                    Toast.makeText(RAOnDutyToggleActivity.this, "You are already on duty", Toast.LENGTH_SHORT).show();
                    buttonView.setChecked(true); // Keep switch in "on" position
                    return;
                }
                // Show time picker to set end time
                showEndTimePickerDialog();
            } else {
                // End on-duty shift
                if (isCurrentlyOnDuty) {
                    endOnDutyShift();
                }
            }
        });

        // Set end time button
        btnSetEndTime.setOnClickListener(v -> showEndTimePickerDialog());

        // Access chat button
        btnAccessChat.setOnClickListener(v -> {
            Intent intent = new Intent(RAOnDutyToggleActivity.this, RAOnDutyChatActivity.class);
            startActivity(intent);
        });

        // Back button
        btnBackToHome.setOnClickListener(v -> finish());
    }

    /**
     * Check current on-duty status
     */
    private void checkCurrentStatus() {
        onDutyManager.isCurrentlyOnDuty(currentUserEmail, new RAOnDutyManager.OnDutyStatusCallback() {
            @Override
            public void onStatusReceived(boolean isOnDuty) {
                isCurrentlyOnDuty = isOnDuty;
                updateUIStatus(isOnDuty);

                // If on duty, fetch current assignment details
                if (isOnDuty) {
                    getCurrentAssignmentDetails();
                }
            }

            @Override
            public void onError(String error) {
                Log.e(TAG, "Error checking status: " + error);
                updateUIStatus(false);
            }
        });
    }

    /**
     * Get current assignment details
     */
    private void getCurrentAssignmentDetails() {
        onDutyManager.getCurrentAssignment(currentUserEmail, new RAOnDutyManager.OnDutyAssignmentCallback() {
            @Override
            public void onAssignmentReceived(JSONObject assignment) {
                try {
                    currentAssignmentId = assignment.getLong("id");
                    String startTime = assignment.optString("startTime", "");
                    String endTime = assignment.optString("endTime", "");

                    // Update UI with shift info
                    String shiftInfo = "Start: " + formatTime(startTime) + "\nEnd: " + formatTime(endTime);
                    tvShiftInfo.setText(shiftInfo);

                } catch (Exception e) {
                    Log.e(TAG, "Error parsing assignment: " + e.getMessage());
                }
            }

            @Override
            public void onError(String error) {
                Log.d(TAG, "Could not fetch assignment details: " + error);
            }
        });
    }

    /**
     * Update UI based on on-duty status
     */
    private void updateUIStatus(boolean isOnDuty) {
        runOnUiThread(() -> {
            switchOnDuty.setChecked(isOnDuty);

            if (isOnDuty) {
                btnSetEndTime.setEnabled(true);
                btnAccessChat.setEnabled(true);
                btnAccessChat.setVisibility(android.view.View.VISIBLE); // Show chat when on duty
                tvShiftInfo.setVisibility(android.view.View.VISIBLE);
            } else {
                btnSetEndTime.setEnabled(false);
                btnAccessChat.setEnabled(false);
                btnAccessChat.setVisibility(android.view.View.GONE); // Hide chat when off duty
                tvShiftInfo.setVisibility(android.view.View.GONE);
                tvShiftInfo.setText("");
            }
        });
    }

    /**
     * Show date picker dialog to select end date, then time picker for end time
     */
    private void showEndTimePickerDialog() {
        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        // Show date picker first
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, selectedYear, selectedMonth, selectedDay) -> {
                    // After date is selected, show time picker
                    Calendar selectedDate = Calendar.getInstance();
                    selectedDate.set(selectedYear, selectedMonth, selectedDay);
                    showTimePickerAfterDate(selectedDate);
                },
                year,
                month,
                day
        );

        // Handle cancellation - reset switch to previous state
        datePickerDialog.setOnCancelListener(dialogInterface -> {
            switchOnDuty.setChecked(isCurrentlyOnDuty);
        });

        datePickerDialog.show();
    }

    /**
     * Show time picker after date has been selected
     */
    private void showTimePickerAfterDate(Calendar selectedDate) {
        Calendar calendar = Calendar.getInstance();
        int hour = calendar.get(Calendar.HOUR_OF_DAY);
        int minute = calendar.get(Calendar.MINUTE);

        // Default to 4 hours from now
        hour = (hour + 4) % 24;

        TimePickerDialog timePickerDialog = new TimePickerDialog(
                this,
                (view, hourOfDay, minuteOfHour) -> {
                    // Set the selected time to the selected date
                    selectedDate.set(Calendar.HOUR_OF_DAY, hourOfDay);
                    selectedDate.set(Calendar.MINUTE, minuteOfHour);
                    selectedDate.set(Calendar.SECOND, 0);

                    startOnDutyShift(selectedDate);
                },
                hour,
                minute,
                true  // 24-hour format
        );

        // Handle cancellation - reset switch to previous state
        timePickerDialog.setOnCancelListener(dialogInterface -> {
            switchOnDuty.setChecked(isCurrentlyOnDuty);
        });

        timePickerDialog.show();
    }

    /**
     * Start on-duty shift
     */
    private void startOnDutyShift(Calendar endTime) {
        // Pre-check: Verify user is not already on duty before attempting to create a new shift
        if (isCurrentlyOnDuty) {
            Log.d(TAG, "User is already on duty, showing overlapping assignment dialog");
            showOverlappingAssignmentDialog(endTime);
            return;
        }

        // Format end time as ISO 8601 string
        SimpleDateFormat isoFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);

        // End time is user-selected
        String endTimeStr = isoFormat.format(endTime.getTime());

        // Get apartment ID from TokenManager
        String apartmentNumberStr = tokenManager.getApartmentNumber();
        int apartmentId = 1; // Default value
        if (apartmentNumberStr != null && !apartmentNumberStr.isEmpty()) {
            try {
                apartmentId = Integer.parseInt(apartmentNumberStr);
            } catch (NumberFormatException e) {
                Log.w(TAG, "Could not parse apartment number: " + apartmentNumberStr);
            }
        }

        Log.d(TAG, "Starting on-duty shift until: " + endTimeStr);

        Toast.makeText(this, "Starting on-duty shift...", Toast.LENGTH_SHORT).show();

        // Pass null for startTime - setOnDutySelf will use current time
        // This avoids timezone issues by letting the manager handle the current time calculation
        onDutyManager.setOnDutySelf(null, endTimeStr, apartmentId, new RAOnDutyManager.OnDutyCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                Log.d(TAG, "On-duty shift started: " + response.toString());
                runOnUiThread(() -> {
                    try {
                        currentAssignmentId = response.optLong("id");
                        if (currentAssignmentId == 0) {
                            currentAssignmentId = null;
                        }
                        isCurrentlyOnDuty = true;
                        updateUIStatus(true);
                        Toast.makeText(RAOnDutyToggleActivity.this, "On-duty shift started!", Toast.LENGTH_SHORT).show();
                        // Refresh details after successful start
                        getCurrentAssignmentDetails();
                    } catch (Exception e) {
                        Log.e(TAG, "Error processing response: " + e.getMessage());
                        isCurrentlyOnDuty = false;
                        switchOnDuty.setChecked(false);
                        Toast.makeText(RAOnDutyToggleActivity.this, "Error starting shift", Toast.LENGTH_SHORT).show();
                    }
                });
            }

            @Override
            public void onError(String error) {
                Log.e(TAG, "Failed to start on-duty shift: " + error);
                runOnUiThread(() -> {
                    // Check if error is due to overlapping assignment
                    if (error != null && error.contains("overlapping")) {
                        Log.d(TAG, "Overlapping assignment detected, offering to end existing shift");
                        // Show dialog to end existing shift and start new one
                        showOverlappingAssignmentDialog(endTime);
                    } else {
                        isCurrentlyOnDuty = false;
                        switchOnDuty.setChecked(false);
                        Toast.makeText(RAOnDutyToggleActivity.this, "Failed to start on-duty: " + error, Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    /**
     * End on-duty shift
     */
    private void endOnDutyShift() {
        if (currentAssignmentId == null || currentAssignmentId <= 0) {
            Log.e(TAG, "No assignment ID available to cancel");
            Toast.makeText(this, "Error: No active assignment found", Toast.LENGTH_SHORT).show();
            isCurrentlyOnDuty = false;
            switchOnDuty.setChecked(false);
            return;
        }

        Log.d(TAG, "Ending on-duty shift, assignment ID: " + currentAssignmentId);

        Toast.makeText(this, "Ending on-duty shift...", Toast.LENGTH_SHORT).show();

        onDutyManager.endOnDuty(currentAssignmentId, new RAOnDutyManager.OnDutyCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                Log.d(TAG, "On-duty shift ended");
                runOnUiThread(() -> {
                    isCurrentlyOnDuty = false;
                    currentAssignmentId = null;
                    updateUIStatus(false);
                    Toast.makeText(RAOnDutyToggleActivity.this, "On-duty shift ended", Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onError(String error) {
                Log.e(TAG, "Failed to end on-duty shift: " + error);
                runOnUiThread(() -> {
                    isCurrentlyOnDuty = true;
                    switchOnDuty.setChecked(true);
                    Toast.makeText(RAOnDutyToggleActivity.this, "Failed to end on-duty: " + error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    /**
     * Show dialog when there's an overlapping on-duty assignment
     * Offers to end the existing shift and start a new one
     */
    private void showOverlappingAssignmentDialog(Calendar newEndTime) {
        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
        builder.setTitle("Already On Duty")
               .setMessage("You already have an active on-duty shift. Would you like to end it and start a new one?")
               .setPositiveButton("End & Start New", (dialog, which) -> {
                   // First end the existing shift, then start a new one
                   endOnDutyShiftThenStartNew(newEndTime);
               })
               .setNegativeButton("Cancel", (dialog, which) -> {
                   // Reset the switch
                   isCurrentlyOnDuty = true;
                   switchOnDuty.setChecked(true);
                   dialog.dismiss();
               })
               .setCancelable(false)
               .show();
    }

    /**
     * End the current on-duty shift and then start a new one
     */
    private void endOnDutyShiftThenStartNew(Calendar newEndTime) {
        if (currentAssignmentId == null || currentAssignmentId <= 0) {
            Log.e(TAG, "No assignment ID available to cancel");
            Toast.makeText(this, "Error: Could not find active assignment to end", Toast.LENGTH_SHORT).show();
            isCurrentlyOnDuty = true;
            switchOnDuty.setChecked(true);
            return;
        }

        Log.d(TAG, "Ending existing on-duty shift (ID: " + currentAssignmentId + ") before starting new one");

        Toast.makeText(this, "Ending previous shift...", Toast.LENGTH_SHORT).show();

        onDutyManager.endOnDuty(currentAssignmentId, new RAOnDutyManager.OnDutyCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                Log.d(TAG, "Previous on-duty shift ended successfully");
                // Now start the new shift
                startOnDutyShift(newEndTime);
            }

            @Override
            public void onError(String error) {
                Log.e(TAG, "Failed to end previous on-duty shift: " + error);
                runOnUiThread(() -> {
                    isCurrentlyOnDuty = true;
                    switchOnDuty.setChecked(true);
                    Toast.makeText(RAOnDutyToggleActivity.this, "Failed to end previous shift: " + error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    /**
     * Format time string for display
     */
    private String formatTime(String isoTime) {
        try {
            SimpleDateFormat isoFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
            SimpleDateFormat displayFormat = new SimpleDateFormat("MMM dd, HH:mm", Locale.US);
            Calendar cal = Calendar.getInstance();
            cal.setTime(isoFormat.parse(isoTime));
            return displayFormat.format(cal.getTime());
        } catch (Exception e) {
            Log.e(TAG, "Error formatting time: " + e.getMessage());
            return isoTime;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh status when returning to this activity
        checkCurrentStatus();
    }
}

