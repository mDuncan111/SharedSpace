package coms309.sharedspace.dto;

import coms309.sharedspace.model.LostAndFound;
import java.time.LocalDateTime;

public class LostAndFoundDTO {
    private Long id;
    private String title;
    private String description;
    private String status; // "LOST" or "FOUND"
    private String category;
    private String location;
    private String createdByEmail;
    private String createdByName;
    private LocalDateTime createdDate;
    private LocalDateTime updatedDate;
    private boolean resolved;
    private LocalDateTime resolvedDate;
    private String resolvedNotes;

    // Constructor from model
    public LostAndFoundDTO(LostAndFound lostAndFound) {
        this.id = lostAndFound.getId();
        this.title = lostAndFound.getTitle();
        this.description = lostAndFound.getDescription();
        this.status = lostAndFound.getStatus();
        this.category = lostAndFound.getCategory();
        this.location = lostAndFound.getLocation();
        this.createdByEmail = lostAndFound.getCreatedBy().getEmail();
        this.createdByName = lostAndFound.getCreatedBy().getName();
        this.createdDate = lostAndFound.getCreatedDate();
        this.updatedDate = lostAndFound.getUpdatedDate();
        this.resolved = lostAndFound.isResolved();
        this.resolvedDate = lostAndFound.getResolvedDate();
        this.resolvedNotes = lostAndFound.getResolvedNotes();
    }

    // Default constructor
    public LostAndFoundDTO() {
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }


    public String getCreatedByEmail() {
        return createdByEmail;
    }

    public void setCreatedByEmail(String createdByEmail) {
        this.createdByEmail = createdByEmail;
    }

    public String getCreatedByName() {
        return createdByName;
    }

    public void setCreatedByName(String createdByName) {
        this.createdByName = createdByName;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }

    public LocalDateTime getUpdatedDate() {
        return updatedDate;
    }

    public void setUpdatedDate(LocalDateTime updatedDate) {
        this.updatedDate = updatedDate;
    }

    public boolean isResolved() {
        return resolved;
    }

    public void setResolved(boolean resolved) {
        this.resolved = resolved;
    }

    public LocalDateTime getResolvedDate() {
        return resolvedDate;
    }

    public void setResolvedDate(LocalDateTime resolvedDate) {
        this.resolvedDate = resolvedDate;
    }

    public String getResolvedNotes() {
        return resolvedNotes;
    }

    public void setResolvedNotes(String resolvedNotes) {
        this.resolvedNotes = resolvedNotes;
    }
}

