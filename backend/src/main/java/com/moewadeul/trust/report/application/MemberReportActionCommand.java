package com.moewadeul.trust.report.application;

import com.moewadeul.trust.sanction.domain.SanctionType;

public record MemberReportActionCommand(
        long reportId,
        long adminId,
        SanctionType sanctionType,
        String sanctionReason,
        boolean hideReview,
        String note) {}
