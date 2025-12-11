package coms309.sharedspace.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "community_board_comment")
public class CommunityBoardComment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "post_id", nullable = false)
    private CommunityBoard post;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    // For replies, optional parent comment
    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "parent_comment_id")
    private CommunityBoardComment parentComment;

    // Default constructor
    public CommunityBoardComment() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    // Constructor with required fields
    public CommunityBoardComment(CommunityBoard post, User user, String content) {
        this();
        this.post = post;
        this.user = user;
        this.content = content;
    }

    // Constructor for replies
    public CommunityBoardComment(CommunityBoard post, User user, String content, CommunityBoardComment parentComment) {
        this(post, user, content);
        this.parentComment = parentComment;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public CommunityBoard getPost() {
        return post;
    }

    public void setPost(CommunityBoard post) {
        this.post = post;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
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

    public CommunityBoardComment getParentComment() {
        return parentComment;
    }

    public void setParentComment(CommunityBoardComment parentComment) {
        this.parentComment = parentComment;
    }
}
