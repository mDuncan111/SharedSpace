package com.example.androidexample;

import java.io.Serializable;
// Nathan Anderson
public class Announcement implements Serializable {
    private long id;
    private String title;
    private String content;
    private String raEmail;
    private String apartmentNumber;
    private String expiryDate;
    private boolean pinned;
    private String createdAt;
    private String updatedAt;

    public Announcement() {
    }

    public Announcement(long id, String title, String content, String raEmail,
                       String apartmentNumber, String expiryDate, boolean pinned,
                       String createdAt, String updatedAt) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.raEmail = raEmail;
        this.apartmentNumber = apartmentNumber;
        this.expiryDate = expiryDate;
        this.pinned = pinned;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // Getters and Setters
    public long getId() {
        return id;
    }

    public void setId(long id) {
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

    public String getRaEmail() {
        return raEmail;
    }

    public void setRaEmail(String raEmail) {
        this.raEmail = raEmail;
    }

    public String getApartmentNumber() {
        return apartmentNumber;
    }

    public void setApartmentNumber(String apartmentNumber) {
        this.apartmentNumber = apartmentNumber;
    }

    public String getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(String expiryDate) {
        this.expiryDate = expiryDate;
    }

    public boolean isPinned() {
        return pinned;
    }

    public void setPinned(boolean pinned) {
        this.pinned = pinned;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }
}

