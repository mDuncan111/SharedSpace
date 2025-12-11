package com.example.demo;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class MessageController {

    @Autowired
    private MessageService messageService;

    @GetMapping("/messages/{chatRoom}")
    public List<Message> getMessages(@PathVariable String chatRoom) {
        return messageService.getMessagesForChatRoom(chatRoom);
    }
}
