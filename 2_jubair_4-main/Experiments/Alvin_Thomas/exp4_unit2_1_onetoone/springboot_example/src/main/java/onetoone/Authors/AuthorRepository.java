package onetoone.Authors;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AuthorRepository extends JpaRepository<Author, Long> {
    Author findById(int id);
    void deleteById(int id);
    Author findByBook_Id(int id);
}
