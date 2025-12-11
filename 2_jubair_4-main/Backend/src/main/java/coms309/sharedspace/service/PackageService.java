package coms309.sharedspace.service;

import coms309.sharedspace.model.Package;
import coms309.sharedspace.model.Apartment;
import coms309.sharedspace.model.User;
import coms309.sharedspace.model.Notification;
import coms309.sharedspace.repository.PackageRepository;
import coms309.sharedspace.dto.PackageDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class PackageService {

    @Autowired
    private PackageRepository packageRepository;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private DtoMappingService dtoMappingService;

    /**
     * Create a new package for an apartment
     * Sends notifications but won't fail package creation if notifications fail
     */
    @Transactional
    public Package createPackage(String carrierName, String trackingNumber,
                                 String recipientName, String description,
                                 Apartment apartment, User addedBy) {

        // Validate inputs
        if (apartment == null) {
            throw new RuntimeException("Apartment cannot be null");
        }

        if (carrierName == null || carrierName.trim().isEmpty()) {
            throw new RuntimeException("Carrier name cannot be empty");
        }

        // Save package first
        Package pkg = new Package(carrierName, trackingNumber, recipientName, description, apartment, addedBy);
        pkg = packageRepository.save(pkg);

        // Send notifications in a separate try-catch to prevent transaction rollback
        sendPackageNotifications(apartment, carrierName, recipientName, trackingNumber);

        return pkg;
    }

    /**
     * Send notifications without affecting transaction
     * This method silently fails if notifications can't be sent
     */
    private void sendPackageNotifications(Apartment apartment, String carrierName,
                                          String recipientName, String trackingNumber) {
        try {
            // Check if apartment has roommates before sending
            if (apartment.getRoommates() == null || apartment.getRoommates().isEmpty()) {
                System.out.println("Info: No roommates to notify for apartment " + apartment.getId());
                return;
            }

            String notificationMessage = String.format("Package arrived! Carrier: %s, Recipient: %s, Tracking: %s",
                    carrierName, recipientName, trackingNumber);

            notificationService.sendNotificationToAllRoommates(
                    apartment,
                    notificationMessage,
                    Notification.NotificationType.PACKAGE_ARRIVED
            );
        } catch (Exception e) {
            // Log but don't fail the package creation
            System.err.println("⚠️  Warning: Failed to send package notification: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Get all pending (not picked up) packages for apartment
     */
    public List<Package> getPendingPackagesByApartment(Apartment apartment) {
        return packageRepository.findByApartmentAndPickedUpFalse(apartment);
    }

    /**
     * Get all packages for apartment (picked up and pending)
     */
    public List<Package> getAllPackagesByApartment(Apartment apartment) {
        return packageRepository.findByApartment(apartment);
    }

    /**
     * Get picked up packages for apartment
     */
    public List<Package> getPickedUpPackagesByApartment(Apartment apartment) {
        return packageRepository.findByApartmentAndPickedUpTrue(apartment);
    }

    /**
     * Mark package as picked up
     */
    @Transactional
    public Package markPackageAsPickedUp(Long packageId) {
        Package pkg = packageRepository.findById(packageId)
                .orElseThrow(() -> new RuntimeException("Package not found"));

        pkg.setPickedUp(true);
        pkg.setPickedUpAt(LocalDateTime.now());
        return packageRepository.save(pkg);
    }

    /**
     * Delete picked up package
     */
    @Transactional
    public void deletePickedUpPackage(Long packageId) {
        Package pkg = packageRepository.findById(packageId)
                .orElseThrow(() -> new RuntimeException("Package not found"));

        if (!pkg.isPickedUp()) {
            throw new RuntimeException("Can only delete packages that have been picked up");
        }

        packageRepository.deleteById(packageId);
    }

    /**
     * Delete all picked up packages for apartment
     */
    @Transactional
    public int deleteAllPickedUpPackages(Apartment apartment) {
        List<Package> pickedUpPackages = packageRepository.findByApartmentAndPickedUpTrue(apartment);
        packageRepository.deleteAll(pickedUpPackages);
        return pickedUpPackages.size();
    }

    /**
     * Get package by ID
     */
    public Package getPackageById(Long packageId) {
        return packageRepository.findById(packageId)
                .orElseThrow(() -> new RuntimeException("Package not found"));
    }

    /**
     * Get pending packages count for apartment
     */
    public long getPendingPackagesCount(Apartment apartment) {
        return packageRepository.countByApartmentAndPickedUpFalse(apartment);
    }

    /**
     * Convert Package to DTO
     */
    public PackageDTO convertToDTO(Package pkg) {
        if (pkg == null) return null;
        return new PackageDTO(
                pkg.getId(),
                pkg.getCarrierName(),
                pkg.getTrackingNumber(),
                pkg.getRecipientName(),
                pkg.getDescription(),
                pkg.isPickedUp(),
                pkg.getArrivedAt(),
                pkg.getPickedUpAt(),
                pkg.getAddedBy() != null ? pkg.getAddedBy().getName() : "Unknown"
        );
    }

    /**
     * Convert list of Packages to DTOs
     */
    public List<PackageDTO> convertToDTOList(List<Package> packages) {
        return packages.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }
}
