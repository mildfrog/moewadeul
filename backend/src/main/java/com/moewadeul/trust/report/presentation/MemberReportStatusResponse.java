package com.moewadeul.trust.report.presentation;

import com.moewadeul.trust.report.application.MemberReportStatusResult;

record MemberReportStatusResponse(long reportId, String status) {

    static MemberReportStatusResponse from(MemberReportStatusResult result) {
        return new MemberReportStatusResponse(result.reportId(), result.status());
    }
}
