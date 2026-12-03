package com.moewadeul.trust.report.application;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.common.error.UniqueViolations;
import com.moewadeul.common.transaction.OutsideTransaction;
import com.moewadeul.member.account.application.MemberSessionCleanup;
import com.moewadeul.member.account.application.MemberSuspensionService;
import com.moewadeul.member.account.domain.LockedMember;
import com.moewadeul.trust.companion.domain.CompanionReviewPolicy;
import com.moewadeul.trust.report.domain.MemberReport;
import com.moewadeul.trust.report.domain.MemberReportErrorCode;
import com.moewadeul.trust.report.domain.MemberReportRepository;
import com.moewadeul.trust.report.domain.ReportKind;
import com.moewadeul.trust.report.infrastructure.MemberReportContextRow;
import com.moewadeul.trust.report.infrastructure.MemberReportMapper;
import com.moewadeul.trust.sanction.domain.Sanction;
import com.moewadeul.trust.sanction.domain.SanctionRepository;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Service
@RequiredArgsConstructor
public class MemberReportService {

    private static final String UNIQUE_CONSTRAINT = "uk_member_report_reporter_target_basecamp_kind";

    private final MemberReportRepository memberReportRepository;
    private final SanctionRepository sanctionRepository;
    private final MemberReportMapper memberReportMapper;
    private final MemberSuspensionService memberSuspensionService;
    private final MemberSessionCleanup memberSessionCleanup;
    private final TransactionTemplate transaction;
    private final Clock clock;

    public long report(long reporterId, MemberReportCommand command) {
        OutsideTransaction.require("제재·신고 처리가 커밋된 뒤에 세션을 지워야 하고, 세션 삭제는 트랜잭션 안에서 부르면 커넥션을 하나 더 잡는다.");
        MemberReportResult result = transaction.execute(status -> receive(reporterId, command));
        if (result.isTargetSuspended()) {
            memberSessionCleanup.invalidateAfterCommit(result.targetMemberId());
            log.info(
                    "member temporarily suspended memberId={} reportId={}", result.targetMemberId(), result.reportId());
        }
        return result.reportId();
    }

    private MemberReportResult receive(long reporterId, MemberReportCommand command) {
        requireConsistentKind(command);
        Instant now = clock.instant();
        MemberReport received = MemberReport.receive(
                reporterId,
                command.targetMemberId(),
                command.basecampId(),
                command.companionReviewId(),
                command.type(),
                command.content(),
                now);
        MemberReportContextRow context = memberReportMapper
                .selectContext(
                        command.basecampId(),
                        reporterId,
                        command.targetMemberId(),
                        command.kind(),
                        command.companionReviewId())
                .orElseThrow(() -> new BusinessException(MemberReportErrorCode.REPORT_NOT_ELIGIBLE));
        requireEligible(context, command, now);
        if (context.alreadyReported()) {
            throw new BusinessException(MemberReportErrorCode.REPORT_DUPLICATED);
        }
        LockedMember target = command.type().isUrgent() && context.bothMembers()
                ? memberSuspensionService.lockForSanctionAlongWith(command.targetMemberId(), reporterId)
                : null;
        MemberReport report = save(received);
        Instant suspensionEndsAt = null;
        if (target != null) {
            Sanction sanction =
                    sanctionRepository.save(Sanction.temporary(report.getTargetMemberId(), report.getId(), now));
            suspensionEndsAt = sanction.getEndsAt();
            memberSuspensionService.suspendTemporarily(target, suspensionEndsAt);
        }
        return new MemberReportResult(report.getId(), report.getTargetMemberId(), suspensionEndsAt);
    }

    private static void requireConsistentKind(MemberReportCommand command) {
        if (command.kind() != command.type().kind()) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT, "신고 종류와 유형이 맞지 않아요.");
        }
    }

    private static void requireEligible(MemberReportContextRow context, MemberReportCommand command, Instant now) {
        if (!context.reporterInvolved() || !context.targetInvolved()) {
            throw new BusinessException(MemberReportErrorCode.REPORT_NOT_ELIGIBLE);
        }
        if (command.kind() == ReportKind.REVIEW && !isReportableReview(context, now)) {
            throw new BusinessException(MemberReportErrorCode.REPORT_NOT_ELIGIBLE);
        }
    }

    private static boolean isReportableReview(MemberReportContextRow context, Instant now) {
        return context.reviewMatches()
                && context.completedAt() != null
                && CompanionReviewPolicy.isRevealed(context.reverseWritten(), context.completedAt(), now);
    }

    private MemberReport save(MemberReport report) {
        try {
            return memberReportRepository.saveAndFlush(report);
        } catch (DataIntegrityViolationException e) {
            throw UniqueViolations.translate(e, UNIQUE_CONSTRAINT, MemberReportErrorCode.REPORT_DUPLICATED);
        }
    }
}
