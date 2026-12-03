package com.moewadeul.content.comment.infrastructure;

import com.moewadeul.content.comment.domain.CommunityComment;
import com.moewadeul.content.comment.domain.CommunityCommentRepository;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface CommunityCommentJpaRepository extends JpaRepository<CommunityComment, Long>, CommunityCommentRepository {
    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM CommunityComment c WHERE c.id = :id")
    Optional<CommunityComment> findByIdForUpdate(@Param("id") long id);
}
