package coms309.sharedspace.dto;

import java.time.LocalDateTime;
import java.util.List;

public class RAOnDutyCreateRequest {

    private String raEmail;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private List<Long> apartmentIds;

    // Default constructor
    public RAOnDutyCreateRequest() {
    }

    // Constructor with required fields
    public RAOnDutyCreateRequest(String raEmail, LocalDateTime startTime, LocalDateTime endTime) {
        this.raEmail = raEmail;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    // Getters and Setters
    public String getRaEmail() {
        return raEmail;
    }

    public void setRaEmail(String raEmail) {
        this.raEmail = raEmail;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public List<Long> getApartmentIds() {
        return apartmentIds;
    }

    public void setApartmentIds(List<Long> apartmentIds) {
        this.apartmentIds = apartmentIds;
    }
}
