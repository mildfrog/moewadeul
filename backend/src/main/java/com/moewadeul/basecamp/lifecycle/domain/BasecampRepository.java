package com.moewadeul.basecamp.lifecycle.domain;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface BasecampRepository extends Repository<Basecamp, Long> {

    Basecamp saveAndFlush(Basecamp basecamp);

    Optional<Basecamp> findById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Basecamp b where b.id = :id")
    Optional<Basecamp> findByIdForUpdate(@Param("id") Long id);

    void flush();

    long countByLeaderIdAndStatusIn(long leaderId, Collection<BasecampStatus> statuses);
}
