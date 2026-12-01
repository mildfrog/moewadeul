package com.moewadeul.trust.report.infrastructure;

import com.moewadeul.trust.report.domain.ReportKind;
import com.moewadeul.trust.report.domain.ReportStatus;
import com.moewadeul.trust.report.domain.ReportType;
import java.time.Instant;
import java.time.LocalDate;

public record AdminMemberReportDetailRow(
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
        Instant createdAt,
        String content,
        String resultNote,
        Long handledBy,
        Instant handledAt,
        String basecampTitle,
        String basecampStatus,
        LocalDate basecampStartDate,
        Long reviewId,
        String reviewComment,
        Boolean reviewRejoinWanted,
        Boolean reviewHidden) {}
