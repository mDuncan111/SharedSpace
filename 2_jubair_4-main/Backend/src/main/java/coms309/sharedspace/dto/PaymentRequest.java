package coms309.sharedspace.dto;

import java.math.BigDecimal;

public class PaymentRequest {

    private Long splitId;
    private String stripeToken; // Stripe token from frontend
    private BigDecimal amount;

    public PaymentRequest() {}

    public PaymentRequest(Long splitId, String stripeToken, BigDecimal amount) {
        this.splitId = splitId;
        this.stripeToken = stripeToken;
        this.amount = amount;
    }

    public Long getSplitId() {
        return splitId;
    }

    public void setSplitId(Long splitId) {
        this.splitId = splitId;
    }

    public String getStripeToken() {
        return stripeToken;
    }

    public void setStripeToken(String stripeToken) {
        this.stripeToken = stripeToken;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }
}