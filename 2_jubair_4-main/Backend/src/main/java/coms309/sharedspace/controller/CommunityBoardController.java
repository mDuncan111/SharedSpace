package coms309.sharedspace.controller;

import coms309.sharedspace.dto.CommunityBoardDTO;
import coms309.sharedspace.dto.CommunityBoardCommentDTO;
import coms309.sharedspace.service.CommunityBoardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/community-board")
public class CommunityBoardController {

    @Autowired
    private CommunityBoardService communityBoardService;

    /**
     * Get all community board posts
     * GET /community-board
     */
    @GetMapping
    public ResponseEntity<List<CommunityBoardDTO>> getAllPosts(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String status) {
        try {
            List<CommunityBoardDTO> posts;

            if (category != null && status != null) {
                posts = communityBoardService.getPostsByCategoryAndStatus(category, status);
            } else if (category != null) {
                posts = communityBoardService.getPostsByCategory(category);
            } else if (status != null) {
                posts = communityBoardService.getPostsByStatus(status);
            } else {
                posts = communityBoardService.getAllPosts();
            }

            return ResponseEntity.ok(posts);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    /**
     * Get a specific post by ID
     * GET /community-board/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<CommunityBoardDTO> getPostById(@PathVariable Long id) {
        try {
            CommunityBoardDTO post = communityBoardService.getPostById(id);
            return ResponseEntity.ok(post);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(null);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    /**
     * Get posts by a specific user
     * GET /community-board/user/{email}
     */
    @GetMapping("/user/{email}")
    public ResponseEntity<List<CommunityBoardDTO>> getPostsByUser(@PathVariable String email) {
        try {
            List<CommunityBoardDTO> posts = communityBoardService.getPostsByUser(email);
            return ResponseEntity.ok(posts);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(null);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    /**
     * Create a new community board post
     * POST /community-board
     * Body: {
     *   "userEmail": "user@example.com",
     *   "category": "HELP_NEEDED",
     *   "title": "Need help with furniture",
     *   "description": "Looking for someone to help move furniture",
     *   "imageUrl": "optional-image-url"
     * }
     */
    @PostMapping
    public ResponseEntity<Map<String, Object>> createPost(@RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        try {
            String userEmail = (String) request.get("userEmail");
            String category = (String) request.get("category");
            String title = (String) request.get("title");
            String description = (String) request.get("description");
            String imageUrl = (String) request.get("imageUrl");

            if (userEmail == null || category == null || title == null || description == null) {
                response.put("success", false);
                response.put("message", "Missing required fields");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
            }

            CommunityBoardDTO post = communityBoardService.createPost(userEmail, category, title, description, imageUrl);
            response.put("success", true);
            response.put("message", "Post created successfully");
            response.put("post", post);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (RuntimeException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Failed to create post: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Update an existing community board post
     * PUT /community-board/{id}
     * Body: {
     *   "userEmail": "user@example.com",
     *   "category": "HELP_NEEDED",
     *   "title": "Updated title",
     *   "description": "Updated description",
     *   "imageUrl": "optional-image-url"
     * }
     */
    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> updatePost(
            @PathVariable Long id,
            @RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        try {
            String userEmail = (String) request.get("userEmail");
            String category = (String) request.get("category");
            String title = (String) request.get("title");
            String description = (String) request.get("description");
            String imageUrl = (String) request.get("imageUrl");

            if (userEmail == null || category == null || title == null || description == null) {
                response.put("success", false);
                response.put("message", "Missing required fields");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
            }

            CommunityBoardDTO post = communityBoardService.updatePost(id, userEmail, category, title, description, imageUrl);
            response.put("success", true);
            response.put("message", "Post updated successfully");
            response.put("post", post);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Failed to update post: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Update post status (mark as open/closed)
     * PATCH /community-board/{id}/status
     * Body: {
     *   "userEmail": "user@example.com",
     *   "status": "CLOSED"
     * }
     */
    @PatchMapping("/{id}/status")
    public ResponseEntity<Map<String, Object>> updatePostStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> request) {
        Map<String, Object> response = new HashMap<>();
        try {
            String userEmail = request.get("userEmail");
            String status = request.get("status");

            if (userEmail == null || status == null) {
                response.put("success", false);
                response.put("message", "Missing required fields");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
            }

            if (!status.equals("OPEN") && !status.equals("CLOSED")) {
                response.put("success", false);
                response.put("message", "Status must be either 'OPEN' or 'CLOSED'");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
            }

            CommunityBoardDTO post = communityBoardService.updatePostStatus(id, userEmail, status);
            response.put("success", true);
            response.put("message", "Post status updated successfully");
            response.put("post", post);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Failed to update post status: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Delete a community board post
     * DELETE /community-board/{id}
     * Request param: userEmail
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deletePost(
            @PathVariable Long id,
            @RequestParam String userEmail) {
        Map<String, Object> response = new HashMap<>();
        try {
            if (userEmail == null) {
                response.put("success", false);
                response.put("message", "User email is required");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
            }

            communityBoardService.deletePost(id, userEmail);
            response.put("success", true);
            response.put("message", "Post deleted successfully");
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Failed to delete post: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Get all comments for a post
     * GET /community-board/{postId}/comments
     */
    @GetMapping("/{postId}/comments")
    public ResponseEntity<List<CommunityBoardCommentDTO>> getCommentsForPost(@PathVariable Long postId) {
        try {
            List<CommunityBoardCommentDTO> comments = communityBoardService.getCommentsForPost(postId);
            return ResponseEntity.ok(comments);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(null);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    /**
     * Create a new comment on a post
     * POST /community-board/{postId}/comments
     * Body: {
     *   "userEmail": "user@example.com",
     *   "content": "This is a comment",
     *   "parentCommentId": null (optional, for replies)
     * }
     */
    @PostMapping("/{postId}/comments")
    public ResponseEntity<Map<String, Object>> createComment(
            @PathVariable Long postId,
            @RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        try {
            String userEmail = (String) request.get("userEmail");
            String content = (String) request.get("content");
            Long parentCommentId = request.get("parentCommentId") != null ? ((Number) request.get("parentCommentId")).longValue() : null;

            if (userEmail == null || content == null) {
                response.put("success", false);
                response.put("message", "Missing required fields");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
            }

            CommunityBoardCommentDTO comment = communityBoardService.createComment(postId, userEmail, content, parentCommentId);
            response.put("success", true);
            response.put("message", "Comment created successfully");
            response.put("comment", comment);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (RuntimeException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Failed to create comment: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Update a comment
     * PUT /community-board/comments/{commentId}
     * Body: {
     *   "userEmail": "user@example.com",
     *   "content": "Updated comment"
     * }
     */
    @PutMapping("/comments/{commentId}")
    public ResponseEntity<Map<String, Object>> updateComment(
            @PathVariable Long commentId,
            @RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        try {
            String userEmail = (String) request.get("userEmail");
            String content = (String) request.get("content");

            if (userEmail == null || content == null) {
                response.put("success", false);
                response.put("message", "Missing required fields");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
            }

            CommunityBoardCommentDTO comment = communityBoardService.updateComment(commentId, userEmail, content);
            response.put("success", true);
            response.put("message", "Comment updated successfully");
            response.put("comment", comment);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Failed to update comment: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Delete a comment
     * DELETE /community-board/comments/{commentId}
     * Request param: userEmail
     */
    @DeleteMapping("/comments/{commentId}")
    public ResponseEntity<Map<String, Object>> deleteComment(
            @PathVariable Long commentId,
            @RequestParam String userEmail) {
        Map<String, Object> response = new HashMap<>();
        try {
            if (userEmail == null) {
                response.put("success", false);
                response.put("message", "User email is required");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
            }

            communityBoardService.deleteComment(commentId, userEmail);
            response.put("success", true);
            response.put("message", "Comment deleted successfully");
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Failed to delete comment: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Add a reaction to a comment
     * POST /community-board/comments/{commentId}/reactions
     * Body: {
     *   "userEmail": "user@example.com",
     *   "reactionType": "HEART" (HEART, THUMBS_UP, THUMBS_DOWN, FIRE)
     * }
     */
    @PostMapping("/comments/{commentId}/reactions")
    public ResponseEntity<Map<String, Object>> addReactionToComment(
            @PathVariable Long commentId,
            @RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        try {
            String userEmail = (String) request.get("userEmail");
            String reactionType = (String) request.get("reactionType");

            if (userEmail == null || reactionType == null) {
                response.put("success", false);
                response.put("message", "Missing required fields");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
            }

            Map<String, Object> result = communityBoardService.addReactionToComment(commentId, userEmail, reactionType);
            response.put("success", true);
            response.put("message", "Reaction added successfully");
            response.putAll(result);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (RuntimeException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Failed to add reaction: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Remove a reaction from a comment
     * DELETE /community-board/comments/{commentId}/reactions
     * Request params: userEmail, reactionType
     */
    @DeleteMapping("/comments/{commentId}/reactions")
    public ResponseEntity<Map<String, Object>> removeReactionFromComment(
            @PathVariable Long commentId,
            @RequestParam String userEmail,
            @RequestParam String reactionType) {
        Map<String, Object> response = new HashMap<>();
        try {
            if (userEmail == null || reactionType == null) {
                response.put("success", false);
                response.put("message", "Missing required parameters");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
            }

            Map<String, Object> result = communityBoardService.removeReactionFromComment(commentId, userEmail, reactionType);
            response.put("success", true);
            response.putAll(result);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Failed to remove reaction: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Get all reactions for a comment
     * GET /community-board/comments/{commentId}/reactions
     */
    @GetMapping("/comments/{commentId}/reactions")
    public ResponseEntity<Map<String, Object>> getCommentReactions(@PathVariable Long commentId) {
        try {
            Map<String, Object> result = communityBoardService.getCommentReactions(commentId);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.putAll(result);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Failed to get reactions: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

}
