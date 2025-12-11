package coms309.sharedspace.service;

import coms309.sharedspace.model.Apartment;
import coms309.sharedspace.model.Notification;
import coms309.sharedspace.model.User;
import coms309.sharedspace.repository.NotificationRepository;
import coms309.sharedspace.websocket.NotificationWebSocketServer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class NotificationService {

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private EmailService emailService;

    @Transactional
    public void sendNotificationToRoommates(Apartment apartment, User sender, String message, Notification.NotificationType type) {
        if (apartment == null || sender == null) {
            System.err.println("Error: Cannot send notification with null apartment or sender");
            return;
        }

        List<User> roommates = apartment.getRoommates();
        if (roommates == null || roommates.isEmpty()) {
            System.err.println("Warning: No roommates found for apartment to notify");
            return;
        }

        for (User roommate : roommates) {
            if (roommate == null) {
                System.err.println("Warning: Null roommate encountered, skipping");
                continue;
            }

            try {
                if (!roommate.getEmail().equals(sender.getEmail()) && shouldSendNotification(roommate, type)) {
                    // Save notification to database
                    Notification notification = new Notification(message, type, roommate, apartment);
                    notificationRepository.save(notification);

                    // Send via WebSocket
                    String jsonMessage = String.format("{\"type\":\"%s\",\"message\":\"%s\",\"id\":%d}",
                            type.toString().toLowerCase(), message, notification.getId());
                    NotificationWebSocketServer.sendNotificationToUser(roommate.getEmail(), jsonMessage);

                    // Send email if user has email notifications enabled
                    if (roommate.isEnableEmailNotifications()) {
                        sendNotificationEmail(roommate, message, type);
                    }
                }
            } catch (Exception e) {
                System.err.println("Error sending notification to roommate " + roommate.getEmail() + ": " + e.getMessage());
                e.printStackTrace();
                // Continue with other roommates even if one fails
            }
        }
    }

    @Transactional
    public void sendMaintenanceRequestNotification(Apartment apartment, User sender, String message) {
        if (apartment == null || sender == null) {
            System.err.println("Error: Cannot send notification with null apartment or sender");
            return;
        }

        List<User> recipients = new ArrayList<>();

        // Add all roommates except the sender
        List<User> roommates = apartment.getRoommates();
        if (roommates != null) {
            for (User roommate : roommates) {
                if (roommate != null && !roommate.getEmail().equals(sender.getEmail())) {
                    recipients.add(roommate);
                }
            }
        }

        // Add the RA if exists and not the sender
        User ra = apartment.getResidentAssistant();
        if (ra != null && !ra.getEmail().equals(sender.getEmail())) {
            recipients.add(ra);
        }

        // Send to each recipient
        for (User recipient : recipients) {
            if (recipient == null) {
                System.err.println("Warning: Null recipient encountered, skipping");
                continue;
            }

            try {
                if (shouldSendNotification(recipient, Notification.NotificationType.MAINTENANCE_REQUEST_CREATED)) {
                    Notification notification = new Notification(message, Notification.NotificationType.MAINTENANCE_REQUEST_CREATED, recipient, apartment);
                    notificationRepository.save(notification);

                    String jsonMessage = String.format("{\"type\":\"maintenance_request_created\",\"message\":\"%s\",\"id\":%d}", message, notification.getId());
                    NotificationWebSocketServer.sendNotificationToUser(recipient.getEmail(), jsonMessage);

                    // Send email if user has email notifications enabled
                    if (recipient.isEnableEmailNotifications()) {
                        sendNotificationEmail(recipient, message, Notification.NotificationType.MAINTENANCE_REQUEST_CREATED);
                    }
                }
            } catch (Exception e) {
                System.err.println("Error sending maintenance notification to user " + recipient.getEmail() + ": " + e.getMessage());
                e.printStackTrace();
                // Continue with other recipients even if one fails
            }
        }
    }

    @Transactional
    public void sendNotificationToAllRoommates(Apartment apartment, String message, Notification.NotificationType type) {
        if (apartment == null) {
            System.err.println("Error: Cannot send notification to null apartment");
            return;
        }

        List<User> roommates = apartment.getRoommates();
        if (roommates == null || roommates.isEmpty()) {
            System.err.println("Warning: No roommates found for apartment to notify");
            return;
        }

        for (User roommate : roommates) {
            if (roommate == null) {
                System.err.println("Warning: Null roommate encountered, skipping");
                continue;
            }

            try {
                if (shouldSendNotification(roommate, type)) {
                    Notification notification = new Notification(message, type, roommate, apartment);
                    notificationRepository.save(notification);

                    String jsonMessage = String.format("{\"type\":\"%s\",\"message\":\"%s\",\"id\":%d}",
                            type.toString().toLowerCase(), message, notification.getId());
                    NotificationWebSocketServer.sendNotificationToUser(roommate.getEmail(), jsonMessage);

                    // Send email if user has email notifications enabled
                    if (roommate.isEnableEmailNotifications()) {
                        sendNotificationEmail(roommate, message, type);
                    }
                }
            } catch (Exception e) {
                System.err.println("Error sending notification to roommate " + (roommate.getEmail() != null ? roommate.getEmail() : "unknown") + ": " + e.getMessage());
                e.printStackTrace();
                // Continue with other roommates even if one fails
            }
        }
    }

    /**
     * Create and send notification to a specific user
     * Used for payment notifications and other general notifications
     */
    public Notification createNotification(String message, Notification.NotificationType type, User recipient, Apartment apartment) {
        // Check if user wants this type of notification
        if (recipient != null && !shouldSendNotification(recipient, type)) {
            System.out.println("Notification not sent to " + recipient.getEmail() + " - user has disabled " + type + " notifications");
            return null;
        }

        // Save notification to database
        Notification notification = new Notification(message, type, recipient, apartment);
        Notification savedNotification = notificationRepository.save(notification);

        // Send via WebSocket if user is connected
        if (recipient != null && recipient.getEmail() != null) {
            String jsonMessage = String.format("{\"type\":\"%s\",\"message\":\"%s\",\"id\":%d}",
                    type.toString().toLowerCase(), message, savedNotification.getId());
            NotificationWebSocketServer.sendNotificationToUser(recipient.getEmail(), jsonMessage);
        }

        // Send email if user has email notifications enabled
        if (recipient != null && recipient.isEnableEmailNotifications()) {
            sendNotificationEmail(recipient, message, type);
        }

        return savedNotification;
    }

    /**
     * Create notification without WebSocket (just database)
     */
    public Notification createNotificationNoWebSocket(String message, Notification.NotificationType type, User recipient, Apartment apartment) {
        Notification notification = new Notification(message, type, recipient, apartment);
        return notificationRepository.save(notification);
    }

    /**
     * Mark notification as read
     */
    public void markAsRead(Long notificationId) {
        notificationRepository.findById(notificationId).ifPresent(notification -> {
            notification.setRead(true);
            notificationRepository.save(notification);
        });
    }

    private boolean shouldSendNotification(User roommate, Notification.NotificationType type) {
        switch (type) {
            case CHORE_ADDED:
            case CHORE_REMOVED:
            case CHORE_UPDATED:
                return roommate.isNotifyChores();
            case GROCERY_ADDED:
            case GROCERY_REMOVED:
            case GROCERY_UPDATED:
                return roommate.isNotifyGroceries();
            case MAINTENANCE_REQUEST_CREATED:
            case MAINTENANCE_REQUEST_STATUS_UPDATED:
                return roommate.isNotifyMaintenance();
            default:
                return true; // For any other types, send by default
        }
    }

    /**
     * Send notification email based on type
     */
    private void sendNotificationEmail(User recipient, String message, Notification.NotificationType type) {
        if (recipient == null || recipient.getEmail() == null || !emailService.sendEmail(
                recipient.getEmail(),
                getEmailSubject(type),
                getEmailTemplate(type, message))) {
            // Log email sending failure but don't block the notification process
            System.err.println("Failed to send email notification to " + recipient.getEmail());
        }
    }

    /**
     * Get email subject based on notification type
     */
    private String getEmailSubject(Notification.NotificationType type) {
        switch (type) {
            case CHORE_ADDED:
                return "New Chore Added";
            case CHORE_REMOVED:
                return "Chore Removed";
            case CHORE_UPDATED:
                return "Chore Updated";
            case GROCERY_ADDED:
                return "Grocery Item Added";
            case GROCERY_REMOVED:
                return "Grocery Item Removed";
            case GROCERY_UPDATED:
                return "Grocery Item Updated";
            case MAINTENANCE_REQUEST_CREATED:
                return "Maintenance Request Created";
            case MAINTENANCE_REQUEST_STATUS_UPDATED:
                return "Maintenance Request Status Updated";
            case BILL_CREATED:
                return "New Bill Created";
            case PAYMENT_REQUESTED:
                return "Payment Requested";
            case PAYMENT_COMPLETED:
                return "Payment Completed";
            case PAYMENT_FAILED:
                return "Payment Failed";
            case BILL_SETTLED:
                return "Bill Settled";
            default:
                return "SharedSpace Notification";
        }
    }

    /**
     * Get email HTML template based on notification type
     */
    private String getEmailTemplate(Notification.NotificationType type, String message) {
        String category = getCategoryFromType(type);
        return "<!DOCTYPE html>" +
                "<html>" +
                "<head>" +
                "<style>" +
                "body { font-family: Arial, sans-serif; line-height: 1.6; color: #333; }" +
                ".container { max-width: 600px; margin: 0 auto; padding: 20px; background-color: #f9f9f9; }" +
                ".header { background-color: #4CAF50; color: white; padding: 20px; border-radius: 5px 5px 0 0; text-align: center; }" +
                ".body { background-color: white; padding: 20px; border-radius: 0 0 5px 5px; }" +
                ".category { background-color: #e8f5e9; padding: 10px; margin: 15px 0; border-left: 4px solid #4CAF50; }" +
                ".footer { text-align: center; font-size: 12px; color: #999; margin-top: 20px; }" +
                "</style>" +
                "</head>" +
                "<body>" +
                "<div class='container'>" +
                "<div class='header'>" +
                "<h2>SharedSpace Notification</h2>" +
                "</div>" +
                "<div class='body'>" +
                "<div class='category'>" +
                "<strong>" + category + "</strong>" +
                "</div>" +
                "<p>" + message + "</p>" +
                "<p style='margin-top: 30px; color: #999; font-size: 12px;'>" +
                "You received this notification because email notifications are enabled in your SharedSpace settings." +
                "</p>" +
                "</div>" +
                "<div class='footer'>" +
                "<p>&copy; 2024 SharedSpace. All rights reserved.</p>" +
                "</div>" +
                "</div>" +
                "</body>" +
                "</html>";
    }

    /**
     * Get category string from notification type
     */
    private String getCategoryFromType(Notification.NotificationType type) {
        switch (type) {
            case CHORE_ADDED:
            case CHORE_REMOVED:
            case CHORE_UPDATED:
                return "Chore Update";
            case GROCERY_ADDED:
            case GROCERY_REMOVED:
            case GROCERY_UPDATED:
                return "Grocery Update";
            case MAINTENANCE_REQUEST_CREATED:
            case MAINTENANCE_REQUEST_STATUS_UPDATED:
                return "Maintenance Request";
            case BILL_CREATED:
            case PAYMENT_REQUESTED:
            case PAYMENT_COMPLETED:
            case PAYMENT_FAILED:
            case BILL_SETTLED:
                return "Payment Update";
            default:
                return "Notification";
        }
    }
}

