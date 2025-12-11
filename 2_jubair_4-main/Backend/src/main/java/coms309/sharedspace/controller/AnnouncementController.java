package coms309.sharedspace.controller;

import coms309.sharedspace.dto.AnnouncementDTO;
import coms309.sharedspace.model.Announcement;
import coms309.sharedspace.model.Apartment;
import coms309.sharedspace.model.Notification;
import coms309.sharedspace.model.User;
import coms309.sharedspace.repository.AnnouncementRepository;
import coms309.sharedspace.repository.ApartmentRepository;
import coms309.sharedspace.repository.UserRepository;
import coms309.sharedspace.service.AnnouncementService;
import coms309.sharedspace.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/announcements")
public class AnnouncementController {

    @Autowired
    private AnnouncementService announcementService;

    @Autowired
    private AnnouncementRepository announcementRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ApartmentRepository apartmentRepository;

    @Autowired
    private NotificationService notificationService;

    /**
     * Create a new announcement (RA only)
     */
    @PostMapping("/user/{email}")
    public ResponseEntity<?> createAnnouncement(
            @PathVariable String email,
            @RequestBody Map<String, Object> requestBody) {
        try {
            // Validate user exists and is RA
            Optional<User> userOptional = userRepository.findByEmail(email);
            if (userOptional.isEmpty()) {
                return ResponseEntity.status(404).body("User not found with email: " + email);
            }

            User user = userOptional.get();
            if (!"RESIDENT_ASSISTANT".equals(user.getRole())) {
                return ResponseEntity.status(403).body("Only RAs can create announcements");
            }

            // Find RA's apartments
            List<Apartment> apartmentsAsRA = user.getApartmentsAsRA();
            if (apartmentsAsRA == null || apartmentsAsRA.isEmpty()) {
                return ResponseEntity.status(404).body("RA has no apartments assigned");
            }

            // Validate request body
            String title = (String) requestBody.get("title");
            String content = (String) requestBody.get("content");

            if (title == null || title.trim().isEmpty()) {
                return ResponseEntity.badRequest().body("Title cannot be empty");
            }

            if (content == null || content.trim().isEmpty()) {
                return ResponseEntity.badRequest().body("Content cannot be empty");
            }

            LocalDateTime expiryDate = null;
            if (requestBody.containsKey("expiryDate") && requestBody.get("expiryDate") != null) {
                try {
                    expiryDate = LocalDateTime.parse((String) requestBody.get("expiryDate"));
                } catch (Exception e) {
                    return ResponseEntity.badRequest().body("Invalid expiryDate format. Use ISO-8601 format (yyyy-MM-ddTHH:mm:ss)");
                }
            }

            // Create single announcement and link to all apartments under this RA
            Announcement announcement = announcementService.createAnnouncement(title, content, user, expiryDate);
            announcementService.linkAnnouncementToApartments(announcement, apartmentsAsRA);

            // Refresh the announcement from database to ensure apartment links are loaded
            announcement = announcementService.getAnnouncementById(announcement.getId()).orElse(announcement);

            // Send notification to all roommates in each apartment
            String notificationMessage = user.getName() + " posted an announcement: " + title;
            for (Apartment apartment : apartmentsAsRA) {
                notificationService.sendNotificationToRoommates(apartment, user, notificationMessage, Notification.NotificationType.ANNOUNCEMENT_CREATED);
            }

            return ResponseEntity.ok(new AnnouncementDTO(announcement));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error creating announcement: " + e.getMessage());
        }
    }

    /**
     * Get all announcements for an apartment
     */
    @GetMapping("/{apartmentNumber}")
    public ResponseEntity<?> getAnnouncementsByApartment(@PathVariable String apartmentNumber) {
        try {
            Optional<Apartment> apartmentOptional = apartmentRepository.findByApartmentNumber(apartmentNumber);
            if (apartmentOptional.isEmpty()) {
                return ResponseEntity.status(404).body("Apartment not found with number: " + apartmentNumber);
            }

            List<Announcement> announcements = announcementService.getAnnouncementsByApartment(apartmentOptional.get());
            List<AnnouncementDTO> announcementDTOs = announcements.stream()
                    .map(AnnouncementDTO::new)
                    .collect(Collectors.toList());

            return ResponseEntity.ok(announcementDTOs);

        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error retrieving announcements: " + e.getMessage());
        }
    }

    /**
     * Get a specific announcement by ID
     */
    @GetMapping("/id/{id}")
    public ResponseEntity<?> getAnnouncementById(@PathVariable Long id) {
        try {
            Optional<Announcement> announcementOptional = announcementService.getAnnouncementById(id);
            if (announcementOptional.isEmpty()) {
                return ResponseEntity.status(404).body("Announcement not found with ID: " + id);
            }

            return ResponseEntity.ok(new AnnouncementDTO(announcementOptional.get()));

        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error retrieving announcement: " + e.getMessage());
        }
    }

