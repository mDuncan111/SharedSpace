package coms309.sharedspace.controller;

import coms309.sharedspace.model.ChatRoom;
import coms309.sharedspace.model.User;
import coms309.sharedspace.model.Message;
import coms309.sharedspace.service.ChatService;
import coms309.sharedspace.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import coms309.sharedspace.service.RAOnDutyService;
import coms309.sharedspace.repository.ChatRoomRepository;
import java.util.Optional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.List;

@RestController
@RequestMapping("/chat")
public class ChatController {
    @Autowired
    private ChatService chatService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RAOnDutyService raOnDutyService;

    @Autowired
    private ChatRoomRepository chatRoomRepository;

    /**
     * Create a new chat room
     * Example POST: /chat/create-room
     * Body: {
     *   "chatRoomName": "Roommate Chat",
     *   "userEmails": ["user1@email.com", "user2@email.com", "user3@email.com"]
     * }
     */
    @PostMapping("/create-room")
    public ResponseEntity<Map<String, Object>> createChatRoom(@RequestBody Map<String, Object> request) {
        try {
            String chatRoomName = (String) request.get("chatRoomName");
            @SuppressWarnings("unchecked")
            java.util.List<String> userEmails = (java.util.List<String>) request.get("userEmails");

            if (chatRoomName == null || chatRoomName.trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Chat room name cannot be empty"));
            }

            if (userEmails == null || userEmails.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "At least one user is required"));
            }

