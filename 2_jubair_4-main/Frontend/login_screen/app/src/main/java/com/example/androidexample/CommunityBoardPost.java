package com.example.androidexample;

import java.io.Serializable;

/**
 * Model class representing a Community Board post.
 * Users can post to request help, share events, or make general announcements.
 */
public class CommunityBoardPost implements Serializable {
    private long id;
    private String userEmail;
    private String category; // HELP_NEEDED, EVENT, GENERAL
    private String title;
    private String description;
    private String imageUrl;
    private String status; // OPEN or CLOSED
    private String createdAt;
    private String updatedAt;

    /**
     * Default constructor for creating an empty CommunityBoardPost.
     */
    public CommunityBoardPost() {
    }

    /**
     * Constructs a CommunityBoardPost with essential fields.
     *
     * @param userEmail   the email of the user who created the post
     * @param category    the category of the post (HELP_NEEDED, EVENT, GENERAL)
     * @param title       the title of the post
     * @param description description of the post
     */
    public CommunityBoardPost(String userEmail, String category, String title, String description) {
        this.userEmail = userEmail;
        this.category = category;
        this.title = title;
        this.description = description;
        this.status = "OPEN";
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

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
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

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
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

    /**
     * Check if the post is open.
     *
     * @return true if the post status is OPEN
     */
    public boolean isOpen() {
        return "OPEN".equals(status);
    }

    /**
     * Check if the post is closed.
     *
     * @return true if the post status is CLOSED
     */
    public boolean isClosed() {
        return "CLOSED".equals(status);
    }

    @Override
    public String toString() {
        return "CommunityBoardPost{" +
                "id=" + id +
                ", userEmail='" + userEmail + '\'' +
                ", category='" + category + '\'' +
                ", title='" + title + '\'' +
                ", status='" + status + '\'' +
                '}';
    }
}

