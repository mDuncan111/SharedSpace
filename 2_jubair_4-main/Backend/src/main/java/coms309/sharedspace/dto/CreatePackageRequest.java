package coms309.sharedspace.dto;

public class CreatePackageRequest {

    private String carrierName;
    private String trackingNumber;
    private String recipientName;
    private String description;

    // Constructors
    public CreatePackageRequest() {
    }

    public CreatePackageRequest(String carrierName, String trackingNumber,
                                String recipientName, String description) {
        this.carrierName = carrierName;
        this.trackingNumber = trackingNumber;
        this.recipientName = recipientName;
        this.description = description;
    }

    // Getters and Setters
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
}
