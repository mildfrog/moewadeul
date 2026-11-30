package com.moewadeul.content.moderation;

import com.moewadeul.common.moderation.RecentReport;
import java.time.Instant;
import java.util.List;
import java.util.Map;

record AdminCommunityCommentSummary(
        long commentId,
        long postId,
        String postStatus,
        String content,
        AdminCommunityAuthor author,
        String status,
        long reportCount,
        Map<String, Long> reasonCounts,
        List<RecentReport> recentReports,
        Instant statusChangedAt) {}
