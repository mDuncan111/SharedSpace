package coms309.sharedspace.dto;

public class IssueReportCreateRequest {

    private String title;
    private String description;
    private Long apartmentId;
    private String priority; // URGENT, HIGH, MEDIUM, LOW
    private Long assignedToId; // Optional - for assigning to RA or manager

    // Default constructor
    public IssueReportCreateRequest() {
    }

    // Constructor with required fields
    public IssueReportCreateRequest(String title, String description, Long apartmentId) {
        this.title = title;
        this.description = description;
        this.apartmentId = apartmentId;
    }

    // Getters and Setters
    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Long getApartmentId() {
        return apartmentId;
    }

    public void setApartmentId(Long apartmentId) {
        this.apartmentId = apartmentId;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public Long getAssignedToId() {
        return assignedToId;
    }

    public void setAssignedToId(Long assignedToId) {
        this.assignedToId = assignedToId;
    }
}
