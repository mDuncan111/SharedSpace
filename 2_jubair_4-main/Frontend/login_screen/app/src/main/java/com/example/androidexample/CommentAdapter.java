package com.example.androidexample;

import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONArray;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Adapter for displaying comments on Community Board posts in a RecyclerView.
 * Supports viewing, editing, deleting, and reacting to comments.
 */
public class CommentAdapter extends RecyclerView.Adapter<CommentAdapter.ViewHolder> {
    private static final String TAG = "CommentAdapter";

    // Reaction types enum - MUST MATCH BACKEND
    public static final String REACTION_HEART = "HEART";
    public static final String REACTION_THUMBS_UP = "THUMBS_UP";
    public static final String REACTION_THUMBS_DOWN = "THUMBS_DOWN";
    public static final String REACTION_FIRE = "FIRE";

    private List<Comment> comments;
    private Context context;
    private String currentUserEmail;
    private OnCommentChangedListener listener;
    private RequestQueue requestQueue;

    /**
     * Listener interface for comment change events.
     */
    public interface OnCommentChangedListener {
        /**
         * Called when a comment has been modified or deleted.
         */
        void onCommentChanged();
    }

    /**
     * Constructs a CommentAdapter.
     *
     * @param context           the application context
     * @param comments          the list of comments to display
     * @param currentUserEmail  the email of the current user
     * @param listener          listener for comment change events
     */
    public CommentAdapter(Context context, List<Comment> comments, String currentUserEmail, OnCommentChangedListener listener) {
        this.context = context;
        this.comments = comments;
        this.currentUserEmail = currentUserEmail;
        this.listener = listener;
        this.requestQueue = Volley.newRequestQueue(context);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_community_board_comment, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Comment comment = comments.get(position);

        // Set comment content
        holder.tvCommentUserEmail.setText(comment.getUserEmail());
        holder.tvCommentContent.setText(comment.getContent());

        // Format and set date
        if (comment.getCreatedAt() != null) {
            holder.tvCommentDate.setText(formatDate(comment.getCreatedAt()));
        }

        // Ensure reactions list exists
        if (comment.getReactions() == null || comment.getReactions().isEmpty()) {
            // Will be populated by loadReactionsForComment
            updateReactionUI(holder, comment);
        } else {
            // Display existing reactions immediately
            updateReactionUI(holder, comment);
        }

        // Set up reaction buttons
        holder.btnReactionHeart.setOnClickListener(v -> toggleReaction(comment, REACTION_HEART, holder));
        holder.btnReactionLike.setOnClickListener(v -> toggleReaction(comment, REACTION_THUMBS_UP, holder));
        holder.btnReactionLaugh.setOnClickListener(v -> toggleReaction(comment, REACTION_FIRE, holder));
        holder.btnReactionSad.setOnClickListener(v -> toggleReaction(comment, REACTION_THUMBS_DOWN, holder));
        holder.btnReactionAngry.setOnClickListener(v -> toggleReaction(comment, REACTION_HEART, holder));

        // Load and display reactions from server
        loadReactionsForComment(comment, holder);
    }

