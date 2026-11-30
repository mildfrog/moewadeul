package com.moewadeul.community.api.admin;

import com.moewadeul.common.moderation.ModerationResult;

record CommunityCommentStatusResponse(long commentId, String status) {

    static CommunityCommentStatusResponse from(ModerationResult result) {
        return new CommunityCommentStatusResponse(result.targetId(), result.status());
    }
}