            ChatRoom chatRoom = chatService.createChatRoom(chatRoomName, userEmails);
            Map<String, Object> response = new HashMap<>();
            response.put("id", chatRoom.getId());
            response.put("chatRoomName", chatRoom.getChatRoomName());
            response.put("createdDate", chatRoom.getCreatedDate());
            response.put("participantCount", chatRoom.getParticipants().size());
            response.put("message", "Chat room created successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Get all chat rooms
     * Example GET: /chat/all
     */
    @GetMapping("/all")
    public ResponseEntity<Map<String, Object>> getAllChatRooms() {
        java.util.List<ChatRoom> chatRooms = chatService.getAllChatRooms();
        Map<String, Object> response = new HashMap<>();
        response.put("totalChatRooms", chatRooms.size());
        response.put("chatRooms", chatRooms);
        return ResponseEntity.ok(response);
    }

    /**
     * Get chat room by ID
     */
    @GetMapping("/{chatRoomId}")
    public ResponseEntity<Map<String, Object>> getChatRoom(@PathVariable Long chatRoomId) {
        ChatRoom chatRoom = chatService.getChatRoomById(chatRoomId);
        if (chatRoom == null) {
            return ResponseEntity.notFound().build();
        }

        Map<String, Object> response = new HashMap<>();
        response.put("id", chatRoom.getId());
        response.put("chatRoomName", chatRoom.getChatRoomName());
        response.put("createdDate", chatRoom.getCreatedDate());
        response.put("participantCount", chatRoom.getParticipants().size());
        return ResponseEntity.ok(response);
    }

    /**
     * Delete a chat room
     * Example DELETE: /chat/1
     */
    @DeleteMapping("/{chatRoomId}")
    public ResponseEntity<Map<String, Object>> deleteChatRoom(@PathVariable Long chatRoomId) {
        try {
            ChatRoom chatRoom = chatService.getChatRoomById(chatRoomId);
            if (chatRoom == null) {
                return ResponseEntity.notFound().build();
            }

            chatService.deleteChatRoom(chatRoomId);
            return ResponseEntity.ok(Map.of("message", "Chat room deleted successfully"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Get all chat rooms for a user by email
     */
    @GetMapping("/user/{userEmail}")
    public ResponseEntity<Map<String, Object>> getUserChatRooms(@PathVariable String userEmail) {
        java.util.List<ChatRoom> chatRooms = chatService.getChatRoomsForUser(userEmail);
        Map<String, Object> response = new HashMap<>();
        response.put("chatRoomsCount", chatRooms.size());
        response.put("chatRooms", chatRooms);
        return ResponseEntity.ok(response);
    }

    /**
     * Add user to existing chat room
     */
    @PostMapping("/{chatRoomId}/add-user/{userEmail}")
    public ResponseEntity<Map<String, Object>> addUserToChatRoom(@PathVariable Long chatRoomId, @PathVariable String userEmail) {
        try {
            chatService.addUserToChatRoom(chatRoomId, userEmail);
            return ResponseEntity.ok(Map.of("message", "User added to chat room successfully"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Remove user from chat room
     */
    @DeleteMapping("/{chatRoomId}/remove-user/{userEmail}")
    public ResponseEntity<Map<String, Object>> removeUserFromChatRoom(@PathVariable Long chatRoomId, @PathVariable String userEmail) {
        try {
            chatService.removeUserFromChatRoom(chatRoomId, userEmail);
            return ResponseEntity.ok(Map.of("message", "User removed from chat room successfully"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Send a message to chat room
     */
    @PostMapping("/{chatRoomId}/send-message")
    public ResponseEntity<Map<String, Object>> sendMessage(@PathVariable Long chatRoomId,
                                                           @RequestBody Map<String, Object> request) {
        try {
            String userEmail = (String) request.get("userEmail");
            String content = (String) request.get("content");

            if (content == null || content.trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Message content cannot be empty"));
            }

            Message message = chatService.addMessageToChatRoom(chatRoomId, userEmail, content);
            if (message == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "Chat room or user not found"));
            }

            Map<String, Object> response = new HashMap<>();
            response.put("id", message.getId());
            response.put("content", message.getContent());
            response.put("senderEmail", message.getSender().getEmail());
            response.put("timestamp", message.getTimestamp());
            response.put("isDelivered", message.isDelivered());
            response.put("message", "Message sent successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Get message history for chat room
     */
    @GetMapping("/{chatRoomId}/messages")
    public ResponseEntity<Map<String, Object>> getMessages(@PathVariable Long chatRoomId) {
        java.util.List<Message> messages = chatService.getMessageHistoryForChatRoom(chatRoomId);
        Map<String, Object> response = new HashMap<>();
        response.put("messageCount", messages.size());
        response.put("messages", messages);
        return ResponseEntity.ok(response);
    }

    /**
     * Mark message as read
     */
    @PutMapping("/message/{messageId}/read")
    public ResponseEntity<Map<String, Object>> markMessageAsRead(@PathVariable Long messageId) {
        try {
            chatService.markMessageAsRead(messageId);
            return ResponseEntity.ok(Map.of("message", "Message marked as read"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Get or create RA On-Duty chat room
     * GET /chat/ra-on-duty
     */
    @GetMapping("/ra-on-duty")
    public ResponseEntity<?> getRAOnDutyChatRoom() {
        try {
            // Try to find existing RA on-duty chat room
            Optional<ChatRoom> existingChatRoom = chatRoomRepository.findAll()
                    .stream()
                    .filter(ChatRoom::isRAChat)
                    .findFirst();

            ChatRoom chatRoom;
            if (existingChatRoom.isPresent()) {
                chatRoom = existingChatRoom.get();
            } else {
                // Create new RA on-duty chat room
                chatRoom = new ChatRoom("RA On-Duty Chat");
                chatRoom.setRAChat(true);
                chatRoom = chatRoomRepository.save(chatRoom);
            }

            return ResponseEntity.ok(chatRoom);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error retrieving RA on-duty chat room: " + e.getMessage());
        }
    }

    /**
     * Get messages from RA On-Duty chat
     * GET /chat/ra-on-duty/messages
     */
    @GetMapping("/ra-on-duty/messages")
    public ResponseEntity<?> getRAOnDutyChatMessages() {
        try {
            Optional<ChatRoom> chatRoomOptional = chatRoomRepository.findAll()
                    .stream()
                    .filter(ChatRoom::isRAChat)
                    .findFirst();

            if (chatRoomOptional.isEmpty()) {
                return ResponseEntity.status(404).body("RA on-duty chat room not found");
            }

            List<Message> messages = chatRoomOptional.get().getMessages();
            return ResponseEntity.ok(messages);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error retrieving RA on-duty chat messages: " + e.getMessage());
        }
    }
}
