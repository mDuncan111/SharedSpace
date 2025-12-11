package coms309.sharedspace.repository;

import coms309.sharedspace.model.BillSplit;
import coms309.sharedspace.model.GroceryBill;
import coms309.sharedspace.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BillSplitRepository extends JpaRepository<BillSplit, Long> {

    // Find all splits for a bill
    List<BillSplit> findByGroceryBill(GroceryBill groceryBill);

    // Find splits for a bill by status
    List<BillSplit> findByGroceryBillAndStatus(GroceryBill groceryBill, BillSplit.SplitStatus status);

    // Find splits for a specific user in a bill
    Optional<BillSplit> findByGroceryBillAndUser(GroceryBill groceryBill, User user);

    // Find all pending splits for a user
    List<BillSplit> findByUserAndStatus(User user, BillSplit.SplitStatus status);

    // Find all paid splits for a user
    List<BillSplit> findByUser(User user);

    // Find split by Stripe payment ID
    Optional<BillSplit> findByStripePaymentId(String stripePaymentId);
}