package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/**
 * Activity for editing existing grocery items.
 * Allows users to update item details or delete items from the grocery list.
 */
public class EditGrocery extends AppCompatActivity {

    private EditText etItemName, etQuantity, etUnit, etNotes, etPrice;
    private Button btnSave, btnCancel, btnDelete, btnSelectDueDate;

    private int groceryId;
    private String itemName, unit, notes;
    private int quantity;
    private double price;
    private String dueDate;
    private String selectedDueDate = null;

    private static final String UPDATE_PROFILE_URL = "http://coms-3090-029.class.las.iastate.edu:8080/groceries";

    /**
     * Initializes the edit grocery form and populates fields with existing data.
     *
     * @param savedInstanceState saved state bundle
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_grocery);

        // Get data from intent
        groceryId = getIntent().getIntExtra("GROCERY_ID", -1);
        itemName = getIntent().getStringExtra("ITEM_NAME");
        quantity = getIntent().getIntExtra("QUANTITY", 0);
        unit = getIntent().getStringExtra("UNIT");
        notes = getIntent().getStringExtra("NOTES");
        price = getIntent().getDoubleExtra("PRICE", 0.0);
        dueDate = getIntent().getStringExtra("DUE_DATE");

        String url = UPDATE_PROFILE_URL + "/" + groceryId;

        Log.d("Update URL", url);
        // Initialize views
        etItemName = findViewById(R.id.etItemName);
        etQuantity = findViewById(R.id.etQuantity);
        etUnit = findViewById(R.id.etUnit);
        etNotes = findViewById(R.id.etNotes);
        etPrice = findViewById(R.id.etPrice);
        btnSave = findViewById(R.id.btnSave);
        btnCancel = findViewById(R.id.btnCancel);
        btnDelete = findViewById(R.id.btnDeleteItem);
        btnSelectDueDate = findViewById(R.id.btnSelectDueDate);

        // Populate fields with existing data
        etItemName.setText(itemName);
        etQuantity.setText(String.valueOf(quantity));
        etUnit.setText(unit);
        etNotes.setText(notes);
        etPrice.setText(String.valueOf(price));

        // Set initial due date
        if (dueDate != null && !dueDate.isEmpty() && !dueDate.equals("null")) {
            selectedDueDate = dueDate;
            btnSelectDueDate.setText("Due: " + dueDate);
        }

        // Date picker button
        btnSelectDueDate.setOnClickListener(v -> showDatePicker());

        btnSave.setOnClickListener(v -> {
            // TODO: Implement save logic to update backend
            String name = etItemName.getText().toString().trim();
            String quantityStr = etQuantity.getText().toString().trim();
            String unitStr = etUnit.getText().toString().trim();
            String notesStr = etNotes.getText().toString().trim();
            String priceStr = etPrice.getText().toString().trim();

            if (name.isEmpty() || quantityStr.isEmpty() || unitStr.isEmpty()) {
                Toast.makeText(this, "Name, Quantity, and Unit are required", Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                int quantity = Integer.parseInt(quantityStr);
                if (quantity <= 0) {
                    Toast.makeText(this, "Quantity must be greater than 0", Toast.LENGTH_SHORT).show();
                    return;
                }

                double price = 0.0;
                if (!priceStr.isEmpty()) {
                    try {
                        price = Double.parseDouble(priceStr);
                        if (price < 0) {
                            Toast.makeText(this, "Price cannot be negative", Toast.LENGTH_SHORT).show();
                            return;
                        }
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "Please enter a valid price", Toast.LENGTH_SHORT).show();
                        return;
                    }
                }

                updateItem(name, quantity, unitStr, notesStr, price, selectedDueDate, url);
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Please enter a valid number for quantity", Toast.LENGTH_SHORT).show();
            }
    /**
     * Shows a date picker dialog for updating the grocery item due date.
     */
        });

        btnCancel.setOnClickListener(v -> finish());

        btnDelete.setOnClickListener(v -> {
            deleteItem(url);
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
                    btnSelectDueDate.setText("Due: " + selectedDueDate);
                },
                year, month, day
        );
        datePickerDialog.show();
    }

    private void updateItem(String name, int quantity, String units, String notes, double price, String dueDate, String url) {
        // Implement the logic to update the grocery item in the backend
        RequestQueue queue = Volley.newRequestQueue(this);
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

        Log.d("EditGrocery", "Updating grocery at URL: " + url);
        Log.d("EditGrocery", "Request body: " + jsonBody.toString());

        StringRequest request = new StringRequest(
                Request.Method.PUT,
                url,
                response -> {
                    Log.d("editResponse", response);
                    Toast.makeText(EditGrocery.this, "Grocery item updated successfully", Toast.LENGTH_SHORT).show();
                    finish();
                },
                error -> {
                    error.printStackTrace();
                    if (error.networkResponse != null && error.networkResponse.data != null) {
                        String resp = new String(error.networkResponse.data, StandardCharsets.UTF_8);
                        Log.d("VolleyErrorBody", resp);
                    }
                    Toast.makeText(EditGrocery.this, "Failed to update item", Toast.LENGTH_LONG).show();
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

    private void deleteItem(String url) {
        RequestQueue queue = Volley.newRequestQueue(this);

        Log.d("EditGrocery", "Deleting grocery at URL: " + url);

        StringRequest delete = new StringRequest(
                Request.Method.DELETE,
                url,
                response -> {
                    Log.d("deleteResponse", response);
                    Toast.makeText(EditGrocery.this, "Grocery item deleted successfully", Toast.LENGTH_SHORT).show();
                    finish();
                },
                error -> {
                    error.printStackTrace();
                    if (error.networkResponse != null && error.networkResponse.data != null) {
                        String resp = new String(error.networkResponse.data, StandardCharsets.UTF_8);
                        Log.d("VolleyErrorBody", resp);
                    }
                    Toast.makeText(EditGrocery.this, "Failed to delete item", Toast.LENGTH_LONG).show();
                }
        );

        queue.add(delete);
    }

}