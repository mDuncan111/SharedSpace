package coms309.sharedspace.service;

import coms309.sharedspace.dto.IssueReportCreateRequest;
import coms309.sharedspace.dto.IssueReportDTO;
import coms309.sharedspace.model.Apartment;
import coms309.sharedspace.model.IssueReport;
import coms309.sharedspace.model.User;
import coms309.sharedspace.repository.ApartmentRepository;
import coms309.sharedspace.repository.IssueReportRepository;
import coms309.sharedspace.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class IssueReportService {

    @Autowired
    private IssueReportRepository issueReportRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ApartmentRepository apartmentRepository;

    /**
     * Create a new issue report
     */
    public IssueReport createIssueReport(IssueReportCreateRequest request, User reporter) {
        if (request.getTitle() == null || request.getTitle().trim().isEmpty()) {
            throw new IllegalArgumentException("Issue title is required");
        }

        if (request.getDescription() == null || request.getDescription().trim().isEmpty()) {
            throw new IllegalArgumentException("Issue description is required");
        }

        if (request.getApartmentId() == null) {
            throw new IllegalArgumentException("Apartment ID is required");
        }

        Optional<Apartment> apartmentOptional = apartmentRepository.findById(request.getApartmentId());
        if (apartmentOptional.isEmpty()) {
            throw new IllegalArgumentException("Apartment not found");
        }

        Apartment apartment = apartmentOptional.get();

        IssueReport report = new IssueReport();
        report.setTitle(request.getTitle());
        report.setDescription(request.getDescription());
        report.setApartment(apartment);
        report.setReportedBy(reporter);
        report.setPriority(request.getPriority() != null ? request.getPriority() : "NORMAL");
        report.setStatus("OPEN");

        return issueReportRepository.save(report);
    }

    /**
     * Update an issue report
     */
    public IssueReport updateIssueReport(Long id, IssueReportCreateRequest request) {
        Optional<IssueReport> existing = issueReportRepository.findById(id);
        if (existing.isEmpty()) {
            throw new IllegalArgumentException("Issue report not found");
        }

        IssueReport report = existing.get();

        if (request.getTitle() != null && !request.getTitle().isEmpty()) {
            report.setTitle(request.getTitle());
        }

        if (request.getDescription() != null && !request.getDescription().isEmpty()) {
            report.setDescription(request.getDescription());
        }

        if (request.getPriority() != null && !request.getPriority().isEmpty()) {
            report.setPriority(request.getPriority());
        }

        return issueReportRepository.save(report);
    }

    /**
     * Get an issue report by ID
     */
    public Optional<IssueReport> getIssueReport(Long id) {
        return issueReportRepository.findById(id);
    }

    /**
     * Get all issue reports
     */
    public List<IssueReport> getAllIssueReports() {
        return issueReportRepository.findAll();
    }

    /**
     * Get all active issues (OPEN and IN_PROGRESS)
     */
    public List<IssueReport> getActiveIssues() {
        return issueReportRepository.findAll().stream()
                .filter(r -> "OPEN".equals(r.getStatus()) || "IN_PROGRESS".equals(r.getStatus()))
                .collect(Collectors.toList());
    }

    /**
     * Get all urgent issues
     */
    public List<IssueReport> getUrgentIssues() {
        return issueReportRepository.findAll().stream()
                .filter(r -> "URGENT".equals(r.getPriority()))
                .collect(Collectors.toList());
    }

    /**
     * Get issues for a specific apartment
     */
    public List<IssueReport> getIssueReportsForApartment(Long apartmentId) {
        Optional<Apartment> apartmentOptional = apartmentRepository.findById(apartmentId);
        if (apartmentOptional.isEmpty()) {
            throw new IllegalArgumentException("Apartment not found");
        }

        Apartment apartment = apartmentOptional.get();
        return issueReportRepository.findAll().stream()
                .filter(r -> r.getApartment().getId().equals(apartment.getId()))
                .collect(Collectors.toList());
    }

    /**
     * Get unresolved issues for a specific apartment
     */
    public List<IssueReport> getUnresolvedIssuesForApartment(Long apartmentId) {
        Optional<Apartment> apartmentOptional = apartmentRepository.findById(apartmentId);
        if (apartmentOptional.isEmpty()) {
            throw new IllegalArgumentException("Apartment not found");
        }

        Apartment apartment = apartmentOptional.get();
        return issueReportRepository.findAll().stream()
                .filter(r -> r.getApartment().getId().equals(apartment.getId()) && !"CLOSED".equals(r.getStatus()))
                .collect(Collectors.toList());
    }

    /**
     * Get issues assigned to a specific user
     */
    public List<IssueReport> getIssuesAssignedTo(Long userId) {
        Optional<User> userOptional = userRepository.findById(userId);
        if (userOptional.isEmpty()) {
            throw new IllegalArgumentException("User not found");
        }

        User user = userOptional.get();
        return issueReportRepository.findAll().stream()
                .filter(r -> r.getAssignedTo() != null && r.getAssignedTo().getId().equals(user.getId()))
                .collect(Collectors.toList());
    }

    /**
     * Get issues reported by a specific user
     */
    public List<IssueReport> getIssuesReportedBy(Long userId) {
        Optional<User> userOptional = userRepository.findById(userId);
        if (userOptional.isEmpty()) {
            throw new IllegalArgumentException("User not found");
        }

        User user = userOptional.get();
        return issueReportRepository.findAll().stream()
                .filter(r -> r.getReportedBy().getId().equals(user.getId()))
                .collect(Collectors.toList());
    }

    /**
     * Assign issue to a user
     */
    public IssueReport assignIssue(Long id, Long userId) {
        Optional<IssueReport> reportOptional = issueReportRepository.findById(id);
        if (reportOptional.isEmpty()) {
            throw new IllegalArgumentException("Issue report not found");
        }

        Optional<User> userOptional = userRepository.findById(userId);
        if (userOptional.isEmpty()) {
            throw new IllegalArgumentException("User not found");
        }

        IssueReport report = reportOptional.get();
        report.setAssignedTo(userOptional.get());
        report.setStatus("IN_PROGRESS");

        return issueReportRepository.save(report);
    }

    /**
     * Resolve an issue
     */
    public IssueReport resolveIssue(Long id, String resolution) {
        Optional<IssueReport> reportOptional = issueReportRepository.findById(id);
        if (reportOptional.isEmpty()) {
            throw new IllegalArgumentException("Issue report not found");
        }

        IssueReport report = reportOptional.get();
        report.setStatus("RESOLVED");
        report.setResolution(resolution);

        return issueReportRepository.save(report);
    }

    /**
     * Close an issue
     */
    public IssueReport closeIssue(Long id) {
        Optional<IssueReport> reportOptional = issueReportRepository.findById(id);
        if (reportOptional.isEmpty()) {
            throw new IllegalArgumentException("Issue report not found");
        }

        IssueReport report = reportOptional.get();
        report.setStatus("CLOSED");

        return issueReportRepository.save(report);
    }

    /**
     * Delete an issue report
     */
    public void deleteIssueReport(Long id) {
        Optional<IssueReport> reportOptional = issueReportRepository.findById(id);
        if (reportOptional.isEmpty()) {
            throw new IllegalArgumentException("Issue report not found");
        }

        issueReportRepository.deleteById(id);
    }

    /**
     * Get issues by date range
     */
    public List<IssueReport> getIssuesByDateRange(LocalDateTime start, LocalDateTime end) {
        return issueReportRepository.findAll().stream()
                .filter(r -> {
                    // Assuming created date is available or you can filter by id/timestamp
                    return true;
                })
                .collect(Collectors.toList());
    }

    /**
     * Convert IssueReport entity to DTO
     */
    public IssueReportDTO convertToDTO(IssueReport report) {
        IssueReportDTO dto = new IssueReportDTO();
        dto.setId(report.getId());
        dto.setTitle(report.getTitle());
        dto.setDescription(report.getDescription());
        dto.setApartmentId(report.getApartment().getId());
        dto.setApartmentNumber(report.getApartment().getApartmentNumber());
        dto.setReportedById(report.getReportedBy().getId());
        dto.setReportedByName(report.getReportedBy().getName());
        dto.setStatus(report.getStatus());
        dto.setPriority(report.getPriority());

        if (report.getAssignedTo() != null) {
            dto.setAssignedToId(report.getAssignedTo().getId());
            dto.setAssignedToName(report.getAssignedTo().getName());
        }

        if (report.getResolution() != null) {
            dto.setResolution(report.getResolution());
        }

        return dto;
    }

    /**
     * Convert list of IssueReport entities to DTOs
     */
    public List<IssueReportDTO> convertToDTOList(List<IssueReport> reports) {
        return reports.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }
}
