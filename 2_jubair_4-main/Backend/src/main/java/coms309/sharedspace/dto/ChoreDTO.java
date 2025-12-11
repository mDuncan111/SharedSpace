package coms309.sharedspace.dto;

import coms309.sharedspace.model.Chore;
import java.time.LocalDateTime;

public class ChoreDTO {
    private Long id;
    private String title;
    private String description;
    private String status;
    private int points;
    private String dueDate;
    private LocalDateTime completedDate;
    private LocalDateTime createdDate;
    private String addedByEmail;
    private String addedByName;
    private String apartmentNumber;

    public ChoreDTO() {
    }

    public ChoreDTO(Chore chore) {
        this.id = chore.getId();
        this.title = chore.getTitle();
        this.description = chore.getDescription();
        this.status = chore.getStatus();
        this.points = chore.getPoints();
        this.dueDate = chore.getDueDate();
        this.completedDate = chore.getCompletedDate();
        this.createdDate = chore.getCreatedDate();

        if (chore.getAddedBy() != null) {
            this.addedByEmail = chore.getAddedBy().getEmail();
            this.addedByName = chore.getAddedBy().getName();
        }

        if (chore.getApartment() != null) {
            this.apartmentNumber = chore.getApartment().getApartmentNumber();
        }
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

    public int getPoints() {
        return points;
    }

    public void setPoints(int points) {
        this.points = points;
    }

    public String getDueDate() {
        return dueDate;
    }

    public void setDueDate(String dueDate) {
        this.dueDate = dueDate;
    }

    public LocalDateTime getCompletedDate() {
        return completedDate;
    }

    public void setCompletedDate(LocalDateTime completedDate) {
        this.completedDate = completedDate;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }

    public String getAddedByEmail() {
        return addedByEmail;
    }

    public void setAddedByEmail(String addedByEmail) {
        this.addedByEmail = addedByEmail;
    }

    public String getAddedByName() {
        return addedByName;
    }

    public void setAddedByName(String addedByName) {
        this.addedByName = addedByName;
    }

    public String getApartmentNumber() {
        return apartmentNumber;
    }

    public void setApartmentNumber(String apartmentNumber) {
        this.apartmentNumber = apartmentNumber;
    }
}

