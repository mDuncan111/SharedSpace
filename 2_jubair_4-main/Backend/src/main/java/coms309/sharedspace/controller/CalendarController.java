package coms309.sharedspace.controller;

import coms309.sharedspace.dto.CalendarEventDTO;
import coms309.sharedspace.model.Apartment;
import coms309.sharedspace.model.CalendarEvent;
import coms309.sharedspace.model.Chore;
import coms309.sharedspace.model.Grocery;
import coms309.sharedspace.model.User;
import coms309.sharedspace.repository.ApartmentRepository;
import coms309.sharedspace.repository.CalendarEventRepository;
import coms309.sharedspace.repository.ChoreRepository;
import coms309.sharedspace.repository.GroceryRepository;
import coms309.sharedspace.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import coms309.sharedspace.service.RAOnDutyService;
import coms309.sharedspace.model.RAOnDuty;
import coms309.sharedspace.dto.RAOnDutyDTO;
import java.util.stream.Collectors;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/calendar")
public class CalendarController {

    @Autowired
    private ChoreRepository choreRepository;

    @Autowired
    private GroceryRepository groceryRepository;

    @Autowired
    private ApartmentRepository apartmentRepository;

    @Autowired
    private CalendarEventRepository calendarEventRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RAOnDutyService raOnDutyService;

    @GetMapping("/apartment/{apartmentNumber}/pending")
    public ResponseEntity<?> getPendingEvents(@PathVariable String apartmentNumber) {
        // Find the apartment
        Apartment apartment = apartmentRepository.findByApartmentNumber(apartmentNumber)
                .orElse(null);

        if (apartment == null) {
            return ResponseEntity.notFound().build();
        }

        List<CalendarEventDTO> events = new ArrayList<>();

        // Get pending chores
        List<Chore> pendingChores = choreRepository.findByApartmentAndStatusOrderByDueDateAsc(apartment, "PENDING");
        for (Chore chore : pendingChores) {
            CalendarEventDTO dto = new CalendarEventDTO();
            dto.setId(chore.getId());
            dto.setType("CHORE");
            dto.setTitle(chore.getTitle());
            dto.setDescription(chore.getDescription());
            dto.setDueDate(chore.getDueDate() != null ? chore.getDueDate().toString() : null);
            dto.setCreatedDate(chore.getCreatedDate() != null ? chore.getCreatedDate().toString() : null);
            dto.setStatus(chore.getStatus());
            dto.setPoints(chore.getPoints());
            dto.setCompletedDate(chore.getCompletedDate() != null ? chore.getCompletedDate().toString() : null);

            if (chore.getAddedBy() != null) {
                dto.setAddedByEmail(chore.getAddedBy().getEmail());
                dto.setAddedByName(chore.getAddedBy().getName());
            }

            events.add(dto);
        }

        // Get unpurchased groceries (pending groceries)
        List<Grocery> pendingGroceries = groceryRepository.findByApartmentAndPurchasedOrderByCreatedDateAsc(apartment, false);
        for (Grocery grocery : pendingGroceries) {
            CalendarEventDTO dto = new CalendarEventDTO();
            dto.setId(grocery.getId());
            dto.setType("GROCERY");
            dto.setTitle(grocery.getItemName());
            dto.setDescription(grocery.getNotes());
            dto.setDueDate(grocery.getDueDate() != null ? grocery.getDueDate().toString() : null);
            dto.setCreatedDate(grocery.getCreatedDate() != null ? grocery.getCreatedDate().toString() : null);
            dto.setStatus(grocery.isPurchased() ? "COMPLETED" : "PENDING");
            dto.setItemName(grocery.getItemName());
            dto.setQuantity(grocery.getQuantity());
            dto.setUnit(grocery.getUnit());
            dto.setPurchased(grocery.isPurchased());
            dto.setPrice(grocery.getPrice());
            dto.setPurchasedDate(grocery.getPurchasedDate() != null ? grocery.getPurchasedDate().toString() : null);
            dto.setNotes(grocery.getNotes());

            if (grocery.getAddedBy() != null) {
                dto.setAddedByEmail(grocery.getAddedBy().getEmail());
                dto.setAddedByName(grocery.getAddedBy().getName());
            }

            events.add(dto);
        }

        // Get calendar events for this apartment
        List<CalendarEvent> calendarEvents = calendarEventRepository.findByApartmentOrderByEventDateTimeAsc(apartment);
        for (CalendarEvent calendarEvent : calendarEvents) {
            CalendarEventDTO dto = new CalendarEventDTO();
            dto.setId(calendarEvent.getId());
            // Determine event type based on creator role
            String eventType = "RESIDENT_ASSISTANT".equalsIgnoreCase(calendarEvent.getCreatedBy().getRole()) ? "RA_EVENT" : "ROOMMATE_EVENT";
            dto.setType(eventType);
            dto.setTitle(calendarEvent.getName());
            dto.setDescription(calendarEvent.getDescription());
            dto.setDueDate(calendarEvent.getEventDateTime() != null ? calendarEvent.getEventDateTime().toString() : null);
            dto.setCreatedDate(calendarEvent.getCreatedDate() != null ? calendarEvent.getCreatedDate().toString() : null);
            dto.setStatus("PENDING");

            if (calendarEvent.getCreatedBy() != null) {
                dto.setAddedByEmail(calendarEvent.getCreatedBy().getEmail());
                dto.setAddedByName(calendarEvent.getCreatedBy().getName());
            }

            events.add(dto);
        }

        // Sort all events by due date (null dates go to the end)
        events.sort(Comparator.comparing(CalendarEventDTO::getDueDate,
                Comparator.nullsLast(Comparator.naturalOrder())));

        return ResponseEntity.ok(events);
    }

