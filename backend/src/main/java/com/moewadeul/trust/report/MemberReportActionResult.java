package com.moewadeul.trust.report;

record MemberReportActionResult(
        long reportId, String status, Long sanctionId, long targetMemberId, boolean suspended) {}
