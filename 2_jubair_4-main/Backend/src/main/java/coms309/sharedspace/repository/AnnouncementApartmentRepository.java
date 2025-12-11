package coms309.sharedspace.repository;

import coms309.sharedspace.model.Announcement;
import coms309.sharedspace.model.Apartment;
import coms309.sharedspace.model.AnnouncementApartment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AnnouncementApartmentRepository extends JpaRepository<AnnouncementApartment, Long> {
    List<AnnouncementApartment> findByAnnouncement(Announcement announcement);
    List<AnnouncementApartment> findByApartment(Apartment apartment);
    Optional<AnnouncementApartment> findByAnnouncementAndApartment(Announcement announcement, Apartment apartment);
}

