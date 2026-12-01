package com.moewadeul.trust.report.application;

import java.time.Instant;

record MemberReportResult(long reportId, long targetMemberId, Instant temporarySuspensionEndsAt) {

    boolean isTargetSuspended() {
        return temporarySuspensionEndsAt != null;
    }
}
