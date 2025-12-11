package coms309.sharedspace.dto;

import java.time.LocalDateTime;
import java.util.Set;

public class ChatRoomDTO {

    private Long id;
    private String chatRoomName;
    private LocalDateTime createdDate;
    private Set<Long> participantIds;
    private int messageCount;
    private boolean isRAChat;
    private String roomNumber;

    public ChatRoomDTO() {
    }

    public ChatRoomDTO(Long id, String chatRoomName, LocalDateTime createdDate, Set<Long> participantIds) {
        this.id = id;
        this.chatRoomName = chatRoomName;
        this.createdDate = createdDate;
        this.participantIds = participantIds;
        this.isRAChat = false;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getChatRoomName() {
        return chatRoomName;
    }

    public void setChatRoomName(String chatRoomName) {
        this.chatRoomName = chatRoomName;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }

    public Set<Long> getParticipantIds() {
        return participantIds;
    }

    public void setParticipantIds(Set<Long> participantIds) {
        this.participantIds = participantIds;
    }

    public int getMessageCount() {
        return messageCount;
    }

    public void setMessageCount(int messageCount) {
        this.messageCount = messageCount;
    }

    public boolean isRAChat() {
        return isRAChat;
    }

    public void setRAChat(boolean raChat) {
        isRAChat = raChat;
    }

    public String getRoomNumber() {
        return roomNumber;
    }

    public void setRoomNumber(String roomNumber) {
        this.roomNumber = roomNumber;
    }
}
