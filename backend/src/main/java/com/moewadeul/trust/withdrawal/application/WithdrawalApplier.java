package com.moewadeul.trust.withdrawal.application;

import com.moewadeul.common.event.TrustEvents;
import com.moewadeul.member.withdrawal.application.MemberWithdrawalService;
import com.moewadeul.outbox.event.application.OutboxEventRecorder;
import com.moewadeul.trust.identity.domain.IdentityVerification;
import com.moewadeul.trust.identity.domain.IdentityVerificationRepository;
import com.moewadeul.trust.sanction.domain.SanctionRepository;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class WithdrawalApplier {

    private final MemberWithdrawalService memberWithdrawalService;
    private final IdentityVerificationRepository identityVerificationRepository;
    private final SanctionRepository sanctionRepository;
    private final OutboxEventRecorder outboxEventRecorder;
    private final Clock clock;

    @Transactional
    boolean apply(long memberId) {
        if (!memberWithdrawalService.lockAndWithdraw(memberId)) {
            return false;
        }
        Instant now = clock.instant();
        identityVerificationRepository.findByMemberId(memberId).ifPresent(identity -> {
            boolean retainsCi = sanctionRepository.existsCiRetentionSanction(memberId);
            identity.withdraw(IdentityVerification.ciRetainedUntil(now, retainsCi), now);
        });
        recordCleanup(TrustEvents.WITHDRAWAL_BASECAMP_CLEANUP, memberId);
        recordCleanup(TrustEvents.WITHDRAWAL_PROGRAM_CLEANUP, memberId);
        recordCleanup(TrustEvents.WITHDRAWAL_MEMORY_CLEANUP, memberId);
        return true;
    }

    private void recordCleanup(String eventType, long memberId) {
        outboxEventRecorder.record(
                eventType, TrustEvents.MEMBER_AGGREGATE_TYPE, memberId, new TrustEvents.WithdrawalPayload(memberId));
    }
}
