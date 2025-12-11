package coms309.sharedspace.controller;

import coms309.sharedspace.dto.MaintenanceRequestDTO;
import coms309.sharedspace.model.Apartment;
import coms309.sharedspace.model.MaintenanceRequest;
import coms309.sharedspace.model.Notification;
import coms309.sharedspace.model.User;
import coms309.sharedspace.repository.ApartmentRepository;
import coms309.sharedspace.repository.MaintenanceRequestRepository;
import coms309.sharedspace.repository.UserRepository;
import coms309.sharedspace.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/maintenance-requests")
public class MaintenanceRequestController {

    @Autowired
    private MaintenanceRequestRepository maintenanceRequestRepository;

    @Autowired
    private ApartmentRepository apartmentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private NotificationService notificationService;

    // Create a new maintenance request
    @PostMapping
    public ResponseEntity<?> createMaintenanceRequest(@RequestBody Map<String, Object> requestBody) {
        // Validation
        if (!requestBody.containsKey("title") || requestBody.get("title").toString().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Title is required");
        }

        if (!requestBody.containsKey("description") || requestBody.get("description").toString().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Description is required");
        }

        if (!requestBody.containsKey("apartmentNumber")) {
            return ResponseEntity.badRequest().body("Apartment number is required");
        }

        if (!requestBody.containsKey("userEmail")) {
            return ResponseEntity.badRequest().body("User email is required");
        }

        // Parse apartment number and user email
        String apartmentNumber = requestBody.get("apartmentNumber").toString();
        String userEmail = requestBody.get("userEmail").toString();

        // Fetch apartment by apartment number
        Optional<Apartment> apartmentOptional = apartmentRepository.findByApartmentNumber(apartmentNumber);
        if (apartmentOptional.isEmpty()) {
            return ResponseEntity.status(404).body("Apartment not found with number: " + apartmentNumber);
        }

        // Fetch user by email
        Optional<User> userOptional = userRepository.findByEmail(userEmail);
        if (userOptional.isEmpty()) {
            return ResponseEntity.status(404).body("User not found with email: " + userEmail);
        }

        Apartment apartment = apartmentOptional.get();
        User user = userOptional.get();

        // Verify user is a roommate of the apartment
        if (!apartment.getRoommates().contains(user)) {
            return ResponseEntity.status(403).body("User is not a roommate of this apartment");
        }

        // Create maintenance request
        MaintenanceRequest maintenanceRequest = new MaintenanceRequest();
        maintenanceRequest.setTitle(requestBody.get("title").toString());
        maintenanceRequest.setDescription(requestBody.get("description").toString());
        maintenanceRequest.setApartment(apartment);
        maintenanceRequest.setCreatedBy(user);

        // Set optional fields
        if (requestBody.containsKey("priority")) {
            String priority = requestBody.get("priority").toString().toUpperCase();
            if (Arrays.asList("LOW", "MEDIUM", "HIGH", "URGENT").contains(priority)) {
                maintenanceRequest.setPriority(priority);
            }
        }

        maintenanceRequestRepository.save(maintenanceRequest);

        String message = "A new maintenance request has been created: " + maintenanceRequest.getTitle();
        // Send notifications but don't let notification delivery failures break the main request creation flow
        try {
            notificationService.sendMaintenanceRequestNotification(apartment, user, message);
        } catch (Exception e) {
            // Log exception to stderr; notification failures are non-fatal for creating the maintenance request
            e.printStackTrace();
        }

        return ResponseEntity.ok(new MaintenanceRequestDTO(maintenanceRequest));
    }

    // Get all maintenance requests for a specific apartment
    @GetMapping("/apartment/{apartmentNumber}")
    public ResponseEntity<?> getMaintenanceRequestsByApartment(@PathVariable String apartmentNumber) {
        Optional<Apartment> apartmentOptional = apartmentRepository.findByApartmentNumber(apartmentNumber);
        if (apartmentOptional.isEmpty()) {
            return ResponseEntity.status(404).body("Apartment not found with number: " + apartmentNumber);
        }

        List<MaintenanceRequest> requests = maintenanceRequestRepository.findByApartmentId(apartmentOptional.get().getId());
        List<MaintenanceRequestDTO> requestDTOs = requests.stream().map(MaintenanceRequestDTO::new).collect(Collectors.toList());
        return ResponseEntity.ok(requestDTOs);
    }

    // Get all maintenance requests visible to a specific user (roommate or RA)
    @GetMapping("/user/{userEmail}")
    public ResponseEntity<?> getMaintenanceRequestsForUser(@PathVariable String userEmail) {
        Optional<User> userOptional = userRepository.findByEmail(userEmail);
        if (userOptional.isEmpty()) {
            return ResponseEntity.status(404).body("User not found with email: " + userEmail);
        }

        User user = userOptional.get();
        Set<MaintenanceRequest> allRequests = new HashSet<>();

        // Get all apartments where user is a roommate
        List<Apartment> apartments = apartmentRepository.findAll();
        for (Apartment apartment : apartments) {
            if (apartment.getRoommates().contains(user)) {
                allRequests.addAll(maintenanceRequestRepository.findByApartmentId(apartment.getId()));
            }
        }

        // If user is an RA, also include requests from apartments they manage
        List<Apartment> raApartments = apartmentRepository.findByResidentAssistantId(user.getId());
        for (Apartment apartment : raApartments) {
            allRequests.addAll(maintenanceRequestRepository.findByApartmentId(apartment.getId()));
        }

        List<MaintenanceRequestDTO> requestDTOs = allRequests.stream().map(MaintenanceRequestDTO::new).collect(Collectors.toList());
        return ResponseEntity.ok(requestDTOs);
    }

