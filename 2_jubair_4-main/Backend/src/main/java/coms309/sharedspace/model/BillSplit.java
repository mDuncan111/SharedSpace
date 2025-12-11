package coms309.sharedspace.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "bill_splits")
public class BillSplit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "bill_id", nullable = false)
    private GroceryBill groceryBill;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private BigDecimal splitAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SplitStatus status; // PENDING, PAID, FAILED

    @Column
    private LocalDateTime paidDate;

    @Column(nullable = false)
    private LocalDateTime createdDate;

    @Column
    private String stripePaymentId; // Store Stripe payment intent ID

    public enum SplitStatus {
        PENDING,
        PAID,
        FAILED
    }

    // Constructors
    public BillSplit() {
        this.createdDate = LocalDateTime.now();
        this.status = SplitStatus.PENDING;
    }

    public BillSplit(GroceryBill groceryBill, User user, BigDecimal splitAmount) {
        this();
        this.groceryBill = groceryBill;
        this.user = user;
        this.splitAmount = splitAmount;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public GroceryBill getGroceryBill() {
        return groceryBill;
    }

    public void setGroceryBill(GroceryBill groceryBill) {
        this.groceryBill = groceryBill;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public BigDecimal getSplitAmount() {
        return splitAmount;
    }

    public void setSplitAmount(BigDecimal splitAmount) {
        this.splitAmount = splitAmount;
    }

    public SplitStatus getStatus() {
        return status;
    }

    public void setStatus(SplitStatus status) {
        this.status = status;
    }

    public LocalDateTime getPaidDate() {
        return paidDate;
    }

    public void setPaidDate(LocalDateTime paidDate) {
        this.paidDate = paidDate;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }

    public String getStripePaymentId() {
        return stripePaymentId;
    }

    public void setStripePaymentId(String stripePaymentId) {
        this.stripePaymentId = stripePaymentId;
    }
}