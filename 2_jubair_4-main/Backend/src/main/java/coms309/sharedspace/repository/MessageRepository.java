package coms309.sharedspace.repository;

import coms309.sharedspace.model.ChatRoom;
import coms309.sharedspace.model.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {

    @Query("SELECT m FROM Message m WHERE m.chatRoom.id = :chatRoomId ORDER BY m.timestamp ASC")
    List<Message> findByChatRoomIdOrderByTimestamp(@Param("chatRoomId") Long chatRoomId);

    @Query("SELECT m FROM Message m WHERE m.chatRoom.id = :chatRoomId AND m.isRead = false ORDER BY m.timestamp ASC")
    List<Message> findUnreadMessagesByChatRoomId(@Param("chatRoomId") Long chatRoomId);

    List<Message> findByChatRoomOrderByTimestampAsc(ChatRoom chatRoom);
}