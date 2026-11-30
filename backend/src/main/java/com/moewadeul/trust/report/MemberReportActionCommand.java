package com.moewadeul.trust.report;

record MemberReportActionCommand(
        long reportId, long adminId, String sanctionType, String sanctionReason, boolean hideReview, String note) {}
