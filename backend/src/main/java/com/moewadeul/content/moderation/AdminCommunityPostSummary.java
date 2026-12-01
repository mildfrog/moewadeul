package com.moewadeul.content.moderation;

import com.moewadeul.common.image.application.ImageView;
import com.moewadeul.common.moderation.RecentReport;
import com.moewadeul.content.post.CommunityPostStatus;
import java.time.Instant;
import java.util.List;
import java.util.Map;

record AdminCommunityPostSummary(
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
