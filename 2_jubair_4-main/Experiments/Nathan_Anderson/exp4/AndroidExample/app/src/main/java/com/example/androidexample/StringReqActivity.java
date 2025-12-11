package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.webkit.URLUtil;
import android.widget.Button;
import android.widget.TextView;

import com.android.volley.Request;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.VolleyLog;
import com.android.volley.toolbox.StringRequest;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class StringReqActivity extends AppCompatActivity {

    // UI components
    private Button btnStringReq;
    private TextView msgResponse;

    int n = 0;

    // API URL for fetching string response
    private static String URL_STRING_REQ = "https://jsonplaceholder.typicode.com/users/0";
    // Alternative URLs for testing purposes
    // public static final String URL_STRING_REQ = "https://2aa87adf-ff7c-45c8-89bc-f3fbfaa16d15.mock.pstmn.io/users/1";
    // public static final String URL_STRING_REQ = "http://10.0.2.2:8080/users/1";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_string_req);

        // Initializing UI components
        btnStringReq = findViewById(R.id.btnStringReq);
        msgResponse = findViewById(R.id.msgResponse);

        // Setting click listener on the button to trigger the string request
        btnStringReq.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                URL_STRING_REQ = URL_STRING_REQ.replace(Integer.toString(n), Integer.toString(n+1));
                n+=1;
                System.out.println(URL_STRING_REQ);
                makeStringReq();
                btnStringReq.setText("Next");
            }
        });
    }

    /**
     * Makes a string request using Volley library
     **/
    private void makeStringReq() {
        // Creating a new String request
        StringRequest stringRequest = new StringRequest(
                Request.Method.GET, // HTTP method (GET request)
                URL_STRING_REQ, // API URL
                new Response.Listener<String>() {
                    @Override
                    public void onResponse(String response) {
                        try {
                            // Convert raw response into a JSONObject
                            JSONObject jsonObject = new JSONObject(response);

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
                            if (n > 10){
                                msgResponse.setText("No more users");
                            }
                            else {
                                msgResponse.setText("Error parsing JSON");
                            }
                        }
                    }
                },
                new Response.ErrorListener() {
                    @Override
                    public void onErrorResponse(VolleyError error) {
                        // Log the error details
                        Log.e("Volley Error", error.toString());

                        // Show an error message in the UI
                        if (n > 10) {
                            msgResponse.setText("No More Users." + " stop".repeat(n-10));
                        } else {
                            msgResponse.setText("Failed to load data. Please try again.");
                        }
                    }
                }
        ) {
            @Override
            public Map<String, String> getHeaders() {
                // Headers for the request (if needed)
                Map<String, String> headers = new HashMap<>();
                // Example headers (uncomment if needed)
                // headers.put("Authorization", "Bearer YOUR_ACCESS_TOKEN");
                // headers.put("Content-Type", "application/json");
                return headers;
            }

            @Override
            protected Map<String, String> getParams() {
                // Parameters for the request (if needed)
                Map<String, String> params = new HashMap<>();
                // Example parameters (uncomment if needed)
                // params.put("param1", "value1");
                // params.put("param2", "value2");
                return params;
            }
        };

        // Adding request to the Volley request queue
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(stringRequest);
    }
}
