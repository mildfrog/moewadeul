package com.moewadeul.trust.sanction.domain;

import com.moewadeul.common.testsupport.TestSequence;
import com.moewadeul.trust.companion.application.CompanionReviewFixture;
import com.moewadeul.trust.report.application.MemberReportFixture;
import com.moewadeul.trust.report.application.MemberReportServiceFixture;
import com.moewadeul.trust.report.application.MemberReportServiceFixture.Acted;
import java.time.Clock;

public final class SanctionFixture {

    private final CompanionReviewFixture companionFixture;
    private final MemberReportFixture reportFixture;
    private final MemberReportServiceFixture memberReportActionService;
    private final Clock clock;
    private long basecampId;

    public SanctionFixture(
            CompanionReviewFixture companionFixture,
            MemberReportFixture reportFixture,
            MemberReportServiceFixture memberReportActionService,
            Clock clock) {
        this.companionFixture = companionFixture;
        this.reportFixture = reportFixture;
        this.memberReportActionService = memberReportActionService;
        this.clock = clock;
    }

    public long receiveReport(long targetId) {
        if (basecampId == 0) {
            basecampId = companionFixture.saveBasecamp("COMPLETED", clock.instant());
        }
        long reporterId = companionFixture.saveVerifiedMember(TestSequence.nickname());
        return reportFixture.insertMemberReport(
                reporterId, targetId, basecampId, "NO_SHOW", "IN_REVIEW", clock.instant());
    }

    public Acted confirm(long targetId, long adminId, SanctionType type, String reason) {
        return confirmReport(receiveReport(targetId), adminId, type, reason);
    }

    public Acted confirmReport(long reportId, long adminId, SanctionType type, String reason) {
        return memberReportActionService.act(reportId, adminId, type.name(), reason, false, null);
    }
}
