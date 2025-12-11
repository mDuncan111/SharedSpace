package coms309.sharedspace.dto;

import coms309.sharedspace.model.Grocery;
import java.time.LocalDateTime;

public class GroceryDTO {
    private Long id;
    private String itemName;
    private int quantity;
    private String unit;
    private boolean purchased;
    private String notes;
    private Double price;
    private String dueDate;
    private LocalDateTime createdDate;
    private LocalDateTime purchasedDate;
    private String addedByEmail;
    private String addedByName;
    private String apartmentNumber;

    public GroceryDTO() {
    }

    public GroceryDTO(Grocery grocery) {
        this.id = grocery.getId();
        this.itemName = grocery.getItemName();
        this.quantity = grocery.getQuantity();
        this.unit = grocery.getUnit();
        this.purchased = grocery.isPurchased();
        this.notes = grocery.getNotes();
        this.price = grocery.getPrice();
        this.dueDate = grocery.getDueDate();
        this.createdDate = grocery.getCreatedDate();
        this.purchasedDate = grocery.getPurchasedDate();

        if (grocery.getAddedBy() != null) {
            this.addedByEmail = grocery.getAddedBy().getEmail();
            this.addedByName = grocery.getAddedBy().getName();
        }

        if (grocery.getApartment() != null) {
            this.apartmentNumber = grocery.getApartment().getApartmentNumber();
        }
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getItemName() {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public boolean isPurchased() {
        return purchased;
    }

    public void setPurchased(boolean purchased) {
        this.purchased = purchased;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public Double getPrice() {
        return price;
    }

    public void setPrice(Double price) {
        this.price = price;
    }

    public String getDueDate() {
        return dueDate;
    }

    public void setDueDate(String dueDate) {
        this.dueDate = dueDate;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }

    public LocalDateTime getPurchasedDate() {
        return purchasedDate;
    }

    public void setPurchasedDate(LocalDateTime purchasedDate) {
        this.purchasedDate = purchasedDate;
    }

    public String getAddedByEmail() {
        return addedByEmail;
    }

    public void setAddedByEmail(String addedByEmail) {
        this.addedByEmail = addedByEmail;
    }

    public String getAddedByName() {
        return addedByName;
    }

    public void setAddedByName(String addedByName) {
        this.addedByName = addedByName;
    }

    public String getApartmentNumber() {
        return apartmentNumber;
    }

    public void setApartmentNumber(String apartmentNumber) {
        this.apartmentNumber = apartmentNumber;
    }
}

