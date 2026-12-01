package com.moewadeul.trust.report.infrastructure;

import com.moewadeul.trust.report.domain.ReportKind;
import com.moewadeul.trust.report.domain.ReportStatus;
import com.moewadeul.trust.report.domain.ReportType;
import java.time.Instant;

public record AdminMemberReportRow(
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
