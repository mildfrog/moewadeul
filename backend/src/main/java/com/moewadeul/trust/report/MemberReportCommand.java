package com.moewadeul.trust.report;

public record MemberReportCommand(
        long targetMemberId,
        long basecampId,
        ReportKind kind,
        Long companionReviewId,
        ReportType type,
        String content) {}
