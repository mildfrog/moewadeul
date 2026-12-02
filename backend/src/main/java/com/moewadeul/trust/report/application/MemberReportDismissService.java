package com.moewadeul.trust.report.application;

import com.moewadeul.admin.audit.application.AdminAuditRecorder;
import com.moewadeul.admin.audit.domain.AdminAuditAction;
import com.moewadeul.admin.audit.domain.AdminAuditTargetType;
import com.moewadeul.common.error.BusinessException;
import com.moewadeul.member.account.application.MemberSuspensionService;
import com.moewadeul.member.account.domain.LockedMember;
import com.moewadeul.outbox.event.application.OutboxEventRecorder;
import com.moewadeul.trust.report.domain.MemberReport;
import com.moewadeul.trust.report.domain.MemberReportRepository;
import com.moewadeul.trust.report.domain.ReportStatus;
import com.moewadeul.trust.sanction.application.SuspensionResyncer;
import com.moewadeul.trust.sanction.domain.Sanction;
import com.moewadeul.trust.sanction.domain.SanctionRepository;
import com.moewadeul.trust.sanction.domain.SanctionStatus;
import com.moewadeul.trust.sanction.domain.TrustAuditDetails;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class MemberReportDismissService {

    private final MemberReportRepository memberReportRepository;
    private final SanctionRepository sanctionRepository;
    private final MemberSuspensionService memberSuspensionService;
    private final SuspensionResyncer suspensionResyncer;
    private final OutboxEventRecorder outboxEventRecorder;
    private final AdminAuditRecorder adminAuditRecorder;
    private final Clock clock;

    @Transactional
    public MemberReportStatusResult dismiss(long reportId, long adminId, String note) {
        MemberReport report =
                memberReportRepository.findByIdForUpdate(reportId).orElseThrow(BusinessException::notFound);
        report.requireInReview();
        Instant now = clock.instant();
        LockedMember target = memberSuspensionService.lockForSanction(report.getTargetMemberId());
        Long liftedSanctionId = liftTemporarySuspensions(report, target, adminId, now);
        ReportStatus before = report.getStatus();
        report.dismiss(adminId, note, now);
        outboxEventRecorder.recordAll(report.pullEvents());
        adminAuditRecorder.record(
                adminId,
                AdminAuditAction.REPORT_DISMISS,
                AdminAuditTargetType.MEMBER_REPORT,
                reportId,
                new TrustAuditDetails.Dismiss(before.name(), report.getStatus().name(), liftedSanctionId));
        log.info("member report dismissed reportId={} adminId={}", reportId, adminId);
        return new MemberReportStatusResult(reportId, report.getStatus().name());
    }

    private Long liftTemporarySuspensions(MemberReport report, LockedMember target, long adminId, Instant now) {
        List<Sanction> temporaries = sanctionRepository.findUnrevokedTemporaryByReportId(report.getId());
        if (temporaries.isEmpty()) {
            return null;
        }
        boolean wasSuspending =
                temporaries.stream().anyMatch(sanction -> sanction.getStatus() == SanctionStatus.ACTIVE);
        temporaries.forEach(sanction -> sanction.liftForDismissedReport(adminId, now));
        if (wasSuspending) {
            suspensionResyncer.resync(target);
        }
        return temporaries.get(0).getId();
    }
}
