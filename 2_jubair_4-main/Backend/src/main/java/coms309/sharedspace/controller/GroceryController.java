package coms309.sharedspace.controller;

import coms309.sharedspace.dto.GroceryDTO;
import coms309.sharedspace.model.Apartment;
import coms309.sharedspace.model.Grocery;
import coms309.sharedspace.model.Notification;
import coms309.sharedspace.model.User;
import coms309.sharedspace.repository.ApartmentRepository;
import coms309.sharedspace.repository.GroceryRepository;
import coms309.sharedspace.repository.UserRepository;
import coms309.sharedspace.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/groceries")
public class GroceryController {

    @Autowired
    private GroceryRepository groceryRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ApartmentRepository apartmentRepository;

    @Autowired
    private NotificationService notificationService;

    // CREATE - Add a new grocery item with user email
    @PostMapping("/user/{email}")
    public ResponseEntity<String> createGroceryWithUser(
            @PathVariable String email,
            @RequestBody Grocery grocery) {

        if (grocery.getItemName() == null || grocery.getItemName().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Item name cannot be empty");
        }

        if (grocery.getQuantity() <= 0) {
            return ResponseEntity.badRequest().body("Quantity must be greater than 0");
        }

        // Find and set the user who added this item
        Optional<User> userOptional = userRepository.findByEmail(email);
        if (userOptional.isEmpty()) {
            return ResponseEntity.status(404).body("User not found with email: " + email);
        }

        User user = userOptional.get();
        Optional<Apartment> apartmentOptional = apartmentRepository.findByRoommateEmail(email);
        if (apartmentOptional.isEmpty()) {
            return ResponseEntity.status(404).body("User is not associated with any apartment");
        }

        grocery.setAddedBy(user);
        grocery.setApartment(apartmentOptional.get());
        groceryRepository.save(grocery);

        // Send notification
        String message = user.getName() + " added a grocery item: " + grocery.getItemName();
        notificationService.sendNotificationToRoommates(apartmentOptional.get(), user, message, Notification.NotificationType.GROCERY_ADDED);

        return ResponseEntity.ok("Grocery item added successfully by " + email);
    }

    // READ - Get a single grocery item by ID
    @GetMapping("/{id}")
    public ResponseEntity<?> getGroceryById(@PathVariable Long id) {
        Optional<Grocery> groceryOptional = groceryRepository.findById(id);

        if (groceryOptional.isEmpty()) {
            return ResponseEntity.status(404).body("Grocery item not found with id: " + id);
        }

        return ResponseEntity.ok(new GroceryDTO(groceryOptional.get()));
    }

    // LIST - Get all grocery items for a specific apartment
    @GetMapping("/apartment/{apartmentNumber}")
    public ResponseEntity<?> getAllGroceries(@PathVariable String apartmentNumber) {
        Optional<Apartment> apartmentOptional = apartmentRepository.findByApartmentNumber(apartmentNumber);
        if (apartmentOptional.isEmpty()) {
            return ResponseEntity.status(404).body("Apartment not found with number: " + apartmentNumber);
        }

        List<Grocery> groceries = groceryRepository.findByApartment(apartmentOptional.get());
        List<GroceryDTO> groceryDTOs = groceries.stream().map(GroceryDTO::new).collect(Collectors.toList());
        return ResponseEntity.ok(groceryDTOs);
    }

    // LIST - Get all unpurchased grocery items for a specific apartment
    @GetMapping("/unpurchased/{apartmentNumber}")
    public ResponseEntity<?> getUnpurchasedGroceries(@PathVariable String apartmentNumber) {
        Optional<Apartment> apartmentOptional = apartmentRepository.findByApartmentNumber(apartmentNumber);
        if (apartmentOptional.isEmpty()) {
            return ResponseEntity.status(404).body("Apartment not found with number: " + apartmentNumber);
        }

        List<Grocery> groceries = groceryRepository.findByApartmentAndPurchasedOrderByCreatedDateAsc(apartmentOptional.get(), false);
        List<GroceryDTO> groceryDTOs = groceries.stream().map(GroceryDTO::new).collect(Collectors.toList());
        return ResponseEntity.ok(groceryDTOs);
    }

