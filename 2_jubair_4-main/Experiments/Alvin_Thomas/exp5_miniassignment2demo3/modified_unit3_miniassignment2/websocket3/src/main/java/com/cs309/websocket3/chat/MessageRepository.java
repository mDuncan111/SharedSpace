package com.cs309.websocket3.chat;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Date;
import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long>{

    List<Message> findByContentContaining(String keyword);

    List<Message> findByUserName(String userName);

    List<Message> findBySentBetween(Date startDate, Date endDate);

}
