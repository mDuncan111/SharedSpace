package coms309.sharedspace.websocket;

import jakarta.websocket.*;
import jakarta.websocket.server.PathParam;
import jakarta.websocket.server.ServerEndpoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
@ServerEndpoint("/chat/{chatRoomId}/{userEmail}")
public class ChatWebSocketServer {

    private static final Logger logger = LoggerFactory.getLogger(ChatWebSocketServer.class);

    // Store sessions: key = chatRoomId, value = map of userEmail -> Session
    private static Map<Long, Map<String, Session>> chatRoomSessions = new ConcurrentHashMap<>();

    // Store user to chatRoom mapping: key = userEmail, value = set of chatRoomIds
    private static Map<String, Set<Long>> userChatRooms = new ConcurrentHashMap<>();

    @OnOpen
    public void onOpen(Session session, @PathParam("chatRoomId") Long chatRoomId, @PathParam("userEmail") String userEmail)
            throws IOException {

        logger.info("Chat WebSocket opened for user: {} in chatRoom: {}", userEmail, chatRoomId);

        // Add session to chatRoom
        chatRoomSessions.computeIfAbsent(chatRoomId, k -> new ConcurrentHashMap<>()).put(userEmail, session);

        // Add chatRoom to user's list
        userChatRooms.computeIfAbsent(userEmail, k -> ConcurrentHashMap.newKeySet()).add(chatRoomId);

        try {
            session.getBasicRemote().sendText(
                    "{\"type\":\"connection\",\"message\":\"Connected to chat room " + chatRoomId + "\",\"chatRoomId\":" + chatRoomId + "}"
            );
        } catch (IOException e) {
            logger.error("Error sending connection confirmation to {}: {}", userEmail, e.getMessage());
        }

        // Notify other users in the room that this user joined
        String joinMessage = String.format(
                "{\"type\":\"user_joined\",\"userEmail\":\"%s\",\"chatRoomId\":%d}",
                userEmail,
                chatRoomId
        );
        broadcastToChatRoom(chatRoomId, joinMessage, userEmail);
    }

    @OnMessage
    public void onMessage(String message, Session session, @PathParam("chatRoomId") Long chatRoomId, @PathParam("userEmail") String userEmail)
            throws IOException {

        logger.info("Chat message from {} in room {}: {}", userEmail, chatRoomId, message);

        // Handle different message types
        if (message.startsWith("{")) {
            // JSON formatted message
            try {
                // Parse the message to extract content and type
                String content = extractJsonField(message, "content");
                String type = extractJsonField(message, "type");

                if ("typing".equals(type)) {
                    // Broadcast typing indicator
                    String typingMessage = String.format(
                            "{\"type\":\"typing\",\"userEmail\":\"%s\",\"chatRoomId\":%d}",
                            userEmail,
                            chatRoomId
                    );
                    broadcastToChatRoom(chatRoomId, typingMessage, userEmail);
                } else if ("message".equals(type)) {
                    // Don't broadcast here - let the REST API handle message persistence and broadcasting
                    // This prevents duplicate messages when frontend calls both WebSocket and REST API
                    logger.info("Message received via WebSocket - waiting for REST API to persist and broadcast");
                }
            } catch (Exception e) {
                logger.error("Error processing JSON message: {}", e.getMessage());
            }
        } else {
            // Don't broadcast here - let the REST API handle message persistence and broadcasting
            // This prevents duplicate messages when frontend calls both WebSocket and REST API
            logger.info("Plain text message received via WebSocket - waiting for REST API to persist and broadcast");
        }
    }

