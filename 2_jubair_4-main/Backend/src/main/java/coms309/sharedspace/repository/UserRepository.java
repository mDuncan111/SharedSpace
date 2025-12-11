package coms309.sharedspace.repository;

import coms309.sharedspace.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // Find user by email for login
    Optional<User> findByEmail(String email);

    // Check if email already exists for signup validation
    boolean existsByEmail(String email);

    // Find user by email with apartment eagerly loaded to prevent N+1 queries
    @Query("SELECT u FROM User u LEFT JOIN FETCH u.apartment a " +
           "LEFT JOIN FETCH a.currentOnDutyRA LEFT JOIN FETCH a.residentAssistant " +
           "WHERE u.email = :email")
    Optional<User> findByEmailWithApartment(@Param("email") String email);
}

