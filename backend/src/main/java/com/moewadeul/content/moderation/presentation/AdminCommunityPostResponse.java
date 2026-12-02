package com.moewadeul.content.moderation.presentation;

import com.moewadeul.content.moderation.application.AdminCommunityPostSummary;
import com.moewadeul.content.post.domain.CommunityPostStatus;
import com.moewadeul.moderation.review.domain.AdminModerationReports;
import java.time.Instant;
import java.util.List;
import java.util.Map;

record AdminCommunityPostResponse(
        long postId,
        String title,
        String content,
        AdminModerationReports.Member author,
        List<Image> images,
        CommunityPostStatus status,
        long reportCount,
        Map<String, Long> reasonCounts,
        List<AdminModerationReports.RecentReport> recentReports,
        Instant statusChangedAt) {

    static AdminCommunityPostResponse from(AdminCommunityPostSummary summary) {
        return new AdminCommunityPostResponse(
                summary.postId(),
                summary.title(),
                summary.content(),
                new AdminModerationReports.Member(
                        summary.author().memberId(), summary.author().nickname()),
                summary.images().stream()
                        .map(image -> new Image(image.imageId(), image.url()))
                        .toList(),
                summary.status(),
                summary.reportCount(),
                summary.reasonCounts(),
                AdminModerationReports.RecentReport.fromAll(summary.recentReports()),
                summary.statusChangedAt());
    }

    public record Image(long imageId, String url) {}
}
