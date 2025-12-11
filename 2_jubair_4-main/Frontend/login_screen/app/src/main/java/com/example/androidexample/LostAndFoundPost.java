package com.example.androidexample;

import java.io.Serializable;

/**
 * Model class representing a Lost and Found post
 */
public class LostAndFoundPost implements Serializable {
    private long id;
    private String userEmail;
    private String title;
    private String description;
    private String status; // LOST or FOUND
    private String location;
    private String imageUrl;
    private String createdAt;
    private String updatedAt;
    private boolean resolved;
    private String resolvedNotes;
    private String resolvedAt;

    /**
     * Default constructor for creating an empty LostAndFoundPost.
     */
    public LostAndFoundPost() {
    }

    /**
     * Constructs a LostAndFoundPost with essential fields.
     *
     * @param userEmail the email of the user who created the post
     * @param title the title of the item
     * @param description description of the item
     * @param status the status ("LOST" or "FOUND")
     * @param location where the item was lost or found
     */
    public LostAndFoundPost(String userEmail, String title, String description, String status, String location) {
        this.userEmail = userEmail;
        this.title = title;
        this.description = description;
        this.status = status;
        this.location = location;
        this.resolved = false;
    }

    // Getters and Setters
    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getUserEmail() {
        return userEmail;
    }

    public void setUserEmail(String userEmail) {
        this.userEmail = userEmail;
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

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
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

    public boolean isResolved() {
        return resolved;
    }

    public void setResolved(boolean resolved) {
        this.resolved = resolved;
    }

    public String getResolvedNotes() {
        return resolvedNotes;
    }

    public void setResolvedNotes(String resolvedNotes) {
        this.resolvedNotes = resolvedNotes;
    }

    public String getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(String resolvedAt) {
        this.resolvedAt = resolvedAt;
    }
}

