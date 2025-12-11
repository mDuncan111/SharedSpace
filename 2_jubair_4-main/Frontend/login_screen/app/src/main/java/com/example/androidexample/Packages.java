package com.example.androidexample;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Activity for managing room packages.
 * Displays packages and corresponding information for them.
 * Supports adding and claiming packages.
 */
public class Packages extends AppCompatActivity {

    private Button packageAddButton;
    private RecyclerView recyclerView;
    private RequestQueue requestQueue;
    private PackageAdapter adapter;
    private List<Map<String, Object>> allPackages;
    private static final String TAG = "Package";
    private static final String BASE_URL = "http://coms-3090-029.class.las.iastate.edu:8080/package";

    /**
     * Initializes the package screen and sets up package list view.
     *
     * @param savedInstanceState saved state bundle
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_packages);

        recyclerView = findViewById(R.id.recyclerViewPackages);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        requestQueue = Volley.newRequestQueue(this);

        allPackages = new ArrayList<>();
        adapter = new PackageAdapter(allPackages);
        recyclerView.setAdapter(adapter);

        packageAddButton = findViewById(R.id.pkg_add_screen_btn);

        packageAddButton.setOnClickListener(v -> {
            startActivity(new android.content.Intent(Packages.this, PackagesAdd.class));
        });

        fetchPackages();
    }

    /**
     * Fetches packages from the backend API.
     */
    private void fetchPackages() {
        Log.d(TAG, "Fetching from URL: " + BASE_URL);

        JsonArrayRequest request = new JsonArrayRequest(
                Request.Method.GET,
                BASE_URL,
                null,
                response -> {
                    Log.d(TAG, "Response: " + response.toString());
                    parseChores(response);
                },
                error -> {
                    Log.e(TAG, "Error: " + error.toString());
                    Toast.makeText(Packages.this, "Failed to fetch packages", Toast.LENGTH_SHORT).show();
                }
        );

        requestQueue.add(request);
    }

    private void parseChores(JSONArray jsonArray) {
        allPackages.clear();
        try {
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject obj = jsonArray.getJSONObject(i);

                Map<String, Object> item = new HashMap<>();
                item.put("carrierName", obj.getString("carrierName"));
                item.put("trackingNumber", obj.getInt("trackingNumber"));
                item.put("recipientName", obj.getString("recipientName"));
                item.put("description", obj.optString("description", ""));

                allPackages.add(item);
            }
        } catch (JSONException e) {
            Log.e(TAG, "JSON Parsing error: " + e.getMessage());
            Toast.makeText(this, "Error parsing data", Toast.LENGTH_SHORT).show();
        }
    }

    private void deletePackage(String url) {
        RequestQueue queue = Volley.newRequestQueue(this);

        StringRequest delete = new StringRequest(
                Request.Method.DELETE,
                url,
                response -> {
                    Log.d("deleteResponse", response);
                    if (response.trim().equalsIgnoreCase("Package deleted successfully")) {
                        Toast.makeText(Packages.this, "Delete Package Successful", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(Packages.this, "Delete Package Failed", Toast.LENGTH_LONG).show();
                    }
                },
                error -> {
                    error.printStackTrace();
                    if (error.networkResponse != null && error.networkResponse.data != null) {
                        String resp = new String(error.networkResponse.data, StandardCharsets.UTF_8);
                        Log.d("VolleyErrorBody", resp);
                    }
                    Toast.makeText(Packages.this, "Delete Package Failed", Toast.LENGTH_LONG).show();
                }
        );

        queue.add(delete);
    }

    private class PackageAdapter extends RecyclerView.Adapter<PackageViewHolder> {
        private List<Map<String, Object>> items;

        public PackageAdapter(List<Map<String, Object>> items) {
            this.items = items;
        }

        @Override
        public PackageViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_package, parent, false);
            return new PackageViewHolder(view);
        }

        @Override
        public void onBindViewHolder(PackageViewHolder holder, int position) {
            Map<String, Object> item = items.get(position);

            String carrierName = (String) item.get("carrierName");
            int trackingNumber = (int) item.get("trackingNumber");
            String recipientName = (String) item.get("recipientName");
            String description = (String) item.get("description");

            holder.tvCarrierName.setText(carrierName);
            holder.tvTrackingNumber.setText(trackingNumber);
            holder.tvRecipient.setText(recipientName);
            holder.tvDescription.setText(description.isEmpty() ? "No description" : description);

            holder.btnClaim.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    deletePackage(BASE_URL + "/" + trackingNumber);
                    fetchPackages();
                }
            });
        }

        @Override
        public int getItemCount() {
            return items.size();
        }
    }

    public class PackageViewHolder extends RecyclerView.ViewHolder {
        TextView tvCarrierName, tvTrackingNumber, tvRecipient, tvDescription;
        Button btnClaim;
        public PackageViewHolder(View itemView) {
            super(itemView);
            tvCarrierName = itemView.findViewById(R.id.tvPkgCarrierName);
            tvTrackingNumber = itemView.findViewById(R.id.tvPkgTrackNum);
            tvRecipient = itemView.findViewById(R.id.tvPkgRecip);
            tvDescription = itemView.findViewById(R.id.tvPkgDesc);
            btnClaim = itemView.findViewById(R.id.btnPkgClaim);
        }
    }
}
