package com.moewadeul.trust.sanction.application;

import com.moewadeul.admin.audit.application.AdminAuditRecorder;
import com.moewadeul.admin.audit.domain.AdminAuditAction;
import com.moewadeul.admin.audit.domain.AdminAuditTargetType;
import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.transaction.OutsideTransaction;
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
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Service
@RequiredArgsConstructor
public class SanctionLiftService {

    private final SanctionRepository sanctionRepository;
    private final MemberSuspensionService memberSuspensionService;
    private final SuspensionResyncer suspensionResyncer;
    private final AdminAuditRecorder adminAuditRecorder;
    private final TransactionTemplate transaction;
    private final Clock clock;

    public SanctionLiftResult lift(long sanctionId, SanctionLiftReason reason, long adminId) {
        OutsideTransaction.require("해제 트랜잭션의 읽기 스냅숏이 회원 잠금 뒤에 정해져야 남은 정지를 빠짐없이 읽습니다.");
        long memberId = sanctionRepository.findMemberIdById(sanctionId).orElseThrow(BusinessException::notFound);
        return transaction.execute(status -> liftLocked(memberId, sanctionId, reason, adminId));
    }

    private SanctionLiftResult liftLocked(long memberId, long sanctionId, SanctionLiftReason reason, long adminId) {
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
