package com.moewadeul.trust.report;

import java.time.Instant;

record AdminMemberReportRow(
        long reportId,
        ReportKind kind,
        ReportType type,
        boolean urgent,
        ReportStatus status,
        long reporterId,
        String reporterNickname,
        long targetId,
        String targetNickname,
        long basecampId,
        Instant createdAt) {}
