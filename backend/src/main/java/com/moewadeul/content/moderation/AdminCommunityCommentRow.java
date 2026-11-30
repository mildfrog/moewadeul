package com.moewadeul.content.moderation;

import com.moewadeul.content.comment.CommunityCommentStatus;
import com.moewadeul.content.post.CommunityPostStatus;
import java.time.Instant;

record AdminCommunityCommentRow(
        long commentId,
        long postId,
        CommunityPostStatus postStatus,
        String content,
        long authorId,
        String authorNickname,
        CommunityCommentStatus status,
        long reportCount,
        Instant statusChangedAt) {}
