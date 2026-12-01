package com.moewadeul.trust.report.application;

import com.moewadeul.trust.report.domain.ReportKind;
import com.moewadeul.trust.report.domain.ReportType;

public record MemberReportCommand(
        long targetMemberId,
        long basecampId,
        ReportKind kind,
        Long companionReviewId,
        ReportType type,
        String content) {}
