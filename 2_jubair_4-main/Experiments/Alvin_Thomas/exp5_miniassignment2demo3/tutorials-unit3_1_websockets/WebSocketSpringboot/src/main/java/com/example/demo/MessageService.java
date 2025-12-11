package com.example.demo;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MessageService {

    @Autowired
    private MessageRepository messageRepository;

    public void saveMessage(String sender, String content, String recipient, String chatRoom) {
        Message message = new Message(sender, content, recipient, chatRoom);
        messageRepository.save(message);
    }

    public List<Message> getMessagesForChatRoom(String chatRoom) {
        return messageRepository.findByChatRoomOrderByTimestampAsc(chatRoom);
    }
}
