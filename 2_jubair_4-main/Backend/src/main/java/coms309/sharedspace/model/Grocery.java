package coms309.sharedspace.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "groceries")
public class Grocery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String itemName;

    @Column(nullable = false)
    private int quantity;

    @Column
    private String unit; // e.g., "pieces", "lbs", "oz", "gallons"

    @Column
    private boolean purchased;

    @Column
    private String notes;

    @Column
    private Double price;

    @Column
    private String dueDate;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "added_by", referencedColumnName = "email")
    private User addedBy;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "apartment_id")
    private Apartment apartment;

    @Column(nullable = false)
    private LocalDateTime createdDate;

    @Column
    private LocalDateTime purchasedDate;

    // Constructors
    public Grocery() {
        this.createdDate = LocalDateTime.now();
        this.purchased = false;
        this.quantity = 1;
    }

    public Grocery(String itemName, int quantity, String unit) {
        this();
        this.itemName = itemName;
        this.quantity = quantity;
        this.unit = unit;
    }

    public Grocery(String itemName, int quantity, String unit, String notes) {
        this();
        this.itemName = itemName;
        this.quantity = quantity;
        this.unit = unit;
        this.notes = notes;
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
        if (purchased && this.purchasedDate == null) {
            this.purchasedDate = LocalDateTime.now();
        }
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public User getAddedBy() {
        return addedBy;
    }

    public void setAddedBy(User addedBy) {
        this.addedBy = addedBy;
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

    public LocalDateTime getPurchasedDate() {
        return purchasedDate;
    }

    public void setPurchasedDate(LocalDateTime purchasedDate) {
        this.purchasedDate = purchasedDate;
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

    @Override
    public String toString() {
        return "Grocery{" +
                "id=" + id +
                ", itemName='" + itemName + '\'' +
                ", quantity=" + quantity +
                ", unit='" + unit + '\'' +
                ", purchased=" + purchased +
                ", notes='" + notes + '\'' +
                ", createdDate=" + createdDate +
                ", purchasedDate=" + purchasedDate +
                '}';
    }
}
