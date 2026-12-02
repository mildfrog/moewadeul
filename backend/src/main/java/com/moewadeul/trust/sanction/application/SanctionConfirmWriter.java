package com.moewadeul.trust.sanction.application;

import com.moewadeul.member.account.application.MemberSuspensionService;
import com.moewadeul.member.account.domain.LockedMember;
import com.moewadeul.member.withdrawal.application.MemberWithdrawalService;
import com.moewadeul.outbox.event.application.OutboxEventRecorder;
import com.moewadeul.trust.identity.domain.IdentityVerificationRepository;
import com.moewadeul.trust.sanction.domain.Sanction;
import com.moewadeul.trust.sanction.domain.SanctionPolicy;
import com.moewadeul.trust.sanction.domain.SanctionRepository;
import com.moewadeul.trust.sanction.domain.SanctionType;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class SanctionConfirmWriter {

    private final SanctionRepository sanctionRepository;
    private final MemberSuspensionService memberSuspensionService;
    private final MemberWithdrawalService memberWithdrawalService;
    private final IdentityVerificationRepository identityVerificationRepository;
    private final OutboxEventRecorder outboxEventRecorder;
    private final Clock clock;

    @Transactional(propagation = Propagation.MANDATORY)
    public SanctionConfirmResult confirm(SanctionConfirmCommand command) {
        LockedMember member = memberSuspensionService.lockForSanction(command.targetMemberId());
        long memberId = member.id();
        Instant now = clock.instant();
        Integer highestLevel = sanctionRepository
                .findHighestConfirmedLevel(memberId)
                .map(Byte::intValue)
                .orElse(null);
        int level = SanctionPolicy.decideLevel(highestLevel, command.type());
        Sanction sanction = sanctionRepository.save(Sanction.confirm(
                memberId, command.reportId(), command.type(), level, command.reason(), now, command.adminId()));
        extendCiRetentionIfWithdrawn(memberId, now);
        boolean suspended = command.type().isSuspension();
        if (suspended) {
            suspend(member, sanction);
        }
        outboxEventRecorder.recordAll(sanction.pullEvents());
        return new SanctionConfirmResult(sanction.getId(), memberId, suspended);
    }

    private void suspend(LockedMember member, Sanction sanction) {
        if (sanction.getType() == SanctionType.PERMANENT) {
            memberSuspensionService.suspendPermanently(member);
            return;
        }
        memberSuspensionService.suspendTemporarily(member, sanction.getEndsAt());
    }

    private void extendCiRetentionIfWithdrawn(long memberId, Instant now) {
        memberWithdrawalService
                .findWithdrawnAt(memberId)
                .ifPresent(withdrawnAt -> identityVerificationRepository
                        .findByMemberId(memberId)
                        .ifPresent(identity -> identity.extendRetentionForSanction(withdrawnAt, now)));
    }
}
