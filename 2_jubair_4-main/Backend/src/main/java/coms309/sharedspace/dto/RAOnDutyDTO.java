package coms309.sharedspace.dto;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class RAOnDutyDTO {

    private Long id;
    private Long raId;
    private String raName;
    private String raEmail;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private List<Long> apartmentIds = new ArrayList<>();
    private List<String> apartmentNumbers = new ArrayList<>();
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Long createdById;
    private String createdByName;

    // Default constructor
    public RAOnDutyDTO() {
    }

    // Constructor with key fields
    public RAOnDutyDTO(Long id, Long raId, String raName, String raEmail,
                       LocalDateTime startTime, LocalDateTime endTime,
                       String status, LocalDateTime createdAt) {
        this.id = id;
        this.raId = raId;
        this.raName = raName;
        this.raEmail = raEmail;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status;
        this.createdAt = createdAt;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getRaId() {
        return raId;
    }

    public void setRaId(Long raId) {
        this.raId = raId;
    }

    public String getRaName() {
        return raName;
    }

    public void setRaName(String raName) {
        this.raName = raName;
    }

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

    public List<String> getApartmentNumbers() {
        return apartmentNumbers;
    }

    public void setApartmentNumbers(List<String> apartmentNumbers) {
        this.apartmentNumbers = apartmentNumbers;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Long getCreatedById() {
        return createdById;
    }

    public void setCreatedById(Long createdById) {
        this.createdById = createdById;
    }

    public String getCreatedByName() {
        return createdByName;
    }

    public void setCreatedByName(String createdByName) {
        this.createdByName = createdByName;
    }
}