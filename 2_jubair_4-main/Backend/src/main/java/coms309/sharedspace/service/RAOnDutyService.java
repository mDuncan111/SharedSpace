package coms309.sharedspace.service;

import coms309.sharedspace.dto.RAOnDutyCreateRequest;
import coms309.sharedspace.dto.RAOnDutyDTO;
import coms309.sharedspace.model.Apartment;
import coms309.sharedspace.model.RAOnDuty;
import coms309.sharedspace.model.User;
import coms309.sharedspace.repository.ApartmentRepository;
import coms309.sharedspace.repository.RAOnDutyRepository;
import coms309.sharedspace.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class RAOnDutyService {

    @Autowired
    private RAOnDutyRepository raOnDutyRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ApartmentRepository apartmentRepository;

    /**
     * Create a new on-duty assignment
     */
    public RAOnDuty createOnDutyAssignment(RAOnDutyCreateRequest request, User manager) {
        // Validate request
        if (request.getStartTime() == null || request.getEndTime() == null) {
            throw new IllegalArgumentException("Start time and end time cannot be null");
        }

        if (request.getStartTime().isAfter(request.getEndTime())) {
            throw new IllegalArgumentException("Start time must be before end time");
        }

        if (request.getStartTime().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Cannot create on-duty assignment in the past");
        }

        // Get the RA user by email
        Optional<User> raOptional = userRepository.findByEmail(request.getRaEmail());
        if (raOptional.isEmpty()) {
            throw new IllegalArgumentException("RA user not found with email: " + request.getRaEmail());
        }

        User ra = raOptional.get();

        // Validate RA has proper role
        if (ra.getRole() == null || (!ra.getRole().contains("RESIDENT_ASSISTANT") && !ra.getRole().contains("RA"))) {
            throw new IllegalArgumentException("User is not a Resident Assistant");
        }

        // Check for overlapping assignments
        List<RAOnDuty> overlapping = raOnDutyRepository.findOverlappingAssignments(
                ra, request.getStartTime(), request.getEndTime()
        );
        if (!overlapping.isEmpty()) {
            throw new IllegalArgumentException("RA already has an overlapping on-duty assignment");
        }

        // Create new on-duty assignment
        RAOnDuty onDuty = new RAOnDuty(ra, request.getStartTime(), request.getEndTime(), manager);

        // Add apartments if provided
        if (request.getApartmentIds() != null && !request.getApartmentIds().isEmpty()) {
            for (Long apartmentId : request.getApartmentIds()) {
                Optional<Apartment> apartmentOptional = apartmentRepository.findById(apartmentId);
                if (apartmentOptional.isPresent()) {
                    onDuty.addApartment(apartmentOptional.get());
                }
            }
        }

        return raOnDutyRepository.save(onDuty);
    }

    /**
     * Update an existing on-duty assignment
     */
    public RAOnDuty updateOnDutyAssignment(Long id, RAOnDutyCreateRequest request) {
        Optional<RAOnDuty> existing = raOnDutyRepository.findById(id);
        if (existing.isEmpty()) {
            throw new IllegalArgumentException("On-duty assignment not found");
        }

        RAOnDuty onDuty = existing.get();

        // Validate new times
        if (request.getStartTime() != null && request.getEndTime() != null) {
            if (request.getStartTime().isAfter(request.getEndTime())) {
                throw new IllegalArgumentException("Start time must be before end time");
            }

            // Check for overlapping assignments (excluding this one)
            List<RAOnDuty> overlapping = raOnDutyRepository.findOverlappingAssignments(
                    onDuty.getRa(), request.getStartTime(), request.getEndTime()
            );
            overlapping = overlapping.stream()
                    .filter(o -> !o.getId().equals(id))
                    .collect(Collectors.toList());
            if (!overlapping.isEmpty()) {
                throw new IllegalArgumentException("RA has an overlapping on-duty assignment");
            }

            onDuty.setStartTime(request.getStartTime());
            onDuty.setEndTime(request.getEndTime());
        }

        // Update apartments if provided
        if (request.getApartmentIds() != null) {
            onDuty.getApartments().clear();
            for (Long apartmentId : request.getApartmentIds()) {
                Optional<Apartment> apartmentOptional = apartmentRepository.findById(apartmentId);
                if (apartmentOptional.isPresent()) {
                    onDuty.addApartment(apartmentOptional.get());
                }
            }
        }

        return raOnDutyRepository.save(onDuty);
    }

    /**
     * Get an on-duty assignment by ID
     */
    public Optional<RAOnDuty> getOnDutyAssignment(Long id) {
        return raOnDutyRepository.findById(id);
    }

    /**
     * Get all on-duty assignments
     */
    public List<RAOnDuty> getAllOnDutyAssignments() {
        return raOnDutyRepository.findAll();
    }

    /**
     * Get all active on-duty assignments
     */
    public List<RAOnDuty> getActiveOnDutyAssignments() {
        return raOnDutyRepository.findByStatus("ACTIVE");
    }

    /**
     * Get all on-duty assignments for a specific RA by ID
     */
    public List<RAOnDuty> getOnDutyAssignmentsByRa(Long raId) {
        Optional<User> userOptional = userRepository.findById(raId);
        if (userOptional.isEmpty()) {
            throw new IllegalArgumentException("RA user not found");
        }

        return raOnDutyRepository.findByRa(userOptional.get());
    }

    /**
     * Get all on-duty assignments for a specific RA by email (NEW - EMAIL-BASED)
     */
    public List<RAOnDuty> getOnDutyAssignmentsByRaEmail(String raEmail) {
        Optional<User> userOptional = userRepository.findByEmail(raEmail);
        if (userOptional.isEmpty()) {
            throw new IllegalArgumentException("RA user not found with email: " + raEmail);
        }

        return raOnDutyRepository.findByRa(userOptional.get());
    }

    /**
     * Get currently active on-duty RAs
     */
    public List<RAOnDuty> getCurrentlyOnDutyRAs() {
        return raOnDutyRepository.findCurrentlyOnDutyRAs();
    }

    /**
     * Get on-duty assignments within a date range
     */
    public List<RAOnDuty> getOnDutyAssignmentsByDateRange(LocalDateTime start, LocalDateTime end) {
        return raOnDutyRepository.findByDateRange(start, end);
    }

    /**
     * Get on-duty RA for a specific apartment
     */
    public Optional<RAOnDuty> getCurrentOnDutyRaForApartment(Long apartmentId) {
        return raOnDutyRepository.findCurrentOnDutyRaForApartment(apartmentId);
    }

    /**
     * Delete an on-duty assignment
     */
    public void deleteOnDutyAssignment(Long id) {
        Optional<RAOnDuty> existing = raOnDutyRepository.findById(id);
        if (existing.isEmpty()) {
            throw new IllegalArgumentException("On-duty assignment not found");
        }

        raOnDutyRepository.deleteById(id);
    }

    /**
     * Cancel an on-duty assignment (mark as cancelled instead of deleting)
     */
    public RAOnDuty cancelOnDutyAssignment(Long id) {
        Optional<RAOnDuty> existing = raOnDutyRepository.findById(id);
        if (existing.isEmpty()) {
            throw new IllegalArgumentException("On-duty assignment not found");
        }

        RAOnDuty onDuty = existing.get();
        onDuty.setStatus("CANCELLED");
        return raOnDutyRepository.save(onDuty);
    }

    /**
     * Convert RAOnDuty entity to DTO
     */
    public RAOnDutyDTO convertToDTO(RAOnDuty onDuty) {
        RAOnDutyDTO dto = new RAOnDutyDTO();
        dto.setId(onDuty.getId());
        dto.setRaId(onDuty.getRa().getId());
        dto.setRaName(onDuty.getRa().getName());
        dto.setRaEmail(onDuty.getRa().getEmail());
        dto.setStartTime(onDuty.getStartTime());
        dto.setEndTime(onDuty.getEndTime());
        dto.setStatus(onDuty.getStatus());
        dto.setCreatedAt(onDuty.getCreatedAt());
        dto.setUpdatedAt(onDuty.getUpdatedAt());
        dto.setCreatedById(onDuty.getCreatedBy().getId());
        dto.setCreatedByName(onDuty.getCreatedBy().getName());

        // Add apartment information
        List<Long> apartmentIds = onDuty.getApartments().stream()
                .map(Apartment::getId)
                .collect(Collectors.toList());
        List<String> apartmentNumbers = onDuty.getApartments().stream()
                .map(Apartment::getApartmentNumber)
                .collect(Collectors.toList());
        dto.setApartmentIds(apartmentIds);
        dto.setApartmentNumbers(apartmentNumbers);

        return dto;
    }

    /**
     * Convert list of RAOnDuty entities to DTOs
     */
    public List<RAOnDutyDTO> convertToDTOList(List<RAOnDuty> assignments) {
        return assignments.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Check if a specific RA is currently on duty by ID
     */
    public boolean isRACurrentlyOnDuty(Long raId) {
        Optional<User> userOptional = userRepository.findById(raId);
        if (userOptional.isEmpty()) {
            return false;
        }

        LocalDateTime now = LocalDateTime.now();
        List<RAOnDuty> currentAssignments = raOnDutyRepository.findByRaAndStatus(userOptional.get(), "ACTIVE")
                .stream()
                .filter(a -> a.getStartTime().isBefore(now) && a.getEndTime().isAfter(now))
                .collect(Collectors.toList());
        return !currentAssignments.isEmpty();
    }

    /**
     * Check if a specific RA is currently on duty by email (NEW - EMAIL-BASED)
     */
    public boolean isRACurrentlyOnDutyByEmail(String raEmail) {
        Optional<User> userOptional = userRepository.findByEmail(raEmail);
        if (userOptional.isEmpty()) {
            return false;
        }

        LocalDateTime now = LocalDateTime.now();
        List<RAOnDuty> currentAssignments = raOnDutyRepository.findByRaAndStatus(userOptional.get(), "ACTIVE")
                .stream()
                .filter(a -> a.getStartTime().isBefore(now) && a.getEndTime().isAfter(now))
                .collect(Collectors.toList());
        return !currentAssignments.isEmpty();
    }

    /**
     * Create on-duty assignment where RA is the creator (self-assignment)
     */
    public RAOnDuty createOnDutyAssignmentBySelf(RAOnDutyCreateRequest request, User ra) {
        // Validate request
        if (request.getStartTime() == null || request.getEndTime() == null) {
            throw new IllegalArgumentException("Start time and end time cannot be null");
        }

        if (request.getStartTime().isAfter(request.getEndTime())) {
            throw new IllegalArgumentException("Start time must be before end time");
        }

        if (request.getStartTime().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Cannot create on-duty assignment in the past");
        }

        // Check for overlapping assignments
        List<RAOnDuty> overlapping = raOnDutyRepository.findOverlappingAssignments(
                ra, request.getStartTime(), request.getEndTime()
        );
        if (!overlapping.isEmpty()) {
            throw new IllegalArgumentException("You already have an overlapping on-duty assignment");
        }

        // Create new on-duty assignment with RA as creator (self-assignment)
        RAOnDuty onDuty = new RAOnDuty(ra, request.getStartTime(), request.getEndTime(), ra);

        // Add apartments if provided
        if (request.getApartmentIds() != null && !request.getApartmentIds().isEmpty()) {
            for (Long apartmentId : request.getApartmentIds()) {
                Optional<Apartment> apartmentOptional = apartmentRepository.findById(apartmentId);
                if (apartmentOptional.isPresent()) {
                    onDuty.addApartment(apartmentOptional.get());
                }
            }
        }

        return raOnDutyRepository.save(onDuty);
    }
}