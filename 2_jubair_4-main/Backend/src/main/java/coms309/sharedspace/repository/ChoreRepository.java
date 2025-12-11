package coms309.sharedspace.repository;

import coms309.sharedspace.model.Chore;
import coms309.sharedspace.model.User;
import coms309.sharedspace.model.Apartment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ChoreRepository extends JpaRepository<Chore, Long> {

    // Find chores by apartment
    List<Chore> findByApartment(Apartment apartment);

    // Find chores by status
    List<Chore> findByStatus(String status);

    // Find completed chores
    List<Chore> findByStatusOrderByCompletedDateDesc(String status);

    // Find pending chores ordered by due date
    List<Chore> findByStatusOrderByDueDateAsc(String status);

    // Find chores added by a specific user
    List<Chore> findByAddedBy(User user);

    // Find chores by apartment and status
    List<Chore> findByApartmentAndStatus(Apartment apartment, String status);

    // Find completed chores by apartment
    List<Chore> findByApartmentAndStatusOrderByCompletedDateDesc(Apartment apartment, String status);

    // Find pending chores by apartment ordered by due date
    List<Chore> findByApartmentAndStatusOrderByDueDateAsc(Apartment apartment, String status);
}
