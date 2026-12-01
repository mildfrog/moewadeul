package com.moewadeul.content.moderation.application;

import com.moewadeul.common.moderation.RecentReport;
import com.moewadeul.content.comment.domain.CommunityCommentStatus;
import com.moewadeul.content.moderation.domain.AdminCommunityAuthor;
import com.moewadeul.content.post.domain.CommunityPostStatus;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record AdminCommunityCommentSummary(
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
