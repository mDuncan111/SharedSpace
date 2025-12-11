package coms309.sharedspace.controller;

import coms309.sharedspace.dto.UserDTO;
import coms309.sharedspace.model.User;
import coms309.sharedspace.model.Apartment;
import coms309.sharedspace.repository.UserRepository;
import coms309.sharedspace.repository.ApartmentRepository;
import coms309.sharedspace.dto.LoginRequest;
import coms309.sharedspace.dto.AuthResponse;
import coms309.sharedspace.service.DtoMappingService;
import coms309.sharedspace.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
public class UserController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private ApartmentRepository apartmentRepository;

    @Autowired
    private DtoMappingService dtoMappingService;

    @GetMapping("/users/{email}/apartment-number")
    public ResponseEntity<?> getApartmentNumberByEmail(@PathVariable String email) {
        Optional<User> userOptional = userRepository.findByEmailWithApartment(email);

        if (userOptional.isEmpty()) {
            return ResponseEntity.status(404).body("User not found with email: " + email);
        }

        Optional<Apartment> apartmentOptional = apartmentRepository.findByRoommateEmail(email);

        if (apartmentOptional.isEmpty()) {
            return ResponseEntity.status(404).body("No apartment found for user with email: " + email);
        }

        return ResponseEntity.ok(apartmentOptional.get().getApartmentNumber());
    }

    // Signup endpoint
    @PostMapping("/signup")
    public ResponseEntity<?> signup(@RequestBody User user) {
        if (user.getPassword() == null || user.getPassword().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Password cannot be empty");
        }

        if (user.getEmail() == null || user.getEmail().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Email cannot be empty");
        }

        if (user.getName() == null || user.getName().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Name cannot be empty");
        }

        if (userRepository.existsByEmail(user.getEmail())) {
            return ResponseEntity.badRequest().body("Email already exists");
        }

        if (!isValidEmail(user.getEmail())) {
            return ResponseEntity.badRequest().body("Invalid email format");
        }

        if (user.getRole() == null || user.getRole().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Role is required");
        }

        // Validate role
        String role = user.getRole().toUpperCase().replace(" ", "_");
        if (!role.equals("ROOMMATE") && !role.equals("RESIDENT_ASSISTANT") && !role.equals("RESIDENT_MANAGER")) {
            return ResponseEntity.badRequest().body("Invalid role. Must be Roommate, Resident Assistant, or Resident Manager");
        }
        user.setRole(role);

        // Hash the password using BCrypt
        String hashedPassword = passwordEncoder.encode(user.getPassword());
        user.setPassword(hashedPassword);

        // Save the new user
        userRepository.save(user);

        // Generate JWT token
        String token = jwtUtil.generateToken(user.getEmail(), user.getRole());

        // Return response with token
        AuthResponse response = new AuthResponse(token, user.getEmail(), user.getName(), user.getRole(), "User created successfully");
        return ResponseEntity.ok(response);
    }

    // Login endpoint
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest loginRequest) {
        // Find user by email with apartment eagerly loaded
        Optional<User> userOptional = userRepository.findByEmailWithApartment(loginRequest.getEmail());

        if (userOptional.isEmpty()) {
            return ResponseEntity.badRequest().body("Invalid email or password");
        }

        User user = userOptional.get();

        // Verify password using BCrypt
        if (!passwordEncoder.matches(loginRequest.getPassword(), user.getPassword())) {
            return ResponseEntity.badRequest().body("Invalid email or password");
        }

        // Generate JWT token
        String token = jwtUtil.generateToken(user.getEmail(), user.getRole());

        // Return response with token
        AuthResponse response = new AuthResponse(token, user.getEmail(), user.getName(), user.getRole(), "Login successful");
        return ResponseEntity.ok(response);
    }

    // Update (Edit) user info
    @PutMapping("/users/{email}")
    public ResponseEntity<String> updateUser(
            @PathVariable String email,
            @RequestBody User updatedUser) {

        Optional<User> userOptional = userRepository.findByEmailWithApartment(email);

        if (userOptional.isEmpty()) {
            return ResponseEntity.status(404).body("User not found with email: " + email);
        }

        User user = userOptional.get();

        // Update fields if provided
        if (updatedUser.getName() != null && !updatedUser.getName().trim().isEmpty()) {
            user.setName(updatedUser.getName());
        }
        if (updatedUser.getPassword() != null && !updatedUser.getPassword().trim().isEmpty()) {
            // Hash the new password using BCrypt
            String hashedPassword = passwordEncoder.encode(updatedUser.getPassword());
            user.setPassword(hashedPassword);
        }
        if (updatedUser.getRole() != null && !updatedUser.getRole().trim().isEmpty()) {
            user.setRole(updatedUser.getRole());
        }

        // Update notification preferences
        user.setNotifyChores(updatedUser.isNotifyChores());
        user.setNotifyGroceries(updatedUser.isNotifyGroceries());
        user.setNotifyMaintenance(updatedUser.isNotifyMaintenance());

        userRepository.save(user);
        return ResponseEntity.ok("User updated successfully");
    }

    @GetMapping("/users/all")
    public ResponseEntity<List<UserDTO>> getAllUsers() {
        List<User> users = userRepository.findAll();
        List<UserDTO> userDTOs = dtoMappingService.convertToUserDTOList(users);
        return ResponseEntity.ok(userDTOs);
    }

    /**
     * Get all Resident Assistants
     * GET /users/residents-assistants
     */
    @GetMapping("/residents-assistants")
    public ResponseEntity<?> getAllResidentAssistants() {
        try {
            List<User> users = userRepository.findAll();
            List<User> ras = users.stream()
                    .filter(u -> u.getRole() != null && u.getRole().contains("RESIDENT_ASSISTANT"))
                    .collect(Collectors.toList());
            List<UserDTO> userDTOs = dtoMappingService.convertToUserDTOList(ras);
            return ResponseEntity.ok(userDTOs);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error retrieving resident assistants: " + e.getMessage());
        }
    }

    @DeleteMapping("/users/{email}")
    public ResponseEntity<String> deleteUserByEmail(@PathVariable String email) {
        Optional<User> userOptional = userRepository.findByEmail(email);

        if (userOptional.isEmpty()) {
            return ResponseEntity.status(404).body("User not found with email: " + email);
        }

        User user = userOptional.get();

        // Clear RA assignments from apartments
        for (var apartment : user.getApartmentsAsRA()) {
            apartment.setResidentAssistant(null);
        }

        // Nullify added chores
        for (var chore : user.getAddedChores()) {
            chore.setAddedBy(null);
        }

        // Nullify groceries
        for (var grocery : user.getGroceries()) {
            grocery.setAddedBy(null);
        }

        // Maintenance requests will be cascade deleted automatically

        userRepository.delete(user);
        return ResponseEntity.ok("User with email " + email + " deleted successfully");
    }
    private boolean isValidEmail(String email) {
        return email.matches("^[A-Za-z0-9+_.-]+@(.+)$");
    }
}
