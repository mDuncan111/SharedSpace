package coms309.sharedspace.repository;

import coms309.sharedspace.model.Announcement;
import coms309.sharedspace.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {
    List<Announcement> findByCreatedByOrderByPinnedDescCreatedDateDesc(User createdBy);
}

