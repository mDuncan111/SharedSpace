package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;
import android.util.Log;

import java.nio.charset.StandardCharsets;
import java.util.Calendar;
import java.text.SimpleDateFormat;
import java.util.Locale;

/**
 * Activity for editing existing chores.
 * Allows users to update chore details or delete the chore entirely.
 */
public class EditChore extends AppCompatActivity {

    private EditText choreNameE, choreDescE, chorePointsE, choreDueDateE;
    private Button cancelButton, saveButton, deleteButton;
    private int choreId, chorePoints;
    private String choreName, choreDesc, choreDueDate;
    private static final String BASE_URL = "http://coms-3090-029.class.las.iastate.edu:8080/chores";
    private static final String TAG = "EditChore";

    /**
     * Initializes the edit chore activity and populates fields with existing chore data.
     *
     * @param savedInstanceState saved state bundle
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_chore);

        choreId = getIntent().getIntExtra("CHORE_ID", -1);
        choreName = getIntent().getStringExtra("CHORE_NAME");
        choreDesc = getIntent().getStringExtra("DESCRIPTION");
        chorePoints = getIntent().getIntExtra("POINTS", 0);
        choreDueDate = getIntent().getStringExtra("DUE_DATE");

        choreNameE = findViewById(R.id.chore_edt_name_edt);
        choreDescE = findViewById(R.id.chore_edt_desc_edt);
        chorePointsE = findViewById(R.id.chore_edt_pts_edt);
        choreDueDateE = findViewById(R.id.chore_edt_duedate_edt);
        cancelButton = findViewById(R.id.chore_edt_cancel_btn);
        saveButton = findViewById(R.id.chore_edt_save_btn);
        deleteButton = findViewById(R.id.chore_edt_del_btn);
        Button dueDateBtn = findViewById(R.id.chore_edt_duedate_btn);

        choreNameE.setText(choreName);
        choreDescE.setText(choreDesc);
        chorePointsE.setText(String.valueOf(chorePoints));
        choreDueDateE.setText(choreDueDate);

        cancelButton.setOnClickListener(v -> finish());

        dueDateBtn.setOnClickListener(v -> showDateTimePicker());

        saveButton.setOnClickListener(v -> {
            String name = choreNameE.getText().toString().trim();
            String description = choreDescE.getText().toString().trim();
            String pointsStr = chorePointsE.getText().toString().trim();
            String dueDate = choreDueDateE.getText().toString().trim();

            if (name.isEmpty() || description.isEmpty() || pointsStr.isEmpty() || dueDate.isEmpty()) {
                Toast.makeText(EditChore.this, "Title, Description, Points, and Due Date are required", Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                int points = Integer.parseInt(pointsStr);
                if (points <= 0) {
                    Toast.makeText(EditChore.this, "Point value must be greater than 0", Toast.LENGTH_SHORT).show();
                    return;
                }
                updateChore(name, description, points, dueDate);
            } catch (NumberFormatException e) {
                Toast.makeText(EditChore.this, "Please enter a valid number for point value", Toast.LENGTH_SHORT).show();
            }
        });

        deleteButton.setOnClickListener(v -> {
            deleteChore();
        });
    }

    /**
     * Updates the chore details on the backend server.
     *
     * @param title the updated chore title
     * @param description the updated chore description
     * @param points the updated point value
     * @param dueDate the updated due date in ISO format (YYYY-MM-DDTHH:MM:SS)
     */
    private void updateChore(String title, String description, int points, String dueDate) {
        String url = BASE_URL + "/id/" + choreId;
        RequestQueue queue = Volley.newRequestQueue(this);
        JSONObject jsonBody = new JSONObject();
        try {
            jsonBody.put("title", title);
            jsonBody.put("description", description);
            jsonBody.put("points", points);
            jsonBody.put("dueDate", dueDate);
        }
        catch (JSONException e) {
            Log.e(TAG, "JSON creation error: " + e.getMessage());
        }

        StringRequest request = new StringRequest(
                Request.Method.PUT,
                url,
                response -> {
                    Log.d(TAG, "Response: " + response);
                    Toast.makeText(EditChore.this, "Update Chore Successful", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(EditChore.this, ChoreScreen.class);
                    startActivity(intent);
                    finish();
                },
                error -> {
                    Log.e(TAG, "Error: " + error.toString());
                    if (error.networkResponse != null && error.networkResponse.data != null) {
                        String resp = new String(error.networkResponse.data, StandardCharsets.UTF_8);
                        Log.e(TAG, "Error response: " + resp);
                    }
                    Toast.makeText(EditChore.this, "Edit Chore Failed", Toast.LENGTH_LONG).show();
                }) {
            @Override
            public byte[] getBody() {
                return jsonBody.toString().getBytes(StandardCharsets.UTF_8);
            }

            @Override
            public String getBodyContentType() {
                return "application/json; charset=utf-8";
            }
        };

        queue.add(request);
    }

    private void deleteChore() {
        String url = BASE_URL + "/id/" + choreId;
        RequestQueue queue = Volley.newRequestQueue(this);

        StringRequest delete = new StringRequest(
                Request.Method.DELETE,
                url,
                response -> {
                    Log.d(TAG, "Delete response: " + response);
                    Toast.makeText(EditChore.this, "Delete Chore Successful", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(EditChore.this, ChoreScreen.class);
                    startActivity(intent);
                    finish();
                },
                error -> {
                    Log.e(TAG, "Delete error: " + error.toString());
                    if (error.networkResponse != null && error.networkResponse.data != null) {
                        String resp = new String(error.networkResponse.data, StandardCharsets.UTF_8);
                        Log.e(TAG, "Error response: " + resp);
                    }
                    Toast.makeText(EditChore.this, "Delete Chore Failed", Toast.LENGTH_LONG).show();
                }
        );

        queue.add(delete);
    }

    private void showDateTimePicker() {
        Calendar calendar = Calendar.getInstance();

        // Parse existing date if available
        if (choreDueDate != null && !choreDueDate.isEmpty()) {
            try {
                SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
                calendar.setTime(format.parse(choreDueDate));
            } catch (Exception e) {
                Log.e(TAG, "Error parsing date: " + e.getMessage());
            }
        }

        final int[] selectedYear = {calendar.get(Calendar.YEAR)};
        final int[] selectedMonth = {calendar.get(Calendar.MONTH)};
        final int[] selectedDay = {calendar.get(Calendar.DAY_OF_MONTH)};
        final int[] selectedHour = {calendar.get(Calendar.HOUR_OF_DAY)};
        final int[] selectedMinute = {calendar.get(Calendar.MINUTE)};

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                EditChore.this,
                (view, year, month, dayOfMonth) -> {
                    selectedYear[0] = year;
                    selectedMonth[0] = month;
                    selectedDay[0] = dayOfMonth;

                    // Show time picker after date selection
                    TimePickerDialog timePickerDialog = new TimePickerDialog(
                            EditChore.this,
                            (view1, hourOfDay, minute) -> {
                                selectedHour[0] = hourOfDay;
                                selectedMinute[0] = minute;

                                // Format and set the date/time in the EditText
                                String formattedDateTime = String.format(Locale.US,
                                        "%04d-%02d-%02dT%02d:%02d:00",
                                        selectedYear[0],
                                        selectedMonth[0] + 1,
                                        selectedDay[0],
                                        selectedHour[0],
                                        selectedMinute[0]);
                                choreDueDateE.setText(formattedDateTime);
                            },
                            selectedHour[0],
                            selectedMinute[0],
                            true);
                    timePickerDialog.show();
                },
                selectedYear[0],
                selectedMonth[0],
                selectedDay[0]);

        datePickerDialog.show();
    }
}
