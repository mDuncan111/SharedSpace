package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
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
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/**
 * Activity for adding new grocery items to the shopping list.
 * Supports item details including name, quantity, units, price, notes, and due date.
 */
public class GroceryAdd extends AppCompatActivity {

    private EditText itemName;
    private EditText itemQuantity;
    private EditText itemUnits;
    private EditText itemNotes;
    private EditText itemPrice;
    private Button addItemButton;
    private Button selectDueDateButton;
    private String selectedDueDate = null;
    private static final String BASE_URL = "http://coms-3090-029.class.las.iastate.edu:8080/groceries";
    private TokenManager tokenManager;

    /**
     * Initializes the grocery add form and sets up input validation.
     *
     * @param savedInstanceState saved state bundle
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_grocery_add);

        tokenManager = new TokenManager(this);

        itemName = findViewById(R.id.grocery_name_edt);
        itemQuantity = findViewById(R.id.grocery_item_quantity_edt);
        itemUnits = findViewById(R.id.grocery_units_edt);
        itemNotes = findViewById(R.id.grocery_notes_edt);
        itemPrice = findViewById(R.id.grocery_price_edt);
        addItemButton = findViewById(R.id.grocery_add_btn);
        selectDueDateButton = findViewById(R.id.grocery_due_date_btn);

        selectDueDateButton.setOnClickListener(v -> showDatePicker());

        addItemButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                String name = itemName.getText().toString().trim();
                String quantityStr = itemQuantity.getText().toString().trim();
                String units = itemUnits.getText().toString().trim();
                String notes = itemNotes.getText().toString().trim();
                String priceStr = itemPrice.getText().toString().trim();

                // Validate required fields
                if (name.isEmpty() || quantityStr.isEmpty() || units.isEmpty()) {
                    Toast.makeText(GroceryAdd.this, "Name, Quantity, and Units are required", Toast.LENGTH_SHORT).show();
                    return;
                }

                try {
                    int quantity = Integer.parseInt(quantityStr);
                    if (quantity <= 0) {
                        Toast.makeText(GroceryAdd.this, "Quantity must be greater than 0", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    double price = 0.0;
                    if (!priceStr.isEmpty()) {
                        try {
                            price = Double.parseDouble(priceStr);
                            if (price < 0) {
                                Toast.makeText(GroceryAdd.this, "Price cannot be negative", Toast.LENGTH_SHORT).show();
                                return;
                            }
                        } catch (NumberFormatException e) {
                            Toast.makeText(GroceryAdd.this, "Please enter a valid price", Toast.LENGTH_SHORT).show();
                            return;
                        }
                    }
    /**
     * Shows a date picker dialog for selecting the grocery item due date.
     */

                    addGroceryItem(name, quantity, units, notes, price, selectedDueDate);
                } catch (NumberFormatException e) {
                    Toast.makeText(GroceryAdd.this, "Please enter a valid number for quantity", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, selectedYear, selectedMonth, selectedDay) -> {
                    Calendar selectedCalendar = Calendar.getInstance();
                    selectedCalendar.set(selectedYear, selectedMonth, selectedDay);
                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                    selectedDueDate = sdf.format(selectedCalendar.getTime());
                    selectDueDateButton.setText("Due: " + selectedDueDate);
                },
                year, month, day
        );
        datePickerDialog.show();
    }

    private void addGroceryItem(String name, int quantity, String units, String notes, double price, String dueDate) {
        RequestQueue queue = Volley.newRequestQueue(this);

        String userEmail = tokenManager.getEmail();
        if (userEmail == null || userEmail.isEmpty()) {
            Toast.makeText(this, "User email not found. Please log in again.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Use the endpoint with user email as per API documentation
        String url = BASE_URL + "/user/" + userEmail;

        JSONObject jsonBody = new JSONObject();
        try {
            jsonBody.put("itemName", name);
            jsonBody.put("quantity", quantity);
            jsonBody.put("unit", units);
            if (!notes.isEmpty()) {
                jsonBody.put("notes", notes);
            }
            jsonBody.put("price", price);
            if (dueDate != null && !dueDate.isEmpty()) {
                jsonBody.put("dueDate", dueDate);
            }
        } catch (JSONException e) {
            e.printStackTrace();
            Toast.makeText(this, "Error creating request", Toast.LENGTH_SHORT).show();
            return;
        }

        Log.d("GroceryAdd", "Sending request to: " + url);
        Log.d("GroceryAdd", "Request body: " + jsonBody.toString());

        StringRequest request = new StringRequest(
                Request.Method.POST,
                url,
                response -> {
                    Log.d("GroceryAdd", "Response: " + response);
                    Toast.makeText(GroceryAdd.this, "Grocery item added successfully", Toast.LENGTH_SHORT).show();
                    finish(); // Go back to Grocery list
                },
                error -> {
                    error.printStackTrace();
                    if (error.networkResponse != null && error.networkResponse.data != null) {
                        String resp = new String(error.networkResponse.data, StandardCharsets.UTF_8);
                        Log.d("VolleyErrorBody", resp);
                    }
                    Toast.makeText(GroceryAdd.this, "Failed to add grocery item", Toast.LENGTH_LONG).show();
                }
        ) {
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
}
