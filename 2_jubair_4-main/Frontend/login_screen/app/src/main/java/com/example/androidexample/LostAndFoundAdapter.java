package com.example.androidexample;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Adapter for displaying Lost and Found posts in a RecyclerView.
 * Supports viewing, editing, deleting, resolving, and claiming posts.
 */
public class LostAndFoundAdapter extends RecyclerView.Adapter<LostAndFoundAdapter.ViewHolder> {
    private List<LostAndFoundPost> posts;
    private Context context;
    private String currentUserEmail;
    private OnPostChangedListener listener;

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
     * Constructs a LostAndFoundAdapter.
     *
     * @param context the application context
     * @param posts the list of posts to display
     * @param currentUserEmail the email of the current user
     * @param listener listener for post change events
     */
    public LostAndFoundAdapter(Context context, List<LostAndFoundPost> posts, String currentUserEmail, OnPostChangedListener listener) {
        this.context = context;
        this.posts = posts;
        this.currentUserEmail = currentUserEmail;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_lost_and_found, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        LostAndFoundPost post = posts.get(position);

        // Set status badge
        holder.tvStatus.setText(post.getStatus());
        if (post.getStatus().equals("LOST")) {
            holder.tvStatus.setBackgroundColor(context.getResources().getColor(android.R.color.holo_red_dark));
        } else {
            holder.tvStatus.setBackgroundColor(context.getResources().getColor(android.R.color.holo_blue_dark));
        }

        // Set basic info
        holder.tvTitle.setText(post.getTitle());
        holder.tvDescription.setText(post.getDescription());
        holder.tvLocation.setText(post.getLocation());
        holder.tvPostedBy.setText("Posted by: " + post.getUserEmail());

        // Format date
        if (post.getCreatedAt() != null) {
            holder.tvDate.setText(formatDate(post.getCreatedAt()));
        }

        // Show/hide resolved badge
        if (post.isResolved()) {
            holder.tvResolvedBadge.setVisibility(View.VISIBLE);
            holder.btnResolve.setVisibility(View.GONE);
        } else {
            holder.tvResolvedBadge.setVisibility(View.GONE);
            holder.btnResolve.setVisibility(View.VISIBLE);
        }

        // Show action buttons only for post owner, claim button for others
        if (post.getUserEmail().equals(currentUserEmail)) {
            holder.actionButtonsLayout.setVisibility(View.VISIBLE);
            holder.btnClaim.setVisibility(View.GONE);
        } else {
            holder.actionButtonsLayout.setVisibility(View.GONE);
            // Show claim button only if post is not resolved
            if (!post.isResolved()) {
                holder.btnClaim.setVisibility(View.VISIBLE);
            } else {
                holder.btnClaim.setVisibility(View.GONE);
            }
        }

        // Edit button
        holder.btnEdit.setOnClickListener(v -> {
            Intent intent = new Intent(context, LostAndFound.class);
            intent.putExtra("post", post);
            intent.putExtra("mode", "edit");
            context.startActivity(intent);
        });

        // Resolve button
        holder.btnResolve.setOnClickListener(v -> showResolveDialog(post));

        // Delete button
        holder.btnDelete.setOnClickListener(v -> showDeleteConfirmation(post));

        // Claim button
        holder.btnClaim.setOnClickListener(v -> showClaimDialog(post));
    }

