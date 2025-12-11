package coms309.sharedspace.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "notifications")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private NotificationType type;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "recipient_email", referencedColumnName = "email")
    private User recipient;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "apartment_id")
    private Apartment apartment;

    @Column(nullable = false)
    private LocalDateTime createdDate;

    @Column(name = "read_status")
    private boolean isRead;

    public enum NotificationType {
        CHORE_ADDED,
        CHORE_REMOVED,
        CHORE_UPDATED,
        GROCERY_ADDED,
        GROCERY_REMOVED,
        GROCERY_UPDATED,
        MAINTENANCE_REQUEST_CREATED,
        MAINTENANCE_REQUEST_STATUS_UPDATED,
        // New payment types
        BILL_CREATED,
        PAYMENT_REQUESTED,
        PAYMENT_COMPLETED,
        PAYMENT_FAILED,
        BILL_SETTLED,
        PACKAGE_ARRIVED,
        ANNOUNCEMENT_CREATED,
        LOST_ITEM_POSTED,
        FOUND_ITEM_POSTED
    }

    // Constructors
    public Notification() {
        this.createdDate = LocalDateTime.now();
        this.isRead = false;
    }

    public Notification(String message, NotificationType type, User recipient, Apartment apartment) {
        this();
        this.message = message;
        this.type = type;
        this.recipient = recipient;
        this.apartment = apartment;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public NotificationType getType() {
        return type;
    }

    public void setType(NotificationType type) {
        this.type = type;
    }

    public User getRecipient() {
        return recipient;
    }

    public void setRecipient(User recipient) {
        this.recipient = recipient;
    }

    public Apartment getApartment() {
        return apartment;
    }

    public void setApartment(Apartment apartment) {
        this.apartment = apartment;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }

    public boolean isRead() {
        return isRead;
    }

    public void setRead(boolean read) {
        this.isRead = read;
    }
}
