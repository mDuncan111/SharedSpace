package coms309.sharedspace.service;

import coms309.sharedspace.model.ChatRoom;
import coms309.sharedspace.model.Message;
import coms309.sharedspace.model.User;
import coms309.sharedspace.repository.ChatRoomRepository;
import coms309.sharedspace.repository.MessageRepository;
import coms309.sharedspace.repository.UserRepository;
import coms309.sharedspace.websocket.ChatWebSocketServer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
public class ChatService {
    @Autowired
    private ChatRoomRepository chatRoomRepository;

    @Autowired
    private MessageRepository messageRepository;

    @Autowired
    private UserRepository userRepository;

    /**
     * Create a new chat room with user emails
     */
    public ChatRoom createChatRoom(String chatRoomName, Set<String> userEmails) {
        ChatRoom chatRoom = new ChatRoom(chatRoomName);
        for (String email : userEmails) {
            User user = userRepository.findByEmail(email).orElse(null);
            if (user != null) {
                chatRoom.addParticipant(user);
            }
        }
        return chatRoomRepository.save(chatRoom);
    }

    /**
     * Create a new chat room with list of user emails
     */
    public ChatRoom createChatRoom(String chatRoomName, java.util.List<String> userEmails) {
        return createChatRoom(chatRoomName, new java.util.HashSet<>(userEmails));
    }

    /**
     * Get all chat rooms
     */
    public java.util.List<ChatRoom> getAllChatRooms() {
        return chatRoomRepository.findAll();
    }

    /**
     * Get all chat rooms for a user by email
     */
    public List<ChatRoom> getChatRoomsForUser(String userEmail) {
        User user = userRepository.findByEmail(userEmail).orElse(null);
        if (user == null) {
            return java.util.Collections.emptyList();
        }
        return chatRoomRepository.findByParticipantId(user.getId());
    }

    /**
     * Get chat room by ID
     */
    public ChatRoom getChatRoomById(Long chatRoomId) {
        return chatRoomRepository.findById(chatRoomId).orElse(null);
    }

    /**
     * Delete a chat room
     */
    public void deleteChatRoom(Long chatRoomId) {
        chatRoomRepository.deleteById(chatRoomId);
    }

    /**
     * Add a message to chat room and send via WebSocket
     */
    public Message addMessageToChatRoom(Long chatRoomId, String userEmail, String content) {
        ChatRoom chatRoom = chatRoomRepository.findById(chatRoomId).orElse(null);
        User sender = userRepository.findByEmail(userEmail).orElse(null);

        if (chatRoom == null || sender == null) {
            return null;
        }

        Message message = new Message(content, sender, chatRoom);
        message.setDelivered(true);
        Message savedMessage = messageRepository.save(message);

        // Send message to all participants via WebSocket
        // This is the single source of truth for message broadcasting
        String jsonMessage = String.format(
                "{\"type\":\"message\",\"id\":%d,\"chatRoomId\":%d,\"sender\":\"%s\",\"senderEmail\":\"%s\",\"content\":\"%s\",\"timestamp\":\"%s\",\"isDelivered\":true}",
                savedMessage.getId(),
                chatRoomId,
                sender.getName(),
                userEmail,
                content.replace("\"", "\\\""),
                savedMessage.getTimestamp().toString()
        );

        ChatWebSocketServer.sendMessageToChatRoom(chatRoomId, jsonMessage);
        return savedMessage;
    }

    /**
     * Get message history for a chat room
     */
    public List<Message> getMessageHistoryForChatRoom(Long chatRoomId) {
        return messageRepository.findByChatRoomIdOrderByTimestamp(chatRoomId);
    }

    /**
     * Mark message as read
     */
    public void markMessageAsRead(Long messageId) {
        Message message = messageRepository.findById(messageId).orElse(null);
        if (message != null) {
            message.setRead(true);
            messageRepository.save(message);
        }
    }

    /**
     * Remove user from chat room by email
     */
    public void removeUserFromChatRoom(Long chatRoomId, String userEmail) {
        ChatRoom chatRoom = chatRoomRepository.findById(chatRoomId).orElse(null);
        User user = userRepository.findByEmail(userEmail).orElse(null);

        if (chatRoom != null && user != null) {
            chatRoom.removeParticipant(user);
            chatRoomRepository.save(chatRoom);

            // Notify other participants
            String notification = String.format(
                    "{\"type\":\"user_left\",\"chatRoomId\":%d,\"userEmail\":\"%s\",\"userName\":\"%s\"}",
                    chatRoomId,
                    userEmail,
                    user.getName()
            );
            ChatWebSocketServer.sendMessageToChatRoom(chatRoomId, notification);
        }
    }

    /**
     * Add user to existing chat room by email
     */
    public void addUserToChatRoom(Long chatRoomId, String userEmail) {
        ChatRoom chatRoom = chatRoomRepository.findById(chatRoomId).orElse(null);
        User user = userRepository.findByEmail(userEmail).orElse(null);

        if (chatRoom != null && user != null) {
            chatRoom.addParticipant(user);
            chatRoomRepository.save(chatRoom);

            // Notify other participants
            String notification = String.format(
                    "{\"type\":\"user_joined\",\"chatRoomId\":%d,\"userEmail\":\"%s\",\"userName\":\"%s\"}",
                    chatRoomId,
                    userEmail,
                    user.getName()
            );
            ChatWebSocketServer.sendMessageToChatRoom(chatRoomId, notification);
        }
    }
}
