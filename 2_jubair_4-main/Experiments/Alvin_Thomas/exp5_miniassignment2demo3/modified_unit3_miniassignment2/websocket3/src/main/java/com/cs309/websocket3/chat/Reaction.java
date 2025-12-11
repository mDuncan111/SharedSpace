package com.cs309.websocket3.chat;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "reactions")
@Data
public class Reaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column
    private Long messageId;

    @Column
    private String userName;

    @Column
    private String reactionType; // e.g., "👍", "❤️"

    public Reaction() {}

    public Reaction(Long messageId, String userName, String reactionType) {
        this.messageId = messageId;
        this.userName = userName;
        this.reactionType = reactionType;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getMessageId() {
        return messageId;
    }

    public void setMessageId(Long messageId) {
        this.messageId = messageId;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getReactionType() {
        return reactionType;
    }

    public void setReactionType(String reactionType) {
        this.reactionType = reactionType;
    }
}