    // Get a specific maintenance request by ID
    @GetMapping("/{id}")
    public ResponseEntity<?> getMaintenanceRequestById(@PathVariable Long id) {
        Optional<MaintenanceRequest> requestOptional = maintenanceRequestRepository.findById(id);
        if (requestOptional.isEmpty()) {
            return ResponseEntity.status(404).body("Maintenance request not found with ID: " + id);
        }
        return ResponseEntity.ok(new MaintenanceRequestDTO(requestOptional.get()));
    }

    // Update maintenance request status (typically by RA or maintenance staff)
    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateMaintenanceRequestStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> requestBody) {

        Optional<MaintenanceRequest> requestOptional = maintenanceRequestRepository.findById(id);
        if (requestOptional.isEmpty()) {
            return ResponseEntity.status(404).body("Maintenance request not found with ID: " + id);
        }

        if (!requestBody.containsKey("status")) {
            return ResponseEntity.badRequest().body("Status is required");
        }

        String status = requestBody.get("status").toUpperCase();
        if (!Arrays.asList("PENDING", "IN_PROGRESS", "COMPLETED", "CANCELLED").contains(status)) {
            return ResponseEntity.badRequest().body("Invalid status. Must be one of: PENDING, IN_PROGRESS, COMPLETED, CANCELLED");
        }

        MaintenanceRequest maintenanceRequest = requestOptional.get();
        maintenanceRequest.setStatus(status);
        maintenanceRequestRepository.save(maintenanceRequest);

        // Notify roommates if status is completed
        if ("COMPLETED".equals(status)) {
            String message = "Maintenance request '" + maintenanceRequest.getTitle() + "' has been marked as completed.";
            try {
                notificationService.sendNotificationToAllRoommates(maintenanceRequest.getApartment(), message, Notification.NotificationType.MAINTENANCE_REQUEST_STATUS_UPDATED);
            } catch (Exception e) {
                // Log exception to stderr; notification delivery failures are non-fatal for updating the maintenance request
                e.printStackTrace();
            }
        }

        return ResponseEntity.ok(new MaintenanceRequestDTO(maintenanceRequest));
    }

    // Update maintenance request details
    @PutMapping("/{id}")
    public ResponseEntity<?> updateMaintenanceRequest(
            @PathVariable Long id,
            @RequestBody Map<String, Object> requestBody) {

        Optional<MaintenanceRequest> requestOptional = maintenanceRequestRepository.findById(id);
        if (requestOptional.isEmpty()) {
            return ResponseEntity.status(404).body("Maintenance request not found with ID: " + id);
        }

        MaintenanceRequest maintenanceRequest = requestOptional.get();

        // Update title if provided
        if (requestBody.containsKey("title") && !requestBody.get("title").toString().trim().isEmpty()) {
            maintenanceRequest.setTitle(requestBody.get("title").toString());
        }

        // Update description if provided
        if (requestBody.containsKey("description") && !requestBody.get("description").toString().trim().isEmpty()) {
            maintenanceRequest.setDescription(requestBody.get("description").toString());
        }

        // Update priority if provided
        if (requestBody.containsKey("priority")) {
            String priority = requestBody.get("priority").toString().toUpperCase();
            if (Arrays.asList("LOW", "MEDIUM", "HIGH", "URGENT").contains(priority)) {
                maintenanceRequest.setPriority(priority);
            }
        }

        // Update status if provided
        if (requestBody.containsKey("status")) {
            String status = requestBody.get("status").toString().toUpperCase();
            if (Arrays.asList("PENDING", "IN_PROGRESS", "COMPLETED", "CANCELLED").contains(status)) {
                maintenanceRequest.setStatus(status);
            }
        }

        maintenanceRequestRepository.save(maintenanceRequest);
        return ResponseEntity.ok(new MaintenanceRequestDTO(maintenanceRequest));
    }

    // Delete a maintenance request
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteMaintenanceRequest(@PathVariable Long id) {
        Optional<MaintenanceRequest> requestOptional = maintenanceRequestRepository.findById(id);
        if (requestOptional.isEmpty()) {
            return ResponseEntity.status(404).body("Maintenance request not found with ID: " + id);
        }

        maintenanceRequestRepository.deleteById(id);
        return ResponseEntity.ok("Maintenance request deleted successfully");
    }

    // Get all maintenance requests (admin view)
    @GetMapping
    public ResponseEntity<List<MaintenanceRequestDTO>> getAllMaintenanceRequests() {
        List<MaintenanceRequest> requests = maintenanceRequestRepository.findAll();
        List<MaintenanceRequestDTO> requestDTOs = requests.stream().map(MaintenanceRequestDTO::new).collect(Collectors.toList());
        return ResponseEntity.ok(requestDTOs);
    }

    // Get maintenance requests by status
    @GetMapping("/status/{status}")
    public ResponseEntity<?> getMaintenanceRequestsByStatus(@PathVariable String status) {
        String upperStatus = status.toUpperCase();
        if (!Arrays.asList("PENDING", "IN_PROGRESS", "COMPLETED", "CANCELLED").contains(upperStatus)) {
            return ResponseEntity.badRequest().body("Invalid status. Must be one of: PENDING, IN_PROGRESS, COMPLETED, CANCELLED");
        }

        List<MaintenanceRequest> requests = maintenanceRequestRepository.findByStatus(upperStatus);
        List<MaintenanceRequestDTO> requestDTOs = requests.stream().map(MaintenanceRequestDTO::new).collect(Collectors.toList());
        return ResponseEntity.ok(requestDTOs);
    }
}
