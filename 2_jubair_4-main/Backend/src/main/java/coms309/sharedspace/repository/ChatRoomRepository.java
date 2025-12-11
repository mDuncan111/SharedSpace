package coms309.sharedspace.repository;

import coms309.sharedspace.model.ChatRoom;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChatRoomRepository extends JpaRepository<ChatRoom, Long> {

    @Query("SELECT c FROM ChatRoom c JOIN c.participants p WHERE p.id = :userId ORDER BY c.createdDate DESC")
    List<ChatRoom> findByParticipantId(@Param("userId") Long userId);

    @Query("SELECT c FROM ChatRoom c WHERE c.chatRoomName = :chatRoomName")
    ChatRoom findByChatRoomName(@Param("chatRoomName") String chatRoomName);

    List<ChatRoom> findByRoomNumber(String roomNumber);
    List<ChatRoom> findByIsRAChatTrue();


    @Query("SELECT c FROM ChatRoom c WHERE c.isRAChat = true ORDER BY c.createdDate DESC")
    List<ChatRoom> findAllRAChatRooms();
}
