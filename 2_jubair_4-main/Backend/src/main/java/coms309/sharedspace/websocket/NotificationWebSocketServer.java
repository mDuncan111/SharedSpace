package coms309.sharedspace.websocket;

import jakarta.websocket.*;
import jakarta.websocket.server.PathParam;
import jakarta.websocket.server.ServerEndpoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@ServerEndpoint("/notifications/{userEmail}")
public class NotificationWebSocketServer {

    private static final Logger logger = LoggerFactory.getLogger(NotificationWebSocketServer.class);

    // Store all sessions with userEmail as key
    private static Map<String, Session> sessions = new ConcurrentHashMap<>();

    @OnOpen
    public void onOpen(Session session, @PathParam("userEmail") String userEmail) {
        sessions.put(userEmail, session);
        logger.info("Notification WebSocket opened for user: {}", userEmail);

        try {
            session.getBasicRemote().sendText("{\"type\":\"connection\",\"message\":\"Connected to notifications\"}");
        } catch (IOException e) {
            logger.error("Error sending connection confirmation to {}: {}", userEmail, e.getMessage());
        }
    }

    @OnMessage
    public void onMessage(String message, Session session, @PathParam("userEmail") String userEmail) {
        logger.info("Notification WebSocket message from {}: {}", userEmail, message);
        // Handle incoming messages if needed
    }

    @OnClose
    public void onClose(Session session, @PathParam("userEmail") String userEmail) {
        sessions.remove(userEmail);
        logger.info("Notification WebSocket closed for user: {}", userEmail);
    }

    @OnError
    public void onError(Session session, Throwable throwable, @PathParam("userEmail") String userEmail) {
        logger.error("Notification WebSocket error for user {}: {}", userEmail, throwable.getMessage());
        sessions.remove(userEmail);
    }

    /**
     * Send a notification to a specific user
     */
    public static void sendNotificationToUser(String userEmail, String message) {
        Session session = sessions.get(userEmail);
        if (session != null && session.isOpen()) {
            try {
                session.getBasicRemote().sendText(message);
                logger.info("Notification sent to user: {}", userEmail);
            } catch (IOException e) {
                logger.error("Error sending notification to {}: {}", userEmail, e.getMessage());
                sessions.remove(userEmail);
            }
        } else {
            logger.warn("No active WebSocket session for user: {}", userEmail);
        }
    }

    /**
     * Check if a user is connected
     */
    public static boolean isUserConnected(String userEmail) {
        Session session = sessions.get(userEmail);
        return session != null && session.isOpen();
    }

    /**
     * Broadcast a notification to all connected users
     */
    public static void broadcastNotification(String message) {
        sessions.forEach((userEmail, session) -> {
            if (session.isOpen()) {
                try {
                    session.getBasicRemote().sendText(message);
                } catch (IOException e) {
                    logger.error("Error broadcasting to {}: {}", userEmail, e.getMessage());
                }
            }
        });
    }
}

