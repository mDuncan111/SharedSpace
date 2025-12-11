package com.example.androidexample;

/**
 * Model class representing an issue reported by a roommate.
 * Issues can be viewed by the reporting roommate and RAs on duty.
 */
public class Issue {
    private final long id;
    private final String title;
    private final String description;
    private final String category;
    private final String status;
    private final String priority;
    private final long apartmentId;
    private final String apartmentNumber;
    private final String buildingName;
    private final String createdByEmail;
    private final String createdByName;
    private final String assignedRAEmail;
    private final String assignedRAName;
    private final long assignedToId;
    private final String createdAt;
    private final String updatedAt;
    private final String resolvedAt;
    private final String resolutionNotes;

    /**
     * Constructs an Issue with all fields.
     *
     * @param id unique identifier for the issue
     * @param title the title/summary of the issue
     * @param description detailed description of the issue
     * @param category category of issue (e.g., NOISE, ROOMMATE_CONFLICT, SAFETY, OTHER)
     * @param status current status (e.g., OPEN, IN_PROGRESS, RESOLVED, CLOSED)
     * @param priority priority level (e.g., LOW, MEDIUM, HIGH, URGENT)
     * @param apartmentId the apartment ID where the issue originated
     * @param apartmentNumber the apartment number where the issue originated
     * @param buildingName the building name
     * @param createdByEmail email of the person who created the issue
     * @param createdByName name of the person who created the issue
     * @param assignedRAEmail email of the assigned RA (nullable)
     * @param assignedRAName name of the assigned RA (nullable)
     * @param assignedToId ID of the user assigned to the issue
     * @param createdAt timestamp when the issue was created
     * @param updatedAt timestamp when the issue was last updated
     * @param resolvedAt timestamp when the issue was resolved (nullable)
     * @param resolutionNotes notes about how the issue was resolved (nullable)
     */
    public Issue(long id, String title, String description, String category, String status,
                 String priority, long apartmentId, String apartmentNumber, String buildingName,
                 String createdByEmail, String createdByName, String assignedRAEmail,
                 String assignedRAName, long assignedToId, String createdAt, String updatedAt,
                 String resolvedAt, String resolutionNotes) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.category = category;
        this.status = status;
        this.priority = priority;
        this.apartmentId = apartmentId;
        this.apartmentNumber = apartmentNumber;
        this.buildingName = buildingName;
        this.createdByEmail = createdByEmail;
        this.createdByName = createdByName;
        this.assignedRAEmail = assignedRAEmail;
        this.assignedRAName = assignedRAName;
        this.assignedToId = assignedToId;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.resolvedAt = resolvedAt;
        this.resolutionNotes = resolutionNotes;
    }

    // Getters
    public long getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getCategory() { return category; }
    public String getStatus() { return status; }
    public String getPriority() { return priority; }
    public long getApartmentId() { return apartmentId; }
    public String getApartmentNumber() { return apartmentNumber; }
    public String getBuildingName() { return buildingName; }
    public String getCreatedByEmail() { return createdByEmail; }
    public String getCreatedByName() { return createdByName; }
    public String getAssignedRAEmail() { return assignedRAEmail; }
    public String getAssignedRAName() { return assignedRAName; }
    public long getAssignedToId() { return assignedToId; }
    public String getCreatedAt() { return createdAt; }
    public String getUpdatedAt() { return updatedAt; }
    public String getResolvedAt() { return resolvedAt; }
    public String getResolutionNotes() { return resolutionNotes; }

    /**
     * Returns a formatted display string for the category.
     *
     * @return formatted category string
     */
    public String getFormattedCategory() {
        if (category == null) return "Other";
        switch (category.toUpperCase()) {
            case "NOISE":
                return "Noise Complaint";
            case "ROOMMATE_CONFLICT":
                return "Roommate Conflict";
            case "SAFETY":
                return "Safety Concern";
            case "POLICY_VIOLATION":
                return "Policy Violation";
            case "OTHER":
            default:
                return "Other";
        }
    }

    /**
     * Returns a formatted display string for the status.
     *
     * @return formatted status string
     */
    public String getFormattedStatus() {
        if (status == null) return "Open";
        switch (status.toUpperCase()) {
            case "OPEN":
                return "Open";
            case "IN_PROGRESS":
                return "In Progress";
            case "RESOLVED":
                return "Resolved";
            case "CLOSED":
                return "Closed";
            default:
                return status;
        }
    }
}

