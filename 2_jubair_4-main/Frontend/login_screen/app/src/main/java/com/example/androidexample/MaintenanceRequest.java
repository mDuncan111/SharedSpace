package com.example.androidexample;

/**
 * Model class representing a maintenance request.
 * Contains all information about a maintenance issue reported by a roommate.
 */
public class MaintenanceRequest {
    private final long id;
    private final String title;
    private final String description;
    private final String status;
    private final String priority;
    private final String apartmentNumber;
    private final String createdAt;
    private final String updatedAt;
    private final String completedAt;
    private final String createdByName;

    /**
     * Constructs a MaintenanceRequest with all fields.
     *
     * @param id unique identifier for the request
     * @param title the title/summary of the issue
     * @param description detailed description of the issue
     * @param status current status (e.g., PENDING, IN_PROGRESS, COMPLETED)
     * @param priority priority level (e.g., LOW, MEDIUM, HIGH, URGENT)
     * @param apartmentNumber the apartment where the issue is located
     * @param createdAt timestamp when the request was created
     * @param updatedAt timestamp when the request was last updated
     * @param completedAt timestamp when the request was completed (nullable)
     * @param createdByName name of the person who created the request
     */
    public MaintenanceRequest(long id, String title, String description, String status,
                            String priority, String apartmentNumber, String createdAt,
                            String updatedAt, String completedAt, String createdByName) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.status = status;
        this.priority = priority;
        this.apartmentNumber = apartmentNumber;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.completedAt = completedAt;
        this.createdByName = createdByName;
    }

    public long getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getStatus() { return status; }
    public String getPriority() { return priority; }
    public String getApartmentNumber() { return apartmentNumber; }
    public String getCreatedAt() { return createdAt; }
    public String getUpdatedAt() { return updatedAt; }
    public String getCompletedAt() { return completedAt; }
    public String getCreatedByName() { return createdByName; }
}
