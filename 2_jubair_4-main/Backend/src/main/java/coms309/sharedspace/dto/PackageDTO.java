package coms309.sharedspace.dto;

import java.time.LocalDateTime;

public class PackageDTO {

    private Long id;
    private String carrierName;
    private String trackingNumber;
    private String recipientName;
    private String description;
    private boolean pickedUp;
    private LocalDateTime arrivedAt;
    private LocalDateTime pickedUpAt;
    private String addedByName;

    // Constructors
    public PackageDTO() {
    }

    public PackageDTO(Long id, String carrierName, String trackingNumber, String recipientName,
                      String description, boolean pickedUp, LocalDateTime arrivedAt,
                      LocalDateTime pickedUpAt, String addedByName) {
        this.id = id;
        this.carrierName = carrierName;
        this.trackingNumber = trackingNumber;
        this.recipientName = recipientName;
        this.description = description;
        this.pickedUp = pickedUp;
        this.arrivedAt = arrivedAt;
        this.pickedUpAt = pickedUpAt;
        this.addedByName = addedByName;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCarrierName() {
        return carrierName;
    }

    public void setCarrierName(String carrierName) {
        this.carrierName = carrierName;
    }

    public String getTrackingNumber() {
        return trackingNumber;
    }

    public void setTrackingNumber(String trackingNumber) {
        this.trackingNumber = trackingNumber;
    }

    public String getRecipientName() {
        return recipientName;
    }

    public void setRecipientName(String recipientName) {
        this.recipientName = recipientName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isPickedUp() {
        return pickedUp;
    }

    public void setPickedUp(boolean pickedUp) {
        this.pickedUp = pickedUp;
    }

    public LocalDateTime getArrivedAt() {
        return arrivedAt;
    }

    public void setArrivedAt(LocalDateTime arrivedAt) {
        this.arrivedAt = arrivedAt;
    }

    public LocalDateTime getPickedUpAt() {
        return pickedUpAt;
    }

    public void setPickedUpAt(LocalDateTime pickedUpAt) {
        this.pickedUpAt = pickedUpAt;
    }

    public String getAddedByName() {
        return addedByName;
    }

    public void setAddedByName(String addedByName) {
        this.addedByName = addedByName;
    }
}
