package coms309.sharedspace.controller;

import coms309.sharedspace.model.Apartment;
import coms309.sharedspace.model.User;
import coms309.sharedspace.repository.ApartmentRepository;
import coms309.sharedspace.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import coms309.sharedspace.service.RAOnDutyService;
import coms309.sharedspace.service.DtoMappingService;
import coms309.sharedspace.model.RAOnDuty;
import coms309.sharedspace.dto.ApartmentDTO;
import coms309.sharedspace.service.DtoMappingService;
import java.util.stream.Collectors;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/apartments")
public class ApartmentController {

    @Autowired
    private ApartmentRepository apartmentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RAOnDutyService raOnDutyService;

    @Autowired
    private DtoMappingService dtoMappingService;

    // CREATE: Create a new apartment
    @PostMapping
    public ResponseEntity<?> createApartment(@RequestBody Apartment apartment) {
        if (apartment.getApartmentNumber() == null || apartment.getApartmentNumber().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Apartment number cannot be empty");
        }
        
        // Check if apartment number already exists
        if (apartmentRepository.findByApartmentNumber(apartment.getApartmentNumber()).isPresent()) {
            return ResponseEntity.badRequest().body("Apartment number already exists");
        }
        
        Apartment savedApartment = apartmentRepository.save(apartment);
        return ResponseEntity.ok(savedApartment);
    }

    // READ: Get all apartments (List)
    @GetMapping
    public ResponseEntity<List<Apartment>> getAllApartments() {
        List<Apartment> apartments = apartmentRepository.findAll();
        return ResponseEntity.ok(apartments);
    }

