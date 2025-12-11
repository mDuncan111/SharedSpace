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
@ServerEndpoint("/ra-chat/{apartmentId}/{userEmail}")
public class RAWebSocketServer {

    private static final Logger logger = LoggerFactory.getLogger(RAWebSocketServer.class);

    // Store sessions: key = apartmentId, value = map of userEmail -> Session
    private static Map<Long, Map<String, Session>> apartmentSessions = new ConcurrentHashMap<>();

    // Store user to apartment mapping: key = userEmail, value = apartmentId
    private static Map<String, Long> userApartments = new ConcurrentHashMap<>();

    @OnOpen
    public void onOpen(Session session, @PathParam("apartmentId") Long apartmentId, @PathParam("userEmail") String userEmail)
            throws IOException {
        logger.info("RA WebSocket opened for user: {} in apartment: {}", userEmail, apartmentId);

        // Add session to apartment
        apartmentSessions.computeIfAbsent(apartmentId, k -> new ConcurrentHashMap<>()).put(userEmail, session);

        // Add apartment to user mapping
        userApartments.put(userEmail, apartmentId);

        try {
            session.getBasicRemote().sendText(
                    String.format(
                            "{\"type\":\"connection\",\"message\":\"Connected to RA chat for apartment %d\",\"apartmentId\":%d}",
                            apartmentId,
                            apartmentId
                    )
            );
        } catch (IOException e) {
            logger.error("Error sending connection confirmation to {}: {}", userEmail, e.getMessage());
        }

        // Notify RA and residents that user connected
        String joinMessage = String.format(
                "{\"type\":\"user_joined\",\"userEmail\":\"%s\",\"apartmentId\":%d}",
                userEmail,
                apartmentId
        );
        broadcastToApartment(apartmentId, joinMessage, userEmail);
    }

    @OnMessage
    public void onMessage(String message, Session session, @PathParam("apartmentId") Long apartmentId, @PathParam("userEmail") String userEmail)
            throws IOException {
        logger.info("RA chat message from {} in apartment {}: {}", userEmail, apartmentId, message);

        // Handle different message types
        if (message.startsWith("{")) {
            try {
                String content = extractJsonField(message, "content");
                String type = extractJsonField(message, "type");

                if ("typing".equals(type)) {
                    // Broadcast typing indicator
                    String typingMessage = String.format(
                            "{\"type\":\"typing\",\"userEmail\":\"%s\",\"apartmentId\":%d}",
                            userEmail,
                            apartmentId
                    );
                    broadcastToApartment(apartmentId, typingMessage, userEmail);
                } else if ("message".equals(type)) {
                    // Broadcast actual message to all users in apartment
                    String broadcastMessage = String.format(
                            "{\"type\":\"message\",\"userEmail\":\"%s\",\"content\":\"%s\",\"apartmentId\":%d,\"timestamp\":\"%s\"}",
                            userEmail,
                            content.replace("\"", "\\\""),
                            apartmentId,
                            java.time.LocalDateTime.now().toString()
                    );
                    broadcastToApartment(apartmentId, broadcastMessage, null);
                }
            } catch (Exception e) {
                logger.error("Error processing JSON message: {}", e.getMessage());
            }
        } else {
            // Plain text message
            String broadcastMessage = String.format(
                    "{\"type\":\"message\",\"userEmail\":\"%s\",\"content\":\"%s\",\"apartmentId\":%d,\"timestamp\":\"%s\"}",
                    userEmail,
                    message.replace("\"", "\\\""),
                    apartmentId,
                    java.time.LocalDateTime.now().toString()
            );
            broadcastToApartment(apartmentId, broadcastMessage, null);
        }
    }

    @OnClose
    public void onClose(Session session, @PathParam("apartmentId") Long apartmentId, @PathParam("userEmail") String userEmail)
            throws IOException {
        logger.info("RA WebSocket closed for user: {} in apartment: {}", userEmail, apartmentId);

        // Remove session from apartment
        Map<String, Session> apartmentSession = apartmentSessions.get(apartmentId);
        if (apartmentSession != null) {
            apartmentSession.remove(userEmail);
            if (apartmentSession.isEmpty()) {
                apartmentSessions.remove(apartmentId);
            }
        }

        // Remove apartment from user mapping
        userApartments.remove(userEmail);

        // Notify others that user left
        String leaveMessage = String.format(
                "{\"type\":\"user_left\",\"userEmail\":\"%s\",\"apartmentId\":%d}",
                userEmail,
                apartmentId
        );
        broadcastToApartment(apartmentId, leaveMessage, null);
    }

    @OnError
    public void onError(Session session, Throwable throwable, @PathParam("apartmentId") Long apartmentId, @PathParam("userEmail") String userEmail) {
        logger.error("RA WebSocket error for user {} in apartment {}: {}", userEmail, apartmentId, throwable.getMessage());

        Map<String, Session> apartmentSession = apartmentSessions.get(apartmentId);
        if (apartmentSession != null) {
            apartmentSession.remove(userEmail);
        }
    }

    /**
     * Send message to all users in an apartment
     */
    public static void sendMessageToApartment(Long apartmentId, String message) {
        Map<String, Session> sessions = apartmentSessions.get(apartmentId);
        if (sessions != null) {
            sessions.forEach((userEmail, session) -> {
                try {
                    if (session.isOpen()) {
                        session.getBasicRemote().sendText(message);
                    }
                } catch (IOException e) {
                    logger.error("Error sending message to {} in apartment {}: {}", userEmail, apartmentId, e.getMessage());
                }
            });
        }
    }

    /**
     * Send message to specific user in apartment
     */
    public static void sendMessageToUser(Long apartmentId, String userEmail, String message) {
        Map<String, Session> sessions = apartmentSessions.get(apartmentId);
        if (sessions != null) {
            Session session = sessions.get(userEmail);
            if (session != null && session.isOpen()) {
                try {
                    session.getBasicRemote().sendText(message);
                    logger.info("Message sent to user: {} in apartment: {}", userEmail, apartmentId);
                } catch (IOException e) {
                    logger.error("Error sending message to {}: {}", userEmail, e.getMessage());
                }
            }
        }
    }

    /**
     * Broadcast message to apartment excluding sender
     */
    public static void broadcastToApartment(Long apartmentId, String message, String excludeUserEmail) {
        Map<String, Session> sessions = apartmentSessions.get(apartmentId);
        if (sessions != null) {
            sessions.forEach((userEmail, session) -> {
                if (excludeUserEmail == null || !userEmail.equals(excludeUserEmail)) {
                    try {
                        if (session.isOpen()) {
                            session.getBasicRemote().sendText(message);
                        }
                    } catch (IOException e) {
                        logger.error("Error broadcasting to {} in apartment {}: {}", userEmail, apartmentId, e.getMessage());
                    }
                }
            });
        }
    }

    /**
     * Check if user is connected to apartment
     */
    public static boolean isUserConnected(Long apartmentId, String userEmail) {
        Map<String, Session> sessions = apartmentSessions.get(apartmentId);
        return sessions != null && sessions.containsKey(userEmail);
    }

    /**
     * Get active users count in apartment
     */
    public static int getActiveUsersCountInApartment(Long apartmentId) {
        Map<String, Session> sessions = apartmentSessions.get(apartmentId);
        return sessions != null ? sessions.size() : 0;
    }

    /**
     * Helper to extract JSON field value
     */
    private String extractJsonField(String json, String fieldName) {
        String pattern = "\"" + fieldName + "\":\"([^\"]*)\"";
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(pattern).matcher(json);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return "";
    }
}
