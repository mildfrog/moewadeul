package com.moewadeul.member.verification.infrastructure;

import com.moewadeul.member.verification.domain.EmailVerification;
import com.moewadeul.member.verification.domain.EmailVerificationRepository;
import com.moewadeul.member.verification.domain.SendWindow;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface EmailVerificationJpaRepository extends JpaRepository<EmailVerification, Long>, EmailVerificationRepository {

    @Override
    EmailVerification save(EmailVerification emailVerification);

    Optional<EmailVerification> findFirstByMemberIdOrderByIdDesc(long memberId);

    @Override
    Optional<EmailVerification> findByOutboxEventId(long outboxEventId);

    @Override
    default Optional<EmailVerification> findLatestByMemberId(long memberId) {
        return findFirstByMemberIdOrderByIdDesc(memberId);
    }

    @Override
    @Query("SELECT MAX(e.createdAt) FROM EmailVerification e WHERE e.memberId = :memberId")
    Optional<Instant> findLastSentAt(@Param("memberId") long memberId);

    @Override
    @Query("""
            SELECT new com.moewadeul.member.verification.domain.SendWindow(COUNT(e), MIN(e.createdAt))
            FROM EmailVerification e
            WHERE e.memberId = :memberId AND e.createdAt > :since
            """)
    SendWindow summarizeSentToMemberSince(@Param("memberId") long memberId, @Param("since") Instant since);

    @Override
    @Query("""
            SELECT new com.moewadeul.member.verification.domain.SendWindow(COUNT(e), MIN(e.createdAt))
            FROM EmailVerification e
            WHERE e.requestIp = :requestIp AND e.createdAt > :since
            """)
    SendWindow summarizeSentByIpSince(@Param("requestIp") String requestIp, @Param("since") Instant since);
}
