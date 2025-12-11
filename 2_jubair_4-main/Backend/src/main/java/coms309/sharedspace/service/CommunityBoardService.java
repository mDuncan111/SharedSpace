package coms309.sharedspace.service;

import coms309.sharedspace.dto.CommunityBoardCommentDTO;
import coms309.sharedspace.dto.CommunityBoardDTO;
import coms309.sharedspace.dto.CommentReactionDTO;
import coms309.sharedspace.model.CommunityBoard;
import coms309.sharedspace.model.CommunityBoardComment;
import coms309.sharedspace.model.CommentReaction;
import coms309.sharedspace.model.User;
import coms309.sharedspace.repository.CommunityBoardRepository;
import coms309.sharedspace.repository.CommunityBoardCommentRepository;
import coms309.sharedspace.repository.CommentReactionRepository;
import coms309.sharedspace.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class CommunityBoardService {

    @Autowired
    private CommunityBoardRepository communityBoardRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CommunityBoardCommentRepository communityBoardCommentRepository;

    @Autowired
    private CommentReactionRepository commentReactionRepository;


    /**
     * Convert CommunityBoard entity to DTO
     */
    public CommunityBoardDTO convertToDTO(CommunityBoard post) {
        CommunityBoardDTO dto = new CommunityBoardDTO();
        dto.setId(post.getId());
        dto.setUserId(post.getUser().getId());
        dto.setUserName(post.getUser().getName());
        dto.setUserEmail(post.getUser().getEmail());
        dto.setCategory(post.getCategory());
        dto.setTitle(post.getTitle());
        dto.setDescription(post.getDescription());
        dto.setImageUrl(post.getImageUrl());
        dto.setStatus(post.getStatus());
        dto.setCreatedAt(post.getCreatedAt());
        dto.setUpdatedAt(post.getUpdatedAt());


        return dto;
    }

    /**
     * Get all community board posts
     */
    public List<CommunityBoardDTO> getAllPosts() {
        return communityBoardRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get posts by category
     */
    public List<CommunityBoardDTO> getPostsByCategory(String category) {
        return communityBoardRepository.findByCategoryOrderByCreatedAtDesc(category)
                .stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get posts by status
     */
    public List<CommunityBoardDTO> getPostsByStatus(String status) {
        return communityBoardRepository.findByStatusOrderByCreatedAtDesc(status)
                .stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get posts by category and status
     */
    public List<CommunityBoardDTO> getPostsByCategoryAndStatus(String category, String status) {
        return communityBoardRepository.findByCategoryAndStatusOrderByCreatedAtDesc(category, status)
                .stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get posts by user
     */
    public List<CommunityBoardDTO> getPostsByUser(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return communityBoardRepository.findByUserOrderByCreatedAtDesc(user)
                .stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get a single post by ID
     */
    public CommunityBoardDTO getPostById(Long id) {
        CommunityBoard post = communityBoardRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Community board post not found"));
        return convertToDTO(post);
    }

    /**
     * Create a new community board post
     */
    @Transactional
    public CommunityBoardDTO createPost(String userEmail, String category, String title,
                                       String description, String imageUrl) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));

        CommunityBoard post = new CommunityBoard(user, category, title, description);
        post.setImageUrl(imageUrl);

        CommunityBoard savedPost = communityBoardRepository.save(post);
        return convertToDTO(savedPost);
    }

    /**
     * Update a community board post
     */
    @Transactional
    public CommunityBoardDTO updatePost(Long id, String userEmail, String category,
                                       String title, String description, String imageUrl) {
        CommunityBoard post = communityBoardRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Community board post not found"));

        // Verify the user is the owner of the post
        if (!post.getUser().getEmail().equals(userEmail)) {
            throw new RuntimeException("You can only edit your own posts");
        }

        post.setCategory(category);
        post.setTitle(title);
        post.setDescription(description);
        post.setImageUrl(imageUrl);
        post.setUpdatedAt(LocalDateTime.now());

        CommunityBoard updatedPost = communityBoardRepository.save(post);
        return convertToDTO(updatedPost);
    }

    /**
     * Update post status (OPEN/CLOSED)
     */
    @Transactional
    public CommunityBoardDTO updatePostStatus(Long id, String userEmail, String status) {
        CommunityBoard post = communityBoardRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Community board post not found"));

        // Verify the user is the owner of the post
        if (!post.getUser().getEmail().equals(userEmail)) {
            throw new RuntimeException("You can only update the status of your own posts");
        }

        post.setStatus(status);
        post.setUpdatedAt(LocalDateTime.now());

        CommunityBoard updatedPost = communityBoardRepository.save(post);
        return convertToDTO(updatedPost);
    }

    /**
     * Delete a community board post
     */
    @Transactional
    public void deletePost(Long id, String userEmail) {
        CommunityBoard post = communityBoardRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Community board post not found"));

        // Verify the user is the owner of the post or an admin
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!post.getUser().getEmail().equals(userEmail) && !"ADMIN".equals(user.getRole())) {
            throw new RuntimeException("You can only delete your own posts");
        }

        communityBoardRepository.delete(post);
    }

    /**
     * Convert CommunityBoardComment entity to DTO with reactions
     */
    public CommunityBoardCommentDTO convertCommentToDTO(CommunityBoardComment comment) {
        CommunityBoardCommentDTO dto = new CommunityBoardCommentDTO();
        dto.setId(comment.getId());
        dto.setPostId(comment.getPost().getId());
        dto.setUserId(comment.getUser().getId());
        dto.setUserName(comment.getUser().getName());
        dto.setUserEmail(comment.getUser().getEmail());
        dto.setContent(comment.getContent());
        dto.setCreatedAt(comment.getCreatedAt());
        dto.setUpdatedAt(comment.getUpdatedAt());
        dto.setParentCommentId(comment.getParentComment() != null ? comment.getParentComment().getId() : null);
        // For replies, we can load them separately or recursively
        dto.setReplies(null); // Will be set when fetching comments

        // Load reactions
        List<CommentReaction> reactions = commentReactionRepository.findByComment(comment);
        List<CommentReactionDTO> reactionDTOs = reactions.stream()
                .map(this::convertReactionToDTO)
                .collect(Collectors.toList());
        dto.setReactions(reactionDTOs);
        dto.setReactionCounts(countReactionsByType(reactions));

        return dto;
    }

    /**
     * Convert CommentReaction entity to DTO
     */
    private CommentReactionDTO convertReactionToDTO(CommentReaction reaction) {
        CommentReactionDTO dto = new CommentReactionDTO();
        dto.setId(reaction.getId());
        dto.setCommentId(reaction.getComment().getId());
        dto.setUserId(reaction.getUser().getId());
        dto.setUserName(reaction.getUser().getName());
        dto.setReactionType(reaction.getReactionType());
        dto.setCreatedAt(reaction.getCreatedAt());
        return dto;
    }

    /**
     * Count reactions by type for a comment
     */
    private Map<String, Integer> countReactionsByType(List<CommentReaction> reactions) {
        Map<String, Integer> counts = new HashMap<>();
        counts.put("HEART", 0);
        counts.put("THUMBS_UP", 0);
        counts.put("THUMBS_DOWN", 0);
        counts.put("FIRE", 0);

        for (CommentReaction reaction : reactions) {
            String type = reaction.getReactionType();
            counts.put(type, counts.getOrDefault(type, 0) + 1);
        }

        return counts;
    }

    /**
     * Get all comments for a post
     */
    public List<CommunityBoardCommentDTO> getCommentsForPost(Long postId) {
        CommunityBoard post = communityBoardRepository.findById(postId)
                .orElseThrow(() -> new RuntimeException("Community board post not found"));

        List<CommunityBoardComment> topLevelComments = communityBoardCommentRepository.findByPostAndParentCommentIsNullOrderByCreatedAtAsc(post);

        return topLevelComments.stream()
                .map(comment -> {
                    CommunityBoardCommentDTO dto = convertCommentToDTO(comment);
                    // Load replies
                    List<CommunityBoardCommentDTO> replies = communityBoardCommentRepository.findByParentCommentOrderByCreatedAtAsc(comment)
                            .stream()
                            .map(this::convertCommentToDTO)
                            .collect(Collectors.toList());
                    dto.setReplies(replies);
                    return dto;
                })
                .collect(Collectors.toList());
    }

    /**
     * Create a new comment on a post
     */
    @Transactional
    public CommunityBoardCommentDTO createComment(Long postId, String userEmail, String content, Long parentCommentId) {
        CommunityBoard post = communityBoardRepository.findById(postId)
                .orElseThrow(() -> new RuntimeException("Community board post not found"));

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));

        CommunityBoardComment parentComment = null;
        if (parentCommentId != null) {
            parentComment = communityBoardCommentRepository.findById(parentCommentId)
                    .orElseThrow(() -> new RuntimeException("Parent comment not found"));
            if (!parentComment.getPost().getId().equals(postId)) {
                throw new RuntimeException("Parent comment does not belong to the specified post");
            }
        }

        CommunityBoardComment comment = new CommunityBoardComment(post, user, content, parentComment);
        CommunityBoardComment savedComment = communityBoardCommentRepository.save(comment);
        return convertCommentToDTO(savedComment);
    }

    /**
     * Update a comment
     */
    @Transactional
    public CommunityBoardCommentDTO updateComment(Long commentId, String userEmail, String content) {
        CommunityBoardComment comment = communityBoardCommentRepository.findById(commentId)
                .orElseThrow(() -> new RuntimeException("Comment not found"));

        // Verify the user is the owner of the comment
        if (!comment.getUser().getEmail().equals(userEmail)) {
            throw new RuntimeException("You can only edit your own comments");
        }

        comment.setContent(content);
        comment.setUpdatedAt(LocalDateTime.now());

        CommunityBoardComment updatedComment = communityBoardCommentRepository.save(comment);
        return convertCommentToDTO(updatedComment);
    }

    /**
     * Delete a comment
     */
    @Transactional
    public void deleteComment(Long commentId, String userEmail) {
        CommunityBoardComment comment = communityBoardCommentRepository.findById(commentId)
                .orElseThrow(() -> new RuntimeException("Comment not found"));

        // Verify the user is the owner of the comment or an admin
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!comment.getUser().getEmail().equals(userEmail) && !"ADMIN".equals(user.getRole())) {
            throw new RuntimeException("You can only delete your own comments");
        }

        // Delete all reactions associated with this comment
        commentReactionRepository.deleteByComment(comment);
        communityBoardCommentRepository.delete(comment);
    }

    /**
     * Add a reaction to a comment
     */
    @Transactional
    public Map<String, Object> addReactionToComment(Long commentId, String userEmail, String reactionType) {
        // Validate reaction type
        if (!isValidReactionType(reactionType)) {
            throw new RuntimeException("Invalid reaction type. Must be one of: HEART, THUMBS_UP, THUMBS_DOWN, FIRE");
        }

        CommunityBoardComment comment = communityBoardCommentRepository.findById(commentId)
                .orElseThrow(() -> new RuntimeException("Comment not found"));

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Check if user already has this reaction type on this comment
        Optional<CommentReaction> existingReaction = commentReactionRepository.findByCommentAndUserAndReactionType(comment, user, reactionType);

        if (existingReaction.isPresent()) {
            // If reaction already exists, return it (no duplicate)
            Map<String, Object> response = new HashMap<>();
            response.put("reaction", convertReactionToDTO(existingReaction.get()));
            response.put("reactionCounts", countReactionsByType(commentReactionRepository.findByComment(comment)));
            response.put("message", "Reaction already exists");
            return response;
        }

        // Check if user has a different reaction type on this comment and remove it
        List<CommentReaction> userReactions = commentReactionRepository.findByCommentAndUser(comment, user);
        for (CommentReaction reaction : userReactions) {
            commentReactionRepository.delete(reaction);
        }

        // Add the new reaction
        CommentReaction newReaction = new CommentReaction(comment, user, reactionType);
        CommentReaction savedReaction = commentReactionRepository.save(newReaction);

        Map<String, Object> response = new HashMap<>();
        response.put("reaction", convertReactionToDTO(savedReaction));
        response.put("reactionCounts", countReactionsByType(commentReactionRepository.findByComment(comment)));
        return response;
    }

    /**
     * Remove a reaction from a comment
     */
    @Transactional
    public Map<String, Object> removeReactionFromComment(Long commentId, String userEmail, String reactionType) {
        CommunityBoardComment comment = communityBoardCommentRepository.findById(commentId)
                .orElseThrow(() -> new RuntimeException("Comment not found"));

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Optional<CommentReaction> reaction = commentReactionRepository.findByCommentAndUserAndReactionType(comment, user, reactionType);

        if (reaction.isPresent()) {
            commentReactionRepository.delete(reaction.get());
        }

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Reaction removed");
        response.put("reactionCounts", countReactionsByType(commentReactionRepository.findByComment(comment)));
        return response;
    }

    /**
     * Get all reactions for a comment
     */
    public Map<String, Object> getCommentReactions(Long commentId) {
        CommunityBoardComment comment = communityBoardCommentRepository.findById(commentId)
                .orElseThrow(() -> new RuntimeException("Comment not found"));

        List<CommentReaction> reactions = commentReactionRepository.findByComment(comment);
        Map<String, Object> response = new HashMap<>();
        response.put("reactions", reactions.stream().map(this::convertReactionToDTO).collect(Collectors.toList()));
        response.put("reactionCounts", countReactionsByType(reactions));
        return response;
    }

    /**
     * Validate reaction type
     */
    private boolean isValidReactionType(String reactionType) {
        return reactionType != null && (reactionType.equals("HEART") || reactionType.equals("THUMBS_UP") ||
                                       reactionType.equals("THUMBS_DOWN") || reactionType.equals("FIRE"));
    }
}
