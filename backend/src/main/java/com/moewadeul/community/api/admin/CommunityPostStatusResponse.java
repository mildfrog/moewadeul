package com.moewadeul.community.api.admin;

import com.moewadeul.common.moderation.ModerationResult;

record CommunityPostStatusResponse(long postId, String status) {

    static CommunityPostStatusResponse from(ModerationResult result) {
        return new CommunityPostStatusResponse(result.targetId(), result.status());
    }
}
