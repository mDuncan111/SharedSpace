package coms309.sharedspace.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class CommunityBoardCommentDTO {

    private Long id;
    private Long postId;
    private Long userId;
    private String userName;
    private String userEmail;
    private String content;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Long parentCommentId;
    private List<CommunityBoardCommentDTO> replies; // For nested replies
    private List<CommentReactionDTO> reactions; // Reactions on this comment
    private Map<String, Integer> reactionCounts; // Summary of reaction counts by type

    // Default constructor
    public CommunityBoardCommentDTO() {
    }

    // Full constructor
    public CommunityBoardCommentDTO(Long id, Long postId, Long userId, String userName, String userEmail,
                                   String content, LocalDateTime createdAt, LocalDateTime updatedAt,
                                   Long parentCommentId, List<CommunityBoardCommentDTO> replies) {
        this.id = id;
        this.postId = postId;
        this.userId = userId;
        this.userName = userName;
        this.userEmail = userEmail;
        this.content = content;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.parentCommentId = parentCommentId;
        this.replies = replies;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getPostId() {
        return postId;
    }

    public void setPostId(Long postId) {
        this.postId = postId;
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

    public Long getParentCommentId() {
        return parentCommentId;
    }

    public void setParentCommentId(Long parentCommentId) {
        this.parentCommentId = parentCommentId;
    }

    public List<CommunityBoardCommentDTO> getReplies() {
        return replies;
    }

    public void setReplies(List<CommunityBoardCommentDTO> replies) {
        this.replies = replies;
    }

    public List<CommentReactionDTO> getReactions() {
        return reactions;
    }

    public void setReactions(List<CommentReactionDTO> reactions) {
        this.reactions = reactions;
    }

    public Map<String, Integer> getReactionCounts() {
        return reactionCounts;
    }

    public void setReactionCounts(Map<String, Integer> reactionCounts) {
        this.reactionCounts = reactionCounts;
    }
}
