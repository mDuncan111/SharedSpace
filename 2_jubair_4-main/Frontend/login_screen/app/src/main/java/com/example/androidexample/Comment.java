package com.example.androidexample;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Model class representing a comment on a Community Board post.
 * Comments allow users to respond to posts with nested reply functionality.
 */
public class Comment implements Serializable {
    private long id;
    private long postId;
    private String userEmail;
    private String content;
    private long parentCommentId;
    private String createdAt;
    private String updatedAt;
    private List<CommentReaction> reactions; // List of reactions to this comment

    /**
     * Default constructor for creating an empty Comment.
     */
    public Comment() {
        this.reactions = new ArrayList<>();
    }

    /**
     * Constructs a Comment with essential fields.
     *
     * @param postId the ID of the post being commented on
     * @param userEmail the email of the user creating the comment
     * @param content the content/text of the comment
     */
    public Comment(long postId, String userEmail, String content) {
        this.postId = postId;
        this.userEmail = userEmail;
        this.content = content;
        this.parentCommentId = 0; // 0 means it's a top-level comment
        this.reactions = new ArrayList<>();
    }

    /**
     * Constructs a Comment with a parent comment (reply).
     *
     * @param postId the ID of the post being commented on
     * @param userEmail the email of the user creating the comment
     * @param content the content/text of the comment
     * @param parentCommentId the ID of the parent comment (for nested replies)
     */
    public Comment(long postId, String userEmail, String content, long parentCommentId) {
        this.postId = postId;
        this.userEmail = userEmail;
        this.content = content;
        this.parentCommentId = parentCommentId;
        this.reactions = new ArrayList<>();
    }

    // Getters and Setters
    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getPostId() {
        return postId;
    }

    public void setPostId(long postId) {
        this.postId = postId;
    }

    public String getUserEmail() {
        return userEmail;
    }

    public void setUserEmail(String userEmail) {
        this.userEmail = userEmail;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public long getParentCommentId() {
        return parentCommentId;
    }

    public void setParentCommentId(long parentCommentId) {
        this.parentCommentId = parentCommentId;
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

    public List<CommentReaction> getReactions() {
        if (reactions == null) {
            reactions = new ArrayList<>();
        }
        return reactions;
    }

    public void setReactions(List<CommentReaction> reactions) {
        this.reactions = reactions;
    }

    /**
     * Check if this is a reply to another comment.
     *
     * @return true if this comment is a reply (has a parent), false if it's a top-level comment
     */
    public boolean isReply() {
        return parentCommentId > 0;
    }

    @Override
    public String toString() {
        return "Comment{" +
                "id=" + id +
                ", postId=" + postId +
                ", userEmail='" + userEmail + '\'' +
                ", content='" + content + '\'' +
                ", parentCommentId=" + parentCommentId +
                ", createdAt='" + createdAt + '\'' +
                ", updatedAt='" + updatedAt + '\'' +
                '}';
    }
}

