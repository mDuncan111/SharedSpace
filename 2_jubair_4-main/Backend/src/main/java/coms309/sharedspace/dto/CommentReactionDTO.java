package coms309.sharedspace.dto;

import java.time.LocalDateTime;

public class CommentReactionDTO {

    private Long id;
    private Long commentId;
    private Long userId;
    private String userName;
    private String reactionType; // HEART, THUMBS_UP, THUMBS_DOWN, FIRE
    private LocalDateTime createdAt;

    // Default constructor
    public CommentReactionDTO() {
    }

    // Full constructor
    public CommentReactionDTO(Long id, Long commentId, Long userId, String userName, String reactionType, LocalDateTime createdAt) {
        this.id = id;
        this.commentId = commentId;
        this.userId = userId;
        this.userName = userName;
        this.reactionType = reactionType;
        this.createdAt = createdAt;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getCommentId() {
        return commentId;
    }

    public void setCommentId(Long commentId) {
        this.commentId = commentId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getReactionType() {
        return reactionType;
    }

    public void setReactionType(String reactionType) {
        this.reactionType = reactionType;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

