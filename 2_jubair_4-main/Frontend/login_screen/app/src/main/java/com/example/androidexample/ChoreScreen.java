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
 * Activity for managing chores.
 * Displays chores with filtering options for pending, completed, and overdue items.
 * Supports adding, editing, and marking chores as complete.
 */
public class ChoreScreen extends AppCompatActivity {

    private Button choreListButton, choreCompButton, choreAddButton, choreOverdueButton;
    private RecyclerView recyclerView;
    private RequestQueue requestQueue;
    private ChoreAdapter adapter;
    private List<Map<String, Object>> choreList;
    private List<Map<String, Object>> allChores;
    private static final String TAG = "Chore";
    private static final String BASE_URL = "http://coms-3090-029.class.las.iastate.edu:8080/chores";
    private String currentFilter = "pending"; //"pending", "completed"
    private String apartmentNumber;
    private TokenManager tokenManager;

    /**
     * Initializes the chore screen and sets up chore list view.
     *
     * @param savedInstanceState saved state bundle
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chore);

        // Initialize TokenManager and get apartment number
        tokenManager = new TokenManager(this);
        apartmentNumber = tokenManager.getApartmentNumber();

        recyclerView = findViewById(R.id.recyclerViewChores);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        requestQueue = Volley.newRequestQueue(this);

        choreList = new ArrayList<>();
        allChores = new ArrayList<>();
        adapter = new ChoreAdapter(choreList);
        recyclerView.setAdapter(adapter);

        choreListButton = findViewById(R.id.chore_list_btn);
        choreCompButton = findViewById(R.id.chore_comp_btn);
        choreAddButton = findViewById(R.id.chore_add_screen_btn);
        choreOverdueButton = findViewById(R.id.chore_over_btn);

        choreListButton.setOnClickListener(v -> {
            currentFilter = "pending";
            fetchChores(currentFilter);
        });

        choreCompButton.setOnClickListener(v -> {
            currentFilter = "completed";
            fetchChores(currentFilter);
        });

        choreOverdueButton.setOnClickListener(v -> {
            currentFilter = "overdue";
            fetchChores(currentFilter);
        });

        choreAddButton.setOnClickListener(v -> {
            startActivity(new android.content.Intent(ChoreScreen.this, ChoreAdd.class));
        });
    }

    /**
     * Fetches chores from the backend API based on the specified filter.
     *
     * @param filter the filter type ("pending", "completed")
     */
    private void fetchChores(String filter) {
        String url;
        if (filter.equals("pending")) {
            url = BASE_URL + "/pending/" + apartmentNumber;
        } else if (filter.equals("completed")) {
            url = BASE_URL + "/completed/" + apartmentNumber;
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
                    parseChores(response);
                },
                error -> {
                    Log.e(TAG, "Error: " + error.toString());
                    Toast.makeText(ChoreScreen.this, "Failed to fetch chores", Toast.LENGTH_SHORT).show();
                }
        );

        requestQueue.add(request);
    }

    private void parseChores(JSONArray jsonArray) {
        allChores.clear();
        try {
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject obj = jsonArray.getJSONObject(i);

                Map<String, Object> item = new HashMap<>();
                item.put("id", obj.getInt("id"));
                item.put("title", obj.getString("title"));
                item.put("choreName", obj.getString("title")); // Store as both for compatibility
                item.put("description", obj.optString("description", ""));
                item.put("points", obj.optInt("points"));
                item.put("dueDate", obj.getString("dueDate"));

                allChores.add(item);
            }
            applyFilter();
        } catch (JSONException e) {
            Log.e(TAG, "JSON Parsing error: " + e.getMessage());
            Toast.makeText(this, "Error parsing data", Toast.LENGTH_SHORT).show();
        }
    }

    private void applyFilter() {
        choreList.clear();
        // All items from API are already filtered by endpoint, just add them all
        choreList.addAll(allChores);
        adapter.notifyDataSetChanged();
    }

    private void updateChoreStatus(int choreId) {
        String url = BASE_URL + "/id/" + choreId + "/complete";

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.PUT,
                url,
                null,
                response -> {
                    Log.d(TAG, "Chore status updated: " + choreId);

                    Toast.makeText(ChoreScreen.this, "Successfully updated chore status", Toast.LENGTH_SHORT).show();
                    fetchChores(currentFilter);
                },
                error -> Log.e(TAG, "Error updating chore status: " + error.toString())
        );

        requestQueue.add(request);
    }

    private class ChoreAdapter extends RecyclerView.Adapter<ChoreViewHolder> {
        private List<Map<String, Object>> items;

        public ChoreAdapter(List<Map<String, Object>> items) {
            this.items = items;
        }

        @Override
        public ChoreViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chore, parent, false);
            return new ChoreViewHolder(view);
        }

        @Override
        public void onBindViewHolder(ChoreViewHolder holder, int position) {
            Map<String, Object> item = items.get(position);

            String choreName = (String) item.get("choreName");
            String description = (String) item.getOrDefault("description", "");
            Object pointsObj = item.get("points");
            int points = pointsObj != null ? (int) pointsObj : 0;
            Object idObj = item.get("id");
            int choreId = idObj != null ? (int) idObj : 0;
            String dueDate = (String) item.get("dueDate");

            holder.tvChoreName.setText(choreName);
            holder.tvChoreDesc.setText(description != null && !description.isEmpty() ? description : "No description");
            holder.tvChorePoints.setText(String.valueOf(points));

            holder.cbChoreComp.setOnCheckedChangeListener(null);
            holder.cbChoreComp.setChecked(false);

            holder.cbChoreComp.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    updateChoreStatus(choreId);
                }
            });

            holder.btnChoreEdit.setOnClickListener(v -> {
                android.content.Intent intent = new android.content.Intent(ChoreScreen.this, EditChore.class);
                intent.putExtra("CHORE_ID", choreId);
                intent.putExtra("CHORE_NAME", choreName);
                intent.putExtra("DESCRIPTION", description);
                intent.putExtra("POINTS", points);
                intent.putExtra("DUE_DATE", dueDate);
                startActivity(intent);
            });
        }

        @Override
        public int getItemCount() {
            return items.size();
        }
    }

    public static class ChoreViewHolder extends RecyclerView.ViewHolder {
        TextView tvChoreName, tvChoreDesc, tvChorePoints;
        CheckBox cbChoreComp;
        Button btnChoreEdit;
        public ChoreViewHolder(View itemView) {
            super(itemView);
            tvChoreName = itemView.findViewById(R.id.tvChoreName);
            tvChoreDesc = itemView.findViewById(R.id.tvChoreDesc);
            tvChorePoints = itemView.findViewById(R.id.tvChorePoints);
            cbChoreComp = itemView.findViewById(R.id.cbChoreComp);
            btnChoreEdit = itemView.findViewById(R.id.btnChoreEdit);
        }
    }
}
