package com.moewadeul.content.moderation.presentation;

import com.moewadeul.common.moderation.ModerationResult;
import com.moewadeul.content.comment.domain.CommunityCommentStatus;

record CommunityCommentStatusResponse(long commentId, CommunityCommentStatus status) {

    static CommunityCommentStatusResponse from(ModerationResult result) {
        return new CommunityCommentStatusResponse(result.targetId(), CommunityCommentStatus.valueOf(result.status()));
    }
}
