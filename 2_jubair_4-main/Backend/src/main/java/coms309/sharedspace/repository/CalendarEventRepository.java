package coms309.sharedspace.repository;

import coms309.sharedspace.model.CalendarEvent;
import coms309.sharedspace.model.Apartment;
import coms309.sharedspace.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface CalendarEventRepository extends JpaRepository<CalendarEvent, Long> {

    // Find calendar events by apartment
    List<CalendarEvent> findByApartment(Apartment apartment);

    // Find calendar events by apartment, ordered by event date
    List<CalendarEvent> findByApartmentOrderByEventDateTimeAsc(Apartment apartment);

    // Find calendar events created by a specific user
    List<CalendarEvent> findByCreatedBy(User user);

    // Find calendar events by apartment ID
    List<CalendarEvent> findByApartmentId(Long apartmentId);

    // Find calendar events by apartment and creator
    List<CalendarEvent> findByApartmentAndCreatedBy(Apartment apartment, User createdBy);
}

