package com.moewadeul.trust.api.admin;

import com.moewadeul.trust.application.report.MemberReportStatusResult;

record MemberReportStatusResponse(long reportId, String status) {

    static MemberReportStatusResponse from(MemberReportStatusResult result) {
        return new MemberReportStatusResponse(result.reportId(), result.status());
    }
}
