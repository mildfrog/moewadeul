package com.moewadeul.admin.api.trust;

import com.moewadeul.trust.application.report.MemberReportStatusResult;

record MemberReportStatusResponse(long reportId, String status) {

    static MemberReportStatusResponse from(MemberReportStatusResult result) {
        return new MemberReportStatusResponse(result.reportId(), result.status());
    }
}
