package com.moewadeul.community.api.admin;

import com.moewadeul.common.moderation.AdminModerationReports;
import com.moewadeul.community.application.moderation.AdminCommunityCommentSummary;
import java.time.Instant;
import java.util.List;
import java.util.Map;

record AdminCommunityCommentResponse(
        long commentId,
        long postId,
        String postStatus,
        String content,
        AdminModerationReports.Member author,
        String status,
        long reportCount,
        Map<String, Long> reasonCounts,
        List<AdminModerationReports.RecentReport> recentReports,
        Instant statusChangedAt) {

    static AdminCommunityCommentResponse from(AdminCommunityCommentSummary summary) {
        return new AdminCommunityCommentResponse(
                summary.commentId(),
                summary.postId(),
                summary.postStatus(),
                summary.content(),
                new AdminModerationReports.Member(
                        summary.author().memberId(), summary.author().nickname()),
                summary.status(),
                summary.reportCount(),
                summary.reasonCounts(),
                AdminModerationReports.RecentReport.fromAll(summary.recentReports()),
                summary.statusChangedAt());
    }
}
