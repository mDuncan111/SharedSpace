package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.TextView;
import android.widget.Toast;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Activity for managing grocery lists.
 * Displays grocery items with filtering options for purchased/unpurchased items.
 * Supports adding, editing, and marking items as purchased.
 */
public class Grocery extends AppCompatActivity {
    private static final String TAG = "Grocery";
    private static final String BASE_URL = "http://coms-3090-029.class.las.iastate.edu:8080/groceries";

    private RecyclerView recyclerView;
    private GroceryAdapter adapter;
    private List<Map<String, Object>> groceryList;
    private List<Map<String, Object>> allGroceries;
    private RequestQueue requestQueue;
    private Button btnGroceryList, btnPurchased, btnAddGrocery;
    private TextView tvTotalCost;
    private String currentFilter = "unpurchased"; // "purchased", "unpurchased"
    private TokenManager tokenManager;
    private String apartmentNumber;

    /**
     * Initializes the grocery activity and sets up the grocery list view.
     *
     * @param savedInstanceState saved state bundle
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_grocery);

        // Initialize TokenManager to get apartment number
        tokenManager = new TokenManager(this);
        apartmentNumber = tokenManager.getApartmentNumber();

        if (apartmentNumber == null || apartmentNumber.isEmpty()) {
            Toast.makeText(this, "No apartment assigned. Please contact your RA.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        recyclerView = findViewById(R.id.recyclerViewGroceries);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        btnGroceryList = findViewById(R.id.btnGroceryList);
        btnPurchased = findViewById(R.id.btnPurchased);
        btnAddGrocery = findViewById(R.id.btnAddGrocery);
        tvTotalCost = findViewById(R.id.tvTotalCost);

        groceryList = new ArrayList<>();
        allGroceries = new ArrayList<>();
        adapter = new GroceryAdapter(groceryList);
        recyclerView.setAdapter(adapter);

        requestQueue = Volley.newRequestQueue(this);

        btnGroceryList.setOnClickListener(v -> {
            currentFilter = "unpurchased";
            fetchGroceries(currentFilter);
        });

        btnPurchased.setOnClickListener(v -> {
            currentFilter = "purchased";
            fetchGroceries(currentFilter);
        });

        btnAddGrocery.setOnClickListener(v -> {
            // Open the GroceryAdd activity
            startActivity(new android.content.Intent(Grocery.this, GroceryAdd.class));
        });

        // Fetch unpurchased groceries by default
        fetchGroceries(currentFilter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh the list when returning to this activity
        fetchGroceries(currentFilter);
    }

    private void fetchGroceries(String filter) {
        String url;
        if (filter.equals("unpurchased")) {
            url = BASE_URL + "/unpurchased/" + apartmentNumber;
        } else if (filter.equals("purchased")) {
            url = BASE_URL + "/purchased/" + apartmentNumber;
        } else {
            url = BASE_URL + "/" + apartmentNumber;
        }

        Log.d(TAG, "Fetching from URL: " + url);

        JsonArrayRequest request = new JsonArrayRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    Log.d(TAG, "Response: " + response.toString());
                    parseGroceries(response);
                },
                error -> {
                    Log.e(TAG, "Error: " + error.toString());
                    Toast.makeText(Grocery.this, "Failed to fetch groceries", Toast.LENGTH_SHORT).show();
                }
        );

        requestQueue.add(request);
    }


    private void parseGroceries(JSONArray jsonArray) {
        allGroceries.clear();
        try {
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject obj = jsonArray.getJSONObject(i);

                Map<String, Object> item = new HashMap<>();
                item.put("id", obj.getInt("id"));
                item.put("itemName", obj.getString("itemName"));
                item.put("quantity", obj.getInt("quantity"));
                item.put("unit", obj.getString("unit"));
                item.put("purchased", obj.getBoolean("purchased"));
                item.put("notes", obj.optString("notes", ""));
                item.put("addedBy", obj.optString("addedBy", null));
                item.put("createdDate", obj.getString("createdDate"));
                item.put("purchasedDate", obj.optString("purchasedDate", null));
                item.put("price", obj.optDouble("price", 0.0));
                item.put("dueDate", obj.optString("dueDate", null));

                allGroceries.add(item);
            }
            applyFilter();
        } catch (JSONException e) {
            Log.e(TAG, "JSON Parsing error: " + e.getMessage());
            Toast.makeText(this, "Error parsing data", Toast.LENGTH_SHORT).show();
        }
    }

    private void applyFilter() {
        groceryList.clear();
        double totalCost = 0.0;

        for (Map<String, Object> item : allGroceries) {
             boolean purchased = (boolean) item.get("purchased");

            if (currentFilter.equals("purchased") && purchased) {
                groceryList.add(item);
                totalCost += (double) item.get("price");
            } else if (currentFilter.equals("unpurchased") && !purchased) {
                groceryList.add(item);
                totalCost += (double) item.get("price");
            }
        }

        // Update total cost display
        tvTotalCost.setText(String.format("Total Cost: $%.2f", totalCost));

        adapter.notifyDataSetChanged();
    }

    private void updatePurchaseStatus(int groceryId, boolean purchased) {
        String url = BASE_URL + "/" + groceryId + (purchased ? "/purchase" : "/unpurchase");

        Log.d(TAG, "Updating purchase status at URL: " + url);

        com.android.volley.toolbox.StringRequest request = new com.android.volley.toolbox.StringRequest(
                Request.Method.PUT,
                url,
                response -> {
                    Log.d(TAG, "Grocery item status updated: " + groceryId);
                    Toast.makeText(Grocery.this, "Successfully updated grocery item", Toast.LENGTH_SHORT).show();
                    // Re-fetch the correct list after updating
                    fetchGroceries(currentFilter);
                },
                error -> {
                    Log.e(TAG, "Error updating grocery: " + error.toString());
                    Toast.makeText(Grocery.this, "Failed to update grocery item", Toast.LENGTH_SHORT).show();
                    // Refresh to restore correct state
                    fetchGroceries(currentFilter);
                }
        );

        requestQueue.add(request);
    }


    // Inner Adapter Class
    private class GroceryAdapter extends RecyclerView.Adapter<GroceryViewHolder> {
        private List<Map<String, Object>> items;

        public GroceryAdapter(List<Map<String, Object>> items) {
            this.items = items;
        }

        @Override
        public GroceryViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_grocery, parent, false);
            return new GroceryViewHolder(view);
        }

        @Override
        public void onBindViewHolder(GroceryViewHolder holder, int position) {
            Map<String, Object> item = items.get(position);

            String itemName = (String) item.get("itemName");
            int quantity = (int) item.get("quantity");
            String unit = (String) item.get("unit");
            boolean purchased = (boolean) item.get("purchased");
            String notes = (String) item.get("notes");
            int groceryId = (int) item.get("id");
            double price = (double) item.get("price");
            String dueDate = (String) item.get("dueDate");

            holder.tvItemName.setText(itemName);
            holder.tvQuantity.setText(quantity + " " + unit);
            holder.tvNotes.setText(notes.isEmpty() ? "No notes" : notes);
            holder.tvPrice.setText(String.format("Price: $%.2f", price));

            // Format and display due date
            if (dueDate != null && !dueDate.isEmpty() && !dueDate.equals("null")) {
                holder.tvDueDate.setText("Due: " + dueDate);
                holder.tvDueDate.setVisibility(View.VISIBLE);
            } else {
                holder.tvDueDate.setText("Due: N/A");
                holder.tvDueDate.setVisibility(View.VISIBLE);
            }

            holder.cbPurchased.setOnCheckedChangeListener(null);
            holder.cbPurchased.setChecked(purchased);

            holder.cbPurchased.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked != purchased) {
                    item.put("purchased", isChecked);
                    updatePurchaseStatus(groceryId, isChecked);
                }
            });

            holder.btnEditItem.setOnClickListener(new View.OnClickListener(){
                @Override
                public void onClick(View v) {
                    android.content.Intent intent = new android.content.Intent(Grocery.this, EditGrocery.class);
                    intent.putExtra("GROCERY_ID", groceryId);
                    intent.putExtra("ITEM_NAME", itemName);
                    intent.putExtra("QUANTITY", quantity);
                    intent.putExtra("UNIT", unit);
                    intent.putExtra("NOTES", notes);
                    intent.putExtra("PURCHASED", purchased);
                    intent.putExtra("PRICE", price);
                    intent.putExtra("DUE_DATE", dueDate);
                    startActivity(intent);
                }});
        }



        @Override
        public int getItemCount() {
            return items.size();
        }
    }

    // ViewHolder Class
    public class GroceryViewHolder extends RecyclerView.ViewHolder {
        TextView tvItemName, tvQuantity, tvNotes, tvPrice, tvDueDate;
        CheckBox cbPurchased;
        Button btnEditItem;

        public GroceryViewHolder(View itemView) {
            super(itemView);
            tvItemName = itemView.findViewById(R.id.tvItemName);
            tvQuantity = itemView.findViewById(R.id.tvQuantity);
            tvNotes = itemView.findViewById(R.id.tvNotes);
            tvPrice = itemView.findViewById(R.id.tvPrice);
            tvDueDate = itemView.findViewById(R.id.tvDueDate);
            cbPurchased = itemView.findViewById(R.id.cbPurchased);
            btnEditItem = itemView.findViewById(R.id.btnEditItem);
        }
    }
}