package com.moewadeul.trust.report.domain;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface MemberReportRepository extends Repository<MemberReport, Long> {

    MemberReport saveAndFlush(MemberReport report);

    Optional<MemberReport> findById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM MemberReport r WHERE r.id = :id")
    Optional<MemberReport> findByIdForUpdate(@Param("id") long id);
}
