package coms309.sharedspace.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import coms309.sharedspace.model.ChatRoom;
import coms309.sharedspace.model.Message;
import coms309.sharedspace.model.User;
import coms309.sharedspace.repository.ChatRoomRepository;
import coms309.sharedspace.repository.MessageRepository;
import coms309.sharedspace.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;

@Component
public class RAOnDutyChatWebSocketServer extends TextWebSocketHandler {

    @Autowired
    private ChatRoomRepository chatRoomRepository;

    @Autowired
    private MessageRepository messageRepository;

    @Autowired
    private UserRepository userRepository;

    // Maps to track connected RA sessions
    private static final Map<String, WebSocketSession> raOnDutySessions = Collections.synchronizedMap(new HashMap<>());
    private static final Map<String, Long> sessionToUserIdMap = Collections.synchronizedMap(new HashMap<>());
    private static final Map<String, Long> sessionToChatRoomIdMap = Collections.synchronizedMap(new HashMap<>());

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String sessionId = session.getId();
        String query = session.getUri().getQuery();

        // Extract userId and chatRoomId from query parameters
        Long userId = null;
        Long chatRoomId = null;

        if (query != null) {
            String[] params = query.split("&");
            for (String param : params) {
                String[] keyValue = param.split("=");
                if (keyValue.length == 2) {
                    if ("userId".equals(keyValue[0])) {
                        userId = Long.parseLong(keyValue[1]);
                    } else if ("chatRoomId".equals(keyValue[0])) {
                        chatRoomId = Long.parseLong(keyValue[1]);
                    }
                }
            }
        }

        if (userId == null || chatRoomId == null) {
            session.close();
            return;
        }

        // Verify user is authorized
        Optional<User> userOptional = userRepository.findById(userId);
        if (userOptional.isEmpty()) {
            session.close();
            return;
        }

        // Verify chat room exists and is for RA On-Duty
        Optional<ChatRoom> chatRoomOptional = chatRoomRepository.findById(chatRoomId);
        if (chatRoomOptional.isEmpty() || !chatRoomOptional.get().isRAChat()) {
            session.close();
            return;
        }

        // Register session
        raOnDutySessions.put(sessionId, session);
        sessionToUserIdMap.put(sessionId, userId);
        sessionToChatRoomIdMap.put(sessionId, chatRoomId);

        // Send notification to all connected RAs
        broadcastToRAs("RA_JOINED", userId, "RA " + userOptional.get().getName() + " joined the on-duty chat");
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String sessionId = session.getId();
        Long userId = sessionToUserIdMap.get(sessionId);
        Long chatRoomId = sessionToChatRoomIdMap.get(sessionId);

        if (userId == null || chatRoomId == null) {
            session.close();
            return;
        }

        try {
            Map<String, Object> payload = objectMapper.readValue(message.getPayload(), Map.class);
            String messageType = (String) payload.get("type");

            if ("CHAT_MESSAGE".equals(messageType)) {
                handleChatMessage(session, userId, chatRoomId, payload);
            } else if ("TYPING".equals(messageType)) {
                handleTypingIndicator(userId, chatRoomId, payload);
            }
        } catch (Exception e) {
            System.err.println("Error handling RA on-duty chat message: " + e.getMessage());
        }
    }

    private void handleChatMessage(WebSocketSession session, Long userId, Long chatRoomId, Map<String, Object> payload) throws IOException {
        Optional<User> userOptional = userRepository.findById(userId);
        Optional<ChatRoom> chatRoomOptional = chatRoomRepository.findById(chatRoomId);

        if (userOptional.isEmpty() || chatRoomOptional.isEmpty()) {
            return;
        }

        User user = userOptional.get();
        ChatRoom chatRoom = chatRoomOptional.get();
        String messageContent = (String) payload.get("content");

        if (messageContent == null || messageContent.trim().isEmpty()) {
            return;
        }

        // Create and save message
        Message msg = new Message();
        msg.setContent(messageContent);
        msg.setSender(user);
        msg.setChatRoom(chatRoom);
        msg.setTimestamp(LocalDateTime.now());
        messageRepository.save(msg);

        // Prepare response
        Map<String, Object> response = new HashMap<>();
        response.put("type", "CHAT_MESSAGE");
        response.put("sender", user.getName());
        response.put("senderId", user.getId());
        response.put("content", messageContent);
        response.put("timestamp", msg.getTimestamp().toString());

        // Broadcast to all connected RAs
        String jsonMessage = objectMapper.writeValueAsString(response);
        broadcastToAllRAs(jsonMessage);
    }

    private void handleTypingIndicator(Long userId, Long chatRoomId, Map<String, Object> payload) throws IOException {
        Optional<User> userOptional = userRepository.findById(userId);
        if (userOptional.isEmpty()) {
            return;
        }

        User user = userOptional.get();
        Map<String, Object> response = new HashMap<>();
        response.put("type", "TYPING");
        response.put("userId", userId);
        response.put("userName", user.getName());

        String jsonMessage = objectMapper.writeValueAsString(response);
        broadcastToAllRAs(jsonMessage);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        String sessionId = session.getId();
        Long userId = sessionToUserIdMap.remove(sessionId);

        raOnDutySessions.remove(sessionId);
        sessionToChatRoomIdMap.remove(sessionId);

        if (userId != null) {
            Optional<User> userOptional = userRepository.findById(userId);
            if (userOptional.isPresent()) {
                broadcastToRAs("RA_LEFT", userId, "RA " + userOptional.get().getName() + " left the on-duty chat");
            }
        }
    }

    private void broadcastToAllRAs(String message) {
        for (WebSocketSession session : raOnDutySessions.values()) {
            if (session.isOpen()) {
                try {
                    session.sendMessage(new TextMessage(message));
                } catch (IOException e) {
                    System.err.println("Error broadcasting to RA session: " + e.getMessage());
                }
            }
        }
    }

    private void broadcastToRAs(String eventType, Long userId, String message) throws IOException {
        Map<String, Object> response = new HashMap<>();
        response.put("type", eventType);
        response.put("userId", userId);
        response.put("message", message);
        response.put("timestamp", LocalDateTime.now().toString());

        String jsonMessage = objectMapper.writeValueAsString(response);
        broadcastToAllRAs(jsonMessage);
    }

    public static int getConnectedRACount() {
        return raOnDutySessions.size();
    }

    public static List<Long> getConnectedRAIds() {
        List<Long> raIds = new ArrayList<>();
        synchronized (sessionToUserIdMap) {
            raIds.addAll(sessionToUserIdMap.values());
        }
        return raIds;
    }
}