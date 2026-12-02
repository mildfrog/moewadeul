package com.moewadeul.trust.sanction.application;

import com.moewadeul.admin.audit.application.AdminAuditRecorder;
import com.moewadeul.admin.audit.domain.AdminAuditAction;
import com.moewadeul.admin.audit.domain.AdminAuditTargetType;
import com.moewadeul.common.error.BusinessException;
import com.moewadeul.member.account.application.MemberSuspensionService;
import com.moewadeul.member.account.domain.LockedMember;
import com.moewadeul.trust.sanction.domain.Sanction;
import com.moewadeul.trust.sanction.domain.SanctionLiftReason;
import com.moewadeul.trust.sanction.domain.SanctionRepository;
import com.moewadeul.trust.sanction.domain.SanctionStatus;
import com.moewadeul.trust.sanction.domain.TrustAuditDetails;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
class SanctionLiftApplier {

    private final SanctionRepository sanctionRepository;
    private final MemberSuspensionService memberSuspensionService;
    private final SuspensionResyncer suspensionResyncer;
    private final AdminAuditRecorder adminAuditRecorder;
    private final Clock clock;

    @Transactional
    SanctionLiftResult apply(long memberId, long sanctionId, SanctionLiftReason reason, long adminId) {
        LockedMember member = memberSuspensionService.lockForSanction(memberId);
        Sanction sanction = sanctionRepository.findByIdForUpdate(sanctionId).orElseThrow(BusinessException::notFound);
        SanctionStatus before = sanction.getStatus();
        sanction.lift(adminId, reason, clock.instant());
        if (sanction.getType().isSuspension()) {
            suspensionResyncer.resync(member);
        }
        adminAuditRecorder.record(
                adminId,
                AdminAuditAction.SANCTION_LIFT,
                AdminAuditTargetType.SANCTION,
                sanctionId,
                new TrustAuditDetails.Lift(
                        memberId,
                        sanction.getType().name(),
                        sanction.getLevel() == null ? null : sanction.getLevel().intValue(),
                        before.name(),
                        sanction.getStatus().name()));
        log.info("sanction lifted sanctionId={} memberId={} adminId={}", sanctionId, memberId, adminId);
        return new SanctionLiftResult(sanctionId, sanction.getStatus().name());
    }
}
