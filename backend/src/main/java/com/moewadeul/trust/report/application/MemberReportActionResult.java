package com.moewadeul.trust.report.application;

public record MemberReportActionResult(
        long reportId, String status, Long sanctionId, long targetMemberId, boolean suspended) {}
