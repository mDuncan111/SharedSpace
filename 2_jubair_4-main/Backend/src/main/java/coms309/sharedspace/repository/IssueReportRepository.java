package coms309.sharedspace.repository;

import coms309.sharedspace.model.IssueReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface IssueReportRepository extends JpaRepository<IssueReport, Long> {

    // Find all issues for a specific apartment
    List<IssueReport> findByApartmentId(Long apartmentId);

    // Find all open issues
    List<IssueReport> findByStatus(String status);

    // Find all issues assigned to a specific RA or manager
    List<IssueReport> findByAssignedToId(Long userId);

    // Find all issues reported by a specific user
    List<IssueReport> findByReportedById(Long userId);

    // Find all issues with specific priority
    List<IssueReport> findByPriority(String priority);

    // Find urgent issues
    @Query("SELECT ir FROM IssueReport ir WHERE ir.priority = 'URGENT' AND ir.status != 'CLOSED'")
    List<IssueReport> findUrgentIssues();

    // Find issues created within a date range
    @Query("SELECT ir FROM IssueReport ir WHERE ir.createdAt BETWEEN :start AND :end")
    List<IssueReport> findByDateRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    // Find unresolved issues for a specific apartment
    @Query("SELECT ir FROM IssueReport ir WHERE ir.apartment.id = :apartmentId AND ir.status NOT IN ('RESOLVED', 'CLOSED')")
    List<IssueReport> findUnresolvedIssuesForApartment(@Param("apartmentId") Long apartmentId);

    // Find all open and in-progress issues
    @Query("SELECT ir FROM IssueReport ir WHERE ir.status IN ('OPEN', 'IN_PROGRESS') ORDER BY ir.priority DESC, ir.createdAt ASC")
    List<IssueReport> findActiveIssues();

    // Find issues assigned to a user with specific status
    @Query("SELECT ir FROM IssueReport ir WHERE ir.assignedTo.id = :userId AND ir.status = :status")
    List<IssueReport> findByAssignedToAndStatus(@Param("userId") Long userId, @Param("status") String status);
}
