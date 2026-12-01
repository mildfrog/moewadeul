package com.moewadeul.trust.report.presentation;

import com.moewadeul.trust.report.domain.ReportStatus;

record MemberReportCreatedResponse(long reportId, ReportStatus status) {}
