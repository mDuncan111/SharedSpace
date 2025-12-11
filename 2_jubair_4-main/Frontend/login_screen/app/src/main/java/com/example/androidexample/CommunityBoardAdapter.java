package com.example.androidexample;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Adapter for displaying Community Board posts in a RecyclerView.
 * Supports viewing, editing, deleting, closing posts, and responding to posts.
 */
public class CommunityBoardAdapter extends RecyclerView.Adapter<CommunityBoardAdapter.ViewHolder> {
    private static final String TAG = "CommunityBoardAdapter";

    private List<CommunityBoardPost> posts;
    private Context context;
    private String currentUserEmail;
    private OnPostChangedListener listener;
    private RequestQueue requestQueue;

    /**
     * Listener interface for post change events.
     */
    public interface OnPostChangedListener {
        /**
         * Called when a post has been modified or deleted.
         */
        void onPostChanged();
    }

    /**
     * Constructs a CommunityBoardAdapter.
     *
     * @param context          the application context
     * @param posts            the list of posts to display
     * @param currentUserEmail the email of the current user
     * @param listener         listener for post change events
     */
    public CommunityBoardAdapter(Context context, List<CommunityBoardPost> posts, String currentUserEmail, OnPostChangedListener listener) {
        this.context = context;
        this.posts = posts;
        this.currentUserEmail = currentUserEmail;
        this.listener = listener;
        this.requestQueue = Volley.newRequestQueue(context);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_community_board, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        CommunityBoardPost post = posts.get(position);

        // Set category badge
        holder.tvCategory.setText(post.getCategory());
        setCategoryColor(holder.tvCategory, post.getCategory());

        // Set status badge
        holder.tvStatus.setText(post.getStatus());
        if ("OPEN".equals(post.getStatus())) {
            holder.tvStatus.setBackgroundColor(context.getResources().getColor(android.R.color.holo_green_dark));
        } else {
            holder.tvStatus.setBackgroundColor(context.getResources().getColor(android.R.color.darker_gray));
        }

        // Set basic info
        holder.tvTitle.setText(post.getTitle());
        holder.tvDescription.setText(post.getDescription());
        holder.tvPostedBy.setText("Posted by: " + post.getUserEmail());

        // Format date
        if (post.getCreatedAt() != null) {
            holder.tvDate.setText(formatDate(post.getCreatedAt()));
        }

        // Show action buttons only for post owner
        if (post.getUserEmail() != null && post.getUserEmail().equals(currentUserEmail)) {
            holder.actionButtonsLayout.setVisibility(View.VISIBLE);
            // Post owners can also respond/comment on their own posts
            // Show respond button if post is open
            if ("OPEN".equals(post.getStatus())) {
                holder.btnRespond.setVisibility(View.VISIBLE);
            } else {
                holder.btnRespond.setVisibility(View.GONE);
            }

            // Show/hide close button based on status
            if ("OPEN".equals(post.getStatus())) {
                holder.btnClose.setVisibility(View.VISIBLE);
            } else {
                holder.btnClose.setVisibility(View.GONE);
            }
        } else {
            holder.actionButtonsLayout.setVisibility(View.GONE);
            // Show respond button only if post is open
            if ("OPEN".equals(post.getStatus())) {
                holder.btnRespond.setVisibility(View.VISIBLE);
            } else {
                holder.btnRespond.setVisibility(View.GONE);
            }
        }

        // Edit button
        holder.btnEdit.setOnClickListener(v -> {
            Intent intent = new Intent(context, CommunityBoardCreate.class);
            intent.putExtra("post", post);
            intent.putExtra("mode", "edit");
            context.startActivity(intent);
        });

        // Close button
        holder.btnClose.setOnClickListener(v -> showCloseConfirmation(post));


        // Respond button
        holder.btnRespond.setOnClickListener(v -> respondToPost(post));

        // Load comments for this post
        loadCommentsForPost(post, holder);
    }

    @Override
    public int getItemCount() {
        return posts.size();
    }

    private void setCategoryColor(TextView tvCategory, String category) {
        int color;
        switch (category) {
            case "HELP_NEEDED":
                color = context.getResources().getColor(android.R.color.holo_orange_dark);
                break;
            case "EVENT":
                color = context.getResources().getColor(android.R.color.holo_blue_dark);
                break;
            default: // GENERAL
                color = context.getResources().getColor(android.R.color.holo_purple);
                break;
        }
        tvCategory.setBackgroundColor(color);
    }

