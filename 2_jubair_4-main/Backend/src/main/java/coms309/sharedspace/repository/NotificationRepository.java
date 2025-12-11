package coms309.sharedspace.repository;

import coms309.sharedspace.model.Notification;
import coms309.sharedspace.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByRecipientOrderByCreatedDateDesc(User recipient);
    List<Notification> findByRecipientAndIsReadOrderByCreatedDateDesc(User recipient, boolean isRead);
}
