package coms309.sharedspace.repository;

import coms309.sharedspace.model.LostAndFound;
import coms309.sharedspace.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LostAndFoundRepository extends JpaRepository<LostAndFound, Long> {
    List<LostAndFound> findAllByOrderByCreatedDateDesc();

    List<LostAndFound> findByCreatedByOrderByCreatedDateDesc(User createdBy);

    List<LostAndFound> findByStatusOrderByCreatedDateDesc(String status);

    List<LostAndFound> findByResolvedFalseOrderByCreatedDateDesc();

    List<LostAndFound> findByStatusAndResolvedFalseOrderByCreatedDateDesc(String status);

    List<LostAndFound> findByCategoryOrderByCreatedDateDesc(String category);

    List<LostAndFound> findByCategoryAndStatusOrderByCreatedDateDesc(String category, String status);

    List<LostAndFound> findByCategoryAndResolvedFalseOrderByCreatedDateDesc(String category);

    List<LostAndFound> findByCategoryAndStatusAndResolvedFalseOrderByCreatedDateDesc(String category, String status);

    @Query("SELECT DISTINCT l.category FROM LostAndFound l WHERE l.category IS NOT NULL ORDER BY l.category")
    List<String> findDistinctCategories();
}

