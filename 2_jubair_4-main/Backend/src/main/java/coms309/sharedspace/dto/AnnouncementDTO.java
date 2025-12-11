package coms309.sharedspace.dto;

import coms309.sharedspace.model.Announcement;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

public class AnnouncementDTO {
    private Long id;
    private String title;
    private String content;
    private List<String> apartmentNumbers;
    private String createdByEmail;
    private String createdByName;
    private LocalDateTime createdDate;
    private LocalDateTime updatedDate;
    private LocalDateTime expiryDate;
    private boolean pinned;

    public AnnouncementDTO() {
    }

    public AnnouncementDTO(Announcement announcement) {
        this.id = announcement.getId();
        this.title = announcement.getTitle();
        this.content = announcement.getContent();
        this.createdDate = announcement.getCreatedDate();
        this.updatedDate = announcement.getUpdatedDate();
        this.expiryDate = announcement.getExpiryDate();
        this.pinned = announcement.isPinned();

        if (announcement.getApartmentLinks() != null && !announcement.getApartmentLinks().isEmpty()) {
            this.apartmentNumbers = announcement.getApartmentLinks().stream()
                    .map(link -> link.getApartment().getApartmentNumber())
                    .collect(Collectors.toList());
        }

        if (announcement.getCreatedBy() != null) {
            this.createdByEmail = announcement.getCreatedBy().getEmail();
            this.createdByName = announcement.getCreatedBy().getName();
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

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public List<String> getApartmentNumbers() {
        return apartmentNumbers;
    }

    public void setApartmentNumbers(List<String> apartmentNumbers) {
        this.apartmentNumbers = apartmentNumbers;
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

    public LocalDateTime getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDateTime expiryDate) {
        this.expiryDate = expiryDate;
    }

    public boolean isPinned() {
        return pinned;
    }

    public void setPinned(boolean pinned) {
        this.pinned = pinned;
    }
}

