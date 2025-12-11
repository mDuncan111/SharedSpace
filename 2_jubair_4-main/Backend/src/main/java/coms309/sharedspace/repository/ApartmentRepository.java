package coms309.sharedspace.repository;

import coms309.sharedspace.model.Apartment;
import coms309.sharedspace.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ApartmentRepository extends JpaRepository<Apartment, Long> {
    Optional<Apartment> findByApartmentNumber(String apartmentNumber);
    List<Apartment> findByResidentAssistant(User residentAssistant);
    List<Apartment> findByResidentAssistantId(Long residentAssistantId);

    @Query("SELECT u.apartment FROM User u WHERE u.email = :email")
    Optional<Apartment> findByRoommateEmail(@Param("email") String email);
}
