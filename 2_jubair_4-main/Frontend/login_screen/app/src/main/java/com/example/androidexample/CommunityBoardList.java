package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Intent;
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
 * Activity to display list of Community Board posts.
 * Users can view, filter, create, and interact with community posts.
 */
public class CommunityBoardList extends AppCompatActivity implements CommunityBoardAdapter.OnPostChangedListener {
    private static final String TAG = "CommunityBoardList";

    private RecyclerView recyclerView;
    private CommunityBoardAdapter adapter;
    private List<CommunityBoardPost> posts;
    private RequestQueue requestQueue;
    private String currentUserEmail;
    private TokenManager tokenManager;

    private Button btnAllPosts, btnHelpNeeded, btnEvents, btnOpen, btnClosed, btnMyPosts, btnAddPost;
    private String currentCategoryFilter = null;
    private String currentStatusFilter = null;
    private boolean showMyPosts = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_community_board_list);

        // Get current user email
        tokenManager = new TokenManager(this);
        currentUserEmail = tokenManager.getEmail();

        Log.d(TAG, "Current user email: " + currentUserEmail);

        // Initialize views
        recyclerView = findViewById(R.id.recyclerViewCommunityBoard);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        btnAllPosts = findViewById(R.id.btnAllPosts);
        btnHelpNeeded = findViewById(R.id.btnHelpNeeded);
        btnEvents = findViewById(R.id.btnEvents);
        btnOpen = findViewById(R.id.btnOpen);
        btnClosed = findViewById(R.id.btnClosed);
        btnMyPosts = findViewById(R.id.btnMyPosts);
        btnAddPost = findViewById(R.id.btnAddPost);

        // Initialize data
        posts = new ArrayList<>();
        adapter = new CommunityBoardAdapter(this, posts, currentUserEmail, this);
        recyclerView.setAdapter(adapter);

        requestQueue = Volley.newRequestQueue(this);

        // Set up button listeners
        btnAllPosts.setOnClickListener(v -> {
            currentCategoryFilter = null;
            currentStatusFilter = null;
            showMyPosts = false;
            fetchPosts();
        });

        btnHelpNeeded.setOnClickListener(v -> {
            currentCategoryFilter = "HELP_NEEDED";
            currentStatusFilter = null;
            showMyPosts = false;
            fetchPosts();
        });

        btnEvents.setOnClickListener(v -> {
            currentCategoryFilter = "EVENT";
            currentStatusFilter = null;
            showMyPosts = false;
            fetchPosts();
        });

        btnOpen.setOnClickListener(v -> {
            currentCategoryFilter = null;
            currentStatusFilter = "OPEN";
            showMyPosts = false;
            fetchPosts();
        });

        btnClosed.setOnClickListener(v -> {
            currentCategoryFilter = null;
            currentStatusFilter = "CLOSED";
            showMyPosts = false;
            fetchPosts();
        });

        btnMyPosts.setOnClickListener(v -> {
            currentCategoryFilter = null;
            currentStatusFilter = null;
            showMyPosts = true;
            fetchPosts();
        });

        btnAddPost.setOnClickListener(v -> {
            Intent intent = new Intent(CommunityBoardList.this, CommunityBoardCreate.class);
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

    @Override
    public void onPostChanged() {
        fetchPosts();
    }

    private void fetchPosts() {
        String url = buildUrl();
        Log.d(TAG, "Fetching posts from: " + url);

        JsonArrayRequest request = new JsonArrayRequest(
                Request.Method.GET,
                url,
                null,
                this::parsePosts,
                error -> {
                    Log.e(TAG, "Error fetching posts: " + error.toString());
                    if (error.networkResponse != null) {
                        Log.e(TAG, "Error response code: " + error.networkResponse.statusCode);
                    }
                    Toast.makeText(this, "Failed to fetch posts", Toast.LENGTH_SHORT).show();
                }
        );

        requestQueue.add(request);
    }

    private String buildUrl() {
        if (showMyPosts) {
            return ApiConfig.getCommunityBoardByUserUrl(currentUserEmail);
        }

        StringBuilder urlBuilder = new StringBuilder(ApiConfig.COMMUNITY_BOARD_BASE);

        boolean hasParams = false;
        if (currentCategoryFilter != null) {
            urlBuilder.append("?category=").append(currentCategoryFilter);
            hasParams = true;
        }
        if (currentStatusFilter != null) {
            urlBuilder.append(hasParams ? "&" : "?").append("status=").append(currentStatusFilter);
        }

        return urlBuilder.toString();
    }

    private void parsePosts(JSONArray jsonArray) {
        posts.clear();
        try {
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject obj = jsonArray.getJSONObject(i);
                CommunityBoardPost post = new CommunityBoardPost();

                post.setId(obj.optLong("id", 0));
                post.setUserEmail(obj.optString("userEmail", ""));
                post.setCategory(obj.optString("category", "GENERAL"));
                post.setTitle(obj.optString("title", ""));
                post.setDescription(obj.optString("description", ""));
                post.setImageUrl(obj.optString("imageUrl", null));
                post.setStatus(obj.optString("status", "OPEN"));
                post.setCreatedAt(obj.optString("createdAt", null));
                post.setUpdatedAt(obj.optString("updatedAt", null));

                posts.add(post);
            }
            Log.d(TAG, "Parsed " + posts.size() + " posts");
            adapter.notifyDataSetChanged();
        } catch (JSONException e) {
            Log.e(TAG, "Error parsing posts: " + e.getMessage(), e);
            Toast.makeText(this, "Error parsing posts", Toast.LENGTH_SHORT).show();
        }
    }
}

