package com.moewadeul.trust.withdrawal.application;

import com.moewadeul.common.event.TrustEvents;
import com.moewadeul.common.transaction.OutsideTransaction;
import com.moewadeul.member.account.application.MemberSessionCleanup;
import com.moewadeul.member.withdrawal.application.MemberWithdrawalService;
import com.moewadeul.outbox.event.application.OutboxEventRecorder;
import com.moewadeul.trust.identity.domain.IdentityVerification;
import com.moewadeul.trust.identity.domain.IdentityVerificationRepository;
import com.moewadeul.trust.sanction.domain.SanctionRepository;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Service
@RequiredArgsConstructor
public class WithdrawalService {

    private final MemberWithdrawalService memberWithdrawalService;
    private final IdentityVerificationRepository identityVerificationRepository;
    private final SanctionRepository sanctionRepository;
    private final OutboxEventRecorder outboxEventRecorder;
    private final TransactionTemplate transaction;
    private final Clock clock;
    private final MemberSessionCleanup memberSessionCleanup;

    public void withdraw(long memberId, String password, String ip) {
        OutsideTransaction.require("탈퇴가 커밋된 뒤에 세션을 지워야 한다.");
        memberWithdrawalService.verifyPasswordUnlessWithdrawn(memberId, password, ip);
        boolean withdrawn = markWithdrawn(memberId);
        memberSessionCleanup.invalidateAfterCommit(memberId);
        if (withdrawn) {
            log.info("member withdrawn memberId={}", memberId);
        }
    }

    boolean markWithdrawn(long memberId) {
        return transaction.execute(status -> {
            if (!memberWithdrawalService.lockAndWithdraw(memberId)) {
                return false;
            }
            Instant now = clock.instant();
            identityVerificationRepository.findByMemberId(memberId).ifPresent(identity -> {
                boolean retainsCi = sanctionRepository.existsCiRetentionSanction(memberId);
                identity.withdraw(IdentityVerification.ciRetainedUntil(now, retainsCi), now);
            });
            outboxEventRecorder.record(
                    TrustEvents.MEMBER_WITHDRAWN,
                    TrustEvents.MEMBER_AGGREGATE_TYPE,
                    memberId,
                    new TrustEvents.WithdrawalPayload(memberId));
            return true;
        });
    }
}