    // LIST - Get all purchased grocery items for a specific apartment
    @GetMapping("/purchased/{apartmentNumber}")
    public ResponseEntity<?> getPurchasedGroceries(@PathVariable String apartmentNumber) {
        Optional<Apartment> apartmentOptional = apartmentRepository.findByApartmentNumber(apartmentNumber);
        if (apartmentOptional.isEmpty()) {
            return ResponseEntity.status(404).body("Apartment not found with number: " + apartmentNumber);
        }

        List<Grocery> groceries = groceryRepository.findByApartmentAndPurchased(apartmentOptional.get(), true);
        List<GroceryDTO> groceryDTOs = groceries.stream().map(GroceryDTO::new).collect(Collectors.toList());
        return ResponseEntity.ok(groceryDTOs);
    }

    // UPDATE - Update a grocery item
    @PutMapping("/{id}")
    public ResponseEntity<String> updateGrocery(
            @PathVariable Long id,
            @RequestBody Grocery updatedGrocery) {

        Optional<Grocery> groceryOptional = groceryRepository.findById(id);

        if (groceryOptional.isEmpty()) {
            return ResponseEntity.status(404).body("Grocery item not found with id: " + id);
        }

        Grocery grocery = groceryOptional.get();

        // Update fields if provided
        if (updatedGrocery.getItemName() != null && !updatedGrocery.getItemName().trim().isEmpty()) {
            grocery.setItemName(updatedGrocery.getItemName());
        }
        if (updatedGrocery.getQuantity() > 0) {
            grocery.setQuantity(updatedGrocery.getQuantity());
        }
        if (updatedGrocery.getUnit() != null) {
            grocery.setUnit(updatedGrocery.getUnit());
        }
        if (updatedGrocery.getNotes() != null) {
            grocery.setNotes(updatedGrocery.getNotes());
        }
        if (updatedGrocery.getPrice() != null) {
            grocery.setPrice(updatedGrocery.getPrice());
        }
        if (updatedGrocery.getDueDate() != null) {
            grocery.setDueDate(updatedGrocery.getDueDate());
        }

        groceryRepository.save(grocery);
        return ResponseEntity.ok("Grocery item updated successfully");
    }

    // UPDATE - Mark a grocery item as purchased
    @PutMapping("/{id}/purchase")
    public ResponseEntity<String> markAsPurchased(@PathVariable Long id) {
        Optional<Grocery> groceryOptional = groceryRepository.findById(id);

        if (groceryOptional.isEmpty()) {
            return ResponseEntity.status(404).body("Grocery item not found with id: " + id);
        }

        Grocery grocery = groceryOptional.get();
        grocery.setPurchased(true);
        groceryRepository.save(grocery);

        return ResponseEntity.ok("Grocery item marked as purchased");
    }

    // UPDATE - Mark a grocery item as unpurchased
    @PutMapping("/{id}/unpurchase")
    public ResponseEntity<String> markAsUnpurchased(@PathVariable Long id) {
        Optional<Grocery> groceryOptional = groceryRepository.findById(id);

        if (groceryOptional.isEmpty()) {
            return ResponseEntity.status(404).body("Grocery item not found with id: " + id);
        }

        Grocery grocery = groceryOptional.get();
        grocery.setPurchased(false);
        grocery.setPurchasedDate(null);
        groceryRepository.save(grocery);

        return ResponseEntity.ok("Grocery item marked as unpurchased");
    }

    // DELETE - Delete a grocery item by ID
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteGrocery(@PathVariable Long id) {
        Optional<Grocery> groceryOptional = groceryRepository.findById(id);

        if (groceryOptional.isEmpty()) {
            return ResponseEntity.status(404).body("Grocery item not found with id: " + id);
        }

        Grocery grocery = groceryOptional.get();
        groceryRepository.deleteById(id);

        // Send notification if grocery has apartment and addedBy
        if (grocery.getApartment() != null && grocery.getAddedBy() != null) {
            String message = grocery.getAddedBy().getName() + " removed a grocery item: " + grocery.getItemName();
            notificationService.sendNotificationToRoommates(grocery.getApartment(), grocery.getAddedBy(), message, Notification.NotificationType.GROCERY_REMOVED);
        }

        return ResponseEntity.ok("Grocery item deleted successfully");
    }

    // DELETE - Delete all purchased items
    @DeleteMapping("/purchased")
    public ResponseEntity<String> deleteAllPurchased() {
        List<Grocery> purchasedItems = groceryRepository.findByPurchased(true);
        groceryRepository.deleteAll(purchasedItems);
        return ResponseEntity.ok("All purchased grocery items deleted successfully");
    }

    // DELETE - Delete all grocery items (clear entire list)
    @DeleteMapping
    public ResponseEntity<String> deleteAllGroceries() {
        groceryRepository.deleteAll();
        return ResponseEntity.ok("All grocery items deleted successfully");
    }
}
