package com.example.androidexample;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;

/**
 * Activity for adding new packages.
 * Allows users to create chores with carrier name, tracking number, recipient name, and description.
 */
public class PackagesAdd extends AppCompatActivity {

    private EditText carrierName, trackingNumber, recipient, description;
    private Button addPackageButton;
    private static final String ADD_PACKAGE_URL = "http://coms-3090-029.class.las.iastate.edu:8080/package";

    /**
     * Initializes the package add activity and sets up form fields.
     *
     * @param savedInstanceState saved state bundle
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_packages_add);

        carrierName = findViewById(R.id.pkg_add_carrier_edt);
        trackingNumber = findViewById(R.id.pkg_add_tracknum_edt);
        recipient = findViewById(R.id.pkg_add_recip_edt);
        description = findViewById(R.id.pkg_add_desc_edt);
        addPackageButton = findViewById(R.id.pkg_add_btn);

        addPackageButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                String cn = carrierName.getText().toString().trim();
                String tn = trackingNumber.getText().toString().trim();
                String rc = recipient.getText().toString().trim();
                String de = description.getText().toString().trim();

                if (cn.isEmpty() || tn.isEmpty() || rc.isEmpty()) {
                    Toast.makeText(PackagesAdd.this, "Carrier, Tracking Number, and Recipient are required", Toast.LENGTH_SHORT).show();
                    return;
                }

                try {
                    int TN = Integer.parseInt(tn);
                    addPackage(cn, TN, rc, de);
                } catch (NumberFormatException e) {
                    Toast.makeText(PackagesAdd.this, "Please enter a valid number for Tracking Number", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    /**
     * Adds a new package to the backend API.
     *
     * @param carrier the carrier name for the package
     * @param trackNum the tracking number for the package
     * @param recip the recipient of the package
     * @param desc the description for the package
     */
    private void addPackage(String carrier, int trackNum, String recip, String desc) {
        RequestQueue queue = Volley.newRequestQueue(this);
        JSONObject jsonBody = new JSONObject();
        try {
            jsonBody.put("carrierName", carrier);
            jsonBody.put("trackingNumber", trackNum);
            jsonBody.put("recipientName", recip);
            jsonBody.put("description", desc.isEmpty() ? "N/A" : desc);
        }
        catch (JSONException e) {
            e.printStackTrace();
        }

        StringRequest request = new StringRequest(
                Request.Method.POST,
                ADD_PACKAGE_URL,
                response -> {
                    Log.d("LoginResponse", response);
                    if (response.trim().equalsIgnoreCase("Package added successfully")) {
                        Toast.makeText(PackagesAdd.this, "Add Package Successful", Toast.LENGTH_SHORT).show();
                        Intent intent = new Intent(PackagesAdd.this, Packages.class);
                        startActivity(intent);
                        finish();
                    } else {
                        Toast.makeText(PackagesAdd.this, "Add Package Failed", Toast.LENGTH_LONG).show();
                    }
                },
                error -> {
                    error.printStackTrace();
                    if (error.networkResponse != null && error.networkResponse.data != null) {
                        String resp = new String(error.networkResponse.data, StandardCharsets.UTF_8);
                        Log.d("VolleyErrorBody", resp);
                    }
                    Toast.makeText(PackagesAdd.this, "Add Package Failed", Toast.LENGTH_LONG).show();
                }) {
            @Override
            public byte[] getBody() { return jsonBody.toString().getBytes(StandardCharsets.UTF_8); }

            @Override
            public String getBodyContentType() { return "application/json; charset=utf-8"; }
        };

        queue.add(request);
    }
}
