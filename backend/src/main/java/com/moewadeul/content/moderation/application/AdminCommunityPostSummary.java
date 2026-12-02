package com.moewadeul.content.moderation.application;

import com.moewadeul.common.image.ImageView;
import com.moewadeul.content.moderation.domain.AdminCommunityAuthor;
import com.moewadeul.content.post.domain.CommunityPostStatus;
import com.moewadeul.moderation.review.domain.RecentReport;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record AdminCommunityPostSummary(
        long postId,
        String title,
        String content,
        AdminCommunityAuthor author,
        List<ImageView> images,
        CommunityPostStatus status,
        long reportCount,
        Map<String, Long> reasonCounts,
        List<RecentReport> recentReports,
        Instant statusChangedAt) {}
