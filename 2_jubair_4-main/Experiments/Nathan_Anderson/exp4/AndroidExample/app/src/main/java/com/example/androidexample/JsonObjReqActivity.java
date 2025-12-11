package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class JsonObjReqActivity extends AppCompatActivity {

    // UI Components
    private Button btnJsonObjReq;
    private TextView msgResponse;

    // API URL to fetch JSON object data
    private static final String URL_JSON_OBJECT = "https://jsonplaceholder.typicode.com/users/1";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_json_obj_req);

        // Initializing UI components
        btnJsonObjReq = findViewById(R.id.btnJsonObj);
        msgResponse = findViewById(R.id.msgResponse);

        // Set a click listener to trigger JSON object request
        btnJsonObjReq.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                makeJsonObjReq();
            }
        });
    }

    /**
     * Method to make a JSON object request using the Volley library
     */
    private void makeJsonObjReq() {
        JsonObjectRequest jsonObjReq = new JsonObjectRequest(
                Request.Method.GET, // HTTP method (GET request)
                URL_JSON_OBJECT, // API URL
                null, // Request body (null for GET request)
                new Response.Listener<JSONObject>() {
                    @Override
                    public void onResponse(JSONObject response) {
                        try {
                            // Convert raw response into a JSONObject
                            JSONObject jsonObject = new JSONObject(String.valueOf(response));

                            // Extract id and info
                            int id = jsonObject.getInt("id");
                            String name = jsonObject.getString("name");
                            String username = jsonObject.getString("username");
                            String email = jsonObject.getString("email");
                            String phone = jsonObject.getString("phone");
                            String website = jsonObject.getString("website");

                            // Extract address
                            JSONObject address = jsonObject.getJSONObject("address");
                            String street = address.getString("street");
                            String suite = address.getString("suite");
                            String city = address.getString("city");
                            String zipcode = address.getString("zipcode");

                            // Extract geo
                            JSONObject geo = address.getJSONObject("geo");
                            String lat = geo.getString("lat");
                            String lng = geo.getString("lng");

                            // Extract company
                            JSONObject company = jsonObject.getJSONObject("company");
                            String companyName = company.getString("name");
                            String catchPhrase = company.getString("catchPhrase");
                            String bs = company.getString("bs");

                            // Build a formatted string to display
                            String formatted =
                                    "ID: " + id + "\n"
                                            + "Name: " + name + "\n"
                                            + "Username: " + username + "\n"
                                            + "Email: " + email + "\n"
                                            + "Phone: " + phone + "\n"
                                            + "Website: " + website + "\n\n"
                                            + "Address:\n"
                                            + street + ", " + suite + "\n"
                                            + city + " - " + zipcode + "\n"
                                            + "Geo: (" + lat + ", " + lng + ")\n\n"
                                            + "Company:\n"
                                            + companyName + "\n"
                                            + "\"" + catchPhrase + "\"\n"
                                            + bs;

                            // Display formatted string in TextView
                            msgResponse.setText(formatted);

                        } catch (Exception e) {
                            msgResponse.setText("Error parsing JSON");
                        }
                    }
                },
                new Response.ErrorListener() {
                    @Override
                    public void onErrorResponse(VolleyError error) {
                        // Log error details
                        Log.e("Volley Error", error.toString());

                        // Display an error message in UI
                        msgResponse.setText("Failed to load data. Please try again.");
                    }
                }
        ) {
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                // Define headers if needed
                HashMap<String, String> headers = new HashMap<>();
                // Example headers (uncomment if needed)
                // headers.put("Authorization", "Bearer YOUR_ACCESS_TOKEN");
                // headers.put("Content-Type", "application/json");
                return headers;
            }

            @Override
            protected Map<String, String> getParams() {
                // Define parameters if needed
                Map<String, String> params = new HashMap<>();
                // Example parameters (uncomment if needed)
                // params.put("param1", "value1");
                // params.put("param2", "value2");
                return params;
            }
        };

        // Adding request to the Volley request queue
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(jsonObjReq);
    }
}
