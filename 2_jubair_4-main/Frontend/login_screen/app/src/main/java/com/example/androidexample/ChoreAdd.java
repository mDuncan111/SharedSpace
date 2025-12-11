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
 * Activity for adding new chores.
 * Allows users to create chores with title, description, points, and due date.
 */
public class ChoreAdd extends AppCompatActivity {

    private EditText choreName, choreDesc, chorePoints, choreDueDate;
    private Button addChoreButton;
    private static final String BASE_URL = "http://coms-3090-029.class.las.iastate.edu:8080/chores";
    private static final String TAG = "ChoreAdd";
    private TokenManager tokenManager;

    /**
     * Initializes the chore add activity and sets up form fields.
     *
     * @param savedInstanceState saved state bundle
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chore_add);

        // Initialize TokenManager
        tokenManager = new TokenManager(this);

        choreName = findViewById(R.id.chore_add_name_edt);
        choreDesc = findViewById(R.id.chore_add_desc_edt);
        chorePoints = findViewById(R.id.chore_add_pts_edt);
        choreDueDate = findViewById(R.id.chore_add_duedate_edt);
        addChoreButton = findViewById(R.id.chore_add_btn);
        Button dueDateBtn = findViewById(R.id.chore_add_duedate_btn);

        dueDateBtn.setOnClickListener(v -> showDateTimePicker());

        addChoreButton.setOnClickListener(v -> {
            String name = choreName.getText().toString().trim();
            String description = choreDesc.getText().toString().trim();
            String pointsStr = chorePoints.getText().toString().trim();
            String dueDate = choreDueDate.getText().toString().trim();

            if (name.isEmpty() || description.isEmpty() || pointsStr.isEmpty() || dueDate.isEmpty()) {
                Toast.makeText(ChoreAdd.this, "Title, Description, Points, and Due Date are required", Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                int points = Integer.parseInt(pointsStr);
                if (points <= 0) {
                    Toast.makeText(ChoreAdd.this, "Point value must be greater than 0", Toast.LENGTH_SHORT).show();
                    return;
                }
                addChore(name, description, points, dueDate);
            } catch (NumberFormatException e) {
                Toast.makeText(ChoreAdd.this, "Please enter a valid number for point value", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Adds a new chore to the backend API.
     *
     * @param title the chore title
     * @param description the chore description
     * @param points the point value for completing the chore
     * @param dueDate the due date in ISO format (YYYY-MM-DDTHH:MM:SS)
     */
    private void addChore(String title, String description, int points, String dueDate) {
        String email = tokenManager.getEmail();
        if (email == null) {
            Toast.makeText(this, "User email not found", Toast.LENGTH_SHORT).show();
            Log.e(TAG, "Email is null");
            return;
        }

        String url = BASE_URL + "/user/" + email;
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
            e.printStackTrace();
        }

        StringRequest request = new StringRequest(
                Request.Method.POST,
                url,
                response -> {
                    Log.d(TAG, "Response: " + response);
                    Toast.makeText(ChoreAdd.this, "Add Chore Successful", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(ChoreAdd.this, ChoreScreen.class);
                    startActivity(intent);
                    finish();
                },
                error -> {
                    Log.e(TAG, "Error: " + error.toString());
                    if (error.networkResponse != null && error.networkResponse.data != null) {
                        String resp = new String(error.networkResponse.data, StandardCharsets.UTF_8);
                        Log.e(TAG, "Error response: " + resp);
                    }
                    Toast.makeText(ChoreAdd.this, "Add Chore Failed", Toast.LENGTH_LONG).show();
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

    private void showDateTimePicker() {
        Calendar calendar = Calendar.getInstance();

        final int[] selectedYear = {calendar.get(Calendar.YEAR)};
        final int[] selectedMonth = {calendar.get(Calendar.MONTH)};
        final int[] selectedDay = {calendar.get(Calendar.DAY_OF_MONTH)};
        final int[] selectedHour = {calendar.get(Calendar.HOUR_OF_DAY)};
        final int[] selectedMinute = {calendar.get(Calendar.MINUTE)};

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                ChoreAdd.this,
                (view, year, month, dayOfMonth) -> {
                    selectedYear[0] = year;
                    selectedMonth[0] = month;
                    selectedDay[0] = dayOfMonth;

                    // Show time picker after date selection
                    TimePickerDialog timePickerDialog = new TimePickerDialog(
                            ChoreAdd.this,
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
                                choreDueDate.setText(formattedDateTime);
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
