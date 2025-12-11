package coms309.sharedspace.controller;

import coms309.sharedspace.dto.CreatePackageRequest;
import coms309.sharedspace.dto.PackageDTO;
import coms309.sharedspace.model.Package;
import coms309.sharedspace.model.User;
import coms309.sharedspace.model.Apartment;
import coms309.sharedspace.repository.UserRepository;
import coms309.sharedspace.service.PackageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/packages")
@CrossOrigin(origins = "*", maxAge = 3600)
public class PackageController {

    @Autowired
    private PackageService packageService;

    @Autowired
    private UserRepository userRepository;

    /**
     * Create a new package
     * POST /api/packages
     */
    @PostMapping
    public ResponseEntity<?> createPackage(
            @RequestParam String userEmail,
            @RequestBody CreatePackageRequest request) {
        try {
            User user = userRepository.findByEmail(userEmail)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            Apartment apartment = user.getApartment();
            if (apartment == null) {
                return ResponseEntity.badRequest()
                        .body("User must be part of an apartment to add packages");
            }

            if (request.getCarrierName() == null || request.getCarrierName().trim().isEmpty()) {
                return ResponseEntity.badRequest().body("Carrier name is required");
            }

            if (request.getTrackingNumber() == null || request.getTrackingNumber().trim().isEmpty()) {
                return ResponseEntity.badRequest().body("Tracking number is required");
            }

            if (request.getRecipientName() == null || request.getRecipientName().trim().isEmpty()) {
                return ResponseEntity.badRequest().body("Recipient name is required");
            }

            Package pkg = packageService.createPackage(
                    request.getCarrierName(),
                    request.getTrackingNumber(),
                    request.getRecipientName(),
                    request.getDescription(),
                    apartment,
                    user
            );

            return ResponseEntity.ok(packageService.convertToDTO(pkg));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error creating package: " + e.getMessage());
        }
    }

    /**
     * Get all pending packages for a user's apartment
     * GET /api/packages/pending
     */
    @GetMapping("/pending")
    public ResponseEntity<?> getPendingPackages(@RequestParam String userEmail) {
        try {
            User user = userRepository.findByEmail(userEmail)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            Apartment apartment = user.getApartment();
            if (apartment == null) {
                return ResponseEntity.badRequest()
                        .body("User must be part of an apartment");
            }

            List<Package> packages = packageService.getPendingPackagesByApartment(apartment);
            List<PackageDTO> dtos = packageService.convertToDTOList(packages);

            return ResponseEntity.ok(dtos);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error fetching packages: " + e.getMessage());
        }
    }

    /**
     * Get all packages for user's apartment
     * GET /api/packages
     */
    @GetMapping
    public ResponseEntity<?> getAllPackages(@RequestParam String userEmail) {
        try {
            User user = userRepository.findByEmail(userEmail)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            Apartment apartment = user.getApartment();
            if (apartment == null) {
                return ResponseEntity.badRequest()
                        .body("User must be part of an apartment");
            }

            List<Package> packages = packageService.getAllPackagesByApartment(apartment);
            List<PackageDTO> dtos = packageService.convertToDTOList(packages);

            return ResponseEntity.ok(dtos);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error fetching packages: " + e.getMessage());
        }
    }

    /**
     * Get picked up packages for user's apartment
     * GET /api/packages/picked-up
     */
    @GetMapping("/picked-up")
    public ResponseEntity<?> getPickedUpPackages(@RequestParam String userEmail) {
        try {
            User user = userRepository.findByEmail(userEmail)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            Apartment apartment = user.getApartment();
            if (apartment == null) {
                return ResponseEntity.badRequest()
                        .body("User must be part of an apartment");
            }

            List<Package> packages = packageService.getPickedUpPackagesByApartment(apartment);
            List<PackageDTO> dtos = packageService.convertToDTOList(packages);

            return ResponseEntity.ok(dtos);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error fetching picked up packages: " + e.getMessage());
        }
    }

    /**
     * Mark package as picked up
     * PUT /api/packages/{id}/mark-picked-up
     */
    @PutMapping("/{id}/mark-picked-up")
    public ResponseEntity<?> markPackageAsPickedUp(
            @RequestParam String userEmail,
            @PathVariable Long id) {
        try {
            User user = userRepository.findByEmail(userEmail)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            Package pkg = packageService.getPackageById(id);

            if (user.getApartment() == null || !pkg.getApartment().getId().equals(user.getApartment().getId())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body("You don't have access to this package");
            }

            Package updatedPkg = packageService.markPackageAsPickedUp(id);
            return ResponseEntity.ok(packageService.convertToDTO(updatedPkg));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error updating package: " + e.getMessage());
        }
    }

    /**
     * Delete picked up package
     * DELETE /api/packages/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deletePickedUpPackage(
            @RequestParam String userEmail,
            @PathVariable Long id) {
        try {
            User user = userRepository.findByEmail(userEmail)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            Package pkg = packageService.getPackageById(id);

            if (user.getApartment() == null || !pkg.getApartment().getId().equals(user.getApartment().getId())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body("You don't have access to this package");
            }

            packageService.deletePickedUpPackage(id);
            return ResponseEntity.ok("Package deleted successfully");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error deleting package: " + e.getMessage());
        }
    }

    /**
     * Delete all picked up packages for apartment
     * DELETE /api/packages/cleanup
     */
    @DeleteMapping("/cleanup")
    public ResponseEntity<?> deleteAllPickedUpPackages(@RequestParam String userEmail) {
        try {
            User user = userRepository.findByEmail(userEmail)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            Apartment apartment = user.getApartment();
            if (apartment == null) {
                return ResponseEntity.badRequest()
                        .body("User must be part of an apartment");
            }

            int deletedCount = packageService.deleteAllPickedUpPackages(apartment);
            return ResponseEntity.ok("Deleted " + deletedCount + " picked up packages");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error deleting packages: " + e.getMessage());
        }
    }

    /**
     * Get pending packages count for user's apartment
     * GET /api/packages/count/pending
     */
    @GetMapping("/count/pending")
    public ResponseEntity<?> getPendingPackagesCount(@RequestParam String userEmail) {
        try {
            User user = userRepository.findByEmail(userEmail)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            Apartment apartment = user.getApartment();
            if (apartment == null) {
                return ResponseEntity.badRequest()
                        .body("User must be part of an apartment");
            }

            long count = packageService.getPendingPackagesCount(apartment);
            return ResponseEntity.ok("{\"pendingCount\": " + count + "}");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error fetching count: " + e.getMessage());
        }
    }
}
