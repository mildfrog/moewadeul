package com.moewadeul.content.comment.domain;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface CommunityCommentRepository extends Repository<CommunityComment, Long> {

    CommunityComment saveAndFlush(CommunityComment comment);

    Optional<CommunityComment> findById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM CommunityComment c WHERE c.id = :id")
    Optional<CommunityComment> findByIdForUpdate(@Param("id") long id);

    void flush();
}
