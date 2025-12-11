package coms309.sharedspace.controller;

import coms309.sharedspace.dto.LostAndFoundDTO;
import coms309.sharedspace.model.LostAndFound;
import coms309.sharedspace.model.User;
import coms309.sharedspace.repository.UserRepository;
import coms309.sharedspace.service.LostAndFoundService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/lostandfound")
public class LostAndFoundController {

    @Autowired
    private LostAndFoundService lostAndFoundService;

    @Autowired
    private UserRepository userRepository;

    /**
     * Create a new lost and found post
     * POST /lostandfound/create
     */
    @PostMapping("/create")
    public ResponseEntity<?> createLostAndFound(
            @RequestParam String userEmail,
            @RequestParam String title,
            @RequestParam String description,
            @RequestParam String status, // "LOST" or "FOUND"
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String location) {
        try {
            // Validate user
            Optional<User> userOptional = userRepository.findByEmail(userEmail);
            if (userOptional.isEmpty()) {
                return ResponseEntity.status(404).body(Map.of("error", "User not found with email: " + userEmail));
            }

            User user = userOptional.get();

            // Validate required fields
            if (title == null || title.trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Title cannot be empty"));
            }

            if (description == null || description.trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Description cannot be empty"));
            }

            if (status == null || (!status.equalsIgnoreCase("LOST") && !status.equalsIgnoreCase("FOUND"))) {
                return ResponseEntity.badRequest().body(Map.of("error", "Status must be either LOST or FOUND"));
            }

            // Create lost and found post
            LostAndFound post = lostAndFoundService.createLostAndFound(
                    title.trim(),
                    description.trim(),
                    status.toUpperCase(),
                    category != null ? category.trim() : null,
                    location != null ? location.trim() : null,
                    user
            );

            return ResponseEntity.ok(new LostAndFoundDTO(post));

        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "An error occurred: " + e.getMessage()));
        }
    }

    /**
     * Get all lost and found posts
     * GET /lostandfound/all
     */
    @GetMapping("/all")
    public ResponseEntity<?> getAllLostAndFound() {
        try {
            List<LostAndFound> posts = lostAndFoundService.getAllLostAndFound();
            List<LostAndFoundDTO> dtos = posts.stream()
                    .map(LostAndFoundDTO::new)
                    .collect(Collectors.toList());
            return ResponseEntity.ok(dtos);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "An error occurred: " + e.getMessage()));
        }
    }

    /**
     * Get lost and found post by ID
     * GET /lostandfound/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getLostAndFoundById(@PathVariable Long id) {
        try {
            Optional<LostAndFound> postOptional = lostAndFoundService.getLostAndFoundById(id);
            if (postOptional.isEmpty()) {
                return ResponseEntity.status(404).body(Map.of("error", "Post not found with id: " + id));
            }
            return ResponseEntity.ok(new LostAndFoundDTO(postOptional.get()));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "An error occurred: " + e.getMessage()));
        }
    }

    /**
     * Get posts by user
     * GET /lostandfound/user/{email}
     */
    @GetMapping("/user/{email}")
    public ResponseEntity<?> getLostAndFoundByUser(@PathVariable String email) {
        try {
            Optional<User> userOptional = userRepository.findByEmail(email);
            if (userOptional.isEmpty()) {
                return ResponseEntity.status(404).body(Map.of("error", "User not found with email: " + email));
            }
            List<LostAndFound> posts = lostAndFoundService.getLostAndFoundByUser(userOptional.get());
            List<LostAndFoundDTO> dtos = posts.stream()
                    .map(LostAndFoundDTO::new)
                    .collect(Collectors.toList());
            return ResponseEntity.ok(dtos);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "An error occurred: " + e.getMessage()));
        }
    }

    /**
     * Get posts by status (LOST or FOUND)
     * GET /lostandfound/status/{status}
     */
    @GetMapping("/status/{status}")
    public ResponseEntity<?> getLostAndFoundByStatus(@PathVariable String status) {
        try {
            if (!status.equalsIgnoreCase("LOST") && !status.equalsIgnoreCase("FOUND")) {
                return ResponseEntity.badRequest().body(Map.of("error", "Status must be either LOST or FOUND"));
            }
            List<LostAndFound> posts = lostAndFoundService.getLostAndFoundByStatus(status.toUpperCase());
            List<LostAndFoundDTO> dtos = posts.stream()
                    .map(LostAndFoundDTO::new)
                    .collect(Collectors.toList());
            return ResponseEntity.ok(dtos);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "An error occurred: " + e.getMessage()));
        }
    }

    /**
     * Get unresolved posts
     * GET /lostandfound/unresolved/all
     */
    @GetMapping("/unresolved/all")
    public ResponseEntity<?> getUnresolvedLostAndFound() {
        try {
            List<LostAndFound> posts = lostAndFoundService.getUnresolvedLostAndFound();
            List<LostAndFoundDTO> dtos = posts.stream()
                    .map(LostAndFoundDTO::new)
                    .collect(Collectors.toList());
            return ResponseEntity.ok(dtos);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "An error occurred: " + e.getMessage()));
        }
    }

    /**
     * Get unresolved posts by status
     * GET /lostandfound/unresolved/{status}
     */
    @GetMapping("/unresolved/{status}")
    public ResponseEntity<?> getUnresolvedByStatus(@PathVariable String status) {
        try {
            if (!status.equalsIgnoreCase("LOST") && !status.equalsIgnoreCase("FOUND")) {
                return ResponseEntity.badRequest().body(Map.of("error", "Status must be either LOST or FOUND"));
            }
            List<LostAndFound> posts = lostAndFoundService.getUnresolvedByStatus(status.toUpperCase());
            List<LostAndFoundDTO> dtos = posts.stream()
                    .map(LostAndFoundDTO::new)
                    .collect(Collectors.toList());
            return ResponseEntity.ok(dtos);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "An error occurred: " + e.getMessage()));
        }
    }

    /**
     * Get all available categories
     * GET /lostandfound/categories
     */
    @GetMapping("/categories")
    public ResponseEntity<?> getAllCategories() {
        try {
            List<String> categories = lostAndFoundService.getAllCategories();
            return ResponseEntity.ok(categories);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "An error occurred: " + e.getMessage()));
        }
    }

    /**
     * Get all posts by category
     * GET /lostandfound/category/{category}
     */
    @GetMapping("/category/{category}")
    public ResponseEntity<?> getByCategory(@PathVariable String category) {
        try {
            List<LostAndFound> posts = lostAndFoundService.getLostAndFoundByCategory(category);
            List<LostAndFoundDTO> dtos = posts.stream()
                    .map(LostAndFoundDTO::new)
                    .collect(Collectors.toList());
            return ResponseEntity.ok(dtos);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "An error occurred: " + e.getMessage()));
        }
    }

    /**
     * Get posts by category and status
     * GET /lostandfound/category/{category}/status/{status}
     */
    @GetMapping("/category/{category}/status/{status}")
    public ResponseEntity<?> getByCategoryAndStatus(@PathVariable String category, @PathVariable String status) {
        try {
            if (!status.equalsIgnoreCase("LOST") && !status.equalsIgnoreCase("FOUND")) {
                return ResponseEntity.badRequest().body(Map.of("error", "Status must be either LOST or FOUND"));
            }
            List<LostAndFound> posts = lostAndFoundService.getLostAndFoundByCategoryAndStatus(category, status.toUpperCase());
            List<LostAndFoundDTO> dtos = posts.stream()
                    .map(LostAndFoundDTO::new)
                    .collect(Collectors.toList());
            return ResponseEntity.ok(dtos);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "An error occurred: " + e.getMessage()));
        }
    }

    /**
     * Get unresolved posts by category
     * GET /lostandfound/category/{category}/unresolved
     */
    @GetMapping("/category/{category}/unresolved")
    public ResponseEntity<?> getUnresolvedByCategory(@PathVariable String category) {
        try {
            List<LostAndFound> posts = lostAndFoundService.getUnresolvedByCategory(category);
            List<LostAndFoundDTO> dtos = posts.stream()
                    .map(LostAndFoundDTO::new)
                    .collect(Collectors.toList());
            return ResponseEntity.ok(dtos);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "An error occurred: " + e.getMessage()));
        }
    }

    /**
     * Get unresolved posts by category and status
     * GET /lostandfound/category/{category}/unresolved/{status}
     */
    @GetMapping("/category/{category}/unresolved/{status}")
    public ResponseEntity<?> getUnresolvedByCategoryAndStatus(@PathVariable String category, @PathVariable String status) {
        try {
            if (!status.equalsIgnoreCase("LOST") && !status.equalsIgnoreCase("FOUND")) {
                return ResponseEntity.badRequest().body(Map.of("error", "Status must be either LOST or FOUND"));
            }
            List<LostAndFound> posts = lostAndFoundService.getUnresolvedByCategoryAndStatus(category, status.toUpperCase());
            List<LostAndFoundDTO> dtos = posts.stream()
                    .map(LostAndFoundDTO::new)
                    .collect(Collectors.toList());
            return ResponseEntity.ok(dtos);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "An error occurred: " + e.getMessage()));
        }
    }

    /**
     * Update a lost and found post
     * PUT /lostandfound/{id}
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> updateLostAndFound(
            @PathVariable Long id,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String location) {
        try {
            Optional<LostAndFound> postOptional = lostAndFoundService.getLostAndFoundById(id);
            if (postOptional.isEmpty()) {
                return ResponseEntity.status(404).body(Map.of("error", "Post not found with id: " + id));
            }

            LostAndFound updatedPost = lostAndFoundService.updateLostAndFound(id, title, description, category, location);
            return ResponseEntity.ok(new LostAndFoundDTO(updatedPost));

        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "An error occurred: " + e.getMessage()));
        }
    }

    /**
     * Mark a post as resolved
     * PUT /lostandfound/{id}/resolve
     */
    @PutMapping("/{id}/resolve")
    public ResponseEntity<?> resolveLostAndFound(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> body) {
        try {
            Optional<LostAndFound> postOptional = lostAndFoundService.getLostAndFoundById(id);
            if (postOptional.isEmpty()) {
                return ResponseEntity.status(404).body(Map.of("error", "Post not found with id: " + id));
            }

            String resolvedNotes = body != null ? body.get("resolvedNotes") : null;
            LostAndFound resolvedPost = lostAndFoundService.resolveLostAndFound(id, resolvedNotes);
            return ResponseEntity.ok(new LostAndFoundDTO(resolvedPost));

        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "An error occurred: " + e.getMessage()));
        }
    }

    /**
     * Delete a lost and found post
     * DELETE /lostandfound/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteLostAndFound(@PathVariable Long id) {
        try {
            Optional<LostAndFound> postOptional = lostAndFoundService.getLostAndFoundById(id);
            if (postOptional.isEmpty()) {
                return ResponseEntity.status(404).body(Map.of("error", "Post not found with id: " + id));
            }

            lostAndFoundService.deleteLostAndFound(id);
            return ResponseEntity.ok(Map.of("message", "Post deleted successfully"));


        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "An error occurred: " + e.getMessage()));
        }
    }
}