    @Override
    public int getItemCount() {
        return comments.size();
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

    /**
     * Toggle reaction on a comment (add if not present, remove if already added by current user)
     * Since user can only have one reaction, switching to a different reaction removes the old one
     */
    private void toggleReaction(Comment comment, String reactionType, ViewHolder holder) {
        // Extract username from currentUserEmail for comparison
        String currentUsername = currentUserEmail;
        if (currentUserEmail.contains("@")) {
            currentUsername = currentUserEmail.substring(0, currentUserEmail.indexOf("@"));
        }

        Log.d(TAG, "toggleReaction called - reactionType: " + reactionType + ", currentUserEmail: " + currentUserEmail + ", currentUsername: " + currentUsername);
        Log.d(TAG, "Total reactions on comment: " + (comment.getReactions() != null ? comment.getReactions().size() : 0));

        // Find current user's reaction
        CommentReaction userCurrentReaction = null;
        for (CommentReaction reaction : comment.getReactions()) {
            Log.d(TAG, "Checking reaction - userEmail: " + reaction.getUserEmail() + ", type: " + reaction.getReactionType());
            // Compare using extracted username
            if (reaction.getUserEmail().equals(currentUsername)) {
                userCurrentReaction = reaction;
                Log.d(TAG, "Found user's current reaction: " + reaction.getReactionType());
                break;
            }
        }

        // If user already has this reaction, remove it
        if (userCurrentReaction != null && userCurrentReaction.getReactionType().equals(reactionType)) {
            Log.d(TAG, "User already has this reaction - REMOVING IT");
            removeReaction(comment, reactionType, holder);
        } else {
            // If user has a different reaction, remove the old one then add the new one
            if (userCurrentReaction != null) {
                Log.d(TAG, "User has different reaction - SWITCHING from " + userCurrentReaction.getReactionType() + " to " + reactionType);
                removeReactionThenAdd(comment, userCurrentReaction.getReactionType(), reactionType, holder);
            } else {
                // User has no reaction, just add the new one
                Log.d(TAG, "User has no reaction - ADDING new one: " + reactionType);
                addReaction(comment, reactionType, holder);
            }
        }
    }

    /**
     * Remove one reaction and add another (for switching reactions)
     */
    private void removeReactionThenAdd(Comment comment, String oldReactionType, String newReactionType, ViewHolder holder) {
        String url = ApiConfig.getRemoveCommentReactionUrl(comment.getId(), currentUserEmail, oldReactionType);

        StringRequest deleteRequest = new StringRequest(
                Request.Method.DELETE,
                url,
                response -> {
                    Log.d(TAG, "Old reaction removed, now adding new one");
                    addReaction(comment, newReactionType, holder);
                },
                error -> {
                    Log.e(TAG, "Error removing old reaction", error);
                    Toast.makeText(context, "Failed to switch reaction", Toast.LENGTH_SHORT).show();
                }
        );

        requestQueue.add(deleteRequest);
    }

    /**
     * Add a reaction to a comment
     */
    private void addReaction(Comment comment, String reactionType, ViewHolder holder) {
        String url = ApiConfig.getAddCommentReactionUrl(comment.getId());

        JSONObject requestBody = new JSONObject();
        try {
            requestBody.put("userEmail", currentUserEmail);
            requestBody.put("reactionType", reactionType);
        } catch (JSONException e) {
            Log.e(TAG, "Error creating reaction request body", e);
            Toast.makeText(context, "Error preparing request", Toast.LENGTH_SHORT).show();
            return;
        }

        Log.d(TAG, "Adding reaction - URL: " + url);
        Log.d(TAG, "Request body: " + requestBody);

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.POST,
                url,
                requestBody,
                response -> {
                    Log.d(TAG, "Reaction added successfully");
                    Toast.makeText(context, "Reaction added!", Toast.LENGTH_SHORT).show();
                    loadReactionsForComment(comment, holder);
                },
                error -> {
                    Log.e(TAG, "Error adding reaction");
                    String errorMessage = "Failed to add reaction";
                    if (error.networkResponse != null) {
                        Log.e(TAG, "Status code: " + error.networkResponse.statusCode);
                        try {
                            String errorBody = new String(error.networkResponse.data, "UTF-8");
                            Log.e(TAG, "Error body: " + errorBody);
                            errorMessage = "Error " + error.networkResponse.statusCode + ": " + errorBody;
                        } catch (Exception e) {
                            Log.e(TAG, "Could not parse error body", e);
                        }
                    } else {
                        Log.e(TAG, "Network error: " + error.getMessage());
                        errorMessage = error.getMessage() != null ? error.getMessage() : "Network error";
                    }
                    Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show();
                }
        );

        requestQueue.add(request);
    }

    /**
     * Remove a reaction from a comment
     */
    private void removeReaction(Comment comment, String reactionType, ViewHolder holder) {
        String url = ApiConfig.getRemoveCommentReactionUrl(comment.getId(), currentUserEmail, reactionType);

        Log.d(TAG, "Removing reaction - URL: " + url);

        StringRequest request = new StringRequest(
                Request.Method.DELETE,
                url,
                response -> {
                    Log.d(TAG, "Reaction removed successfully");
                    Toast.makeText(context, "Reaction removed!", Toast.LENGTH_SHORT).show();
                    loadReactionsForComment(comment, holder);
                },
                error -> {
                    Log.e(TAG, "Error removing reaction", error);
                    Toast.makeText(context, "Failed to remove reaction", Toast.LENGTH_SHORT).show();
                }
        );

        requestQueue.add(request);
    }

