package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.Toast;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Activity to display list of Lost and Found posts
 */
public class LostAndFoundList extends AppCompatActivity implements LostAndFoundAdapter.OnPostChangedListener {
    private static final String TAG = "LostAndFoundList";

    private RecyclerView recyclerView;
    private LostAndFoundAdapter adapter;
    private List<LostAndFoundPost> posts;
    private RequestQueue requestQueue;
    private String currentUserEmail;
    private TokenManager tokenManager;

    private Button btnAllPosts, btnLostOnly, btnFoundOnly, btnUnresolved, btnMyPosts, btnAddPost;
    private String currentFilter = "all";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lost_and_found_list);

        // Get current user email
        tokenManager = new TokenManager(this);
        currentUserEmail = tokenManager.getEmail();

        // Initialize views
        recyclerView = findViewById(R.id.recyclerViewLostAndFound);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        btnAllPosts = findViewById(R.id.btnAllPosts);
        btnLostOnly = findViewById(R.id.btnLostOnly);
        btnFoundOnly = findViewById(R.id.btnFoundOnly);
        btnUnresolved = findViewById(R.id.btnUnresolved);
        btnMyPosts = findViewById(R.id.btnMyPosts);
        btnAddPost = findViewById(R.id.btnAddPost);

        // Initialize data
        posts = new ArrayList<>();
        adapter = new LostAndFoundAdapter(this, posts, currentUserEmail, this);
        recyclerView.setAdapter(adapter);

        requestQueue = Volley.newRequestQueue(this);

        // Set up button listeners
        btnAllPosts.setOnClickListener(v -> {
            currentFilter = "all";
            fetchPosts();
        });

        btnLostOnly.setOnClickListener(v -> {
            currentFilter = "lost";
            fetchPosts();
        });

        btnFoundOnly.setOnClickListener(v -> {
            currentFilter = "found";
            fetchPosts();
        });

        btnUnresolved.setOnClickListener(v -> {
            currentFilter = "unresolved";
            fetchPosts();
        });

        btnMyPosts.setOnClickListener(v -> {
            currentFilter = "my";
            fetchPosts();
        });

        btnAddPost.setOnClickListener(v -> {
            Intent intent = new Intent(LostAndFoundList.this, LostAndFound.class);
            intent.putExtra("mode", "create");
            startActivity(intent);
        });

        // Load initial data
        fetchPosts();
    }

    @Override
    protected void onResume() {
        super.onResume();
        fetchPosts();
    }

    private void fetchPosts() {
        String url = getUrlForFilter();
        Log.d(TAG, "Fetching posts from: " + url);

        JsonArrayRequest request = new JsonArrayRequest(
                Request.Method.GET,
                url,
                null,
                this::parsePosts,
                error -> {
                    Log.e(TAG, "Error fetching posts: " + error.toString());
                    Toast.makeText(this, "Failed to fetch posts", Toast.LENGTH_SHORT).show();
                }
        );

        requestQueue.add(request);
    }

    private String getUrlForFilter() {
        switch (currentFilter) {
            case "lost":
                return ApiConfig.getLostAndFoundByStatusUrl("LOST");
            case "found":
                return ApiConfig.getLostAndFoundByStatusUrl("FOUND");
            case "unresolved":
                return ApiConfig.LOST_AND_FOUND_UNRESOLVED_ALL;
            case "my":
                return ApiConfig.getLostAndFoundByUserUrl(currentUserEmail);
            default:
                return ApiConfig.LOST_AND_FOUND_ALL;
        }
    }

    private void parsePosts(JSONArray jsonArray) {
        posts.clear();
        try {
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject obj = jsonArray.getJSONObject(i);
                LostAndFoundPost post = new LostAndFoundPost();

                post.setId(obj.getLong("id"));
                // Backend uses "createdByEmail" instead of "userEmail"
                post.setUserEmail(obj.getString("createdByEmail"));
                post.setTitle(obj.getString("title"));
                post.setDescription(obj.getString("description"));
                post.setStatus(obj.getString("status"));
                post.setLocation(obj.getString("location"));

                if (obj.has("imageUrl") && !obj.isNull("imageUrl")) {
                    post.setImageUrl(obj.getString("imageUrl"));
                }

                // Backend uses "createdDate" instead of "createdAt"
                if (obj.has("createdDate") && !obj.isNull("createdDate")) {
                    post.setCreatedAt(obj.getString("createdDate"));
                }

                // Backend uses "updatedDate" instead of "updatedAt"
                if (obj.has("updatedDate") && !obj.isNull("updatedDate")) {
                    post.setUpdatedAt(obj.getString("updatedDate"));
                }

                post.setResolved(obj.optBoolean("resolved", false));

                if (obj.has("resolvedNotes") && !obj.isNull("resolvedNotes")) {
                    post.setResolvedNotes(obj.getString("resolvedNotes"));
                }

                // Backend uses "resolvedDate" instead of "resolvedAt"
                if (obj.has("resolvedDate") && !obj.isNull("resolvedDate")) {
                    post.setResolvedAt(obj.getString("resolvedDate"));
                }

                posts.add(post);
            }

            adapter.notifyDataSetChanged();
            Log.d(TAG, "Loaded " + posts.size() + " posts");

        } catch (JSONException e) {
            Log.e(TAG, "JSON parsing error: " + e.getMessage());
            Toast.makeText(this, "Error parsing data", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onPostChanged() {
        // Refresh the list when a post is updated or deleted
        fetchPosts();
    }
}

