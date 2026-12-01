package com.moewadeul.content.moderation.infrastructure;

import com.moewadeul.content.comment.domain.CommunityCommentStatus;
import com.moewadeul.content.post.domain.CommunityPostStatus;
import java.time.Instant;

public record AdminCommunityCommentRow(
        long commentId,
        long postId,
        CommunityPostStatus postStatus,
        String content,
        long authorId,
        String authorNickname,
        CommunityCommentStatus status,
        long reportCount,
        Instant statusChangedAt) {}
