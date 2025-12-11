package com.example.androidexample;

import java.io.Serializable;

/**
 * Message model class for chat messages
 */
public class Message implements Serializable {
    private String id;
    private String content;
    private String senderName;
    private String senderId;
    private String timestamp;
    private boolean isSentByMe;
    private Long userId; // Backend user ID
    private Long chatRoomId; // Chat room ID
    private boolean delivered; // Message was delivered
    private boolean read; // Message was read

    /**
     * Default constructor for creating an empty Message.
     */
    public Message() {
    }

    /**
     * Constructs a Message with all essential fields.
     *
     * @param id the message ID
     * @param content the message content/text
     * @param senderName the name of the message sender
     * @param senderId the ID/email of the message sender
     * @param timestamp the time the message was sent
     * @param isSentByMe true if the current user sent this message, false otherwise
     */
    public Message(String id, String content, String senderName, String senderId, String timestamp, boolean isSentByMe) {
        this.id = id;
        this.content = content;
        this.senderName = senderName;
        this.senderId = senderId;
        this.timestamp = timestamp;
        this.isSentByMe = isSentByMe;
        this.delivered = false;
        this.read = false;
    }

    // Getters and Setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public String getSenderId() {
        return senderId;
    }

    public void setSenderId(String senderId) {
        this.senderId = senderId;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    public boolean isSentByMe() {
        return isSentByMe;
    }

    public void setSentByMe(boolean sentByMe) {
        isSentByMe = sentByMe;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getChatRoomId() {
        return chatRoomId;
    }

    public void setChatRoomId(Long chatRoomId) {
        this.chatRoomId = chatRoomId;
    }

    public boolean isDelivered() {
        return delivered;
    }

    public void setDelivered(boolean delivered) {
        this.delivered = delivered;
    }

    public boolean isRead() {
        return read;
    }

    public void setRead(boolean read) {
        this.read = read;
    }
}

