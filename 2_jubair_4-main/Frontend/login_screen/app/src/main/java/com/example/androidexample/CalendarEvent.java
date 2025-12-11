package com.example.androidexample;

import java.io.Serializable;

/**
 * Event model class for calendar events.
 * This class is designed to be easily serialized to/from JSON for backend integration.
 *
 * Supports both CHORE and GROCERY event types from the backend API.
 */
public class CalendarEvent implements Serializable {

    private int id; // Server-side ID
    private String type; // "CHORE" or "GROCERY"
    private String title;
    private String description;
    private String dueDate; // Full datetime string from API
    private String createdDate;
    private String status; // "PENDING", "COMPLETED", etc.
    private String addedByEmail;
    private String addedByName;

    // CHORE specific fields
    private Integer points;
    private String completedDate;

    // GROCERY specific fields
    private String itemName;
    private Integer quantity;
    private String unit;
    private Boolean purchased;
    private Double price;
    private String purchasedDate;
    private String notes;

    // Display fields
    private String date; // Format: yyyy-MM-dd
    private String time; // Format: HH:mm AM/PM
    private int colorCode; // Color indicator for event type

    /**
     * Constructs a CalendarEvent for manually created events.
     *
     * @param id the event ID (use negative for local events)
     * @param title the event title
     * @param date the event date in yyyy-MM-dd format
     * @param time the event time in HH:mm AM/PM format
     * @param description the event description
     * @param createdBy the name of the person who created the event
     * @param apartmentId the apartment ID (not used)
     */
    public CalendarEvent(String id, String title, String date, String time,
                        String description, String createdBy, String apartmentId) {
        this.id = -1; // Use negative ID for local events
        this.title = title;
        this.date = date;
        this.time = time;
        this.description = description;
        this.addedByName = createdBy;
        this.colorCode = 0xFFFF9800; // Orange color for events
        this.type = "EVENT";
        this.status = "PENDING";
    }

    /**
     * Default constructor for JSON parsing from backend API.
     */
    public CalendarEvent() {
        this.colorCode = 0xFFFF9800; // Default orange color for events
    }

    // Getters
    public int getId() {
        return id;
    }

    public String getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }

    public String getDate() {
        return date;
    }

    public String getTime() {
        return time;
    }

    public String getDescription() {
        return description;
    }

    public String getDueDate() {
        return dueDate;
    }

    public String getCreatedDate() {
        return createdDate;
    }

    public String getStatus() {
        return status;
    }

    public String getAddedByEmail() {
        return addedByEmail;
    }

    public String getAddedByName() {
        return addedByName;
    }

    public String getCreatedBy() {
        return addedByName;
    }

    public Integer getPoints() {
        return points;
    }

    public String getCompletedDate() {
        return completedDate;
    }

    public String getItemName() {
        return itemName;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public String getUnit() {
        return unit;
    }

    public Boolean getPurchased() {
        return purchased;
    }

    public Double getPrice() {
        return price;
    }

    public String getPurchasedDate() {
        return purchasedDate;
    }

    public String getNotes() {
        return notes;
    }

    public String getApartmentId() {
        return null; // Not used from API
    }

    public int getColorCode() {
        return colorCode;
    }

    // Setters
    public void setId(int id) {
        this.id = id;
    }

    /**
     * Sets the event type and automatically assigns an appropriate color code.
     * GROCERY events are green, CHORE events are blue, EVENT types are orange.
     *
     * @param type the event type ("CHORE", "GROCERY", "EVENT", "ROOMMATE_EVENT", or "RA_EVENT")
     */
    public void setType(String type) {
        this.type = type;
        // Set color based on type
        if ("GROCERY".equals(type)) {
            this.colorCode = 0xFF4CAF50; // Green for grocery
        } else if ("CHORE".equals(type)) {
            this.colorCode = 0xFF2196F3; // Blue for chore
        } else if ("EVENT".equals(type) || "ROOMMATE_EVENT".equals(type)) {
            this.colorCode = 0xFFFF9800; // Orange for event
        }
        else if ("EVENT".equals(type) || "RA_EVENT".equals(type)) {
            this.colorCode = 0xFFFF9800; // Orange for event
        } else {
            this.colorCode = 0xFF9E9E9E; // Gray for unknown
        }
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setDueDate(String dueDate) {
        this.dueDate = dueDate;
        // Parse dueDate to extract date and time for display
        parseDueDate();
    }

    public void setCreatedDate(String createdDate) {
        this.createdDate = createdDate;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setAddedByEmail(String addedByEmail) {
        this.addedByEmail = addedByEmail;
    }

    public void setAddedByName(String addedByName) {
        this.addedByName = addedByName;
    }

    public void setCreatedBy(String createdBy) {
        this.addedByName = createdBy;
    }

    public void setPoints(Integer points) {
        this.points = points;
    }

    public void setCompletedDate(String completedDate) {
        this.completedDate = completedDate;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public void setPurchased(Boolean purchased) {
        this.purchased = purchased;
    }

    public void setPrice(Double price) {
        this.price = price;
    }

    public void setPurchasedDate(String purchasedDate) {
        this.purchasedDate = purchasedDate;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public void setApartmentId(String apartmentId) {
        // Not used from API
    }

    public void setColorCode(int colorCode) {
        this.colorCode = colorCode;
    }

    /**
     * Parse dueDate string from API to extract date and time
     * Supports formats like "2023-12-31 23:59:59.000000" and "2025-11-08T18:00:00"
     */
    private void parseDueDate() {
        if (dueDate == null || dueDate.isEmpty() || dueDate.equals("null")) {
            this.date = "";
            this.time = "";
            return;
        }

        try {
            // Replace 'T' with space for uniform parsing
            String normalized = dueDate.replace('T', ' ');

            // Split into date and time parts
            String[] parts = normalized.split(" ");
            if (parts.length >= 1) {
                this.date = parts[0]; // yyyy-MM-dd
            }

            if (parts.length >= 2) {
                // Parse time (HH:mm:ss or HH:mm:ss.ffffff)
                String timePart = parts[1].split("\\.")[0]; // Remove milliseconds
                String[] timeParts = timePart.split(":");
                if (timeParts.length >= 2) {
                    int hour = Integer.parseInt(timeParts[0]);
                    int minute = Integer.parseInt(timeParts[1]);

                    // Format as 12-hour time
                    String amPm = hour >= 12 ? "PM" : "AM";
                    int displayHour = hour % 12;
                    if (displayHour == 0) displayHour = 12;
                    this.time = String.format("%d:%02d %s", displayHour, minute, amPm);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            this.date = dueDate;
            this.time = "";
        }
    }
}
