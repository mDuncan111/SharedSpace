package coms309.sharedspace.repository;

import coms309.sharedspace.model.RAOnDuty;
import coms309.sharedspace.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RAOnDutyRepository extends JpaRepository<RAOnDuty, Long> {

    // Find all on-duty assignments for a specific RA
    List<RAOnDuty> findByRa(User ra);

    // Find active on-duty assignments
    List<RAOnDuty> findByStatus(String status);

    // Find on-duty assignments for a specific RA with status
    List<RAOnDuty> findByRaAndStatus(User ra, String status);

    // Find on-duty assignments created by a specific manager
    List<RAOnDuty> findByCreatedBy(User createdBy);

    // Find currently active on-duty RAs (where current time is between start and end)
    @Query("SELECT r FROM RAOnDuty r WHERE r.startTime <= CURRENT_TIMESTAMP AND r.endTime >= CURRENT_TIMESTAMP AND r.status = 'ACTIVE'")
    List<RAOnDuty> findCurrentlyOnDutyRAs();

    // Find on-duty assignments within a date range
    @Query("SELECT r FROM RAOnDuty r WHERE r.startTime >= :startDate AND r.endTime <= :endDate AND r.status = 'ACTIVE'")
    List<RAOnDuty> findByDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    // Find on-duty assignments for a specific RA within a date range
    @Query("SELECT r FROM RAOnDuty r WHERE r.ra = :ra AND r.startTime >= :startDate AND r.endTime <= :endDate")
    List<RAOnDuty> findByRaAndDateRange(@Param("ra") User ra, @Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    // Find overlapping assignments for a specific RA (to check conflicts)
    @Query("SELECT r FROM RAOnDuty r WHERE r.ra = :ra AND r.status = 'ACTIVE' AND " +
            "r.startTime < :endTime AND r.endTime > :startTime")
    List<RAOnDuty> findOverlappingAssignments(@Param("ra") User ra, @Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);

    // Find all past on-duty assignments for an RA (for history)
    @Query("SELECT r FROM RAOnDuty r WHERE r.ra = :ra AND r.endTime < CURRENT_TIMESTAMP ORDER BY r.endTime DESC")
    List<RAOnDuty> findPastAssignments(@Param("ra") User ra);

    // Find all upcoming on-duty assignments for an RA
    @Query("SELECT r FROM RAOnDuty r WHERE r.ra = :ra AND r.startTime > CURRENT_TIMESTAMP AND r.status = 'ACTIVE' ORDER BY r.startTime ASC")
    List<RAOnDuty> findUpcomingAssignments(@Param("ra") User ra);

    // Find on-duty assignments by apartment (RAs assigned to a specific apartment)
    @Query("SELECT r FROM RAOnDuty r JOIN r.apartments a WHERE a.id = :apartmentId AND r.status = 'ACTIVE'")
    List<RAOnDuty> findByApartmentId(@Param("apartmentId") Long apartmentId);

    // Find current on-duty RA for an apartment
    @Query("SELECT r FROM RAOnDuty r JOIN r.apartments a WHERE a.id = :apartmentId AND r.startTime <= CURRENT_TIMESTAMP AND r.endTime >= CURRENT_TIMESTAMP AND r.status = 'ACTIVE'")
    Optional<RAOnDuty> findCurrentOnDutyRaForApartment(@Param("apartmentId") Long apartmentId);

    // Count on-duty assignments for an RA
    long countByRa(User ra);
}