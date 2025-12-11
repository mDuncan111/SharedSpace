package coms309.sharedspace.repository;

import coms309.sharedspace.model.MaintenanceRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MaintenanceRequestRepository extends JpaRepository<MaintenanceRequest, Long> {

    // Find all maintenance requests for a specific apartment
    List<MaintenanceRequest> findByApartmentId(Long apartmentId);

    // Find maintenance requests by status
    List<MaintenanceRequest> findByStatus(String status);

    // Find maintenance requests by apartment and status
    List<MaintenanceRequest> findByApartmentIdAndStatus(Long apartmentId, String status);

    // Find maintenance requests created by a specific user
    List<MaintenanceRequest> findByCreatedById(Long userId);
}

