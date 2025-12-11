package coms309.sharedspace.repository;

import coms309.sharedspace.model.CommunityBoard;
import coms309.sharedspace.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommunityBoardRepository extends JpaRepository<CommunityBoard, Long> {

    List<CommunityBoard> findAllByOrderByCreatedAtDesc();

    List<CommunityBoard> findByUserOrderByCreatedAtDesc(User user);

    List<CommunityBoard> findByCategoryOrderByCreatedAtDesc(String category);

    List<CommunityBoard> findByStatusOrderByCreatedAtDesc(String status);

    List<CommunityBoard> findByCategoryAndStatusOrderByCreatedAtDesc(String category, String status);
}

