package com.example.androidexample;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapter for displaying calendar events in a RecyclerView
 */
public class CalendarEventAdapter extends RecyclerView.Adapter<CalendarEventAdapter.EventViewHolder> {

    private List<CalendarEvent> events;
    private OnEventDeleteListener deleteListener;
    private OnEventEditListener editListener;
    private OnItemClickListener itemClickListener;
    private boolean isRA; // Flag to indicate if user is an RA

    /**
     * Listener interface for event deletion.
     */
    public interface OnEventDeleteListener {
        /**
         * Called when an event should be deleted.
         *
         * @param event the event to delete
         * @param position the position in the list
         */
        void onEventDelete(CalendarEvent event, int position);
    }

    /**
     * Listener interface for event editing.
     */
    public interface OnEventEditListener {
        /**
         * Called when an event should be edited.
         *
         * @param event the event to edit
         * @param position the position in the list
         */
        void onEventEdit(CalendarEvent event, int position);
    }

    /**
     * Listener interface for event clicks.
     */
    public interface OnItemClickListener {
        /**
         * Called when an event is clicked.
         *
         * @param event the clicked event
         */
        void onItemClick(CalendarEvent event);
    }

    /**
     * Constructs a CalendarEventAdapter with all listeners and RA flag.
     *
     * @param deleteListener listener for delete events
     * @param editListener listener for edit events
     * @param itemClickListener listener for item clicks
     * @param isRA true if the user is an RA, false otherwise
     */
    public CalendarEventAdapter(OnEventDeleteListener deleteListener, OnEventEditListener editListener, OnItemClickListener itemClickListener, boolean isRA) {
        this.events = new ArrayList<>();
        this.deleteListener = deleteListener;
        this.editListener = editListener;
        this.itemClickListener = itemClickListener;
        this.isRA = isRA;
    }

    public CalendarEventAdapter(OnEventDeleteListener deleteListener, OnEventEditListener editListener, OnItemClickListener itemClickListener) {
        this(deleteListener, editListener, itemClickListener, false);
    }

    public CalendarEventAdapter(OnEventDeleteListener deleteListener, OnEventEditListener editListener) {
        this(deleteListener, editListener, null, false);
    }

    public CalendarEventAdapter(OnEventDeleteListener deleteListener) {
        this(deleteListener, null, null, false);
    }

