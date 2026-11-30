package com.moewadeul.trust.report;

import com.moewadeul.trust.sanction.SanctionType;

public class MemberReportServiceFixture {

    private final MemberReportService reportService;
    private final MemberReportActionService actionService;

    MemberReportServiceFixture(MemberReportService reportService, MemberReportActionService actionService) {
        this.reportService = reportService;
        this.actionService = actionService;
    }

    long report(long reporterId, MemberReportCommand command) {
        return reportService.report(reporterId, command);
    }

    public Acted act(
            long reportId, long adminId, String sanctionType, String sanctionReason, boolean hideReview, String note) {
        MemberReportActionResult result = actionService.act(new MemberReportActionCommand(
                reportId,
                adminId,
                sanctionType == null ? null : SanctionType.valueOf(sanctionType),
                sanctionReason,
                hideReview,
                note));
        return new Acted(
                result.reportId(), result.status(), result.sanctionId(), result.targetMemberId(), result.suspended());
    }

    public record Acted(long reportId, String status, Long sanctionId, long targetMemberId, boolean suspended) {}
}