    @Override
    public int getItemCount() {
        return posts.size();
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

    private void showResolveDialog(LostAndFoundPost post) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("Resolve Post");

        View dialogView = LayoutInflater.from(context).inflate(android.R.layout.simple_list_item_1, null);
        EditText etNotes = new EditText(context);
        etNotes.setHint("Resolution notes (optional)");
        etNotes.setMinLines(3);
        builder.setView(etNotes);

        builder.setPositiveButton("Resolve", (dialog, which) -> {
            String notes = etNotes.getText().toString().trim();
            resolvePost(post.getId(), notes);
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void resolvePost(long postId, String notes) {
        String url = ApiConfig.getLostAndFoundResolveUrl(postId);

        JSONObject requestBody = new JSONObject();
        try {
            if (!notes.isEmpty()) {
                requestBody.put("resolvedNotes", notes);
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.PUT,
                url,
                requestBody,
                response -> {
                    Toast.makeText(context, "Post resolved successfully", Toast.LENGTH_SHORT).show();
                    if (listener != null) {
                        listener.onPostChanged();
                    }
                },
                error -> {
                    Toast.makeText(context, "Failed to resolve post", Toast.LENGTH_SHORT).show();
                }
        );

        RequestQueue queue = Volley.newRequestQueue(context);
        queue.add(request);
    }

    private void showDeleteConfirmation(LostAndFoundPost post) {
        new AlertDialog.Builder(context)
                .setTitle("Delete Post")
                .setMessage("Are you sure you want to delete this post?")
                .setPositiveButton("Delete", (dialog, which) -> deletePost(post.getId()))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deletePost(long postId) {
        String url = ApiConfig.getLostAndFoundDeleteUrl(postId);

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.DELETE,
                url,
                null,
                response -> {
                    Toast.makeText(context, "Post deleted successfully", Toast.LENGTH_SHORT).show();
                    if (listener != null) {
                        listener.onPostChanged();
                    }
                },
                error -> Toast.makeText(context, "Failed to delete post", Toast.LENGTH_SHORT).show()
        );

        RequestQueue queue = Volley.newRequestQueue(context);
        queue.add(request);
    }

    private void showClaimDialog(LostAndFoundPost post) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("Claim This Item");

        // Create message based on post type
        String message;
        if (post.getStatus().equals("LOST")) {
            message = "Do you have this lost item? The owner (" + post.getUserEmail() + ") will be notified of your claim.";
        } else {
            message = "Is this your item? The finder (" + post.getUserEmail() + ") will be notified of your claim.";
        }

        builder.setMessage(message);

        // Add contact info input
        EditText etContact = new EditText(context);
        etContact.setHint("Your contact info or message (optional)");
        etContact.setMinLines(2);
        builder.setView(etContact);

        builder.setPositiveButton("Claim", (dialog, which) -> {
            String contactInfo = etContact.getText().toString().trim();
            claimItem(post, contactInfo);
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void claimItem(LostAndFoundPost post, String contactInfo) {
        // For now, we'll use the resolve endpoint with a claim message
        // This notifies the owner that someone has claimed the item
        String url = ApiConfig.getLostAndFoundResolveUrl(post.getId());

        JSONObject requestBody = new JSONObject();
        try {
            String claimMessage = "CLAIMED by " + currentUserEmail;
            if (!contactInfo.isEmpty()) {
                claimMessage += "\nContact: " + contactInfo;
            }
            requestBody.put("resolvedNotes", claimMessage);
        } catch (JSONException e) {
            e.printStackTrace();
        }

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.PUT,
                url,
                requestBody,
                response -> {
                    Toast.makeText(context, "Claim submitted! The owner has been notified.", Toast.LENGTH_LONG).show();
                    if (listener != null) {
                        listener.onPostChanged();
                    }
                },
                error -> Toast.makeText(context, "Failed to submit claim", Toast.LENGTH_SHORT).show()
        );

        RequestQueue queue = Volley.newRequestQueue(context);
        queue.add(request);
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvStatus, tvTitle, tvDescription, tvLocation, tvPostedBy, tvDate, tvResolvedBadge;
        Button btnEdit, btnResolve, btnDelete, btnClaim;
        View actionButtonsLayout;

        ViewHolder(View itemView) {
            super(itemView);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvDescription = itemView.findViewById(R.id.tvDescription);
            tvLocation = itemView.findViewById(R.id.tvLocation);
            tvPostedBy = itemView.findViewById(R.id.tvPostedBy);
            tvDate = itemView.findViewById(R.id.tvDate);
            tvResolvedBadge = itemView.findViewById(R.id.tvResolvedBadge);
            btnEdit = itemView.findViewById(R.id.btnEdit);
            btnResolve = itemView.findViewById(R.id.btnResolve);
            btnDelete = itemView.findViewById(R.id.btnDelete);
            btnClaim = itemView.findViewById(R.id.btnClaim);
            actionButtonsLayout = itemView.findViewById(R.id.actionButtonsLayout);
        }
    }
}
