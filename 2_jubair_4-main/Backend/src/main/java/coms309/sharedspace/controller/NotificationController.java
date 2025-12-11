package coms309.sharedspace.controller;

import coms309.sharedspace.dto.NotificationDTO;
import coms309.sharedspace.dto.NotificationSettingsDTO;
import coms309.sharedspace.model.Notification;
import coms309.sharedspace.model.User;
import coms309.sharedspace.repository.NotificationRepository;
import coms309.sharedspace.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/notifications")
public class NotificationController {

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private UserRepository userRepository;

    /**
     * Get all notifications for a user by email
     */
    @GetMapping("/user/{userEmail}")
    public ResponseEntity<?> getNotificationsByUser(@PathVariable String userEmail) {
        Optional<User> userOptional = userRepository.findByEmail(userEmail);
        if (userOptional.isEmpty()) {
            return ResponseEntity.status(404).body("User not found with email: " + userEmail);
        }

        User user = userOptional.get();
        List<Notification> notifications = notificationRepository.findByRecipientOrderByCreatedDateDesc(user);
        List<NotificationDTO> notificationDTOs = notifications.stream().map(NotificationDTO::new).collect(Collectors.toList());
        return ResponseEntity.ok(notificationDTOs);
    }

    /**
     * Get unread notifications for a user by email
     */
    @GetMapping("/user/{userEmail}/unread")
    public ResponseEntity<?> getUnreadNotificationsByUser(@PathVariable String userEmail) {
        Optional<User> userOptional = userRepository.findByEmail(userEmail);
        if (userOptional.isEmpty()) {
            return ResponseEntity.status(404).body("User not found with email: " + userEmail);
        }

        User user = userOptional.get();
        List<Notification> notifications = notificationRepository.findByRecipientAndIsReadOrderByCreatedDateDesc(user, false);
        List<NotificationDTO> notificationDTOs = notifications.stream().map(NotificationDTO::new).collect(Collectors.toList());
        return ResponseEntity.ok(notificationDTOs);
    }

    /**
     * Mark a notification as read
     */
    @PutMapping("/{notificationId}/read")
    public ResponseEntity<?> markNotificationAsRead(@PathVariable Long notificationId) {
        Optional<Notification> notificationOptional = notificationRepository.findById(notificationId);
        if (notificationOptional.isEmpty()) {
            return ResponseEntity.status(404).body("Notification not found with ID: " + notificationId);
        }

        Notification notification = notificationOptional.get();
        notification.setRead(true);
        notificationRepository.save(notification);

        return ResponseEntity.ok(new NotificationDTO(notification));
    }

    /**
     * Mark all notifications as read for a user
     */
    @PutMapping("/user/{userEmail}/read-all")
    public ResponseEntity<?> markAllNotificationsAsRead(@PathVariable String userEmail) {
        Optional<User> userOptional = userRepository.findByEmail(userEmail);
        if (userOptional.isEmpty()) {
            return ResponseEntity.status(404).body("User not found with email: " + userEmail);
        }

        User user = userOptional.get();
        List<Notification> unreadNotifications = notificationRepository.findByRecipientAndIsReadOrderByCreatedDateDesc(user, false);
        for (Notification notification : unreadNotifications) {
            notification.setRead(true);
            notificationRepository.save(notification);
        }

        return ResponseEntity.ok("All notifications marked as read");
    }

    /**
     * Delete a notification
     */
    @DeleteMapping("/{notificationId}")
    public ResponseEntity<?> deleteNotification(@PathVariable Long notificationId) {
        Optional<Notification> notificationOptional = notificationRepository.findById(notificationId);
        if (notificationOptional.isEmpty()) {
            return ResponseEntity.status(404).body("Notification not found with ID: " + notificationId);
        }

        notificationRepository.deleteById(notificationId);
        return ResponseEntity.ok("Notification deleted successfully");
    }

    /**
     * Get notification settings for a user
     */
    @GetMapping("/settings/{userEmail}")
    public ResponseEntity<?> getNotificationSettings(@PathVariable String userEmail) {
        Optional<User> userOptional = userRepository.findByEmail(userEmail);
        if (userOptional.isEmpty()) {
            return ResponseEntity.status(404).body("User not found with email: " + userEmail);
        }

        User user = userOptional.get();
        NotificationSettingsDTO settings = new NotificationSettingsDTO(
                user.getEmail(),
                user.isNotifyChores(),
                user.isNotifyGroceries(),
                user.isNotifyMaintenance(),
                user.isEnableEmailNotifications()
        );
        return ResponseEntity.ok(settings);
    }

    /**
     * Update notification settings for a user
     */
    @PutMapping("/settings/{userEmail}")
    public ResponseEntity<?> updateNotificationSettings(
            @PathVariable String userEmail,
            @RequestBody NotificationSettingsDTO settings) {
        Optional<User> userOptional = userRepository.findByEmail(userEmail);
        if (userOptional.isEmpty()) {
            return ResponseEntity.status(404).body("User not found with email: " + userEmail);
        }

        User user = userOptional.get();
        user.setNotifyChores(settings.isNotifyChores());
        user.setNotifyGroceries(settings.isNotifyGroceries());
        user.setNotifyMaintenance(settings.isNotifyMaintenance());
        user.setEnableEmailNotifications(settings.isEnableEmailNotifications());
        userRepository.save(user);

        return ResponseEntity.ok(new NotificationSettingsDTO(
                user.getEmail(),
                user.isNotifyChores(),
                user.isNotifyGroceries(),
                user.isNotifyMaintenance(),
                user.isEnableEmailNotifications()
        ));
    }
}

