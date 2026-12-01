package com.moewadeul.trust.report.presentation;

import com.moewadeul.trust.report.application.MemberReportActionResult;
import org.jspecify.annotations.Nullable;

record MemberReportActionResponse(
        long reportId, String status, @Nullable Long sanctionId) {

    static MemberReportActionResponse from(MemberReportActionResult result) {
        return new MemberReportActionResponse(result.reportId(), result.status(), result.sanctionId());
    }
}
