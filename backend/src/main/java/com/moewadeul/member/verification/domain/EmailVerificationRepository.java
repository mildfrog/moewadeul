package com.moewadeul.member.verification.domain;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface EmailVerificationRepository extends Repository<EmailVerification, Long> {

    EmailVerification save(EmailVerification emailVerification);

    Optional<EmailVerification> findByOutboxEventId(long outboxEventId);

    Optional<EmailVerification> findFirstByMemberIdOrderByIdDesc(long memberId);

    default Optional<EmailVerification> findLatestByMemberId(long memberId) {
        return findFirstByMemberIdOrderByIdDesc(memberId);
    }

    @Query("SELECT MAX(e.createdAt) FROM EmailVerification e WHERE e.memberId = :memberId")
    Optional<Instant> findLastSentAt(@Param("memberId") long memberId);

    @Query("""
            SELECT new com.moewadeul.member.verification.domain.SendWindow(COUNT(e), MIN(e.createdAt))
            FROM EmailVerification e
            WHERE e.memberId = :memberId AND e.createdAt > :since
            """)
    SendWindow summarizeSentToMemberSince(@Param("memberId") long memberId, @Param("since") Instant since);

    @Query("""
            SELECT new com.moewadeul.member.verification.domain.SendWindow(COUNT(e), MIN(e.createdAt))
            FROM EmailVerification e
            WHERE e.requestIp = :requestIp AND e.createdAt > :since
            """)
    SendWindow summarizeSentByIpSince(@Param("requestIp") String requestIp, @Param("since") Instant since);
}
