package coms309.sharedspace.controller;

import coms309.sharedspace.model.GroceryBill;
import coms309.sharedspace.model.BillSplit;
import coms309.sharedspace.model.BillItem;
import coms309.sharedspace.service.PaymentService;
import coms309.sharedspace.service.StripePaymentService;
import coms309.sharedspace.dto.CreateBillRequest;
import coms309.sharedspace.dto.PaymentRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/payments")
public class PaymentController {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private StripePaymentService stripePaymentService;

    /**
     * CREATE - Create a new grocery bill with items and participants
     * POST /payments/bills
     * Body: {
     *   "billName": "Week 1 Groceries",
     *   "apartmentId": 1,
     *   "items": [
     *     {"itemName": "Milk", "itemPrice": 3.99, "quantity": 2},
     *     {"itemName": "Bread", "itemPrice": 2.49, "quantity": 1}
     *   ],
     *   "participantIds": [1, 2, 3]
     * }
     */
    @PostMapping("/bills")
    public ResponseEntity<Map<String, Object>> createBill(@RequestBody CreateBillRequest request) {
        Map<String, Object> response = new HashMap<>();

        try {
            if (request.getBillName() == null || request.getBillName().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                        "success", false,
                        "message", "Bill name cannot be empty"
                ));
            }

            if (request.getApartmentId() == null) {
                return ResponseEntity.badRequest().body(Map.of(
                        "success", false,
                        "message", "Apartment ID is required"
                ));
            }