    @NonNull
    @Override
    public EventViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_calendar_event, parent, false);
        return new EventViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EventViewHolder holder, int position) {
        CalendarEvent event = events.get(position);

        // Set type badge prominently at the top
        String typeText = "";
        int typeBgColor = 0xFF9E9E9E; // Default gray

        if (event.getType() != null) {
            switch (event.getType()) {
                case "RA_EVENT":
                case "ROOMMATE_EVENT":
                case "EVENT":
                    typeText = "📅 EVENT";
                    typeBgColor = 0xFFFF9800; // Orange
                    break;
                case "CHORE":
                    typeText = "🧹 CHORE";
                    typeBgColor = 0xFF2196F3; // Blue
                    break;
                case "GROCERY":
                    typeText = "🛒 GROCERY";
                    typeBgColor = 0xFF4CAF50; // Green
                    break;
                default:
                    typeText = event.getType();
                    break;
            }
        }

        holder.tvEventType.setText(typeText);
        holder.tvEventType.setBackgroundColor(typeBgColor);

        holder.tvTitle.setText(event.getTitle());
        holder.tvTime.setText(event.getTime());

        // Build creator text - simplified since type is now at top
        String creatorText = "Created by: " + (event.getCreatedBy() != null ? event.getCreatedBy() : "Unknown");

        if (event.getStatus() != null) {
            creatorText += " • " + event.getStatus();
        }

        holder.tvCreator.setText(creatorText);

        // Build description with type-specific details
        StringBuilder descriptionBuilder = new StringBuilder();

        if (event.getDescription() != null && !event.getDescription().isEmpty()) {
            descriptionBuilder.append(event.getDescription());
        }

        // Add type-specific information
        if ("CHORE".equals(event.getType())) {
            if (event.getPoints() != null) {
                if (descriptionBuilder.length() > 0) descriptionBuilder.append("\n");
                descriptionBuilder.append("Points: ").append(event.getPoints());
            }
        } else if ("GROCERY".equals(event.getType())) {
            if (event.getQuantity() != null && event.getUnit() != null) {
                if (descriptionBuilder.length() > 0) descriptionBuilder.append("\n");
                descriptionBuilder.append("Quantity: ").append(event.getQuantity())
                        .append(" ").append(event.getUnit());
            }
            if (event.getPrice() != null && event.getPrice() > 0) {
                if (descriptionBuilder.length() > 0) descriptionBuilder.append(" | ");
                descriptionBuilder.append("Price: $").append(String.format("%.2f", event.getPrice()));
            }
            if (event.getPurchased() != null) {
                if (descriptionBuilder.length() > 0) descriptionBuilder.append("\n");
                descriptionBuilder.append(event.getPurchased() ? "✓ Purchased" : "Not purchased");
            }
        }

        // Show description if available
        if (descriptionBuilder.length() > 0) {
            holder.tvDescription.setVisibility(View.VISIBLE);
            holder.tvDescription.setText(descriptionBuilder.toString());
        } else {
            holder.tvDescription.setVisibility(View.GONE);
        }

        // Set color indicator
        holder.viewColor.setBackgroundColor(event.getColorCode());

        // Determine which events can be edited/deleted based on user role
        // RAs can edit/delete RA_EVENT, Roommates can edit/delete ROOMMATE_EVENT
        // Chores and Groceries should be managed from their respective tabs
        boolean canEditDelete = false;

        if (isRA) {
            // RAs can only edit/delete RA_EVENT
            canEditDelete = "RA_EVENT".equals(event.getType()) || "EVENT".equals(event.getType());
        } else {
            // Roommates can only edit/delete ROOMMATE_EVENT
            canEditDelete = "ROOMMATE_EVENT".equals(event.getType()) || "EVENT".equals(event.getType());
        }

        if (canEditDelete) {
            holder.btnEdit.setVisibility(View.VISIBLE);
            holder.btnDelete.setVisibility(View.VISIBLE);

            // Edit button click listener
            holder.btnEdit.setOnClickListener(v -> {
                if (editListener != null) {
                    editListener.onEventEdit(event, holder.getAdapterPosition());
                }
            });

            // Delete button click listener
            holder.btnDelete.setOnClickListener(v -> {
                if (deleteListener != null) {
                    deleteListener.onEventDelete(event, holder.getAdapterPosition());
                }
            });

            // Remove item click for events
            holder.itemView.setOnClickListener(null);
            holder.itemView.setClickable(false);
        } else {
            // Hide buttons for chores and groceries, or events not owned by the user
            holder.btnEdit.setVisibility(View.GONE);
            holder.btnDelete.setVisibility(View.GONE);

            // Add click listener to redirect to respective screens (only for chores/groceries)
            if ("CHORE".equals(event.getType()) || "GROCERY".equals(event.getType())) {
                holder.itemView.setClickable(true);
                holder.itemView.setOnClickListener(v -> {
                    if (itemClickListener != null) {
                        itemClickListener.onItemClick(event);
                    }
                });
            } else {
                holder.itemView.setClickable(false);
                holder.itemView.setOnClickListener(null);
            }
        }
    }

    @Override
    public int getItemCount() {
        return events.size();
    }

    public void setEvents(List<CalendarEvent> events) {
        this.events = events;
        notifyDataSetChanged();
    }

    public void addEvent(CalendarEvent event) {
        events.add(event);
        notifyItemInserted(events.size() - 1);
    }

    public void removeEvent(int position) {
        if (position >= 0 && position < events.size()) {
            events.remove(position);
            notifyItemRemoved(position);
        }
    }

    static class EventViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvTime, tvDescription, tvCreator, tvEventType;
        View viewColor;
        Button btnEdit, btnDelete;

        public EventViewHolder(@NonNull View itemView) {
            super(itemView);
            tvEventType = itemView.findViewById(R.id.tvEventType);
            tvTitle = itemView.findViewById(R.id.tvEventTitle);
            tvTime = itemView.findViewById(R.id.tvEventTime);
            tvDescription = itemView.findViewById(R.id.tvEventDescription);
            tvCreator = itemView.findViewById(R.id.tvEventCreator);
            viewColor = itemView.findViewById(R.id.viewEventColor);
            btnEdit = itemView.findViewById(R.id.btnEditEvent);
            btnDelete = itemView.findViewById(R.id.btnDeleteEvent);
        }
    }
}