    @OnClose
    public void onClose(Session session, @PathParam("chatRoomId") Long chatRoomId, @PathParam("userEmail") String userEmail)
            throws IOException {

        logger.info("Chat WebSocket closed for user: {} in chatRoom: {}", userEmail, chatRoomId);

        // Remove session from chatRoom
        Map<String, Session> roomSessions = chatRoomSessions.get(chatRoomId);
        if (roomSessions != null) {
            roomSessions.remove(userEmail);
            if (roomSessions.isEmpty()) {
                chatRoomSessions.remove(chatRoomId);
            }
        }

        // Remove chatRoom from user's list
        Set<Long> userRooms = userChatRooms.get(userEmail);
        if (userRooms != null) {
            userRooms.remove(chatRoomId);
            if (userRooms.isEmpty()) {
                userChatRooms.remove(userEmail);
            }
        }

        // Notify other users that this user left
        String leaveMessage = String.format(
                "{\"type\":\"user_left\",\"userEmail\":\"%s\",\"chatRoomId\":%d}",
                userEmail,
                chatRoomId
        );
        broadcastToChatRoom(chatRoomId, leaveMessage, null);
    }

    @OnError
    public void onError(Session session, Throwable throwable, @PathParam("chatRoomId") Long chatRoomId, @PathParam("userEmail") String userEmail) {
        logger.error("Chat WebSocket error for user {} in room {}: {}", userEmail, chatRoomId, throwable.getMessage());

        // Clean up
        Map<String, Session> roomSessions = chatRoomSessions.get(chatRoomId);
        if (roomSessions != null) {
            roomSessions.remove(userEmail);
        }
    }

    /**
     * Send message to a specific chat room
     */
    public static void sendMessageToChatRoom(Long chatRoomId, String message) {
        Map<String, Session> roomSessions = chatRoomSessions.get(chatRoomId);
        if (roomSessions != null) {
            roomSessions.forEach((userEmail, session) -> {
                try {
                    if (session.isOpen()) {
                        session.getBasicRemote().sendText(message);
                    }
                } catch (IOException e) {
                    logger.error("Error sending message to {} in room {}: {}", userEmail, chatRoomId, e.getMessage());
                }
            });
        }
    }

    /**
     * Send message to a specific user in a chat room
     */
    public static void sendMessageToUser(Long chatRoomId, String userEmail, String message) {
        Map<String, Session> roomSessions = chatRoomSessions.get(chatRoomId);
        if (roomSessions != null) {
            Session session = roomSessions.get(userEmail);
            if (session != null && session.isOpen()) {
                try {
                    session.getBasicRemote().sendText(message);
                    logger.info("Message sent to user: {} in room: {}", userEmail, chatRoomId);
                } catch (IOException e) {
                    logger.error("Error sending message to {}: {}", userEmail, e.getMessage());
                }
            }
        }
    }

    /**
     * Broadcast message to all users in a chat room except the sender
     */
    public static void broadcastToChatRoom(Long chatRoomId, String message, String excludeUserEmail) {
        Map<String, Session> roomSessions = chatRoomSessions.get(chatRoomId);
        if (roomSessions != null) {
            roomSessions.forEach((userEmail, session) -> {
                if (excludeUserEmail == null || !userEmail.equals(excludeUserEmail)) {
                    try {
                        if (session.isOpen()) {
                            session.getBasicRemote().sendText(message);
                        }
                    } catch (IOException e) {
                        logger.error("Error broadcasting to {} in room {}: {}", userEmail, chatRoomId, e.getMessage());
                    }
                }
            });
        }
    }

    /**
     * Check if a user is in a chat room
     */
    public static boolean isUserInChatRoom(Long chatRoomId, String userEmail) {
        Map<String, Session> roomSessions = chatRoomSessions.get(chatRoomId);
        return roomSessions != null && roomSessions.containsKey(userEmail);
    }

    /**
     * Get number of active users in a chat room
     */
    public static int getActiveUsersCountInChatRoom(Long chatRoomId) {
        Map<String, Session> roomSessions = chatRoomSessions.get(chatRoomId);
        return roomSessions != null ? roomSessions.size() : 0;
    }

    /**
     * Helper method to extract JSON field value
     */
    private String extractJsonField(String json, String fieldName) {
        String pattern = "\"" + fieldName + "\":\"([^\"]+)\"";
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(pattern).matcher(json);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return "";
    }
}
