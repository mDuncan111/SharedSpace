package coms309.sharedspace.controller;

import coms309.sharedspace.dto.IssueReportCreateRequest;
import coms309.sharedspace.dto.IssueReportDTO;
import coms309.sharedspace.model.IssueReport;
import coms309.sharedspace.model.User;
import coms309.sharedspace.repository.UserRepository;
import coms309.sharedspace.service.IssueReportService;
import coms309.sharedspace.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/issue-reports")
@CrossOrigin(origins = "*")
public class IssueReportController {

    @Autowired
    private IssueReportService issueReportService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtUtil jwtUtil;

    /**
     * Create a new issue report
     * POST /api/issue-reports
     */
    @PostMapping
    public ResponseEntity<Object> createIssueReport(
            @RequestHeader(value = "Authorization", required = false) String token,
            @RequestBody IssueReportCreateRequest request) {
        try {
            if (token == null || !token.startsWith("Bearer ")) {
                return ResponseEntity.status(401).body("Unauthorized: Missing or invalid token");
            }

            String email = jwtUtil.extractEmail(token.substring(7));
            Optional<User> userOptional = userRepository.findByEmail(email);

            if (userOptional.isEmpty()) {
                return ResponseEntity.status(401).body("Unauthorized: User not found");
            }

            IssueReport report = issueReportService.createIssueReport(request, userOptional.get());
            IssueReportDTO dto = issueReportService.convertToDTO(report);
            return ResponseEntity.ok(dto);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error creating issue report: " + e.getMessage());
        }
    }

    /**
     * Get all issue reports
     * GET /api/issue-reports
     */
    @GetMapping
    public ResponseEntity<Object> getAllIssueReports() {
        try {
            List<IssueReport> reports = issueReportService.getAllIssueReports();
            List<IssueReportDTO> dtos = issueReportService.convertToDTOList(reports);
            return ResponseEntity.ok(dtos);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error retrieving issue reports: " + e.getMessage());
        }
    }

    /**
     * Get all active issue reports (OPEN and IN_PROGRESS)
     * GET /api/issue-reports/active
     */
    @GetMapping("/active")
    public ResponseEntity<Object> getActiveIssueReports() {
        try {
            List<IssueReport> reports = issueReportService.getActiveIssues();
            List<IssueReportDTO> dtos = issueReportService.convertToDTOList(reports);
            return ResponseEntity.ok(dtos);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error retrieving active issue reports: " + e.getMessage());
        }
    }

    /**
     * Get all urgent issue reports
     * GET /api/issue-reports/urgent
     */
    @GetMapping("/urgent")
    public ResponseEntity<Object> getUrgentIssueReports() {
        try {
            List<IssueReport> reports = issueReportService.getUrgentIssues();
            List<IssueReportDTO> dtos = issueReportService.convertToDTOList(reports);
            return ResponseEntity.ok(dtos);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error retrieving urgent issue reports: " + e.getMessage());
        }
    }

    /**
     * Get issue reports for a specific apartment
     * GET /api/issue-reports/apartment/{apartmentId}
     */
    @GetMapping("/apartment/{apartmentId}")
    public ResponseEntity<Object> getIssueReportsForApartment(@PathVariable Long apartmentId) {
        try {
            List<IssueReport> reports = issueReportService.getIssueReportsForApartment(apartmentId);
            List<IssueReportDTO> dtos = issueReportService.convertToDTOList(reports);
            return ResponseEntity.ok(dtos);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error retrieving issue reports for apartment: " + e.getMessage());
        }
    }

    /**
     * Get unresolved issue reports for a specific apartment
     * GET /api/issue-reports/apartment/{apartmentId}/unresolved
     */
    @GetMapping("/apartment/{apartmentId}/unresolved")
    public ResponseEntity<Object> getUnresolvedIssuesForApartment(@PathVariable Long apartmentId) {
        try {
            List<IssueReport> reports = issueReportService.getUnresolvedIssuesForApartment(apartmentId);
            List<IssueReportDTO> dtos = issueReportService.convertToDTOList(reports);
            return ResponseEntity.ok(dtos);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error retrieving unresolved issues: " + e.getMessage());
        }
    }

    /**
     * Get a specific issue report by ID
     * GET /api/issue-reports/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<Object> getIssueReport(@PathVariable Long id) {
        try {
            Optional<IssueReport> report = issueReportService.getIssueReport(id);
            if (report.isEmpty()) {
                return ResponseEntity.status(404).body("Issue report not found");
            }

            IssueReportDTO dto = issueReportService.convertToDTO(report.get());
            return ResponseEntity.ok(dto);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error retrieving issue report: " + e.getMessage());
        }
    }

    /**
     * Get issues assigned to current user
     * GET /api/issue-reports/assigned-to/me
     */
    @GetMapping("/assigned-to/me")
    public ResponseEntity<Object> getMyAssignedIssues(
            @RequestHeader(value = "Authorization", required = false) String token) {
        try {
            if (token == null || !token.startsWith("Bearer ")) {
                return ResponseEntity.status(401).body("Unauthorized: Missing or invalid token");
            }

            String email = jwtUtil.extractEmail(token.substring(7));
            Optional<User> userOptional = userRepository.findByEmail(email);

            if (userOptional.isEmpty()) {
                return ResponseEntity.status(401).body("Unauthorized: User not found");
            }

            List<IssueReport> reports = issueReportService.getIssuesAssignedTo(userOptional.get().getId());
            List<IssueReportDTO> dtos = issueReportService.convertToDTOList(reports);
            return ResponseEntity.ok(dtos);

        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error retrieving assigned issues: " + e.getMessage());
        }
    }

