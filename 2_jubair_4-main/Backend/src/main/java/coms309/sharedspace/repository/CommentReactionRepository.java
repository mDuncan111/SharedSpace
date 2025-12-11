package coms309.sharedspace.repository;

import coms309.sharedspace.model.CommentReaction;
import coms309.sharedspace.model.CommunityBoardComment;
import coms309.sharedspace.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CommentReactionRepository extends JpaRepository<CommentReaction, Long> {

    /**
     * Find all reactions for a specific comment
     */
    List<CommentReaction> findByComment(CommunityBoardComment comment);

    /**
     * Find all reactions of a specific type for a comment
     */
    List<CommentReaction> findByCommentAndReactionType(CommunityBoardComment comment, String reactionType);

    /**
     * Find if a specific user has reacted to a comment with a specific reaction type
     */
    Optional<CommentReaction> findByCommentAndUserAndReactionType(CommunityBoardComment comment, User user, String reactionType);

    /**
     * Check if a user has any reaction on a specific comment
     */
    List<CommentReaction> findByCommentAndUser(CommunityBoardComment comment, User user);

    /**
     * Delete all reactions for a comment when the comment is deleted
     */
    void deleteByComment(CommunityBoardComment comment);
}

