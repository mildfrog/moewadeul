package com.moewadeul.trust.sanction.domain;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface SanctionRepository extends Repository<Sanction, Long> {

    Sanction save(Sanction sanction);

    @Query("""
            select max(s.level) from Sanction s
            where s.memberId = :memberId
              and s.type <> com.moewadeul.trust.sanction.domain.SanctionType.TEMPORARY_72H
              and s.status <> com.moewadeul.trust.sanction.domain.SanctionStatus.REVOKED
            """)
    Optional<Byte> findHighestConfirmedLevel(@Param("memberId") long memberId);

    @Query("""
            select count(s) > 0 from Sanction s
            where s.memberId = :memberId
              and s.status = com.moewadeul.trust.sanction.domain.SanctionStatus.ACTIVE
              and s.type <> com.moewadeul.trust.sanction.domain.SanctionType.WARNING
              and (s.endsAt is null or s.endsAt > :now)
            """)
    boolean existsActiveSuspension(@Param("memberId") long memberId, @Param("now") Instant now);

    @Query("""
            select count(s) > 0 from Sanction s
            where s.memberId = :memberId
              and s.status <> com.moewadeul.trust.sanction.domain.SanctionStatus.REVOKED
            """)
    boolean existsCiRetentionSanction(@Param("memberId") long memberId);

    Optional<Sanction> findById(Long id);

    @Query("SELECT s.memberId FROM Sanction s WHERE s.id = :sanctionId")
    Optional<Long> findMemberIdById(@Param("sanctionId") long sanctionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Sanction s WHERE s.id = :id")
    Optional<Sanction> findByIdForUpdate(@Param("id") long id);

    @Query("""
            select s from Sanction s
            where s.memberId = :memberId
              and s.status = com.moewadeul.trust.sanction.domain.SanctionStatus.ACTIVE
              and s.type <> com.moewadeul.trust.sanction.domain.SanctionType.WARNING
            """)
    List<Sanction> findActiveSuspensions(@Param("memberId") long memberId);

    @Query("""
            select s from Sanction s
            where s.reportId = :reportId
              and s.type = com.moewadeul.trust.sanction.domain.SanctionType.TEMPORARY_72H
              and s.status <> com.moewadeul.trust.sanction.domain.SanctionStatus.REVOKED
            """)
    List<Sanction> findUnrevokedTemporaryByReportId(@Param("reportId") long reportId);
}
