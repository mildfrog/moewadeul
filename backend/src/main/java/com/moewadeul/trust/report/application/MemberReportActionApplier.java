package com.moewadeul.trust.report.application;

import com.moewadeul.admin.audit.application.AdminAuditRecorder;
import com.moewadeul.admin.audit.domain.AdminAuditAction;
import com.moewadeul.admin.audit.domain.AdminAuditTargetType;
import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.outbox.event.application.OutboxEventRecorder;
import com.moewadeul.trust.companion.domain.CompanionReview;
import com.moewadeul.trust.companion.domain.CompanionReviewRepository;
import com.moewadeul.trust.report.domain.MemberReport;
import com.moewadeul.trust.report.domain.MemberReportRepository;
import com.moewadeul.trust.report.domain.ReportKind;
import com.moewadeul.trust.report.domain.ReportStatus;
import com.moewadeul.trust.sanction.application.SanctionConfirmCommand;
import com.moewadeul.trust.sanction.application.SanctionConfirmResult;
import com.moewadeul.trust.sanction.application.SanctionConfirmWriter;
import com.moewadeul.trust.sanction.domain.Sanction;
import com.moewadeul.trust.sanction.domain.SanctionRepository;
import com.moewadeul.trust.sanction.domain.TrustAuditDetails;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class MemberReportActionApplier {

    private final MemberReportRepository memberReportRepository;
    private final CompanionReviewRepository companionReviewRepository;
    private final SanctionRepository sanctionRepository;
    private final SanctionConfirmWriter sanctionConfirmWriter;
    private final OutboxEventRecorder outboxEventRecorder;
    private final AdminAuditRecorder adminAuditRecorder;
    private final Clock clock;

    @Transactional
    MemberReportActionResult apply(MemberReportActionCommand command) {
        MemberReport report =
                memberReportRepository.findByIdForUpdate(command.reportId()).orElseThrow(BusinessException::notFound);
        report.requireInReview();
        requireConsistentRequest(report, command);
        Instant now = clock.instant();
        SanctionConfirmResult confirmed = command.sanctionType() == null ? null : confirmSanction(report, command);
        if (command.hideReview()) {
            hideReview(report, now);
        }
        ReportStatus before = report.getStatus();
        report.action(command.adminId(), command.note(), now);
        outboxEventRecorder.recordAll(report.pullEvents());
        Long sanctionId = confirmed == null ? null : confirmed.sanctionId();
        recordAudit(report, before, command, sanctionId);
        return new MemberReportActionResult(
                report.getId(),
                report.getStatus().name(),
                sanctionId,
                report.getTargetMemberId(),
                confirmed != null && confirmed.suspended());
    }

    private static void requireConsistentRequest(MemberReport report, MemberReportActionCommand command) {
        if (command.sanctionType() == null && !command.hideReview()) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT, "제재를 내리거나 후기를 숨기는 요청이 하나는 있어야 해요.");
        }
        if (command.hideReview() && report.getKind() != ReportKind.REVIEW) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT, "후기 신고만 후기를 숨길 수 있어요.");
        }
    }

    private SanctionConfirmResult confirmSanction(MemberReport report, MemberReportActionCommand command) {
        return sanctionConfirmWriter.confirm(new SanctionConfirmCommand(
                report.getTargetMemberId(),
                report.getId(),
                command.sanctionType(),
                command.sanctionReason(),
                command.adminId()));
    }

    private void hideReview(MemberReport report, Instant now) {
        CompanionReview review = companionReviewRepository
                .findById(report.getCompanionReviewId())
                .orElseThrow(() -> new IllegalStateException("신고된 동행 후기가 없습니다. reportId=" + report.getId()));
        review.hide(now);
    }

    private void recordAudit(
            MemberReport report, ReportStatus before, MemberReportActionCommand command, Long sanctionId) {
        Sanction sanction = sanctionId == null
                ? null
                : sanctionRepository
                        .findById(sanctionId)
                        .orElseThrow(() -> new IllegalStateException("방금 확정한 제재가 없습니다. sanctionId=" + sanctionId));
        Integer level = sanction == null || sanction.getLevel() == null
                ? null
                : sanction.getLevel().intValue();
        adminAuditRecorder.record(
                command.adminId(),
                AdminAuditAction.REPORT_ACTION,
                AdminAuditTargetType.MEMBER_REPORT,
                report.getId(),
                new TrustAuditDetails.Action(
                        before.name(),
                        report.getStatus().name(),
                        command.hideReview(),
                        sanctionId,
                        sanction == null ? null : sanction.getType().name(),
                        level));
    }
}