    /**
     * Update an announcement (RA only, and must be creator)
     */
    @PutMapping("/id/{id}/user/{email}")
    public ResponseEntity<?> updateAnnouncement(
            @PathVariable Long id,
            @PathVariable String email,
            @RequestBody Map<String, Object> requestBody) {
        try {
            // Validate user exists and is RA
            Optional<User> userOptional = userRepository.findByEmail(email);
            if (userOptional.isEmpty()) {
                return ResponseEntity.status(404).body("User not found with email: " + email);
            }

            User user = userOptional.get();
            if (!"RESIDENT_ASSISTANT".equals(user.getRole())) {
                return ResponseEntity.status(403).body("Only RAs can update announcements");
            }

            // Check if announcement exists
            Optional<Announcement> announcementOptional = announcementService.getAnnouncementById(id);
            if (announcementOptional.isEmpty()) {
                return ResponseEntity.status(404).body("Announcement not found with ID: " + id);
            }

            Announcement announcement = announcementOptional.get();

            // Check if user is the creator
            if (!announcement.getCreatedBy().getId().equals(user.getId())) {
                return ResponseEntity.status(403).body("You can only update your own announcements");
            }

            String title = (String) requestBody.get("title");
            String content = (String) requestBody.get("content");

            LocalDateTime expiryDate = null;
            if (requestBody.containsKey("expiryDate") && requestBody.get("expiryDate") != null) {
                try {
                    expiryDate = LocalDateTime.parse((String) requestBody.get("expiryDate"));
                } catch (Exception e) {
                    return ResponseEntity.badRequest().body("Invalid expiryDate format. Use ISO-8601 format (yyyy-MM-ddTHH:mm:ss)");
                }
            }

            Announcement updatedAnnouncement = announcementService.updateAnnouncement(id, title, content, expiryDate);
            return ResponseEntity.ok(new AnnouncementDTO(updatedAnnouncement));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error updating announcement: " + e.getMessage());
        }
    }

    /**
     * Delete an announcement (RA only, and must be creator)
     */
    @DeleteMapping("/id/{id}/user/{email}")
    public ResponseEntity<?> deleteAnnouncement(@PathVariable Long id, @PathVariable String email) {
        try {
            // Validate user exists and is RA
            Optional<User> userOptional = userRepository.findByEmail(email);
            if (userOptional.isEmpty()) {
                return ResponseEntity.status(404).body("User not found with email: " + email);
            }

            User user = userOptional.get();
            if (!"RESIDENT_ASSISTANT".equals(user.getRole())) {
                return ResponseEntity.status(403).body("Only RAs can delete announcements");
            }

            // Check if announcement exists
            Optional<Announcement> announcementOptional = announcementService.getAnnouncementById(id);
            if (announcementOptional.isEmpty()) {
                return ResponseEntity.status(404).body("Announcement not found with ID: " + id);
            }

            Announcement announcement = announcementOptional.get();

            // Check if user is the creator
            if (!announcement.getCreatedBy().getId().equals(user.getId())) {
                return ResponseEntity.status(403).body("You can only delete your own announcements");
            }

            announcementService.deleteAnnouncement(id);
            return ResponseEntity.ok("Announcement deleted successfully");

        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error deleting announcement: " + e.getMessage());
        }
    }

    /**
     * Toggle pin status of an announcement (RA only)
     */
    @PutMapping("/id/{id}/pin/user/{email}")
    public ResponseEntity<?> togglePinAnnouncement(@PathVariable Long id, @PathVariable String email) {
        try {
            // Validate user exists and is RA
            Optional<User> userOptional = userRepository.findByEmail(email);
            if (userOptional.isEmpty()) {
                return ResponseEntity.status(404).body("User not found with email: " + email);
            }

            User user = userOptional.get();
            if (!"RESIDENT_ASSISTANT".equals(user.getRole())) {
                return ResponseEntity.status(403).body("Only RAs can pin announcements");
            }

            // Check if announcement exists
            Optional<Announcement> announcementOptional = announcementService.getAnnouncementById(id);
            if (announcementOptional.isEmpty()) {
                return ResponseEntity.status(404).body("Announcement not found with ID: " + id);
            }

            Announcement announcement = announcementOptional.get();

            // Check if user is the creator
            if (!announcement.getCreatedBy().getId().equals(user.getId())) {
                return ResponseEntity.status(403).body("You can only manage your own announcements");
            }

            Announcement pinnedAnnouncement = announcementService.togglePinAnnouncement(id);
            return ResponseEntity.ok(new AnnouncementDTO(pinnedAnnouncement));

        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error toggling pin: " + e.getMessage());
        }
    }

    /**
     * Get announcements for a user's apartment
     */
    @GetMapping("/user/{email}")
    public ResponseEntity<?> getAnnouncementsForUser(@PathVariable String email) {
        try {
            Optional<User> userOptional = userRepository.findByEmail(email);
            if (userOptional.isEmpty()) {
                return ResponseEntity.status(404).body("User not found with email: " + email);
            }

            User user = userOptional.get();
            Apartment apartment = user.getApartment();

            if (apartment == null) {
                return ResponseEntity.status(404).body("User is not associated with any apartment");
            }

            List<Announcement> announcements = announcementService.getAnnouncementsByApartment(apartment);
            List<AnnouncementDTO> announcementDTOs = announcements.stream()
                    .map(AnnouncementDTO::new)
                    .collect(Collectors.toList());

            return ResponseEntity.ok(announcementDTOs);

        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error retrieving announcements: " + e.getMessage());
        }
    }

    /**
     * Get all announcements created by a specific RA
     */
    @GetMapping("/ra/{email}")
    public ResponseEntity<?> getAnnouncementsByRA(@PathVariable String email) {
        try {
            Optional<User> userOptional = userRepository.findByEmail(email);
            if (userOptional.isEmpty()) {
                return ResponseEntity.status(404).body("User not found with email: " + email);
            }

            User user = userOptional.get();
            if (!"RESIDENT_ASSISTANT".equals(user.getRole())) {
                return ResponseEntity.status(403).body("User is not a Resident Assistant");
            }

            List<Announcement> announcements = announcementService.getAnnouncementsByCreator(user);
            List<AnnouncementDTO> announcementDTOs = announcements.stream()
                    .map(AnnouncementDTO::new)
                    .collect(Collectors.toList());

            return ResponseEntity.ok(announcementDTOs);

        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error retrieving announcements: " + e.getMessage());
        }
    }
}

