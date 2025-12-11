package com.example.androidexample;

import java.io.Serializable;

/**
 * Model class representing a reaction to a comment.
 * Users can react to comments with emoji reactions like HEART, LIKE, etc.
 */
public class CommentReaction implements Serializable {
    private long id;
    private long commentId;
    private String userEmail;
    private String reactionType; // HEART, LIKE, LAUGH, etc.
    private String createdAt;

    /**
     * Default constructor for creating an empty CommentReaction.
     */
    public CommentReaction() {
    }

    /**
     * Constructs a CommentReaction with essential fields.
     *
     * @param commentId the ID of the comment being reacted to
     * @param userEmail the email of the user creating the reaction
     * @param reactionType the type of reaction (e.g., HEART, LIKE)
     */
    public CommentReaction(long commentId, String userEmail, String reactionType) {
        this.commentId = commentId;
        this.userEmail = userEmail;
        this.reactionType = reactionType;
    }

    // Getters and Setters
    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getCommentId() {
        return commentId;
    }

    public void setCommentId(long commentId) {
        this.commentId = commentId;
    }

    public String getUserEmail() {
        return userEmail;
    }

    public void setUserEmail(String userEmail) {
        this.userEmail = userEmail;
    }

    public String getReactionType() {
        return reactionType;
    }

    public void setReactionType(String reactionType) {
        this.reactionType = reactionType;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return "CommentReaction{" +
                "id=" + id +
                ", commentId=" + commentId +
                ", userEmail='" + userEmail + '\'' +
                ", reactionType='" + reactionType + '\'' +
                ", createdAt='" + createdAt + '\'' +
                '}';
    }
}

