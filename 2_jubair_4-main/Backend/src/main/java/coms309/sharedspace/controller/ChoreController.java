package coms309.sharedspace.controller;

import coms309.sharedspace.dto.ChoreDTO;
import coms309.sharedspace.model.Chore;
import coms309.sharedspace.model.User;
import coms309.sharedspace.model.Apartment;
import coms309.sharedspace.model.Notification;
import coms309.sharedspace.repository.ChoreRepository;
import coms309.sharedspace.repository.UserRepository;
import coms309.sharedspace.repository.ApartmentRepository;
import coms309.sharedspace.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/chores")
public class ChoreController {

    @Autowired
    private ChoreRepository choreRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ApartmentRepository apartmentRepository;

    @Autowired
    private NotificationService notificationService;

    // Create a new chore with user
    @PostMapping("/user/{email}")
    public ResponseEntity<?> createChoreWithUser(@PathVariable String email, @RequestBody Chore chore) {
        // Validation
        if (chore.getTitle() == null || chore.getTitle().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Title cannot be empty");
        }

        if (chore.getDueDate() == null) {
            return ResponseEntity.badRequest().body("Due date is required");
        }

        if (chore.getPoints() <= 0) {
            return ResponseEntity.badRequest().body("Points must be greater than 0");
        }

        Optional<User> userOptional = userRepository.findByEmail(email);
        if (userOptional.isEmpty()) {
            return ResponseEntity.status(404).body("User not found with email: " + email);
        }

        User user = userOptional.get();
        Optional<Apartment> apartmentOptional = apartmentRepository.findByRoommateEmail(email);
        if (apartmentOptional.isEmpty()) {
            return ResponseEntity.status(404).body("User is not associated with any apartment");
        }

        chore.setAddedBy(user);
        chore.setApartment(apartmentOptional.get());
        choreRepository.save(chore);

        // Send notification
        String message = user.getName() + " added a new chore: " + chore.getTitle();
        notificationService.sendNotificationToRoommates(apartmentOptional.get(), user, message, Notification.NotificationType.CHORE_ADDED);

        return ResponseEntity.ok("Chore created successfully");
    }

    // Get chores for a specific apartment
    @GetMapping("/{apartmentNumber}")
    public ResponseEntity<?> getChoresByApartment(@PathVariable String apartmentNumber) {
        Optional<Apartment> apartmentOptional = apartmentRepository.findByApartmentNumber(apartmentNumber);
        if (apartmentOptional.isEmpty()) {
            return ResponseEntity.status(404).body("Apartment not found with number: " + apartmentNumber);
        }

        List<Chore> chores = choreRepository.findByApartment(apartmentOptional.get());
        List<ChoreDTO> choreDTOs = chores.stream().map(ChoreDTO::new).collect(Collectors.toList());
        return ResponseEntity.ok(choreDTOs);
    }

    // Get chore by ID
    @GetMapping("/id/{id}")
    public ResponseEntity<?> getChoreById(@PathVariable Long id) {
        Optional<Chore> choreOptional = choreRepository.findById(id);
        if (choreOptional.isEmpty()) {
            return ResponseEntity.status(404).body("Chore not found with ID: " + id);
        }
        return ResponseEntity.ok(new ChoreDTO(choreOptional.get()));
    }

    // Update chore
    @PutMapping("/id/{id}")
    public ResponseEntity<?> updateChore(@PathVariable Long id, @RequestBody Chore updatedChore) {
        Optional<Chore> choreOptional = choreRepository.findById(id);
        if (choreOptional.isEmpty()) {
            return ResponseEntity.status(404).body("Chore not found with ID: " + id);
        }

        Chore chore = choreOptional.get();

        if (updatedChore.getTitle() != null && !updatedChore.getTitle().trim().isEmpty()) {
            chore.setTitle(updatedChore.getTitle());
        }

        if (updatedChore.getDescription() != null) {
            chore.setDescription(updatedChore.getDescription());
        }

        if (updatedChore.getPoints() > 0) {
            chore.setPoints(updatedChore.getPoints());
        }

        if (updatedChore.getDueDate() != null) {
            chore.setDueDate(updatedChore.getDueDate());
        }

        choreRepository.save(chore);
        return ResponseEntity.ok("Chore updated successfully");
    }

