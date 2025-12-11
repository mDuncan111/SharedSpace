package coms309.sharedspace.service;

import coms309.sharedspace.model.LostAndFound;
import coms309.sharedspace.model.Notification;
import coms309.sharedspace.model.User;
import coms309.sharedspace.repository.LostAndFoundRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class LostAndFoundService {

    @Autowired
    private LostAndFoundRepository lostAndFoundRepository;

    @Autowired
    private NotificationService notificationService;

    public LostAndFound createLostAndFound(String title, String description, String status,
                                          String category, String location, User createdBy) {
        LostAndFound post = new LostAndFound(title, description, status, category, location, createdBy);
        LostAndFound savedPost = lostAndFoundRepository.save(post);

        // Send notification to user's roommates (if they have an apartment)
        // This is optional since not all users may have apartments
        if (createdBy.getApartment() != null) {
            String notificationMessage = String.format(
                "%s posted a %s item: %s",
                createdBy.getName(),
                status.toLowerCase(),
                title
            );

            notificationService.sendNotificationToRoommates(
                createdBy.getApartment(),
                createdBy,
                notificationMessage,
                status.equals("LOST") ?
                    Notification.NotificationType.LOST_ITEM_POSTED :
                    Notification.NotificationType.FOUND_ITEM_POSTED
            );
        }

        return savedPost;
    }

    public Optional<LostAndFound> getLostAndFoundById(Long id) {
        return lostAndFoundRepository.findById(id);
    }

    public List<LostAndFound> getAllLostAndFound() {
        return lostAndFoundRepository.findAllByOrderByCreatedDateDesc();
    }

    public List<LostAndFound> getLostAndFoundByUser(User user) {
        return lostAndFoundRepository.findByCreatedByOrderByCreatedDateDesc(user);
    }

    public List<LostAndFound> getLostAndFoundByStatus(String status) {
        return lostAndFoundRepository.findByStatusOrderByCreatedDateDesc(status);
    }

    public List<LostAndFound> getUnresolvedLostAndFound() {
        return lostAndFoundRepository.findByResolvedFalseOrderByCreatedDateDesc();
    }

    public List<LostAndFound> getUnresolvedByStatus(String status) {
        return lostAndFoundRepository.findByStatusAndResolvedFalseOrderByCreatedDateDesc(status);
    }

    public List<LostAndFound> getLostAndFoundByCategory(String category) {
        return lostAndFoundRepository.findByCategoryOrderByCreatedDateDesc(category);
    }

    public List<LostAndFound> getLostAndFoundByCategoryAndStatus(String category, String status) {
        return lostAndFoundRepository.findByCategoryAndStatusOrderByCreatedDateDesc(category, status);
    }

    public List<LostAndFound> getUnresolvedByCategory(String category) {
        return lostAndFoundRepository.findByCategoryAndResolvedFalseOrderByCreatedDateDesc(category);
    }

    public List<LostAndFound> getUnresolvedByCategoryAndStatus(String category, String status) {
        return lostAndFoundRepository.findByCategoryAndStatusAndResolvedFalseOrderByCreatedDateDesc(category, status);
    }

    public List<String> getAllCategories() {
        return lostAndFoundRepository.findDistinctCategories();
    }

    public LostAndFound updateLostAndFound(Long id, String title, String description,
                                          String category, String location) {
        Optional<LostAndFound> postOptional = lostAndFoundRepository.findById(id);
        if (postOptional.isPresent()) {
            LostAndFound post = postOptional.get();
            if (title != null) {
                post.setTitle(title);
            }
            if (description != null) {
                post.setDescription(description);
            }
            if (category != null) {
                post.setCategory(category);
            }
            if (location != null) {
                post.setLocation(location);
            }
            post.setUpdatedDate(LocalDateTime.now());
            return lostAndFoundRepository.save(post);
        }
        return null;
    }

    public LostAndFound resolveLostAndFound(Long id, String resolvedNotes) {
        Optional<LostAndFound> postOptional = lostAndFoundRepository.findById(id);
        if (postOptional.isPresent()) {
            LostAndFound post = postOptional.get();
            post.setResolved(true);
            post.setResolvedDate(LocalDateTime.now());
            post.setResolvedNotes(resolvedNotes);
            return lostAndFoundRepository.save(post);
        }
        return null;
    }

    public void deleteLostAndFound(Long id) {
        Optional<LostAndFound> postOptional = lostAndFoundRepository.findById(id);
        if (postOptional.isPresent()) {
            lostAndFoundRepository.deleteById(id);
        }
    }
}

