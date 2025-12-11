package coms309.sharedspace.repository;

import coms309.sharedspace.model.CommunityBoard;
import coms309.sharedspace.model.CommunityBoardComment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommunityBoardCommentRepository extends JpaRepository<CommunityBoardComment, Long> {

    List<CommunityBoardComment> findByPostAndParentCommentIsNullOrderByCreatedAtAsc(CommunityBoard post);

    List<CommunityBoardComment> findByParentCommentOrderByCreatedAtAsc(CommunityBoardComment parentComment);
}
