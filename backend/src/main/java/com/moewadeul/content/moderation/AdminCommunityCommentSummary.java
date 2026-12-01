package com.moewadeul.content.moderation;

import com.moewadeul.common.moderation.RecentReport;
import com.moewadeul.content.comment.CommunityCommentStatus;
import com.moewadeul.content.post.CommunityPostStatus;
import java.time.Instant;
import java.util.List;
import java.util.Map;

record AdminCommunityCommentSummary(
        long commentId,
        long postId,
        CommunityPostStatus postStatus,
        String content,
        AdminCommunityAuthor author,
        CommunityCommentStatus status,
        long reportCount,
        Map<String, Long> reasonCounts,
        List<RecentReport> recentReports,
        Instant statusChangedAt) {}
