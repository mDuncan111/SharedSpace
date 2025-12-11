package coms309.sharedspace.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "comment_reaction", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"comment_id", "user_id", "reaction_type"})
})
public class CommentReaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "comment_id", nullable = false)
    private CommunityBoardComment comment;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private String reactionType; // HEART, THUMBS_UP, THUMBS_DOWN, FIRE

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // Default constructor
    public CommentReaction() {
        this.createdAt = LocalDateTime.now();
    }

    // Constructor with required fields
    public CommentReaction(CommunityBoardComment comment, User user, String reactionType) {
        this();
        this.comment = comment;
        this.user = user;
        this.reactionType = reactionType;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public CommunityBoardComment getComment() {
        return comment;
    }

    public void setComment(CommunityBoardComment comment) {
        this.comment = comment;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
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

