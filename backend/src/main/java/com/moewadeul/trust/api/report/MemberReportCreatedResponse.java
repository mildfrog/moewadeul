package com.moewadeul.trust.api.report;

import com.moewadeul.trust.domain.report.ReportStatus;

record MemberReportCreatedResponse(long reportId, ReportStatus status) {}