            if (request.getItems() == null || request.getItems().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                        "success", false,
                        "message", "Bill must have at least one item"
                ));
            }

            if (request.getParticipantIds() == null || request.getParticipantIds().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                        "success", false,
                        "message", "Bill must have at least one participant"
                ));
            }

            // Create bill (using user ID 1 as default creator for now)
            GroceryBill bill = paymentService.createBill(
                    request.getBillName(),
                    request.getApartmentId(),
                    1L,
                    request.getItems(),
                    request.getParticipantIds()
            );

            response.put("success", true);
            response.put("message", "Bill created successfully");
            response.put("billId", bill.getId());
            response.put("billName", bill.getBillName());
            response.put("totalAmount", bill.getTotalAmount());
            response.put("status", bill.getStatus());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Error creating bill: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * READ - Get all bills for an apartment
     * GET /payments/apartment/{apartmentId}/bills
     */
    @GetMapping("/apartment/{apartmentId}/bills")
    public ResponseEntity<Map<String, Object>> getApartmentBills(@PathVariable Long apartmentId) {
        Map<String, Object> response = new HashMap<>();

        try {
            List<GroceryBill> bills = paymentService.getApartmentBills(apartmentId);

            response.put("success", true);
            response.put("message", "Bills retrieved successfully");
            response.put("bills", bills);
            response.put("totalBills", bills.size());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Error retrieving bills: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * READ - Get bill details
     * GET /payments/bills/{billId}
     */
    @GetMapping("/bills/{billId}")
    public ResponseEntity<Map<String, Object>> getBillDetails(@PathVariable Long billId) {
        Map<String, Object> response = new HashMap<>();

        try {
            Map<String, Object> billDetails = paymentService.getBillDetails(billId);

            response.put("success", true);
            response.put("message", "Bill details retrieved successfully");
            response.putAll(billDetails);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Error retrieving bill details: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * UPDATE - Calculate and create splits for a bill
     * POST /payments/bills/{billId}/calculate-splits
     */
    @PostMapping("/bills/{billId}/calculate-splits")
    public ResponseEntity<Map<String, Object>> calculateSplits(@PathVariable Long billId) {
        Map<String, Object> response = new HashMap<>();

        try {
            List<BillSplit> splits = paymentService.calculateSplits(billId);

            response.put("success", true);
            response.put("message", "Splits calculated successfully");
            response.put("splits", splits);
            response.put("totalSplits", splits.size());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Error calculating splits: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * UPDATE - Add item to existing bill
     * POST /payments/bills/{billId}/add-item
     * Body: {
     *   "itemName": "Cheese",
     *   "itemPrice": 5.99,
     *   "quantity": 1
     * }
     */
    @PostMapping("/bills/{billId}/add-item")
    public ResponseEntity<Map<String, Object>> addItemToBill(
            @PathVariable Long billId,
            @RequestBody Map<String, Object> request) {

        Map<String, Object> response = new HashMap<>();

        try {
            String itemName = (String) request.get("itemName");
            BigDecimal itemPrice = new BigDecimal(request.get("itemPrice").toString());
            Integer quantity = ((Number) request.get("quantity")).intValue();

            BillItem item = paymentService.addItemToBill(billId, itemName, itemPrice, quantity);

            response.put("success", true);
            response.put("message", "Item added successfully");
            response.put("item", item);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Error adding item: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * READ - Get payment status for a bill
     * GET /payments/bills/{billId}/status
     */
    @GetMapping("/bills/{billId}/status")
    public ResponseEntity<Map<String, Object>> getBillPaymentStatus(@PathVariable Long billId) {
        Map<String, Object> response = new HashMap<>();

        try {
            Map<String, Object> status = paymentService.getBillPaymentStatus(billId);

            response.put("success", true);
            response.putAll(status);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Error retrieving payment status: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * READ - Get pending splits for a user
     * GET /payments/users/{userId}/pending-splits
     */
    @GetMapping("/users/{userId}/pending-splits")
    public ResponseEntity<Map<String, Object>> getPendingSplits(@PathVariable Long userId) {
        Map<String, Object> response = new HashMap<>();

        try {
            List<BillSplit> splits = paymentService.getPendingSplits(userId);

            response.put("success", true);
            response.put("message", "Pending splits retrieved successfully");
            response.put("splits", splits);
            response.put("totalPending", splits.size());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Error retrieving pending splits: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * CREATE - Process payment for a split via Stripe
     * POST /payments/process
     * Body: {
     *   "splitId": 1,
     *   "stripeToken": "tok_visa",
     *   "amount": 25.00
     * }
     */
    @PostMapping("/process")
    public ResponseEntity<Map<String, Object>> processPayment(@RequestBody PaymentRequest paymentRequest) {
        Map<String, Object> response = new HashMap<>();

        try {
            if (paymentRequest.getSplitId() == null) {
                return ResponseEntity.badRequest().body(Map.of(
                        "success", false,
                        "message", "Split ID is required"
                ));
            }

            if (paymentRequest.getStripeToken() == null || paymentRequest.getStripeToken().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                        "success", false,
                        "message", "Stripe token is required"
                ));
            }

            if (paymentRequest.getAmount() == null) {
                return ResponseEntity.badRequest().body(Map.of(
                        "success", false,
                        "message", "Amount is required"
                ));
            }

            Map<String, Object> paymentResult = stripePaymentService.processPayment(paymentRequest);

            if ((Boolean) paymentResult.get("success")) {
                return ResponseEntity.ok(paymentResult);
            } else {
                return ResponseEntity.badRequest().body(paymentResult);
            }

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Error processing payment: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * READ - Verify payment status
     * GET /payments/verify/{paymentIntentId}
     */
    @GetMapping("/verify/{paymentIntentId}")
    public ResponseEntity<Map<String, Object>> verifyPayment(@PathVariable String paymentIntentId) {
        Map<String, Object> response = new HashMap<>();

        try {
            Map<String, Object> verifyResult = stripePaymentService.verifyPaymentStatus(paymentIntentId);
            response.put("success", true);
            response.putAll(verifyResult);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Error verifying payment: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * UPDATE - Retry failed payment
     * POST /payments/retry/{splitId}
     * Body: {
     *   "stripeToken": "tok_visa",
     *   "amount": 25.00
     * }
     */
    @PostMapping("/retry/{splitId}")
    public ResponseEntity<Map<String, Object>> retryPayment(
            @PathVariable Long splitId,
            @RequestBody PaymentRequest paymentRequest) {

        Map<String, Object> response = new HashMap<>();

        try {
            paymentRequest.setSplitId(splitId);
            Map<String, Object> retryResult = stripePaymentService.retryFailedPayment(splitId, paymentRequest);

            if ((Boolean) retryResult.get("success")) {
                return ResponseEntity.ok(retryResult);
            } else {
                return ResponseEntity.badRequest().body(retryResult);
            }

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Error retrying payment: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * UPDATE - Refund a payment
     * POST /payments/refund/{splitId}
     */
    @PostMapping("/refund/{splitId}")
    public ResponseEntity<Map<String, Object>> refundPayment(@PathVariable Long splitId) {
        Map<String, Object> response = new HashMap<>();

        try {
            Map<String, Object> refundResult = stripePaymentService.refundPayment(splitId);

            if ((Boolean) refundResult.get("success")) {
                return ResponseEntity.ok(refundResult);
            } else {
                return ResponseEntity.badRequest().body(refundResult);
            }

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Error processing refund: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * DELETE - Cancel a bill
     * DELETE /payments/bills/{billId}
     */
    @DeleteMapping("/bills/{billId}")
    public ResponseEntity<Map<String, Object>> cancelBill(@PathVariable Long billId) {
        Map<String, Object> response = new HashMap<>();

        try {
            GroceryBill bill = paymentService.cancelBill(billId);

            response.put("success", true);
            response.put("message", "Bill cancelled successfully");
            response.put("billId", bill.getId());
            response.put("status", bill.getStatus());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Error cancelling bill: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
}