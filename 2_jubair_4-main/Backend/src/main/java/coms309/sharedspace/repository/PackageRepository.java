package coms309.sharedspace.repository;

import coms309.sharedspace.model.Package;
import coms309.sharedspace.model.Apartment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface PackageRepository extends JpaRepository<Package, Long> {

    List<Package> findByApartmentAndPickedUpFalse(Apartment apartment);

    List<Package> findByApartment(Apartment apartment);

    List<Package> findByApartmentAndPickedUpTrue(Apartment apartment);

    long countByApartmentAndPickedUpFalse(Apartment apartment);
}