    private String formatDate(String dateString) {
        try {
            SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault());
            SimpleDateFormat outputFormat = new SimpleDateFormat("MMM dd, yyyy hh:mm a", Locale.getDefault());
            Date date = inputFormat.parse(dateString);
            return outputFormat.format(date);
        } catch (ParseException e) {
            return dateString;
        }
    }

    private void showCloseConfirmation(CommunityBoardPost post) {
        new AlertDialog.Builder(context)
                .setTitle("Close Post")
                .setMessage("Are you sure you want to close this post? This will mark it as resolved.")
                .setPositiveButton("Close", (dialog, which) -> closePost(post))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void closePost(CommunityBoardPost post) {
        String url = ApiConfig.getCommunityBoardUpdateStatusUrl(post.getId());

        JSONObject requestBody = new JSONObject();
        try {
            requestBody.put("userEmail", currentUserEmail);
            requestBody.put("status", "CLOSED");
        } catch (JSONException e) {
            Log.e(TAG, "Error creating request body", e);
            return;
        }

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.PATCH,
                url,
                requestBody,
                response -> {
                    Log.d(TAG, "Post closed successfully");
                    Toast.makeText(context, "Post closed successfully", Toast.LENGTH_SHORT).show();
                    if (listener != null) {
                        listener.onPostChanged();
                    }
                },
                error -> {
                    Log.e(TAG, "Error closing post", error);
                    Toast.makeText(context, "Failed to close post", Toast.LENGTH_SHORT).show();
                }
        );


        requestQueue.add(request);
    }

    private void respondToPost(CommunityBoardPost post) {
        // Show a dialog to get comment content from user
        final android.widget.EditText editText = new android.widget.EditText(context);
        editText.setHint("Enter your response...");
        editText.setMinLines(3);
        editText.setMaxLines(5);
        editText.setPadding(16, 16, 16, 16);

        new AlertDialog.Builder(context)
                .setTitle("Respond to Post")
                .setView(editText)
                .setPositiveButton("Send", (dialog, which) -> {
                    String commentContent = editText.getText().toString().trim();
                    if (!commentContent.isEmpty()) {
                        createComment(post, commentContent);
                    } else {
                        Toast.makeText(context, "Please enter a response", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void createComment(CommunityBoardPost post, String content) {
        String url = ApiConfig.getCommunityBoardCreateCommentUrl(post.getId());

        JSONObject requestBody = new JSONObject();
        try {
            requestBody.put("userEmail", currentUserEmail);
            requestBody.put("content", content);
            requestBody.put("parentCommentId", null); // Top-level comment
        } catch (JSONException e) {
            Log.e(TAG, "Error creating comment request body", e);
            return;
        }

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.POST,
                url,
                requestBody,
                response -> {
                    Log.d(TAG, "Comment created: " + response.toString());
                    Toast.makeText(context, "Response posted successfully!", Toast.LENGTH_SHORT).show();
                    // Refresh comments by reloading the post
                    if (listener != null) {
                        listener.onPostChanged();
                    }
                },
                error -> {
                    Log.e(TAG, "Error creating comment", error);
                    String errorMessage = "Failed to post response";
                    if (error.networkResponse != null && error.networkResponse.data != null) {
                        errorMessage = new String(error.networkResponse.data);
                    }
                    Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show();
                }
        );

        requestQueue.add(request);
    }

    private void loadCommentsForPost(CommunityBoardPost post, ViewHolder holder) {
        String url = ApiConfig.getCommunityBoardCommentsUrl(post.getId());

        JsonArrayRequest request = new JsonArrayRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    List<Comment> comments = new ArrayList<>();
                    try {
                        for (int i = 0; i < response.length(); i++) {
                            JSONObject obj = response.getJSONObject(i);
                            Comment comment = new Comment();

                            comment.setId(obj.optLong("id", 0));
                            comment.setPostId(obj.optLong("postId", 0));
                            comment.setUserEmail(obj.optString("userEmail", ""));
                            comment.setContent(obj.optString("content", ""));
                            comment.setParentCommentId(obj.optLong("parentCommentId", 0));
                            comment.setCreatedAt(obj.optString("createdAt", null));
                            comment.setUpdatedAt(obj.optString("updatedAt", null));

                            comments.add(comment);
                        }

                        // Display comments if any exist
                        if (!comments.isEmpty()) {
                            holder.commentsSection.setVisibility(View.VISIBLE);
                            holder.rvComments.setLayoutManager(new LinearLayoutManager(context));
                            CommentAdapter commentAdapter = new CommentAdapter(
                                    context,
                                    comments,
                                    currentUserEmail,
                                    () -> loadCommentsForPost(post, holder) // Refresh on comment change
                            );
                            holder.rvComments.setAdapter(commentAdapter);

                            // Setup toggle button
                            holder.commentsExpanded = true;
                            holder.btnToggleComments.setText("Hide");
                            holder.btnToggleComments.setOnClickListener(v -> toggleComments(holder));
                        } else {
                            holder.commentsSection.setVisibility(View.GONE);
                        }

                        Log.d(TAG, "Loaded " + comments.size() + " comments for post " + post.getId());
                    } catch (JSONException e) {
                        Log.e(TAG, "Error parsing comments: " + e.getMessage(), e);
                        holder.commentsSection.setVisibility(View.GONE);
                    }
                },
                error -> {
                    Log.e(TAG, "Error loading comments for post " + post.getId() + ": " + error.toString());
                    holder.commentsSection.setVisibility(View.GONE);
                }
        );

        requestQueue.add(request);
    }

    private void toggleComments(ViewHolder holder) {
        if (holder.commentsExpanded) {
            // Hide comments
            holder.rvComments.setVisibility(View.GONE);
            holder.btnToggleComments.setText("Show");
            holder.commentsExpanded = false;
        } else {
            // Show comments
            holder.rvComments.setVisibility(View.VISIBLE);
            holder.btnToggleComments.setText("Hide");
            holder.commentsExpanded = true;
        }
    }
    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvCategory, tvStatus, tvTitle, tvDescription, tvPostedBy, tvDate;
        View actionButtonsLayout;
        Button btnEdit, btnClose, btnRespond;
        LinearLayout commentsSection;
        RecyclerView rvComments;
        Button btnToggleComments;
        boolean commentsExpanded = true;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCategory = itemView.findViewById(R.id.tvCategory);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvDescription = itemView.findViewById(R.id.tvDescription);
            tvPostedBy = itemView.findViewById(R.id.tvPostedBy);
            tvDate = itemView.findViewById(R.id.tvDate);
            actionButtonsLayout = itemView.findViewById(R.id.actionButtonsLayout);
            btnEdit = itemView.findViewById(R.id.btnEdit);
            btnClose = itemView.findViewById(R.id.btnClose);
            btnRespond = itemView.findViewById(R.id.btnRespond);
            commentsSection = itemView.findViewById(R.id.commentsSection);
            rvComments = itemView.findViewById(R.id.rvComments);
            btnToggleComments = itemView.findViewById(R.id.btnToggleComments);
        }
    }
}