    // Delete chore
    @DeleteMapping("/id/{id}")
    public ResponseEntity<?> deleteChore(@PathVariable Long id) {
        Optional<Chore> choreOptional = choreRepository.findById(id);
        if (choreOptional.isEmpty()) {
            return ResponseEntity.status(404).body("Chore not found with ID: " + id);
        }

        Chore chore = choreOptional.get();
        choreRepository.delete(chore);

        // Send notification if chore has apartment and createdBy
        if (chore.getApartment() != null && chore.getAddedBy() != null) {
            String message = chore.getAddedBy().getName() + " removed a chore: " + chore.getTitle();
            notificationService.sendNotificationToRoommates(chore.getApartment(), chore.getAddedBy(), message, Notification.NotificationType.CHORE_REMOVED);
        }

        return ResponseEntity.ok("Chore deleted successfully");
    }

    // Mark chore as completed
    @PutMapping("/id/{id}/complete")
    public ResponseEntity<?> completeChore(@PathVariable Long id) {
        Optional<Chore> choreOptional = choreRepository.findById(id);
        if (choreOptional.isEmpty()) {
            return ResponseEntity.status(404).body("Chore not found with ID: " + id);
        }

        Chore chore = choreOptional.get();
        chore.setStatus("COMPLETED");
        chore.setCompletedDate(LocalDateTime.now());
        choreRepository.save(chore);

        return ResponseEntity.ok("Chore marked as completed");
    }

    // Get chores for a specific user's apartment
    @GetMapping("/user/{email}")
    public ResponseEntity<?> getChoresByUser(@PathVariable String email) {
        Optional<User> userOptional = userRepository.findByEmail(email);
        if (userOptional.isEmpty()) {
            return ResponseEntity.status(404).body("User not found with email: " + email);
        }

        Optional<Apartment> apartmentOptional = apartmentRepository.findByRoommateEmail(email);
        if (apartmentOptional.isEmpty()) {
            return ResponseEntity.status(404).body("User is not associated with any apartment");
        }

        List<Chore> chores = choreRepository.findByApartment(apartmentOptional.get());
        List<ChoreDTO> choreDTOs = chores.stream().map(ChoreDTO::new).collect(Collectors.toList());
        return ResponseEntity.ok(choreDTOs);
    }

    // Get completed chores for a specific apartment
    @GetMapping("/completed/{apartmentNumber}")
    public ResponseEntity<?> getCompletedChores(@PathVariable String apartmentNumber) {
        Optional<Apartment> apartmentOptional = apartmentRepository.findByApartmentNumber(apartmentNumber);
        if (apartmentOptional.isEmpty()) {
            return ResponseEntity.status(404).body("Apartment not found with number: " + apartmentNumber);
        }

        List<Chore> chores = choreRepository.findByApartmentAndStatusOrderByCompletedDateDesc(apartmentOptional.get(), "COMPLETED");
        List<ChoreDTO> choreDTOs = chores.stream().map(ChoreDTO::new).collect(Collectors.toList());
        return ResponseEntity.ok(choreDTOs);
    }

    // Get pending chores for a specific apartment
    @GetMapping("/pending/{apartmentNumber}")
    public ResponseEntity<?> getPendingChores(@PathVariable String apartmentNumber) {
        Optional<Apartment> apartmentOptional = apartmentRepository.findByApartmentNumber(apartmentNumber);
        if (apartmentOptional.isEmpty()) {
            return ResponseEntity.status(404).body("Apartment not found with number: " + apartmentNumber);
        }

        List<Chore> chores = choreRepository.findByApartmentAndStatusOrderByDueDateAsc(apartmentOptional.get(), "PENDING");
        List<ChoreDTO> choreDTOs = chores.stream().map(ChoreDTO::new).collect(Collectors.toList());
        return ResponseEntity.ok(choreDTOs);
    }
}