    /**
     * Get issues reported by current user
     * GET /api/issue-reports/reported-by/me
     */
    @GetMapping("/reported-by/me")
    public ResponseEntity<Object> getMyReportedIssues(
            @RequestHeader(value = "Authorization", required = false) String token) {
        try {
            if (token == null || !token.startsWith("Bearer ")) {
                return ResponseEntity.status(401).body("Unauthorized: Missing or invalid token");
            }

            String email = jwtUtil.extractEmail(token.substring(7));
            Optional<User> userOptional = userRepository.findByEmail(email);

            if (userOptional.isEmpty()) {
                return ResponseEntity.status(401).body("Unauthorized: User not found");
            }

            List<IssueReport> reports = issueReportService.getIssuesReportedBy(userOptional.get().getId());
            List<IssueReportDTO> dtos = issueReportService.convertToDTOList(reports);
            return ResponseEntity.ok(dtos);

        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error retrieving reported issues: " + e.getMessage());
        }
    }

    /**
     * Update an issue report
     * PUT /api/issue-reports/{id}
     */
    @PutMapping("/{id}")
    public ResponseEntity<Object> updateIssueReport(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String token,
            @RequestBody IssueReportCreateRequest request) {
        try {
            if (token == null || !token.startsWith("Bearer ")) {
                return ResponseEntity.status(401).body("Unauthorized: Missing or invalid token");
            }

            IssueReport updated = issueReportService.updateIssueReport(id, request);
            IssueReportDTO dto = issueReportService.convertToDTO(updated);
            return ResponseEntity.ok(dto);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error updating issue report: " + e.getMessage());
        }
    }

    /**
     * Assign an issue to a user (Manager only)
     * POST /api/issue-reports/{id}/assign/{userId}
     */
    @PostMapping("/{id}/assign/{userId}")
    public ResponseEntity<Object> assignIssue(
            @PathVariable Long id,
            @PathVariable Long userId,
            @RequestHeader(value = "Authorization", required = false) String token) {
        try {
            if (token == null || !token.startsWith("Bearer ")) {
                return ResponseEntity.status(401).body("Unauthorized: Missing or invalid token");
            }

            String email = jwtUtil.extractEmail(token.substring(7));
            Optional<User> managerOptional = userRepository.findByEmail(email);

            if (managerOptional.isEmpty() || !managerOptional.get().getRole().contains("RESIDENT_MANAGER")) {
                return ResponseEntity.status(403).body("Forbidden: Only managers can assign issues");
            }

            IssueReport assigned = issueReportService.assignIssue(id, userId);
            IssueReportDTO dto = issueReportService.convertToDTO(assigned);
            return ResponseEntity.ok(dto);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error assigning issue: " + e.getMessage());
        }
    }

    /**
     * Resolve an issue
     * POST /api/issue-reports/{id}/resolve
     */
    @PostMapping("/{id}/resolve")
    public ResponseEntity<Object> resolveIssue(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String token,
            @RequestBody Map<String, String> body) {
        try {
            if (token == null || !token.startsWith("Bearer ")) {
                return ResponseEntity.status(401).body("Unauthorized: Missing or invalid token");
            }

            String resolution = body.get("resolution");
            if (resolution == null || resolution.isEmpty()) {
                return ResponseEntity.badRequest().body("Resolution details required");
            }

            IssueReport resolved = issueReportService.resolveIssue(id, resolution);
            IssueReportDTO dto = issueReportService.convertToDTO(resolved);
            return ResponseEntity.ok(dto);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error resolving issue: " + e.getMessage());
        }
    }

    /**
     * Close an issue
     * POST /api/issue-reports/{id}/close
     */
    @PostMapping("/{id}/close")
    public ResponseEntity<Object> closeIssue(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String token) {
        try {
            if (token == null || !token.startsWith("Bearer ")) {
                return ResponseEntity.status(401).body("Unauthorized: Missing or invalid token");
            }

            IssueReport closed = issueReportService.closeIssue(id);
            IssueReportDTO dto = issueReportService.convertToDTO(closed);
            return ResponseEntity.ok(dto);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error closing issue: " + e.getMessage());
        }
    }

    /**
     * Delete an issue report (Manager only)
     * DELETE /api/issue-reports/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Object> deleteIssueReport(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String token) {
        try {
            if (token == null || !token.startsWith("Bearer ")) {
                return ResponseEntity.status(401).body("Unauthorized: Missing or invalid token");
            }

            String email = jwtUtil.extractEmail(token.substring(7));
            Optional<User> managerOptional = userRepository.findByEmail(email);

            if (managerOptional.isEmpty() || !managerOptional.get().getRole().contains("RESIDENT_MANAGER")) {
                return ResponseEntity.status(403).body("Forbidden: Only managers can delete issues");
            }

            issueReportService.deleteIssueReport(id);
            return ResponseEntity.ok("Issue report deleted successfully");

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error deleting issue report: " + e.getMessage());
        }
    }

    /**
     * Get issues by date range
     * GET /api/issue-reports/date-range?start=2025-01-01T10:00:00&end=2025-01-01T18:00:00
     */
    @GetMapping("/date-range")
    public ResponseEntity<Object> getIssuesByDateRange(
            @RequestParam String start,
            @RequestParam String end) {
        try {
            DateTimeFormatter formatter = DateTimeFormatter.ISO_DATE_TIME;
            LocalDateTime startTime = LocalDateTime.parse(start, formatter);
            LocalDateTime endTime = LocalDateTime.parse(end, formatter);
            List<IssueReport> reports = issueReportService.getIssuesByDateRange(startTime, endTime);
            List<IssueReportDTO> dtos = issueReportService.convertToDTOList(reports);
            return ResponseEntity.ok(dtos);

        } catch (Exception e) {
            return ResponseEntity.status(400).body("Error parsing date range: " + e.getMessage());
        }
    }
}
