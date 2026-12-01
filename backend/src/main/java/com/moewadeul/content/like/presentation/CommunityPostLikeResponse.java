package com.moewadeul.content.like.presentation;

import com.moewadeul.content.like.application.CommunityPostLikeResult;

record CommunityPostLikeResponse(boolean liked, long likeCount) {

    static CommunityPostLikeResponse from(CommunityPostLikeResult result) {
        return new CommunityPostLikeResponse(result.liked(), result.likeCount());
    }
}
