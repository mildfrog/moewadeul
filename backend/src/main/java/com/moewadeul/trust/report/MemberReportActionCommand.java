package com.moewadeul.trust.report;

import com.moewadeul.trust.sanction.SanctionType;

record MemberReportActionCommand(
        long reportId,
        long adminId,
        SanctionType sanctionType,
        String sanctionReason,
        boolean hideReview,
        String note) {}
