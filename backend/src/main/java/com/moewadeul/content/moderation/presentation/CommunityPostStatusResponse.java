package com.moewadeul.content.moderation.presentation;

import com.moewadeul.content.post.domain.CommunityPostStatus;
import com.moewadeul.moderation.review.application.ModerationResult;

record CommunityPostStatusResponse(long postId, CommunityPostStatus status) {

    static CommunityPostStatusResponse from(ModerationResult result) {
        return new CommunityPostStatusResponse(result.targetId(), CommunityPostStatus.valueOf(result.status()));
    }
}
