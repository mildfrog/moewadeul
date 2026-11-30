package com.moewadeul.trust.infra.sanction;

import com.moewadeul.trust.domain.sanction.Sanction;
import com.moewadeul.trust.domain.sanction.SanctionRepository;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface SanctionJpaRepository extends JpaRepository<Sanction, Long>, SanctionRepository {

    @Override
    Sanction save(Sanction sanction);

    @Override
    @Query("""
            select max(s.level) from Sanction s
            where s.memberId = :memberId
              and s.type <> com.moewadeul.trust.domain.sanction.SanctionType.TEMPORARY_72H
              and s.status <> com.moewadeul.trust.domain.sanction.SanctionStatus.REVOKED
            """)
    Optional<Byte> findHighestConfirmedLevel(@Param("memberId") long memberId);

    @Override
    @Query("""
            select count(s) > 0 from Sanction s
            where s.memberId = :memberId
              and s.status = com.moewadeul.trust.domain.sanction.SanctionStatus.ACTIVE
              and s.type <> com.moewadeul.trust.domain.sanction.SanctionType.WARNING
              and (s.endsAt is null or s.endsAt > :now)
            """)
    boolean existsActiveSuspension(@Param("memberId") long memberId, @Param("now") Instant now);

    @Override
    @Query("""
            select count(s) > 0 from Sanction s
            where s.memberId = :memberId
              and s.status <> com.moewadeul.trust.domain.sanction.SanctionStatus.REVOKED
            """)
    boolean existsCiRetentionSanction(@Param("memberId") long memberId);

    @Override
    Optional<Sanction> findById(Long id);

    @Override
    @Query("SELECT s.memberId FROM Sanction s WHERE s.id = :sanctionId")
    Optional<Long> findMemberIdById(@Param("sanctionId") long sanctionId);

    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Sanction s WHERE s.id = :id")
    Optional<Sanction> findByIdForUpdate(@Param("id") long id);

    @Override
    @Query("""
            select s from Sanction s
            where s.memberId = :memberId
              and s.status = com.moewadeul.trust.domain.sanction.SanctionStatus.ACTIVE
              and s.type <> com.moewadeul.trust.domain.sanction.SanctionType.WARNING
            """)
    List<Sanction> findActiveSuspensions(@Param("memberId") long memberId);

    @Override
    @Query("""
            select s from Sanction s
            where s.reportId = :reportId
              and s.type = com.moewadeul.trust.domain.sanction.SanctionType.TEMPORARY_72H
              and s.status <> com.moewadeul.trust.domain.sanction.SanctionStatus.REVOKED
            """)
    List<Sanction> findUnrevokedTemporaryByReportId(@Param("reportId") long reportId);
}
