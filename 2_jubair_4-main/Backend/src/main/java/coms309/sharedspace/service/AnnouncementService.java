package coms309.sharedspace.service;

import coms309.sharedspace.model.Announcement;
import coms309.sharedspace.model.AnnouncementApartment;
import coms309.sharedspace.model.Apartment;
import coms309.sharedspace.model.User;
import coms309.sharedspace.repository.AnnouncementRepository;
import coms309.sharedspace.repository.AnnouncementApartmentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class AnnouncementService {

    @Autowired
    private AnnouncementRepository announcementRepository;

    @Autowired
    private AnnouncementApartmentRepository announcementApartmentRepository;

    @Transactional
    public Announcement createAnnouncement(String title, String content, User createdBy, LocalDateTime expiryDate) {
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Title cannot be empty");
        }
        if (content == null || content.trim().isEmpty()) {
            throw new IllegalArgumentException("Content cannot be empty");
        }
        if (createdBy == null) {
            throw new IllegalArgumentException("Creator cannot be null");
        }

        Announcement announcement = new Announcement(title, content, createdBy);
        if (expiryDate != null) {
            announcement.setExpiryDate(expiryDate);
        }

        return announcementRepository.save(announcement);
    }

    @Transactional
    public void linkAnnouncementToApartment(Announcement announcement, Apartment apartment) {
        if (announcement == null) {
            throw new IllegalArgumentException("Announcement cannot be null");
        }
        if (apartment == null) {
            throw new IllegalArgumentException("Apartment cannot be null");
        }

        // Check if link already exists
        Optional<AnnouncementApartment> existing = announcementApartmentRepository.findByAnnouncementAndApartment(announcement, apartment);
        if (existing.isEmpty()) {
            AnnouncementApartment link = new AnnouncementApartment(announcement, apartment);
            announcementApartmentRepository.save(link);
        }
    }

    @Transactional
    public void linkAnnouncementToApartments(Announcement announcement, List<Apartment> apartments) {
        for (Apartment apartment : apartments) {
            linkAnnouncementToApartment(announcement, apartment);
        }
    }

    @Transactional(readOnly = true)
    public List<Announcement> getAnnouncementsByApartment(Apartment apartment) {
        List<AnnouncementApartment> links = announcementApartmentRepository.findByApartment(apartment);
        return links.stream()
                .map(AnnouncementApartment::getAnnouncement)
                .sorted((a1, a2) -> {
                    // Sort by pinned status first, then by created date descending
                    if (a1.isPinned() != a2.isPinned()) {
                        return a1.isPinned() ? -1 : 1;
                    }
                    return a2.getCreatedDate().compareTo(a1.getCreatedDate());
                })
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<Announcement> getAnnouncementsByCreator(User creator) {
        return announcementRepository.findByCreatedByOrderByPinnedDescCreatedDateDesc(creator);
    }

    @Transactional(readOnly = true)
    public Optional<Announcement> getAnnouncementById(Long id) {
        return announcementRepository.findById(id);
    }

    @Transactional
    public Announcement updateAnnouncement(Long id, String title, String content, LocalDateTime expiryDate) {
        Optional<Announcement> announcementOptional = announcementRepository.findById(id);
        if (announcementOptional.isEmpty()) {
            throw new IllegalArgumentException("Announcement not found with ID: " + id);
        }

        Announcement announcement = announcementOptional.get();
        if (title != null && !title.trim().isEmpty()) {
            announcement.setTitle(title);
        }
        if (content != null && !content.trim().isEmpty()) {
            announcement.setContent(content);
        }
        announcement.setExpiryDate(expiryDate);
        announcement.setUpdatedDate(LocalDateTime.now());

        return announcementRepository.save(announcement);
    }

    @Transactional
    public void deleteAnnouncement(Long id) {
        announcementRepository.deleteById(id);
    }

    @Transactional
    public Announcement togglePinAnnouncement(Long id) {
        Optional<Announcement> announcementOptional = announcementRepository.findById(id);
        if (announcementOptional.isEmpty()) {
            throw new IllegalArgumentException("Announcement not found with ID: " + id);
        }

        Announcement announcement = announcementOptional.get();
        announcement.setPinned(!announcement.isPinned());
        announcement.setUpdatedDate(LocalDateTime.now());

        return announcementRepository.save(announcement);
    }

    @Transactional(readOnly = true)
    public boolean isUserRAForApartment(User user, Apartment apartment) {
        return apartment.getResidentAssistant() != null &&
               apartment.getResidentAssistant().getId().equals(user.getId());
    }

    @Transactional(readOnly = true)
    public boolean isUserInApartment(User user, Apartment apartment) {
        return apartment.getRoommates() != null &&
               apartment.getRoommates().stream()
                   .anyMatch(roommate -> roommate.getId().equals(user.getId()));
    }
}