    /**
     * Load and display reactions for a comment
     */
    private void loadReactionsForComment(Comment comment, ViewHolder holder) {
        String url = ApiConfig.getCommentReactionsUrl(comment.getId());
        Log.d(TAG, "Loading reactions from: " + url);

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    try {
                        List<CommentReaction> reactions = new java.util.ArrayList<>();

                        // Parse the new API response format
                        if (response.has("reactions")) {
                            JSONArray reactionsArray = response.getJSONArray("reactions");
                            Log.d(TAG, "Reactions response length: " + reactionsArray.length());

                            for (int i = 0; i < reactionsArray.length(); i++) {
                                JSONObject obj = reactionsArray.getJSONObject(i);
                                CommentReaction reaction = new CommentReaction();
                                reaction.setId(obj.optLong("id", 0));
                                reaction.setCommentId(obj.optLong("commentId", 0));

                                // Use userName from API response
                                String userName = obj.optString("userName", "");
                                reaction.setUserEmail(userName);
                                Log.d(TAG, "Setting userEmail to: " + userName);

                                reaction.setReactionType(obj.optString("reactionType", ""));
                                if (obj.has("createdAt")) {
                                    reaction.setCreatedAt(obj.getString("createdAt"));
                                }
                                reactions.add(reaction);
                                Log.d(TAG, "Reaction: " + reaction.getUserEmail() + " - " + reaction.getReactionType());
                            }
                        }

                        // Update comment with reactions
                        comment.setReactions(reactions);

                        // Update UI
                        updateReactionUI(holder, comment);

                        Log.d(TAG, "Loaded " + reactions.size() + " reactions for comment " + comment.getId());
                    } catch (JSONException e) {
                        Log.e(TAG, "Error parsing reactions: " + e.getMessage(), e);
                    }
                },
                error -> {
                    Log.e(TAG, "Error loading reactions for comment " + comment.getId());
                    if (error.networkResponse != null) {
                        Log.e(TAG, "Status: " + error.networkResponse.statusCode);
                    }
                }
        );

        requestQueue.add(request);
    }

    /**
     * Update the reaction UI to reflect the current reactions
     */
    private void updateReactionUI(ViewHolder holder, Comment comment) {
        if (holder.reactionsContainer == null) {
            return;
        }

        // Extract username from currentUserEmail (before @ symbol if it's an email)
        String currentUsername = currentUserEmail;
        if (currentUserEmail.contains("@")) {
            currentUsername = currentUserEmail.substring(0, currentUserEmail.indexOf("@"));
        }
        Log.d(TAG, "Extracted current username: '" + currentUsername + "' from '" + currentUserEmail + "'");

        // Count reactions by type
        Map<String, Integer> reactionCounts = new HashMap<>();

        // Get user's current reaction (only one allowed)
        String userReactionType = null;

        Log.d(TAG, "=== updateReactionUI DEBUG ===");
        Log.d(TAG, "currentUserEmail: '" + currentUserEmail + "'");
        Log.d(TAG, "currentUsername: '" + currentUsername + "'");
        Log.d(TAG, "Total reactions to check: " + comment.getReactions().size());

        for (CommentReaction reaction : comment.getReactions()) {
            String type = reaction.getReactionType();
            Integer countObj = reactionCounts.get(type);
            int count = (countObj != null) ? countObj : 0;
            reactionCounts.put(type, count + 1);

            Log.d(TAG, "Comparing: reaction.getUserEmail()='" + reaction.getUserEmail() + "' with currentUsername='" + currentUsername + "'");
            Log.d(TAG, "Are they equal? " + reaction.getUserEmail().equals(currentUsername));

            // Compare with extracted username
            if (reaction.getUserEmail().equals(currentUsername)) {
                userReactionType = type;
                Log.d(TAG, "MATCH FOUND! userReactionType set to: " + type);
            }
        }

        Log.d(TAG, "Final userReactionType: " + userReactionType);
        Log.d(TAG, "=== END DEBUG ===");

        // Update button styles - only show user's reaction with count, others as emoji only
        updateReactionButton(holder.btnReactionHeart, REACTION_HEART, reactionCounts, userReactionType);
        updateReactionButton(holder.btnReactionLike, REACTION_THUMBS_UP, reactionCounts, userReactionType);
        updateReactionButton(holder.btnReactionLaugh, REACTION_FIRE, reactionCounts, userReactionType);
        updateReactionButton(holder.btnReactionSad, REACTION_THUMBS_DOWN, reactionCounts, userReactionType);
        holder.btnReactionAngry.setVisibility(View.GONE); // Only 4 reactions available

        // Display summary of reactions
        StringBuilder summary = new StringBuilder();
        if (!reactionCounts.isEmpty()) {
            for (String type : reactionCounts.keySet()) {
                if (summary.length() > 0) {
                    summary.append(" ");
                }
                Integer count = reactionCounts.get(type);
                if (count != null && count > 0) {
                    summary.append(getReactionEmoji(type)).append(" ").append(count);
                }
            }
            holder.tvReactionsSummary.setText(summary.toString());
            holder.tvReactionsSummary.setVisibility(View.VISIBLE);
        } else {
            holder.tvReactionsSummary.setVisibility(View.GONE);
        }
    }

    /**
     * Update a single reaction button
     */
    private void updateReactionButton(Button button, String reactionType, Map<String, Integer> counts, String userReactionType) {
        Integer count = counts.get(reactionType);
        int displayCount = (count != null && count > 0) ? count : 0;

        // Always show the button
        button.setVisibility(View.VISIBLE);

        // Check if this is the user's selected reaction
        boolean isUserReaction = reactionType.equals(userReactionType);

        if (isUserReaction) {
            // User's selected reaction - green background with count
            if (displayCount > 0) {
                button.setText(getReactionEmoji(reactionType) + " " + displayCount);
            } else {
                button.setText(getReactionEmoji(reactionType));
            }
            // Set GREEN background directly (bright green)
            button.setBackgroundColor(0xFF00CC00);  // Bright green
            button.setTextColor(ContextCompat.getColor(context, android.R.color.white));
            Log.d(TAG, "User reaction set: " + reactionType + " - isUserReaction: true - COLOR SET TO GREEN");
        } else {
            // Not user's reaction - gray background
            if (displayCount > 0) {
                button.setText(getReactionEmoji(reactionType) + " " + displayCount);
            } else {
                button.setText(getReactionEmoji(reactionType));
            }
            // Set GRAY background directly
            button.setBackgroundColor(0xFF555555);  // Dark gray
            button.setTextColor(ContextCompat.getColor(context, android.R.color.white));
            Log.d(TAG, "Unselected reaction: " + reactionType + " - isUserReaction: false - COLOR SET TO GRAY");
        }
    }

    /**
     * Get emoji representation for a reaction type
     */
    private String getReactionEmoji(String reactionType) {
        switch (reactionType) {
            case REACTION_HEART:
                return "❤️";
            case REACTION_THUMBS_UP:
                return "👍";
            case REACTION_FIRE:
                return "🔥";
            case REACTION_THUMBS_DOWN:
                return "👎";
            default:
                return "😊";
        }
    }

    /**
     * ViewHolder for comment items
     */
    public static class ViewHolder extends RecyclerView.ViewHolder {
        public TextView tvCommentUserEmail;
        public TextView tvCommentContent;
        public TextView tvCommentDate;
        public TextView tvReactionsSummary;
        public LinearLayout reactionsContainer;
        public Button btnReactionHeart;
        public Button btnReactionLike;
        public Button btnReactionLaugh;
        public Button btnReactionSad;
        public Button btnReactionAngry;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCommentUserEmail = itemView.findViewById(R.id.tvCommentUserEmail);
            tvCommentContent = itemView.findViewById(R.id.tvCommentContent);
            tvCommentDate = itemView.findViewById(R.id.tvCommentDate);
            tvReactionsSummary = itemView.findViewById(R.id.tvReactionsSummary);
            reactionsContainer = itemView.findViewById(R.id.reactionsContainer);
            btnReactionHeart = itemView.findViewById(R.id.btnReactionHeart);
            btnReactionLike = itemView.findViewById(R.id.btnReactionLike);
            btnReactionLaugh = itemView.findViewById(R.id.btnReactionLaugh);
            btnReactionSad = itemView.findViewById(R.id.btnReactionSad);
            btnReactionAngry = itemView.findViewById(R.id.btnReactionAngry);
        }
    }
}

