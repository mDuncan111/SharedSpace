package coms309.sharedspace.service;

import coms309.sharedspace.model.BillSplit;
import coms309.sharedspace.repository.BillSplitRepository;
import coms309.sharedspace.dto.PaymentRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class StripePaymentService {

    @Autowired
    private BillSplitRepository billSplitRepository;

    @Autowired
    private PaymentService paymentService;

    @Value("${stripe.api.key:sk_test_mock_key}")
    private String stripeApiKey;

    /**
     * Process payment via Stripe mock API
     * In production, this would use actual Stripe library (com.stripe:stripe-java)
     */
    public Map<String, Object> processPayment(PaymentRequest paymentRequest) {
        Map<String, Object> response = new HashMap<>();

        try {
            // Validate split exists
            Optional<BillSplit> split = billSplitRepository.findById(paymentRequest.getSplitId());
            if (split.isEmpty()) {
                response.put("success", false);
                response.put("message", "Bill split not found");
                response.put("error", "SPLIT_NOT_FOUND");
                return response;
            }

            BillSplit billSplit = split.get();

            // Validate amount matches split amount
            if (paymentRequest.getAmount().compareTo(billSplit.getSplitAmount()) != 0) {
                response.put("success", false);
                response.put("message", "Payment amount does not match split amount");
                response.put("error", "AMOUNT_MISMATCH");
                return response;
            }

            // Mock Stripe API call - In production, use real Stripe SDK
            String paymentIntentId = simulateStripePayment(
                    paymentRequest.getStripeToken(),
                    paymentRequest.getAmount()
            );

            if (paymentIntentId != null) {
                // Mark split as paid
                paymentService.markSplitAsPaid(paymentRequest.getSplitId(), paymentIntentId);

                response.put("success", true);
                response.put("message", "Payment processed successfully");
                response.put("paymentIntentId", paymentIntentId);
                response.put("amount", paymentRequest.getAmount());
            } else {
                // Mark split as failed
                paymentService.markSplitAsFailed(paymentRequest.getSplitId(), "FAILED");

                response.put("success", false);
                response.put("message", "Payment processing failed");
                response.put("error", "PAYMENT_FAILED");
            }

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Error processing payment: " + e.getMessage());
            response.put("error", "INTERNAL_ERROR");
        }

        return response;
    }

    /**
     * Simulate Stripe payment (mock for testing)
     * In production, replace with actual Stripe API calls
     */
    private String simulateStripePayment(String stripeToken, BigDecimal amount) {
        try {
            // Mock validation
            if (stripeToken == null || stripeToken.isEmpty()) {
                return null;
            }

            // Simulate successful payment with 95% success rate
            if (Math.random() > 0.05) {
                // Generate mock payment intent ID
                return "pi_" + System.currentTimeMillis() + "_" + (int)(Math.random() * 10000);
            } else {
                return null;
            }
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Verify payment status (for webhook or manual verification)
     */
    public Map<String, Object> verifyPaymentStatus(String paymentIntentId) {
        Map<String, Object> response = new HashMap<>();

        try {
            Optional<BillSplit> split = billSplitRepository.findByStripePaymentId(paymentIntentId);

            if (split.isEmpty()) {
                response.put("found", false);
                response.put("message", "Payment not found");
                return response;
            }

            BillSplit billSplit = split.get();
            response.put("found", true);
            response.put("status", billSplit.getStatus());
            response.put("amount", billSplit.getSplitAmount());
            response.put("paidDate", billSplit.getPaidDate());
            response.put("user", billSplit.getUser().getName());

        } catch (Exception e) {
            response.put("error", e.getMessage());
        }

        return response;
    }

    /**
     * Retry failed payment
     */
    public Map<String, Object> retryFailedPayment(Long splitId, PaymentRequest paymentRequest) {
        Optional<BillSplit> split = billSplitRepository.findById(splitId);

        Map<String, Object> response = new HashMap<>();

        if (split.isEmpty()) {
            response.put("success", false);
            response.put("message", "Split not found");
            return response;
        }

        BillSplit billSplit = split.get();

        // Only retry if status is FAILED
        if (billSplit.getStatus() != BillSplit.SplitStatus.FAILED) {
            response.put("success", false);
            response.put("message", "Split is not in FAILED status");
            return response;
        }

        // Reset status to PENDING before retrying
        paymentRequest.setSplitId(splitId);
        return processPayment(paymentRequest);
    }

    /**
     * Refund a payment
     */
    public Map<String, Object> refundPayment(Long splitId) {
        Optional<BillSplit> split = billSplitRepository.findById(splitId);

        Map<String, Object> response = new HashMap<>();

        if (split.isEmpty()) {
            response.put("success", false);
            response.put("message", "Split not found");
            return response;
        }

        BillSplit billSplit = split.get();

        if (billSplit.getStatus() != BillSplit.SplitStatus.PAID) {
            response.put("success", false);
            response.put("message", "Only paid splits can be refunded");
            return response;
        }

        // Mock refund - In production, use Stripe refund API
        billSplit.setStatus(BillSplit.SplitStatus.PENDING);
        billSplit.setPaidDate(null);
        billSplitRepository.save(billSplit);

        response.put("success", true);
        response.put("message", "Payment refunded successfully");
        response.put("refundId", "ref_" + System.currentTimeMillis());

        return response;
    }
}