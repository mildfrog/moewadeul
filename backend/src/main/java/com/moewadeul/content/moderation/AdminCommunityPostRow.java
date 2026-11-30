package com.moewadeul.content.moderation;

import com.moewadeul.content.post.CommunityPostStatus;
import java.time.Instant;

record AdminCommunityPostRow(
        long postId,
        String title,
        String content,
        long authorId,
        String authorNickname,
        CommunityPostStatus status,
        long reportCount,
        Instant statusChangedAt) {}
