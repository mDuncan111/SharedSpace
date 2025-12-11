package coms309.sharedspace.repository;

import coms309.sharedspace.model.GroceryBill;
import coms309.sharedspace.model.Apartment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GroceryBillRepository extends JpaRepository<GroceryBill, Long> {

    // Find all bills for an apartment
    List<GroceryBill> findByApartment(Apartment apartment);

    // Find pending bills for an apartment
    List<GroceryBill> findByApartmentAndStatus(Apartment apartment, GroceryBill.BillStatus status);

    // Find bills by apartment ordered by creation date
    List<GroceryBill> findByApartmentOrderByCreatedDateDesc(Apartment apartment);

    // Find bills by status
    List<GroceryBill> findByStatus(GroceryBill.BillStatus status);
}