    @GetMapping("/apartment/{apartmentNumber}/all")
    public ResponseEntity<?> getAllEvents(@PathVariable String apartmentNumber) {
        // Find the apartment
        Apartment apartment = apartmentRepository.findByApartmentNumber(apartmentNumber)
                .orElse(null);

        if (apartment == null) {
            return ResponseEntity.notFound().build();
        }

        List<CalendarEventDTO> events = new ArrayList<>();

        // Get all chores
        List<Chore> chores = choreRepository.findByApartment(apartment);
        for (Chore chore : chores) {
            CalendarEventDTO dto = new CalendarEventDTO();
            dto.setId(chore.getId());
            dto.setType("CHORE");
            dto.setTitle(chore.getTitle());
            dto.setDescription(chore.getDescription());
            dto.setDueDate(chore.getDueDate() != null ? chore.getDueDate().toString() : null);
            dto.setCreatedDate(chore.getCreatedDate() != null ? chore.getCreatedDate().toString() : null);
            dto.setStatus(chore.getStatus());
            dto.setPoints(chore.getPoints());
            dto.setCompletedDate(chore.getCompletedDate() != null ? chore.getCompletedDate().toString() : null);

            if (chore.getAddedBy() != null) {
                dto.setAddedByEmail(chore.getAddedBy().getEmail());
                dto.setAddedByName(chore.getAddedBy().getName());
            }

            events.add(dto);
        }

        // Get all groceries
        List<Grocery> groceries = groceryRepository.findByApartment(apartment);
        for (Grocery grocery : groceries) {
            CalendarEventDTO dto = new CalendarEventDTO();
            dto.setId(grocery.getId());
            dto.setType("GROCERY");
            dto.setTitle(grocery.getItemName());
            dto.setDescription(grocery.getNotes());
            dto.setDueDate(grocery.getDueDate() != null ? grocery.getDueDate().toString() : null);
            dto.setCreatedDate(grocery.getCreatedDate() != null ? grocery.getCreatedDate().toString() : null);
            dto.setStatus(grocery.isPurchased() ? "COMPLETED" : "PENDING");
            dto.setItemName(grocery.getItemName());
            dto.setQuantity(grocery.getQuantity());
            dto.setUnit(grocery.getUnit());
            dto.setPurchased(grocery.isPurchased());
            dto.setPrice(grocery.getPrice());
            dto.setPurchasedDate(grocery.getPurchasedDate() != null ? grocery.getPurchasedDate().toString() : null);
            dto.setNotes(grocery.getNotes());

            if (grocery.getAddedBy() != null) {
                dto.setAddedByEmail(grocery.getAddedBy().getEmail());
                dto.setAddedByName(grocery.getAddedBy().getName());
            }

            events.add(dto);
        }

        // Get all calendar events for this apartment
        List<CalendarEvent> calendarEvents = calendarEventRepository.findByApartmentOrderByEventDateTimeAsc(apartment);
        for (CalendarEvent calendarEvent : calendarEvents) {
            CalendarEventDTO dto = new CalendarEventDTO();
            dto.setId(calendarEvent.getId());
            // Determine event type based on creator role
            String eventType = "RESIDENT_ASSISTANT".equalsIgnoreCase(calendarEvent.getCreatedBy().getRole()) ? "RA_EVENT" : "ROOMMATE_EVENT";
            dto.setType(eventType);
            dto.setTitle(calendarEvent.getName());
            dto.setDescription(calendarEvent.getDescription());
            dto.setDueDate(calendarEvent.getEventDateTime() != null ? calendarEvent.getEventDateTime().toString() : null);
            dto.setCreatedDate(calendarEvent.getCreatedDate() != null ? calendarEvent.getCreatedDate().toString() : null);
            dto.setStatus("PENDING");

            if (calendarEvent.getCreatedBy() != null) {
                dto.setAddedByEmail(calendarEvent.getCreatedBy().getEmail());
                dto.setAddedByName(calendarEvent.getCreatedBy().getName());
            }

            events.add(dto);
        }

        // Sort all events by due date (null dates go to the end)
        events.sort(Comparator.comparing(CalendarEventDTO::getDueDate,
                Comparator.nullsLast(Comparator.naturalOrder())));

        return ResponseEntity.ok(events);
    }

