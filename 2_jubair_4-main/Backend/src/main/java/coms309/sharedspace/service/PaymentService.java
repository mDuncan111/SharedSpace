package coms309.sharedspace.service;

import coms309.sharedspace.model.*;
import coms309.sharedspace.repository.*;
import coms309.sharedspace.dto.CreateBillRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class PaymentService {

    @Autowired
    private GroceryBillRepository groceryBillRepository;

    @Autowired
    private BillItemRepository billItemRepository;

    @Autowired
    private BillSplitRepository billSplitRepository;

    @Autowired
    private ApartmentRepository apartmentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private NotificationService notificationService;

    /**
     * Create a new bill with items and participants
     */
    public GroceryBill createBill(String billName, Long apartmentId, Long createdById,
                                  List<CreateBillRequest.BillItemDTO> items,
                                  List<Long> participantIds) {

        Optional<Apartment> apartment = apartmentRepository.findById(apartmentId);
        Optional<User> creator = userRepository.findById(createdById);

        if (apartment.isEmpty() || creator.isEmpty()) {
            throw new IllegalArgumentException("Apartment or User not found");
        }

        GroceryBill bill = new GroceryBill(billName, apartment.get(), creator.get());

        // Add items to bill
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (CreateBillRequest.BillItemDTO itemDTO : items) {
            BillItem billItem = new BillItem(itemDTO.getItemName(), itemDTO.getItemPrice(), itemDTO.getQuantity());
            bill.addBillItem(billItem);
            totalAmount = totalAmount.add(billItem.getItemTotal());
        }

        bill.setTotalAmount(totalAmount);

        // Add participants
        for (Long participantId : participantIds) {
            Optional<User> participant = userRepository.findById(participantId);
            if (participant.isPresent()) {
                bill.addParticipant(participant.get());
            }
        }

        return groceryBillRepository.save(bill);
    }

    /**
     * Calculate and create bill splits equally among participants
     */
    public List<BillSplit> calculateSplits(Long billId) {
        Optional<GroceryBill> bill = groceryBillRepository.findById(billId);

        if (bill.isEmpty()) {
            throw new IllegalArgumentException("Bill not found");
        }

        GroceryBill groceryBill = bill.get();
        Set<User> participants = groceryBill.getParticipants();

        if (participants.isEmpty()) {
            throw new IllegalArgumentException("Bill has no participants");
        }

        // Calculate amount per person
        BigDecimal splitAmount = groceryBill.getTotalAmount()
                .divide(BigDecimal.valueOf(participants.size()), 2, RoundingMode.HALF_UP);

        List<BillSplit> splits = new ArrayList<>();
        for (User participant : participants) {
            BillSplit split = new BillSplit(groceryBill, participant, splitAmount);
            splits.add(billSplitRepository.save(split));
        }

        return splits;
    }

    /**
     * Get all pending splits for a user
     */
    public List<BillSplit> getPendingSplits(Long userId) {
        Optional<User> user = userRepository.findById(userId);
        if (user.isEmpty()) {
            throw new IllegalArgumentException("User not found");
        }

        return billSplitRepository.findByUserAndStatus(user.get(), BillSplit.SplitStatus.PENDING);
    }

    /**
     * Get all splits for a bill
     */
    public List<BillSplit> getBillSplits(Long billId) {
        Optional<GroceryBill> bill = groceryBillRepository.findById(billId);
        if (bill.isEmpty()) {
            throw new IllegalArgumentException("Bill not found");
        }

        return billSplitRepository.findByGroceryBill(bill.get());
    }

    /**
     * Get payment status for a bill
     */
    public Map<String, Object> getBillPaymentStatus(Long billId) {
        Optional<GroceryBill> bill = groceryBillRepository.findById(billId);
        if (bill.isEmpty()) {
            throw new IllegalArgumentException("Bill not found");
        }

        GroceryBill groceryBill = bill.get();
        List<BillSplit> splits = billSplitRepository.findByGroceryBill(groceryBill);

        Map<String, Object> status = new HashMap<>();
        status.put("billId", billId);
        status.put("billName", groceryBill.getBillName());
        status.put("totalAmount", groceryBill.getTotalAmount());
        status.put("billStatus", groceryBill.getStatus());

        long pendingCount = splits.stream()
                .filter(s -> s.getStatus() == BillSplit.SplitStatus.PENDING)
                .count();
        long paidCount = splits.stream()
                .filter(s -> s.getStatus() == BillSplit.SplitStatus.PAID)
                .count();
        long failedCount = splits.stream()
                .filter(s -> s.getStatus() == BillSplit.SplitStatus.FAILED)
                .count();

        status.put("pendingPayments", pendingCount);
        status.put("paidPayments", paidCount);
        status.put("failedPayments", failedCount);
        status.put("totalParticipants", splits.size());

        return status;
    }

    /**
     * Get all bills for an apartment
     */
    public List<GroceryBill> getApartmentBills(Long apartmentId) {
        Optional<Apartment> apartment = apartmentRepository.findById(apartmentId);
        if (apartment.isEmpty()) {
            throw new IllegalArgumentException("Apartment not found");
        }

        return groceryBillRepository.findByApartmentOrderByCreatedDateDesc(apartment.get());
    }

    /**
     * Mark a split as paid (called after successful Stripe payment)
     */
    public BillSplit markSplitAsPaid(Long splitId, String stripePaymentId) {
        Optional<BillSplit> split = billSplitRepository.findById(splitId);
        if (split.isEmpty()) {
            throw new IllegalArgumentException("Split not found");
        }

        BillSplit billSplit = split.get();
        billSplit.setStatus(BillSplit.SplitStatus.PAID);
        billSplit.setPaidDate(LocalDateTime.now());
        billSplit.setStripePaymentId(stripePaymentId);

        BillSplit savedSplit = billSplitRepository.save(billSplit);

        // Check if all splits are paid
        List<BillSplit> allSplits = billSplitRepository.findByGroceryBill(billSplit.getGroceryBill());
        boolean allPaid = allSplits.stream().allMatch(s -> s.getStatus() == BillSplit.SplitStatus.PAID);

        if (allPaid) {
            GroceryBill bill = billSplit.getGroceryBill();
            bill.setStatus(GroceryBill.BillStatus.SETTLED);
            bill.setSettledDate(LocalDateTime.now());
            groceryBillRepository.save(bill);

            // Send notification
            notificationService.createNotification(
                    "Bill '" + bill.getBillName() + "' has been settled!",
                    Notification.NotificationType.PAYMENT_COMPLETED,
                    bill.getCreatedBy(),
                    bill.getApartment()
            );
        }

        return savedSplit;
    }

    /**
     * Mark a split as failed
     */
    public BillSplit markSplitAsFailed(Long splitId, String stripePaymentId) {
        Optional<BillSplit> split = billSplitRepository.findById(splitId);
        if (split.isEmpty()) {
            throw new IllegalArgumentException("Split not found");
        }

        BillSplit billSplit = split.get();
        billSplit.setStatus(BillSplit.SplitStatus.FAILED);
        billSplit.setStripePaymentId(stripePaymentId);

        return billSplitRepository.save(billSplit);
    }

    /**
     * Add item to existing bill
     */
    public BillItem addItemToBill(Long billId, String itemName, BigDecimal itemPrice, Integer quantity) {
        Optional<GroceryBill> bill = groceryBillRepository.findById(billId);
        if (bill.isEmpty()) {
            throw new IllegalArgumentException("Bill not found");
        }

        BillItem item = new BillItem(itemName, itemPrice, quantity);
        GroceryBill groceryBill = bill.get();
        groceryBill.addBillItem(item);

        // Update total amount
        BigDecimal newTotal = groceryBill.getTotalAmount().add(item.getItemTotal());
        groceryBill.setTotalAmount(newTotal);

        billItemRepository.save(item);
        groceryBillRepository.save(groceryBill);

        return item;
    }

    /**
     * Cancel a bill
     */
    public GroceryBill cancelBill(Long billId) {
        Optional<GroceryBill> bill = groceryBillRepository.findById(billId);
        if (bill.isEmpty()) {
            throw new IllegalArgumentException("Bill not found");
        }

        GroceryBill groceryBill = bill.get();
        groceryBill.setStatus(GroceryBill.BillStatus.CANCELLED);

        return groceryBillRepository.save(groceryBill);
    }

    /**
     * Get bill details
     */
    public Map<String, Object> getBillDetails(Long billId) {
        Optional<GroceryBill> bill = groceryBillRepository.findById(billId);
        if (bill.isEmpty()) {
            throw new IllegalArgumentException("Bill not found");
        }

        GroceryBill groceryBill = bill.get();
        List<BillItem> items = billItemRepository.findByGroceryBill(groceryBill);
        List<BillSplit> splits = billSplitRepository.findByGroceryBill(groceryBill);

        Map<String, Object> details = new HashMap<>();
        details.put("id", groceryBill.getId());
        details.put("billName", groceryBill.getBillName());
        details.put("totalAmount", groceryBill.getTotalAmount());
        details.put("status", groceryBill.getStatus());
        details.put("createdDate", groceryBill.getCreatedDate());
        details.put("settledDate", groceryBill.getSettledDate());
        details.put("createdBy", groceryBill.getCreatedBy().getName());
        details.put("items", items);
        details.put("splits", splits);
        details.put("participantCount", groceryBill.getParticipants().size());

        return details;
    }
}