    // READ: Get apartment by ID
    @GetMapping("/{id}")
    public ResponseEntity<?> getApartmentById(@PathVariable Long id) {
        Optional<Apartment> apartment = apartmentRepository.findById(id);
        if (apartment.isPresent()) {
            return ResponseEntity.ok(apartment.get());
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    // READ: Get apartment by apartment number
    @GetMapping("/number/{apartmentNumber}")
    public ResponseEntity<?> getApartmentByNumber(@PathVariable String apartmentNumber) {
        Optional<Apartment> apartment = apartmentRepository.findByApartmentNumber(apartmentNumber);
        if (apartment.isPresent()) {
            return ResponseEntity.ok(apartment.get());
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    // UPDATE: Update apartment details
    @PutMapping("/{apartmentNumber}")
    public ResponseEntity<?> updateApartment(@PathVariable String apartmentNumber, @RequestBody Apartment apartmentDetails) {
        Optional<Apartment> apartmentOptional = apartmentRepository.findByApartmentNumber(apartmentNumber);

        if (apartmentOptional.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Apartment apartment = apartmentOptional.get();
        
        if (apartmentDetails.getApartmentNumber() != null && !apartmentDetails.getApartmentNumber().trim().isEmpty()) {
            // Check if new apartment number already exists (but not for current apartment)
            Optional<Apartment> existing = apartmentRepository.findByApartmentNumber(apartmentDetails.getApartmentNumber());
            if (existing.isPresent() && !existing.get().getApartmentNumber().equals(apartmentNumber)) {
                return ResponseEntity.badRequest().body("Apartment number already exists");
            }
            apartment.setApartmentNumber(apartmentDetails.getApartmentNumber());
        }
        
        Apartment updatedApartment = apartmentRepository.save(apartment);
        return ResponseEntity.ok(updatedApartment);
    }

    // DELETE: Delete an apartment
    @DeleteMapping("/{apartmentNumber}")
    public ResponseEntity<?> deleteApartment(@PathVariable String apartmentNumber) {
        Optional<Apartment> apartmentOptional = apartmentRepository.findByApartmentNumber(apartmentNumber);

        if (apartmentOptional.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Apartment apartment = apartmentOptional.get();

        // Clear roommates relationship before deletion
        for (User roommate : new ArrayList<>(apartment.getRoommates())) {
            apartment.removeRoommate(roommate);
            userRepository.save(roommate);
        }
        apartmentRepository.save(apartment);

        // Now delete the apartment (cascade will handle maintenance requests)
        apartmentRepository.delete(apartment);

        Map<String, String> response = new HashMap<>();
        response.put("message", "Apartment deleted successfully");
        return ResponseEntity.ok(response);
    }

    // ADD ROOMMATE: Add a user as a roommate to an apartment
    @PostMapping("/{apartmentNumber}/roommates/{email}")
    public ResponseEntity<?> addRoommate(@PathVariable String apartmentNumber, @PathVariable String email) {
        Optional<Apartment> apartmentOptional = apartmentRepository.findByApartmentNumber(apartmentNumber);
        Optional<User> userOptional = userRepository.findByEmail(email);

        if (apartmentOptional.isEmpty()) {
            return ResponseEntity.badRequest().body("Apartment not found");
        }

        if (userOptional.isEmpty()) {
            return ResponseEntity.badRequest().body("User not found");
        }

        Apartment apartment = apartmentOptional.get();
        User user = userOptional.get();

        if (apartment.getRoommates().contains(user)) {
            return ResponseEntity.badRequest().body("User is already a roommate of this apartment");
        }

        apartment.addRoommate(user);
        apartmentRepository.save(apartment);
        userRepository.save(user);

        return ResponseEntity.ok(apartment);
    }

    // REMOVE ROOMMATE: Remove a user from an apartment
    @DeleteMapping("/{apartmentNumber}/roommates/{email}")
    public ResponseEntity<?> removeRoommate(@PathVariable String apartmentNumber, @PathVariable String email) {
        Optional<Apartment> apartmentOptional = apartmentRepository.findByApartmentNumber(apartmentNumber);
        Optional<User> userOptional = userRepository.findByEmail(email);

        if (apartmentOptional.isEmpty()) {
            return ResponseEntity.badRequest().body("Apartment not found");
        }

        if (userOptional.isEmpty()) {
            return ResponseEntity.badRequest().body("User not found");
        }

        Apartment apartment = apartmentOptional.get();
        User user = userOptional.get();

        if (!apartment.getRoommates().contains(user)) {
            return ResponseEntity.badRequest().body("User is not a roommate of this apartment");
        }

        apartment.removeRoommate(user);
        apartmentRepository.save(apartment);
        userRepository.save(user);

        Map<String, String> response = new HashMap<>();
        response.put("message", "Roommate removed successfully");
        return ResponseEntity.ok(response);
    }

    // GET ROOMMATES: Get all roommates of an apartment
    @GetMapping("/{apartmentNumber}/roommates")
    public ResponseEntity<?> getRoommates(@PathVariable String apartmentNumber) {
        Optional<Apartment> apartmentOptional = apartmentRepository.findByApartmentNumber(apartmentNumber);

        if (apartmentOptional.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Apartment apartment = apartmentOptional.get();
        return ResponseEntity.ok(apartment.getRoommates());
    }

    // ASSIGN RA: Assign a Resident Assistant to an apartment
    @PostMapping("/{apartmentNumber}/ra/{email}")
    public ResponseEntity<?> assignRA(@PathVariable String apartmentNumber, @PathVariable String email) {
        Optional<Apartment> apartmentOptional = apartmentRepository.findByApartmentNumber(apartmentNumber);
        Optional<User> userOptional = userRepository.findByEmail(email);

        if (apartmentOptional.isEmpty()) {
            return ResponseEntity.badRequest().body("Apartment not found");
        }

        if (userOptional.isEmpty()) {
            return ResponseEntity.badRequest().body("User not found");
        }

        User user = userOptional.get();

        // Check if user is actually a Resident Assistant
        if (!"RESIDENT_ASSISTANT".equals(user.getRole())) {
            return ResponseEntity.badRequest().body("User is not an RA");
        }

        Apartment apartment = apartmentOptional.get();
        apartment.setResidentAssistant(user);
        apartmentRepository.save(apartment);

        return ResponseEntity.ok(apartment);
    }

    // REMOVE RA: Remove the Resident Assistant from an apartment
    @DeleteMapping("/{apartmentNumber}/ra")
    public ResponseEntity<?> removeRA(@PathVariable String apartmentNumber) {
        Optional<Apartment> apartmentOptional = apartmentRepository.findByApartmentNumber(apartmentNumber);

        if (apartmentOptional.isEmpty()) {
            return ResponseEntity.badRequest().body("Apartment not found");
        }

        Apartment apartment = apartmentOptional.get();
        apartment.setResidentAssistant(null);
        apartmentRepository.save(apartment);

        Map<String, String> response = new HashMap<>();
        response.put("message", "Resident Assistant removed successfully");
        return ResponseEntity.ok(response);
    }

    // GET RA: Get the Resident Assistant of an apartment
    @GetMapping("/{apartmentNumber}/ra")
    public ResponseEntity<?> getRA(@PathVariable String apartmentNumber) {
        Optional<Apartment> apartmentOptional = apartmentRepository.findByApartmentNumber(apartmentNumber);

        if (apartmentOptional.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Apartment apartment = apartmentOptional.get();
        if (apartment.getResidentAssistant() == null) {
            return ResponseEntity.ok("No Resident Assistant assigned");
        }

        return ResponseEntity.ok(apartment.getResidentAssistant());
    }

    // GET APARTMENTS BY RA: Get all apartments assigned to a specific Resident Assistant
    @GetMapping("/ra/{email}")
    public ResponseEntity<?> getApartmentsByRA(@PathVariable String email) {
        Optional<User> userOptional = userRepository.findByEmail(email);

        if (userOptional.isEmpty()) {
            return ResponseEntity.badRequest().body("User not found");
        }

        User user = userOptional.get();

        // Check if user is actually a Resident Assistant
        if (!"RESIDENT_ASSISTANT".equals(user.getRole())) {
            return ResponseEntity.badRequest().body("User is not an RA");
        }

        List<Apartment> apartments = apartmentRepository.findByResidentAssistant(user);
        return ResponseEntity.ok(apartments);
    }

    /**
     * Get apartments viewable by on-duty RA
     * GET /apartments/on-duty-view/{raId}
     */
    @GetMapping("/on-duty-view/{raId}")
    public ResponseEntity<?> getApartmentsForOnDutyRA(@PathVariable Long raId) {
        try {
            // Check if RA is currently on duty
            boolean isOnDuty = raOnDutyService.isRACurrentlyOnDuty(raId);
            if (!isOnDuty) {
                return ResponseEntity.status(403).body("RA is not currently on duty");
            }

            // Get current on-duty assignment
            Optional<User> raOptional = userRepository.findById(raId);
            if (raOptional.isEmpty()) {
                return ResponseEntity.status(404).body("RA not found");
            }

            List<RAOnDuty> currentAssignments = raOnDutyService.getCurrentlyOnDutyRAs()
                    .stream()
                    .filter(a -> a.getRa().getId().equals(raId))
                    .collect(Collectors.toList());

            if (currentAssignments.isEmpty()) {
                return ResponseEntity.status(403).body("No active on-duty assignment found for this RA");
            }

            // Get apartments assigned to this on-duty session
            List<ApartmentDTO> apartmentDTOs = currentAssignments.get(0).getApartments()
                    .stream()
                    .map(apartment -> new ApartmentDTO(apartment.getId(), apartment.getApartmentNumber(), null))
                    .collect(Collectors.toList());

            return ResponseEntity.ok(apartmentDTOs);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error retrieving on-duty apartments: " + e.getMessage());
        }
    }
}
