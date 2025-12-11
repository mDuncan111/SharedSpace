package coms309.sharedspace.controller;

import coms309.sharedspace.dto.RAOnDutyCreateRequest;
import coms309.sharedspace.dto.RAOnDutyDTO;
import coms309.sharedspace.model.ChatRoom;
import coms309.sharedspace.model.RAOnDuty;
import coms309.sharedspace.model.User;
import coms309.sharedspace.repository.ChatRoomRepository;
import coms309.sharedspace.repository.UserRepository;
import coms309.sharedspace.service.RAOnDutyService;
import coms309.sharedspace.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@RestController
@RequestMapping("/api/ra-on-duty")
@CrossOrigin(origins = "*")
public class RAOnDutyController {

    @Autowired
    private RAOnDutyService raOnDutyService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ChatRoomRepository chatRoomRepository;

    @Autowired
    private JwtUtil jwtUtil;

    // ==================== POST ENDPOINTS (Specific paths FIRST) ====================

    /**
     * RA self-sets on duty status (RA only)
     * POST /api/ra-on-duty/self
     */
    @PostMapping("/self")
    public ResponseEntity<Object> raSetSelfOnDuty(
            @RequestHeader(value = "Authorization", required = false) String token,
            @RequestBody RAOnDutyCreateRequest request) {
        try {
            if (token == null || !token.startsWith("Bearer ")) {
                return ResponseEntity.status(401).body("Unauthorized: Missing or invalid token");
            }

            String email = jwtUtil.extractEmail(token.substring(7));
            Optional<User> userOptional = userRepository.findByEmail(email);

            if (userOptional.isEmpty()) {
                return ResponseEntity.status(404).body("User not found");
            }

            User ra = userOptional.get();

            // Verify user is an RA
            if (ra.getRole() == null || (!ra.getRole().contains("RESIDENT_ASSISTANT") && !ra.getRole().contains("RA"))) {
                return ResponseEntity.status(403).body("Forbidden: Only RAs can set themselves on-duty");
            }

            // Override the raEmail in request with authenticated user
            request.setRaEmail(email);

            // Use the RA as the creator (instead of a manager)
            RAOnDuty onDuty = raOnDutyService.createOnDutyAssignmentBySelf(request, ra);
            RAOnDutyDTO dto = raOnDutyService.convertToDTO(onDuty);

            return ResponseEntity.ok(dto);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error setting on-duty status: " + e.getMessage());
        }
    }

