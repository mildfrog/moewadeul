package com.moewadeul.content.moderation.presentation;

import com.moewadeul.content.comment.domain.CommunityCommentStatus;
import com.moewadeul.content.moderation.application.AdminCommunityCommentSummary;
import com.moewadeul.content.post.domain.CommunityPostStatus;
import com.moewadeul.moderation.review.domain.AdminModerationReports;
import java.time.Instant;
import java.util.List;
import java.util.Map;

record AdminCommunityCommentResponse(
        long commentId,
        long postId,
        CommunityPostStatus postStatus,
        String content,
        AdminModerationReports.Member author,
        CommunityCommentStatus status,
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