    // Create a calendar event (RA only) - visible to all roommates in apartments managed by the RA
    @PostMapping("/ra/event")
    public ResponseEntity<?> createCalendarEventForRA(@RequestBody Map<String, Object> requestBody) {
        // Validation
        if (!requestBody.containsKey("name") || requestBody.get("name").toString().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Event name is required");
        }

        if (!requestBody.containsKey("description") || requestBody.get("description").toString().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Event description is required");
        }

        if (!requestBody.containsKey("eventDateTime")) {
            return ResponseEntity.badRequest().body("Event date and time are required");
        }

        if (!requestBody.containsKey("raEmail")) {
            return ResponseEntity.badRequest().body("RA email is required");
        }

        String raEmail = requestBody.get("raEmail").toString();

        // Fetch RA user by email
        Optional<User> raOptional = userRepository.findByEmail(raEmail);
        if (raOptional.isEmpty()) {
            return ResponseEntity.status(404).body("User not found with email: " + raEmail);
        }

        User ra = raOptional.get();

        // Verify user is an RA
        if (!"RESIDENT_ASSISTANT".equalsIgnoreCase(ra.getRole())) {
            return ResponseEntity.status(403).body("User is not an RA and cannot create calendar events for apartments");
        }

        // Get all apartments managed by this RA
        List<Apartment> raApartments = apartmentRepository.findByResidentAssistantId(ra.getId());
        if (raApartments.isEmpty()) {
            return ResponseEntity.status(400).body("RA does not manage any apartments");
        }

        // Parse event date and time
        LocalDateTime eventDateTime;
        try {
            String dateTimeStr = requestBody.get("eventDateTime").toString();
            // Try to parse ISO 8601 format (e.g., "2025-11-10T14:30:00")
            eventDateTime = LocalDateTime.parse(dateTimeStr, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        } catch (DateTimeParseException e) {
            return ResponseEntity.badRequest().body("Invalid date-time format. Please use ISO 8601 format (e.g., 2025-11-10T14:30:00)");
        }

        List<CalendarEventDTO> createdEvents = new ArrayList<>();

        // Create calendar event for each apartment managed by the RA
        for (Apartment apartment : raApartments) {
            CalendarEvent calendarEvent = new CalendarEvent();
            calendarEvent.setName(requestBody.get("name").toString());
            calendarEvent.setDescription(requestBody.get("description").toString());
            calendarEvent.setEventDateTime(eventDateTime);
            calendarEvent.setApartment(apartment);
            calendarEvent.setCreatedBy(ra);

            calendarEventRepository.save(calendarEvent);

            // Convert to DTO
            CalendarEventDTO dto = new CalendarEventDTO();
            dto.setId(calendarEvent.getId());
            dto.setType("RA_EVENT");
            dto.setTitle(calendarEvent.getName());
            dto.setDescription(calendarEvent.getDescription());
            dto.setDueDate(calendarEvent.getEventDateTime().toString());
            dto.setCreatedDate(calendarEvent.getCreatedDate().toString());
            dto.setAddedByEmail(ra.getEmail());
            dto.setAddedByName(ra.getName());

            createdEvents.add(dto);
        }

        return ResponseEntity.ok(Map.of(
                "message", "Calendar event created successfully for " + raApartments.size() + " apartment(s)",
                "events", createdEvents
        ));
    }

    // Update a calendar event created by an RA
    @PutMapping("/ra/event/{eventId}")
    public ResponseEntity<?> updateRACalendarEvent(@PathVariable Long eventId,
                                                    @RequestBody Map<String, Object> requestBody) {
        // Validation
        if (!requestBody.containsKey("raEmail")) {
            return ResponseEntity.badRequest().body("RA email is required");
        }

        String raEmail = requestBody.get("raEmail").toString();

        // Fetch RA user by email
        Optional<User> raOptional = userRepository.findByEmail(raEmail);
        if (raOptional.isEmpty()) {
            return ResponseEntity.status(404).body("User not found with email: " + raEmail);
        }

        User ra = raOptional.get();

        // Verify user is an RA
        if (!"RESIDENT_ASSISTANT".equalsIgnoreCase(ra.getRole())) {
            return ResponseEntity.status(403).body("User is not an RA and cannot update calendar events");
        }

        // Fetch the calendar event
        Optional<CalendarEvent> eventOptional = calendarEventRepository.findById(eventId);
        if (eventOptional.isEmpty()) {
            return ResponseEntity.status(404).body("Calendar event not found with ID: " + eventId);
        }

        CalendarEvent event = eventOptional.get();

        // Verify the RA created the event
        if (!event.getCreatedBy().getId().equals(ra.getId())) {
            return ResponseEntity.status(403).body("You can only update events you created");
        }

        // Update fields if provided
        if (requestBody.containsKey("name") && !requestBody.get("name").toString().trim().isEmpty()) {
            event.setName(requestBody.get("name").toString());
        }

        if (requestBody.containsKey("description") && !requestBody.get("description").toString().trim().isEmpty()) {
            event.setDescription(requestBody.get("description").toString());
        }

        if (requestBody.containsKey("eventDateTime")) {
            try {
                String dateTimeStr = requestBody.get("eventDateTime").toString();
                LocalDateTime eventDateTime = LocalDateTime.parse(dateTimeStr, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
                event.setEventDateTime(eventDateTime);
            } catch (DateTimeParseException e) {
                return ResponseEntity.badRequest().body("Invalid date-time format. Please use ISO 8601 format (e.g., 2025-11-10T14:30:00)");
            }
        }

        calendarEventRepository.save(event);

        // Convert to DTO
        CalendarEventDTO dto = new CalendarEventDTO();
        dto.setId(event.getId());
        dto.setType("RA_EVENT");
        dto.setTitle(event.getName());
        dto.setDescription(event.getDescription());
        dto.setDueDate(event.getEventDateTime() != null ? event.getEventDateTime().toString() : null);
        dto.setCreatedDate(event.getCreatedDate() != null ? event.getCreatedDate().toString() : null);
        dto.setAddedByEmail(ra.getEmail());
        dto.setAddedByName(ra.getName());

        return ResponseEntity.ok(Map.of(
                "message", "Calendar event updated successfully",
                "event", dto
        ));
    }

    // Create a calendar event for roommates - visible to all roommates in the same apartment
    @PostMapping("/roommate/event")
    public ResponseEntity<?> createCalendarEventForRoommate(@RequestBody Map<String, Object> requestBody) {
        // Validation
        if (!requestBody.containsKey("name") || requestBody.get("name").toString().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Event name is required");
        }

        if (!requestBody.containsKey("description") || requestBody.get("description").toString().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Event description is required");
        }

        if (!requestBody.containsKey("eventDateTime")) {
            return ResponseEntity.badRequest().body("Event date and time are required");
        }

        if (!requestBody.containsKey("roommateEmail")) {
            return ResponseEntity.badRequest().body("Roommate email is required");
        }

        String roommateEmail = requestBody.get("roommateEmail").toString();

        // Fetch roommate user by email
        Optional<User> roommateOptional = userRepository.findByEmail(roommateEmail);
        if (roommateOptional.isEmpty()) {
            return ResponseEntity.status(404).body("User not found with email: " + roommateEmail);
        }

        User roommate = roommateOptional.get();

        // Verify user is a roommate (not an RA)
        if ("RESIDENT_ASSISTANT".equalsIgnoreCase(roommate.getRole())) {
            return ResponseEntity.status(403).body("RAs should use the /ra/event endpoint");
        }

        // Get the apartment of this roommate
        Apartment apartment = roommate.getApartment();
        if (apartment == null) {
            return ResponseEntity.status(400).body("Roommate is not assigned to an apartment");
        }

        // Parse event date and time
        LocalDateTime eventDateTime;
        try {
            String dateTimeStr = requestBody.get("eventDateTime").toString();
            // Try to parse ISO 8601 format (e.g., "2025-11-10T14:30:00")
            eventDateTime = LocalDateTime.parse(dateTimeStr, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        } catch (DateTimeParseException e) {
            return ResponseEntity.badRequest().body("Invalid date-time format. Please use ISO 8601 format (e.g., 2025-11-10T14:30:00)");
        }

        // Create calendar event for the apartment
        CalendarEvent calendarEvent = new CalendarEvent();
        calendarEvent.setName(requestBody.get("name").toString());
        calendarEvent.setDescription(requestBody.get("description").toString());
        calendarEvent.setEventDateTime(eventDateTime);
        calendarEvent.setApartment(apartment);
        calendarEvent.setCreatedBy(roommate);

        calendarEventRepository.save(calendarEvent);

        // Convert to DTO
        CalendarEventDTO dto = new CalendarEventDTO();
        dto.setId(calendarEvent.getId());
        dto.setType("ROOMMATE_EVENT");
        dto.setTitle(calendarEvent.getName());
        dto.setDescription(calendarEvent.getDescription());
        dto.setDueDate(calendarEvent.getEventDateTime().toString());
        dto.setCreatedDate(calendarEvent.getCreatedDate().toString());
        dto.setAddedByEmail(roommate.getEmail());
        dto.setAddedByName(roommate.getName());

        return ResponseEntity.ok(Map.of(
                "message", "Calendar event created successfully for apartment " + apartment.getApartmentNumber(),
                "event", dto
        ));
    }

    // Get all calendar events created by a roommate for their apartment
    @GetMapping("/roommate/events")
    public ResponseEntity<?> getRoommateCalendarEvents(@RequestParam String roommateEmail) {
        // Fetch roommate user by email
        Optional<User> roommateOptional = userRepository.findByEmail(roommateEmail);
        if (roommateOptional.isEmpty()) {
            return ResponseEntity.status(404).body("User not found with email: " + roommateEmail);
        }

        User roommate = roommateOptional.get();

        // Verify user is a roommate (not an RA)
        if ("RESIDENT_ASSISTANT".equalsIgnoreCase(roommate.getRole())) {
            return ResponseEntity.status(403).body("RAs should use the /ra/events endpoint");
        }

        // Get the apartment of this roommate
        Apartment apartment = roommate.getApartment();
        if (apartment == null) {
            return ResponseEntity.status(400).body("Roommate is not assigned to an apartment");
        }

        // Get all calendar events created by this roommate in their apartment
        List<CalendarEvent> calendarEvents = calendarEventRepository.findByApartmentAndCreatedBy(apartment, roommate);

        List<CalendarEventDTO> dtos = new ArrayList<>();
        for (CalendarEvent event : calendarEvents) {
            CalendarEventDTO dto = new CalendarEventDTO();
            dto.setId(event.getId());
            dto.setType("CALENDAR_EVENT");
            dto.setTitle(event.getName());
            dto.setDescription(event.getDescription());
            dto.setDueDate(event.getEventDateTime() != null ? event.getEventDateTime().toString() : null);
            dto.setCreatedDate(event.getCreatedDate() != null ? event.getCreatedDate().toString() : null);
            dto.setAddedByEmail(event.getCreatedBy().getEmail());
            dto.setAddedByName(event.getCreatedBy().getName());
            dtos.add(dto);
        }

        // Sort by event date time
        dtos.sort(Comparator.comparing(CalendarEventDTO::getDueDate,
                Comparator.nullsLast(Comparator.naturalOrder())));

        return ResponseEntity.ok(Map.of(
                "message", "Retrieved " + dtos.size() + " calendar event(s) for roommate",
                "events", dtos
        ));
    }

    // Get a specific calendar event by ID
    @GetMapping("/roommate/event/{eventId}")
    public ResponseEntity<?> getRoommateCalendarEvent(@PathVariable Long eventId, @RequestParam String roommateEmail) {
        // Fetch roommate user by email
        Optional<User> roommateOptional = userRepository.findByEmail(roommateEmail);
        if (roommateOptional.isEmpty()) {
            return ResponseEntity.status(404).body("User not found with email: " + roommateEmail);
        }

        User roommate = roommateOptional.get();

        // Get the apartment of this roommate
        Apartment apartment = roommate.getApartment();
        if (apartment == null) {
            return ResponseEntity.status(400).body("Roommate is not assigned to an apartment");
        }

        // Fetch the calendar event
        Optional<CalendarEvent> eventOptional = calendarEventRepository.findById(eventId);
        if (eventOptional.isEmpty()) {
            return ResponseEntity.status(404).body("Calendar event not found with ID: " + eventId);
        }

        CalendarEvent event = eventOptional.get();

        // Verify the event belongs to the roommate's apartment
        if (!event.getApartment().getId().equals(apartment.getId())) {
            return ResponseEntity.status(403).body("Calendar event does not belong to your apartment");
        }

        CalendarEventDTO dto = new CalendarEventDTO();
        dto.setId(event.getId());
        dto.setType("CALENDAR_EVENT");
        dto.setTitle(event.getName());
        dto.setDescription(event.getDescription());
        dto.setDueDate(event.getEventDateTime() != null ? event.getEventDateTime().toString() : null);
        dto.setCreatedDate(event.getCreatedDate() != null ? event.getCreatedDate().toString() : null);
        dto.setAddedByEmail(event.getCreatedBy().getEmail());
        dto.setAddedByName(event.getCreatedBy().getName());

        return ResponseEntity.ok(Map.of(
                "message", "Retrieved calendar event",
                "event", dto
        ));
    }

    // Update a calendar event created by a roommate
    @PutMapping("/roommate/event/{eventId}")
    public ResponseEntity<?> updateRoommateCalendarEvent(@PathVariable Long eventId,
                                                         @RequestBody Map<String, Object> requestBody,
                                                         @RequestParam String roommateEmail) {
        // Fetch roommate user by email
        Optional<User> roommateOptional = userRepository.findByEmail(roommateEmail);
        if (roommateOptional.isEmpty()) {
            return ResponseEntity.status(404).body("User not found with email: " + roommateEmail);
        }

        User roommate = roommateOptional.get();

        // Get the apartment of this roommate
        Apartment apartment = roommate.getApartment();
        if (apartment == null) {
            return ResponseEntity.status(400).body("Roommate is not assigned to an apartment");
        }

        // Fetch the calendar event
        Optional<CalendarEvent> eventOptional = calendarEventRepository.findById(eventId);
        if (eventOptional.isEmpty()) {
            return ResponseEntity.status(404).body("Calendar event not found with ID: " + eventId);
        }

        CalendarEvent event = eventOptional.get();

        // Verify the event belongs to the roommate's apartment
        if (!event.getApartment().getId().equals(apartment.getId())) {
            return ResponseEntity.status(403).body("Calendar event does not belong to your apartment");
        }

        // Verify the roommate is the creator of the event
        if (!event.getCreatedBy().getId().equals(roommate.getId())) {
            return ResponseEntity.status(403).body("You can only update events you created");
        }

        // Update fields if provided
        if (requestBody.containsKey("name") && !requestBody.get("name").toString().trim().isEmpty()) {
            event.setName(requestBody.get("name").toString());
        }

        if (requestBody.containsKey("description") && !requestBody.get("description").toString().trim().isEmpty()) {
            event.setDescription(requestBody.get("description").toString());
        }

        if (requestBody.containsKey("eventDateTime")) {
            try {
                String dateTimeStr = requestBody.get("eventDateTime").toString();
                LocalDateTime eventDateTime = LocalDateTime.parse(dateTimeStr, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
                event.setEventDateTime(eventDateTime);
            } catch (DateTimeParseException e) {
                return ResponseEntity.badRequest().body("Invalid date-time format. Please use ISO 8601 format (e.g., 2025-11-10T14:30:00)");
            }
        }

        calendarEventRepository.save(event);

        CalendarEventDTO dto = new CalendarEventDTO();
        dto.setId(event.getId());
        dto.setType("CALENDAR_EVENT");
        dto.setTitle(event.getName());
        dto.setDescription(event.getDescription());
        dto.setDueDate(event.getEventDateTime() != null ? event.getEventDateTime().toString() : null);
        dto.setCreatedDate(event.getCreatedDate() != null ? event.getCreatedDate().toString() : null);
        dto.setAddedByEmail(event.getCreatedBy().getEmail());
        dto.setAddedByName(event.getCreatedBy().getName());

        return ResponseEntity.ok(Map.of(
                "message", "Calendar event updated successfully",
                "event", dto
        ));
    }

    // Delete a calendar event created by a roommate
    @DeleteMapping("/roommate/event/{eventId}")
    public ResponseEntity<?> deleteRoommateCalendarEvent(@PathVariable Long eventId, @RequestParam String roommateEmail) {
        // Fetch roommate user by email
        Optional<User> roommateOptional = userRepository.findByEmail(roommateEmail);
        if (roommateOptional.isEmpty()) {
            return ResponseEntity.status(404).body("User not found with email: " + roommateEmail);
        }

        User roommate = roommateOptional.get();

        // Get the apartment of this roommate
        Apartment apartment = roommate.getApartment();
        if (apartment == null) {
            return ResponseEntity.status(400).body("Roommate is not assigned to an apartment");
        }

        // Fetch the calendar event
        Optional<CalendarEvent> eventOptional = calendarEventRepository.findById(eventId);
        if (eventOptional.isEmpty()) {
            return ResponseEntity.status(404).body("Calendar event not found with ID: " + eventId);
        }

        CalendarEvent event = eventOptional.get();

        // Verify the event belongs to the roommate's apartment
        if (!event.getApartment().getId().equals(apartment.getId())) {
            return ResponseEntity.status(403).body("Calendar event does not belong to your apartment");
        }

        // Verify the roommate is the creator of the event
        if (!event.getCreatedBy().getId().equals(roommate.getId())) {
            return ResponseEntity.status(403).body("You can only delete events you created");
        }

        calendarEventRepository.delete(event);

        return ResponseEntity.ok(Map.of(
                "message", "Calendar event deleted successfully",
                "eventId", eventId
        ));
    }

    // Get all calendar events created by an RA across all apartments they manage
    @GetMapping("/ra/events")
    public ResponseEntity<?> getAllRACalendarEvents(@RequestParam String raEmail) {
        // Validation
        if (raEmail == null || raEmail.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("RA email is required");
        }

        // Fetch RA user by email
        Optional<User> raOptional = userRepository.findByEmail(raEmail);
        if (raOptional.isEmpty()) {
            return ResponseEntity.status(404).body("User not found with email: " + raEmail);
        }

        User ra = raOptional.get();

        // Verify user is an RA
        if (!"RESIDENT_ASSISTANT".equalsIgnoreCase(ra.getRole())) {
            return ResponseEntity.status(403).body("User is not an RA");
        }

        // Get all apartments managed by this RA
        List<Apartment> raApartments = apartmentRepository.findByResidentAssistantId(ra.getId());
        if (raApartments.isEmpty()) {
            return ResponseEntity.ok(Map.of(
                    "message", "RA does not manage any apartments",
                    "events", new ArrayList<>()
            ));
        }

        List<CalendarEventDTO> allRAEvents = new ArrayList<>();

        // Get all calendar events created by the RA
        List<CalendarEvent> raEvents = calendarEventRepository.findByCreatedBy(ra);

        for (CalendarEvent event : raEvents) {
            CalendarEventDTO dto = new CalendarEventDTO();
            dto.setId(event.getId());
            dto.setType("RA_EVENT");
            dto.setTitle(event.getName());
            dto.setDescription(event.getDescription());
            dto.setDueDate(event.getEventDateTime() != null ? event.getEventDateTime().toString() : null);
            dto.setCreatedDate(event.getCreatedDate() != null ? event.getCreatedDate().toString() : null);
            dto.setAddedByEmail(ra.getEmail());
            dto.setAddedByName(ra.getName());

            allRAEvents.add(dto);
        }

        // Sort by event date time in ascending order
        allRAEvents.sort(Comparator.comparing(dto -> dto.getDueDate() != null ? dto.getDueDate() : ""));

        return ResponseEntity.ok(Map.of(
                "message", "Retrieved " + allRAEvents.size() + " calendar event(s) created by RA",
                "raEmail", raEmail,
                "apartmentCount", raApartments.size(),
                "eventCount", allRAEvents.size(),
                "events", allRAEvents
        ));
    }

    // Delete a calendar event created by an RA
    @DeleteMapping("/ra/event/{eventId}")
    public ResponseEntity<?> deleteRACalendarEvent(@PathVariable Long eventId,
                                                   @RequestParam String raEmail) {
        // Validation
        if (raEmail == null || raEmail.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("RA email is required");
        }

        // Fetch RA user by email
        Optional<User> raOptional = userRepository.findByEmail(raEmail);
        if (raOptional.isEmpty()) {
            return ResponseEntity.status(404).body("User not found with email: " + raEmail);
        }

        User ra = raOptional.get();

        // Verify user is an RA
        if (!"RESIDENT_ASSISTANT".equalsIgnoreCase(ra.getRole())) {
            return ResponseEntity.status(403).body("User is not an RA and cannot delete RA calendar events");
        }

        // Fetch the calendar event
        Optional<CalendarEvent> eventOptional = calendarEventRepository.findById(eventId);
        if (eventOptional.isEmpty()) {
            return ResponseEntity.status(404).body("Calendar event not found with ID: " + eventId);
        }

        CalendarEvent event = eventOptional.get();

        // Verify the RA created the event
        if (!event.getCreatedBy().getId().equals(ra.getId())) {
            return ResponseEntity.status(403).body("You can only delete events you created");
        }

        calendarEventRepository.delete(event);

        return ResponseEntity.ok(Map.of(
                "message", "Calendar event deleted successfully",
                "eventId", eventId,
                "eventName", event.getName()
        ));
    }

    /**
     * Get on-duty calendar events for RA
     * GET /calendar/ra-on-duty/{raId}
     */
    @GetMapping("/ra-on-duty/{raId}")
    public ResponseEntity<?> getRAOnDutyCalendar(
            @PathVariable Long raId,
            @RequestParam(required = false) String month) {
        try {
            List<RAOnDuty> assignments = raOnDutyService.getOnDutyAssignmentsByRa(raId);
            List<RAOnDutyDTO> dtos = raOnDutyService.convertToDTOList(assignments);
            return ResponseEntity.ok(dtos);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error retrieving RA on-duty calendar: " + e.getMessage());
        }
    }
}