    /**
     * Create or get RA on-duty chat room
     * POST /api/ra-on-duty/chat/create
     */
    @PostMapping("/chat/create")
    public ResponseEntity<Object> createRAOnDutyChat(
            @RequestHeader("Authorization") String token) {
        try {
            if (token == null || !token.startsWith("Bearer ")) {
                return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
            }

            String email = jwtUtil.extractEmail(token.substring(7));
            Optional<User> userOptional = userRepository.findByEmail(email);

            if (userOptional.isEmpty()) {
                return ResponseEntity.status(401).body(Map.of("error", "User not found"));
            }

            User user = userOptional.get();

            // Check if RA on-duty chat room already exists
            ChatRoom raChat = chatRoomRepository.findAll().stream()
                    .filter(ChatRoom::isRAChat)
                    .findFirst()
                    .orElse(null);

            if (raChat == null) {
                // Create new RA on-duty chat room
                raChat = new ChatRoom();
                raChat.setChatRoomName("RA On-Duty Chat");
                raChat.setRAChat(true);
                raChat.setCreatedDate(LocalDateTime.now());
                raChat = chatRoomRepository.save(raChat);
            }

            Map<String, Object> response = new HashMap<>();
            response.put("chatRoomId", raChat.getId());
            response.put("chatRoomName", raChat.getChatRoomName());
            response.put("userId", user.getId());
            response.put("websocketUrl", "ws://coms-3090-029.class.las.iastate.edu:8080/ra-on-duty-chat?userId=" + user.getId() + "&chatRoomId=" + raChat.getId());
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "Error creating chat room: " + e.getMessage()));
        }
    }

    /**
     * Create a new on-duty assignment (Resident Manager only)
     * POST /api/ra-on-duty
     */
    @PostMapping
    public ResponseEntity<Object> createOnDutyAssignment(
            @RequestHeader(value = "Authorization", required = false) String token,
            @RequestBody RAOnDutyCreateRequest request) {
        try {
            if (token == null || !token.startsWith("Bearer ")) {
                return ResponseEntity.status(401).body("Unauthorized: Missing or invalid token");
            }

            String email = jwtUtil.extractEmail(token.substring(7));
            Optional<User> managerOptional = userRepository.findByEmail(email);

            if (managerOptional.isEmpty() || !managerOptional.get().getRole().contains("RESIDENT_MANAGER")) {
                return ResponseEntity.status(403).body("Forbidden: Only managers can create on-duty assignments");
            }

            RAOnDuty onDuty = raOnDutyService.createOnDutyAssignment(request, managerOptional.get());
            RAOnDutyDTO dto = raOnDutyService.convertToDTO(onDuty);
            return ResponseEntity.ok(dto);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error creating on-duty assignment: " + e.getMessage());
        }
    }

    // ==================== GET ENDPOINTS (Specific paths FIRST) ====================

    /**
     * Get all active on-duty assignments
     * GET /api/ra-on-duty/active
     */
    @GetMapping("/active")
    public ResponseEntity<Object> getActiveOnDutyAssignments() {
        try {
            List<RAOnDuty> assignments = raOnDutyService.getActiveOnDutyAssignments();
            List<RAOnDutyDTO> dtos = raOnDutyService.convertToDTOList(assignments);
            return ResponseEntity.ok(dtos);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error retrieving active on-duty assignments: " + e.getMessage());
        }
    }

    /**
     * Get currently on-duty RAs
     * GET /api/ra-on-duty/current
     */
    @GetMapping("/current")
    public ResponseEntity<Object> getCurrentlyOnDutyRAs() {
        try {
            List<RAOnDuty> assignments = raOnDutyService.getCurrentlyOnDutyRAs();
            List<RAOnDutyDTO> dtos = raOnDutyService.convertToDTOList(assignments);
            return ResponseEntity.ok(dtos);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error retrieving current on-duty RAs: " + e.getMessage());
        }
    }

    /**
     * Get on-duty assignments by date range
     * GET /api/ra-on-duty/date-range?start=2025-01-01T10:00:00&end=2025-01-01T18:00:00
     */
    @GetMapping("/date-range")
    public ResponseEntity<Object> getOnDutyAssignmentsByDateRange(
            @RequestParam String start,
            @RequestParam String end) {
        try {
            DateTimeFormatter formatter = DateTimeFormatter.ISO_DATE_TIME;
            LocalDateTime startTime = LocalDateTime.parse(start, formatter);
            LocalDateTime endTime = LocalDateTime.parse(end, formatter);
            List<RAOnDuty> assignments = raOnDutyService.getOnDutyAssignmentsByDateRange(startTime, endTime);
            List<RAOnDutyDTO> dtos = raOnDutyService.convertToDTOList(assignments);
            return ResponseEntity.ok(dtos);
        } catch (Exception e) {
            return ResponseEntity.status(400).body("Error parsing date range or retrieving assignments: " + e.getMessage());
        }
    }

    /**
     * Get on-duty assignments for a specific RA by email
     * GET /api/ra-on-duty/ra/email/{raEmail}
     */
    @GetMapping("/ra/email/{raEmail}")
    public ResponseEntity<Object> getOnDutyAssignmentsByRaEmail(@PathVariable String raEmail) {
        try {
            List<RAOnDuty> assignments = raOnDutyService.getOnDutyAssignmentsByRaEmail(raEmail);
            List<RAOnDutyDTO> dtos = raOnDutyService.convertToDTOList(assignments);
            return ResponseEntity.ok(dtos);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error retrieving RA assignments: " + e.getMessage());
        }
    }

    /**
     * Get on-duty assignments for a specific RA by ID (backward compatibility)
     * GET /api/ra-on-duty/ra/{raId}
     */
    @GetMapping("/ra/{raId}")
    public ResponseEntity<Object> getOnDutyAssignmentsByRa(@PathVariable Long raId) {
        try {
            List<RAOnDuty> assignments = raOnDutyService.getOnDutyAssignmentsByRa(raId);
            List<RAOnDutyDTO> dtos = raOnDutyService.convertToDTOList(assignments);
            return ResponseEntity.ok(dtos);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error retrieving RA assignments: " + e.getMessage());
        }
    }

    /**
     * Check if an RA is currently on duty by email
     * GET /api/ra-on-duty/check/email/{raEmail}
     */
    @GetMapping("/check/email/{raEmail}")
    public ResponseEntity<Object> checkIfRAIsOnDutyByEmail(@PathVariable String raEmail) {
        try {
            boolean isOnDuty = raOnDutyService.isRACurrentlyOnDutyByEmail(raEmail);
            Map<String, Object> response = new HashMap<>();
            response.put("email", raEmail);
            response.put("isOnDuty", isOnDuty);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error checking RA on-duty status: " + e.getMessage());
        }
    }

    /**
     * Check if an RA is currently on duty by ID (backward compatibility)
     * GET /api/ra-on-duty/check/{raId}
     */
    @GetMapping("/check/{raId}")
    public ResponseEntity<Object> checkIfRAIsOnDuty(@PathVariable Long raId) {
        try {
            boolean isOnDuty = raOnDutyService.isRACurrentlyOnDuty(raId);
            Map<String, Object> response = new HashMap<>();
            response.put("raId", raId);
            response.put("isOnDuty", isOnDuty);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error checking RA on-duty status: " + e.getMessage());
        }
    }

    /**
     * Get RA on-duty chat messages
     * GET /api/ra-on-duty/chat/messages?chatRoomId=1
     */
    @GetMapping("/chat/messages")
    public ResponseEntity<Object> getRAOnDutyChatMessages(
            @RequestParam Long chatRoomId,
            @RequestHeader("Authorization") String token) {
        try {
            if (token == null || !token.startsWith("Bearer ")) {
                return ResponseEntity.status(401).body("Unauthorized");
            }

            String email = jwtUtil.extractEmail(token.substring(7));
            Optional<User> userOptional = userRepository.findByEmail(email);

            if (userOptional.isEmpty()) {
                return ResponseEntity.status(401).body("User not found");
            }

            Optional<ChatRoom> chatRoomOptional = chatRoomRepository.findById(chatRoomId);
            if (chatRoomOptional.isEmpty() || !chatRoomOptional.get().isRAChat()) {
                return ResponseEntity.status(404).body("Chat room not found or is not an RA chat");
            }

            ChatRoom chatRoom = chatRoomOptional.get();
            List<?> messages = chatRoom.getMessages();
            return ResponseEntity.ok(messages);

        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error retrieving messages: " + e.getMessage());
        }
    }

    /**
     * Get on-duty RA for an apartment
     * GET /api/ra-on-duty/apartment/{apartmentId}
     */
    @GetMapping("/apartment/{apartmentId}")
    public ResponseEntity<Object> getCurrentOnDutyRaForApartment(@PathVariable Long apartmentId) {
        try {
            Optional<RAOnDuty> assignment = raOnDutyService.getCurrentOnDutyRaForApartment(apartmentId);
            if (assignment.isEmpty()) {
                return ResponseEntity.status(404).body("No on-duty RA currently assigned to this apartment");
            }

            RAOnDutyDTO dto = raOnDutyService.convertToDTO(assignment.get());
            return ResponseEntity.ok(dto);

        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error retrieving apartment on-duty RA: " + e.getMessage());
        }
    }

    // ==================== GET ENDPOINTS (Generic paths LAST) ====================

    /**
     * Get a specific on-duty assignment
     * GET /api/ra-on-duty/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<Object> getOnDutyAssignment(@PathVariable Long id) {
        try {
            Optional<RAOnDuty> assignment = raOnDutyService.getOnDutyAssignment(id);
            if (assignment.isEmpty()) {
                return ResponseEntity.status(404).body("On-duty assignment not found");
            }

            RAOnDutyDTO dto = raOnDutyService.convertToDTO(assignment.get());
            return ResponseEntity.ok(dto);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error retrieving on-duty assignment: " + e.getMessage());
        }
    }

    /**
     * Get all on-duty assignments
     * GET /api/ra-on-duty
     */
    @GetMapping
    public ResponseEntity<Object> getAllOnDutyAssignments() {
        try {
            List<RAOnDuty> assignments = raOnDutyService.getAllOnDutyAssignments();
            List<RAOnDutyDTO> dtos = raOnDutyService.convertToDTOList(assignments);
            return ResponseEntity.ok(dtos);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error retrieving on-duty assignments: " + e.getMessage());
        }
    }

    // ==================== PUT ENDPOINTS ====================

    /**
     * Update an on-duty assignment (Manager only)
     * PUT /api/ra-on-duty/{id}
     */
    @PutMapping("/{id}")
    public ResponseEntity<Object> updateOnDutyAssignment(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String token,
            @RequestBody RAOnDutyCreateRequest request) {
        try {
            if (token == null || !token.startsWith("Bearer ")) {
                return ResponseEntity.status(401).body("Unauthorized: Missing or invalid token");
            }

            String email = jwtUtil.extractEmail(token.substring(7));
            Optional<User> managerOptional = userRepository.findByEmail(email);

            if (managerOptional.isEmpty() || !managerOptional.get().getRole().contains("RESIDENT_MANAGER")) {
                return ResponseEntity.status(403).body("Forbidden: Only managers can update on-duty assignments");
            }

            RAOnDuty updated = raOnDutyService.updateOnDutyAssignment(id, request);
            RAOnDutyDTO dto = raOnDutyService.convertToDTO(updated);
            return ResponseEntity.ok(dto);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error updating on-duty assignment: " + e.getMessage());
        }
    }

    // ==================== DELETE ENDPOINTS ====================

    /**
     * Delete an on-duty assignment (Manager only)
     * DELETE /api/ra-on-duty/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Object> deleteOnDutyAssignment(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String token) {
        try {
            if (token == null || !token.startsWith("Bearer ")) {
                return ResponseEntity.status(401).body("Unauthorized: Missing or invalid token");
            }

            String email = jwtUtil.extractEmail(token.substring(7));
            Optional<User> managerOptional = userRepository.findByEmail(email);

            if (managerOptional.isEmpty() || !managerOptional.get().getRole().contains("RESIDENT_MANAGER")) {
                return ResponseEntity.status(403).body("Forbidden: Only managers can delete on-duty assignments");
            }

            raOnDutyService.deleteOnDutyAssignment(id);
            return ResponseEntity.ok("On-duty assignment deleted successfully");

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error deleting on-duty assignment: " + e.getMessage());
        }
    }

    /**
     * Cancel an on-duty assignment (Manager only)
     * POST /api/ra-on-duty/{id}/cancel
     */
    @PostMapping("/{id}/cancel")
    public ResponseEntity<Object> cancelOnDutyAssignment(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String token) {
        try {
            if (token == null || !token.startsWith("Bearer ")) {
                return ResponseEntity.status(401).body("Unauthorized: Missing or invalid token");
            }

            String email = jwtUtil.extractEmail(token.substring(7));
            Optional<User> managerOptional = userRepository.findByEmail(email);

            if (managerOptional.isEmpty() || !managerOptional.get().getRole().contains("RESIDENT_MANAGER")) {
                return ResponseEntity.status(403).body("Forbidden: Only managers can cancel on-duty assignments");
            }

            RAOnDuty cancelled = raOnDutyService.cancelOnDutyAssignment(id);
            RAOnDutyDTO dto = raOnDutyService.convertToDTO(cancelled);
            return ResponseEntity.ok(dto);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error cancelling on-duty assignment: " + e.getMessage());
        }
    }
}