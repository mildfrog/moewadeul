package com.moewadeul.content.like.presentation;

import com.moewadeul.content.like.application.MemoryLikeResult;

record MemoryLikeResponse(boolean liked, long likeCount) {

    static MemoryLikeResponse from(MemoryLikeResult result) {
        return new MemoryLikeResponse(result.liked(), result.likeCount());
    }
}
