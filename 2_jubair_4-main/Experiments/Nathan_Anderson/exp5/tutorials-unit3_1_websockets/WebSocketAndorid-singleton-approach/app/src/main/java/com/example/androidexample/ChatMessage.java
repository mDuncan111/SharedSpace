package com.example.androidexample;

/**
 * Model class representing a single chat message with sender information.
 */
public class ChatMessage {

    public static final int TYPE_RECEIVED = 0;
    public static final int TYPE_SENT = 1;

    private String senderName;
    private String messageText;
    private int messageType;
    private MessageReaction reactions;

    public ChatMessage(String senderName, String messageText, int messageType) {
        this.senderName = senderName;
        this.messageText = messageText;
        this.messageType = messageType;
        this.reactions = new MessageReaction();
    }

    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public String getMessageText() {
        return messageText;
    }

    public void setMessageText(String messageText) {
        this.messageText = messageText;
    }

    public int getMessageType() {
        return messageType;
    }

    public void setMessageType(int messageType) {
        this.messageType = messageType;
    }

    public MessageReaction getReactions() {
        return reactions;
    }

    public void setReactions(MessageReaction reactions) {
        this.reactions = reactions;
    }
}
