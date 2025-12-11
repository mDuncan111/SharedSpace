package coms309.sharedspace.repository;

import coms309.sharedspace.model.Apartment;
import coms309.sharedspace.model.Grocery;
import coms309.sharedspace.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GroceryRepository extends JpaRepository<Grocery, Long> {

    // Find groceries by purchased status
    List<Grocery> findByPurchased(boolean purchased);

    // Find groceries added by a specific user
    List<Grocery> findByAddedBy(User user);

    // Find unpurchased items ordered by creation date
    List<Grocery> findByPurchasedOrderByCreatedDateAsc(boolean purchased);

    // Find groceries by apartment
    List<Grocery> findByApartment(Apartment apartment);

    // Find groceries by apartment and purchased status
    List<Grocery> findByApartmentAndPurchased(Apartment apartment, boolean purchased);

    // Find unpurchased items by apartment ordered by creation date
    List<Grocery> findByApartmentAndPurchasedOrderByCreatedDateAsc(Apartment apartment, boolean purchased);
}
