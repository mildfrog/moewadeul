package com.moewadeul.content.moderation.infrastructure;

import com.moewadeul.content.post.domain.CommunityPostStatus;
import java.time.Instant;

public record AdminCommunityPostRow(
        long postId,
        String title,
        String content,
        long authorId,
        String authorNickname,
        CommunityPostStatus status,
        long reportCount,
        Instant statusChangedAt) {}
