package coms309.sharedspace.repository;

import coms309.sharedspace.model.BillItem;
import coms309.sharedspace.model.GroceryBill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BillItemRepository extends JpaRepository<BillItem, Long> {

    // Find all items for a bill
    List<BillItem> findByGroceryBill(GroceryBill groceryBill);

    // Find items ordered by added date
    List<BillItem> findByGroceryBillOrderByAddedDateAsc(GroceryBill groceryBill);
}